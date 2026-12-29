const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

test("Unauthenticated user cannot read or write any user finance collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("budgets").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("preferences")
      .set({
        userId: ALICE_UID,
        currencyCode: "EUR",
        monthlyBudgetTarget: 2000,
        createdAt: pastDate(),
        updatedAt: pastDate(),
      })
  );
});

test("Owner can create, update, list, and delete transactions mirroring Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const txCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("transactions");
  const created = pastDate(10000);

  // Valid create payload (no @DocumentId `id` field, optional note omitted)
  await assertSucceeds(
    txCol.doc("tx_001").set({
      userId: ALICE_UID,
      title: "Courses bio",
      amount: 64.5,
      type: "EXPENSE",
      category: "FOOD",
      occurredAt: "2026-12-20",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid list on user-scoped subcollection
  await assertSucceeds(txCol.get());

  // Valid partial update keeping createdAt immutable
  await assertSucceeds(
    txCol.doc("tx_001").update({
      title: "Courses marché",
      amount: 72.0,
      note: "Produits frais",
      updatedAt: pastDate(1000),
    })
  );

  // Reject modifying createdAt
  await assertFails(
    txCol.doc("tx_001").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject ghost field / @DocumentId `id` field on create
  await assertFails(
    txCol.doc("tx_002").set({
      id: "tx_002",
      userId: ALICE_UID,
      title: "Salaire",
      amount: 2500,
      type: "INCOME",
      category: "SALARY",
      occurredAt: "2026-12-01",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    txCol.doc("tx_003").set({
      userId: ALICE_UID,
      title: "Future",
      amount: 10,
      type: "EXPENSE",
      category: "OTHER",
      occurredAt: "2026-12-21",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: pastDate(1000),
    })
  );

  // Reject non-positive amount
  await assertFails(
    txCol.doc("tx_004").set({
      userId: ALICE_UID,
      title: "Zero",
      amount: 0,
      type: "EXPENSE",
      category: "OTHER",
      occurredAt: "2026-12-21",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Delete succeeds for owner
  await assertSucceeds(txCol.doc("tx_001").delete());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_alice")
      .set({
        userId: ALICE_UID,
        title: "Loyer",
        amount: 950,
        type: "EXPENSE",
        category: "HOUSING",
        occurredAt: "2026-12-05",
        createdAt: pastDate(10000),
        updatedAt: pastDate(10000),
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_alice")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_alice")
      .update({ amount: 1, updatedAt: pastDate(1000) })
  );
});

test("Settings and BudgetGoal enforce schema validation and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Valid settings
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("preferences")
      .set({
        userId: ALICE_UID,
        currencyCode: "EUR",
        monthlyBudgetTarget: 1800,
        pythonApiBaseUrl: "https://clairbudget-api.example.com",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Invalid currency rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("bad_pref")
      .set({
        userId: ALICE_UID,
        currencyCode: "INVALID",
        monthlyBudgetTarget: 1800,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Valid budget goal
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("budgets")
      .doc("FOOD")
      .set({
        userId: ALICE_UID,
        category: "FOOD",
        monthlyLimit: 450,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Income category forbidden as budget goal
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("budgets")
      .doc("SALARY")
      .set({
        userId: ALICE_UID,
        category: "SALARY",
        monthlyLimit: 2000,
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Custom categories enforce schema validation, isolation, and work in transactions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Valid custom category create
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("categories")
      .doc("cat_animaux")
      .set({
        userId: ALICE_UID,
        name: "Animaux",
        type: "EXPENSE",
        colorHex: "#157A8C",
        iconKey: "PETS",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Owner can list custom categories
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").get()
  );

  // Transaction using custom category label succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_custom_cat")
      .set({
        userId: ALICE_UID,
        title: "Vétérinaire",
        amount: 75.0,
        type: "EXPENSE",
        category: "Animaux",
        occurredAt: "2026-12-22",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("categories").get()
  );

  // Invalid color hex rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("categories")
      .doc("cat_bad_color")
      .set({
        userId: ALICE_UID,
        name: "Test",
        type: "EXPENSE",
        colorHex: "not-a-color",
        iconKey: "TAG",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Oversized name (> 36 chars) rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("categories")
      .doc("cat_too_long")
      .set({
        userId: ALICE_UID,
        name: "A".repeat(40),
        type: "INCOME",
        colorHex: "#0F5C45",
        iconKey: "GIFT",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Delete succeeds for owner
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("categories")
      .doc("cat_animaux")
      .delete()
  );
});

test("Multi-currency transactions, darkModeEnabled, financial plans and actions are validated and isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Settings with XOF default and darkModeEnabled toggle
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("preferences")
      .set({
        userId: ALICE_UID,
        currencyCode: "XOF",
        monthlyBudgetTarget: 350000,
        darkModeEnabled: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Transaction with originalCurrency & originalAmount preserved
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_multi_curr")
      .set({
        userId: ALICE_UID,
        title: "Abonnement SaaS",
        amount: 19672.15,
        originalAmount: 29.99,
        originalCurrency: "EUR",
        type: "EXPENSE",
        category: "Abonnements",
        occurredAt: "2026-12-28",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject invalid originalCurrency
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_bad_curr")
      .set({
        userId: ALICE_UID,
        title: "Bad",
        amount: 1000,
        originalAmount: 1000,
        originalCurrency: "ZZZ",
        type: "EXPENSE",
        category: "FOOD",
        occurredAt: "2026-12-28",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Valid FinancialPlan (daily cap with strict control)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("plans")
      .doc("plan_daily")
      .set({
        userId: ALICE_UID,
        title: "Plafond quotidien",
        period: "DAILY",
        spendingLimit: 10000,
        currencyCode: "XOF",
        strictControl: true,
        isActive: true,
        note: "Limiter les achats impulsifs",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject invalid plan period
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("plans")
      .doc("plan_bad")
      .set({
        userId: ALICE_UID,
        title: "Bad",
        period: "QUARTERLY",
        spendingLimit: 50000,
        currencyCode: "XOF",
        strictControl: true,
        isActive: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Valid PlanAction (required monthly savings)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("planActions")
      .doc("act_epargne")
      .set({
        userId: ALICE_UID,
        title: "Épargne mensuelle",
        actionType: "SAVINGS",
        period: "MONTHLY",
        targetAmount: 75000,
        currencyCode: "XOF",
        isRequired: true,
        isCompleted: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Toggle completion with lastCompletedPeriodKey succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("planActions")
      .doc("act_epargne")
      .update({
        isCompleted: true,
        lastCompletedPeriodKey: "2026-12",
        updatedAt: pastDate(1000),
      })
  );

  // Cross-user isolation on plans & planActions
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("plans").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("planActions").get()
  );
});



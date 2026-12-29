(() => {
  "use strict";

  const STORAGE_KEY = "clairbudget_web_state_v1";

  const CURRENCIES = [
    { code: "XOF", symbol: "FCFA", label: "Franc CFA Bénin (XOF)", rateToXof: 1.0, decimals: 0, quick: [500, 1000, 5000, 10000, 25000] },
    { code: "EUR", symbol: "€", label: "Euro (EUR)", rateToXof: 655.957, decimals: 2, quick: [5, 10, 25, 50, 100] },
    { code: "USD", symbol: "$", label: "Dollar US (USD)", rateToXof: 605.0, decimals: 2, quick: [5, 10, 25, 50, 100] },
    { code: "XAF", symbol: "FCFA", label: "Franc CFA CEMAC (XAF)", rateToXof: 1.0, decimals: 0, quick: [500, 1000, 5000, 10000, 25000] },
    { code: "GBP", symbol: "£", label: "Livre sterling (GBP)", rateToXof: 768.0, decimals: 2, quick: [5, 10, 25, 50, 100] },
    { code: "CHF", symbol: "CHF", label: "Franc suisse (CHF)", rateToXof: 696.0, decimals: 2, quick: [5, 10, 25, 50, 100] },
    { code: "CAD", symbol: "CA$", label: "Dollar canadien (CAD)", rateToXof: 442.0, decimals: 2, quick: [10, 25, 50, 100, 250] },
    { code: "MAD", symbol: "DH", label: "Dirham marocain (MAD)", rateToXof: 60.8, decimals: 2, quick: [20, 50, 100, 250, 500] },
    { code: "NGN", symbol: "₦", label: "Naira nigérian (NGN)", rateToXof: 0.39, decimals: 0, quick: [1000, 5000, 10000, 25000, 50000] },
    { code: "GHS", symbol: "₵", label: "Cedi ghanéen (GHS)", rateToXof: 40.5, decimals: 2, quick: [20, 50, 100, 250, 500] },
  ];

  const BUILTIN_CATEGORIES = [
    { key: "SALARY", label: "Salaire", type: "INCOME", color: "#0F5C45", icon: "🏦" },
    { key: "FREELANCE", label: "Freelance", type: "INCOME", color: "#3E9B7B", icon: "💼" },
    { key: "INVESTMENT", label: "Placements", type: "INCOME", color: "#157A8C", icon: "📈" },
    { key: "HOUSING", label: "Logement", type: "EXPENSE", color: "#4F646F", icon: "🏠" },
    { key: "FOOD", label: "Alimentation", type: "EXPENSE", color: "#0F5C45", icon: "🍽️" },
    { key: "TRANSPORT", label: "Transport", type: "EXPENSE", color: "#157A8C", icon: "🚗" },
    { key: "HEALTH", label: "Santé", type: "EXPENSE", color: "#3E9B7B", icon: "❤️" },
    { key: "LEISURE", label: "Loisirs", type: "EXPENSE", color: "#C9963B", icon: "🎭" },
    { key: "UTILITIES", label: "Factures", type: "EXPENSE", color: "#6F8F3D", icon: "⚡" },
    { key: "SHOPPING", label: "Achats", type: "EXPENSE", color: "#C8553D", icon: "🛍️" },
    { key: "SAVINGS", label: "Épargne", type: "EXPENSE", color: "#7D4E7B", icon: "🐷" },
    { key: "OTHER", label: "Autre", type: "EXPENSE", color: "#4F646F", icon: "🏷️" },
  ];

  const CUSTOM_COLORS = ["#0F5C45", "#3E9B7B", "#157A8C", "#C9963B", "#C8553D", "#4F646F", "#7D4E7B", "#6F8F3D"];
  const CUSTOM_ICONS = [
    { key: "TAG", emoji: "🏷️", label: "Étiquette" },
    { key: "PETS", emoji: "🐾", label: "Animaux" },
    { key: "FLIGHT", emoji: "✈️", label: "Voyage" },
    { key: "SCHOOL", emoji: "🎓", label: "Éducation" },
    { key: "FITNESS", emoji: "🏋️", label: "Sport" },
    { key: "COFFEE", emoji: "☕", label: "Café" },
    { key: "SUBS", emoji: "📺", label: "Abonnements" },
    { key: "GIFT", emoji: "🎁", label: "Cadeau" },
    { key: "TOOLS", emoji: "🛠️", label: "Travaux" },
  ];

  const PERIODS = [
    { key: "DAILY", label: "Journalier", short: "Jour", badge: "Plan du jour" },
    { key: "WEEKLY", label: "Hebdomadaire", short: "Semaine", badge: "Plan hebdo" },
    { key: "MONTHLY", label: "Mensuel", short: "Mois", badge: "Plan mensuel" },
    { key: "ANNUAL", label: "Annuel", short: "Année", badge: "Plan annuel" },
  ];

  const ACTION_TYPES = [
    { key: "SAVINGS", label: "Épargne", icon: "🐷" },
    { key: "CONTRIBUTION", label: "Cotisation", icon: "🤝" },
    { key: "REQUIREMENT", label: "Exigence", icon: "✅" },
    { key: "REPAYMENT", label: "Remboursement", icon: "🏦" },
    { key: "INVESTMENT", label: "Investissement", icon: "📈" },
  ];

  const TABS = [
    { key: "home", label: "Accueil", icon: "🏠" },
    { key: "transactions", label: "Opérations", icon: "🧾" },
    { key: "planning", label: "Plan", icon: "🛡️" },
    { key: "trends", label: "Tendances", icon: "📊" },
    { key: "settings", label: "Réglages", icon: "⚙️" },
  ];

  // --- Safe DOM Helpers ---
  function el(tag, attrs = {}, ...children) {
    const node = document.createElement(tag);
    for (const [k, v] of Object.entries(attrs || {})) {
      if (v === null || v === undefined || v === false) continue;
      if (k === "className") node.className = v;
      else if (k === "textContent") node.textContent = v;
      else if (k === "style" && typeof v === "string") node.setAttribute("style", v);
      else if (k.startsWith("on") && typeof v === "function") node.addEventListener(k.slice(2).toLowerCase(), v);
      else if (v === true) node.setAttribute(k, "");
      else node.setAttribute(k, String(v));
    }
    for (const child of children.flat()) {
      if (child === null || child === undefined || child === false) continue;
      node.appendChild(child instanceof Node ? child : document.createTextNode(String(child)));
    }
    return node;
  }

  function svgEl(tag, attrs = {}, ...children) {
    const node = document.createElementNS("http://www.w3.org/2000/svg", tag);
    for (const [k, v] of Object.entries(attrs || {})) {
      if (v !== null && v !== undefined) node.setAttribute(k, String(v));
    }
    for (const child of children.flat()) {
      if (child) node.appendChild(child);
    }
    return node;
  }

  function uid(prefix = "id") {
    return `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
  }

  // --- Currency & Date Utilities ---
  function getCurrency(code) {
    return CURRENCIES.find((c) => c.code === String(code || "").toUpperCase()) || CURRENCIES[0];
  }

  function convert(amount, fromCode, toCode) {
    const from = getCurrency(fromCode);
    const to = getCurrency(toCode);
    if (from.code === to.code) return amount;
    const inXof = amount * from.rateToXof;
    const out = inXof / to.rateToXof;
    return to.decimals === 0 ? Math.round(out) : Math.round(out * 100) / 100;
  }

  function rateHint(fromCode, toCode) {
    const from = getCurrency(fromCode);
    const to = getCurrency(toCode);
    const r = from.rateToXof / to.rateToXof;
    const formatted = r >= 100
      ? r.toLocaleString("fr-FR", { minimumFractionDigits: 2, maximumFractionDigits: 2 })
      : r >= 1
        ? r.toLocaleString("fr-FR", { minimumFractionDigits: 3, maximumFractionDigits: 3 })
        : r.toLocaleString("fr-FR", { minimumFractionDigits: 5, maximumFractionDigits: 5 });
    return `1 ${from.code} = ${formatted} ${to.symbol}`;
  }

  function formatMoney(amount, currencyCode, showSign = false) {
    const c = getCurrency(currencyCode);
    const abs = Math.abs(Number(amount) || 0);
    const num = abs.toLocaleString("fr-FR", {
      minimumFractionDigits: c.decimals,
      maximumFractionDigits: c.decimals,
    });
    const sign = showSign ? (amount > 0 ? "+" : amount < 0 ? "-" : "") : (amount < 0 ? "-" : "");
    return `${sign}${num} ${c.symbol}`;
  }

  function parseMoneyInput(raw) {
    const cleaned = String(raw || "")
      .replace(/\u00A0/g, "")
      .replace(/\u202F/g, "")
      .replace(/ /g, "")
      .replace(/,/g, ".")
      .trim();
    if (!cleaned) return null;
    const val = Number(cleaned);
    return Number.isFinite(val) ? val : null;
  }

  function todayIso() {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
  }

  function offsetDateIso(monthsAgo, dayOfMonth) {
    const d = new Date();
    d.setDate(1);
    d.setMonth(d.getMonth() - monthsAgo);
    const maxDay = new Date(d.getFullYear(), d.getMonth() + 1, 0).getDate();
    d.setDate(Math.min(Math.max(dayOfMonth, 1), maxDay));
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
  }

  function yesterdayIso() {
    const d = new Date();
    d.setDate(d.getDate() - 1);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
  }

  function periodKeyFor(period, dateIso) {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(dateIso)) return "";
    if (period === "DAILY") return dateIso;
    if (period === "MONTHLY") return dateIso.slice(0, 7);
    if (period === "ANNUAL") return dateIso.slice(0, 4);
    // ISO week key
    const [y, m, day] = dateIso.split("-").map(Number);
    const dt = new Date(Date.UTC(y, m - 1, day));
    const dayNum = dt.getUTCDay() || 7;
    dt.setUTCDate(dt.getUTCDate() + 4 - dayNum);
    const yearStart = new Date(Date.UTC(dt.getUTCFullYear(), 0, 1));
    const weekNo = Math.ceil((((dt - yearStart) / 86400000) + 1) / 7);
    return `${dt.getUTCFullYear()}-W${String(weekNo).padStart(2, "0")}`;
  }

  function isAllowedApiUrl(raw) {
    const clean = String(raw || "").trim().replace(/\/+$/, "");
    if (!clean || clean.length > 300) return false;
    const lower = clean.toLowerCase();
    return (
      lower.startsWith("https://") ||
      lower.startsWith("http://localhost") ||
      lower.startsWith("http://127.0.0.1") ||
      lower.startsWith("http://10.0.2.2")
    );
  }

  // --- Initial Demo Dataset ---
  function createDemoState() {
    return {
      settings: {
        currencyCode: "XOF",
        monthlyBudgetTarget: 350000,
        darkModeEnabled: false,
        pythonApiBaseUrl: "",
      },
      customCategories: [
        { id: "cat_abos", name: "Abonnements", type: "EXPENSE", colorHex: "#157A8C", iconKey: "SUBS" },
        { id: "cat_tontine", name: "Tontine", type: "EXPENSE", colorHex: "#7D4E7B", iconKey: "GIFT" },
        { id: "cat_bonus", name: "Prime & Bonus", type: "INCOME", colorHex: "#3E9B7B", iconKey: "GIFT" },
      ],
      transactions: [
        { id: "tx_1", title: "Repas midi", originalAmount: 3500, originalCurrency: "XOF", type: "EXPENSE", category: "FOOD", occurredAt: todayIso(), note: "" },
        { id: "tx_2", title: "Salaire mensuel", originalAmount: 480000, originalCurrency: "XOF", type: "INCOME", category: "SALARY", occurredAt: offsetDateIso(0, 1), note: "" },
        { id: "tx_3", title: "Loyer Cotonou", originalAmount: 120000, originalCurrency: "XOF", type: "EXPENSE", category: "HOUSING", occurredAt: offsetDateIso(0, 3), note: "" },
        { id: "tx_4", title: "Courses marché Dantokpa", originalAmount: 38500, originalCurrency: "XOF", type: "EXPENSE", category: "FOOD", occurredAt: offsetDateIso(0, 5), note: "" },
        { id: "tx_5", title: "SBEE & Fibre", originalAmount: 27500, originalCurrency: "XOF", type: "EXPENSE", category: "UTILITIES", occurredAt: offsetDateIso(0, 7), note: "" },
        { id: "tx_6", title: "Transport & carburant", originalAmount: 24000, originalCurrency: "XOF", type: "EXPENSE", category: "TRANSPORT", occurredAt: offsetDateIso(0, 8), note: "" },
        { id: "tx_7", title: "Streaming & Cloud", originalAmount: 19.99, originalCurrency: "EUR", type: "EXPENSE", category: "Abonnements", occurredAt: offsetDateIso(0, 9), note: "Facturé en EUR" },
        { id: "tx_8", title: "Cotisation tontine", originalAmount: 50000, originalCurrency: "XOF", type: "EXPENSE", category: "Tontine", occurredAt: offsetDateIso(0, 10), note: "" },
        { id: "tx_9", title: "Dîner entre amis", originalAmount: 16000, originalCurrency: "XOF", type: "EXPENSE", category: "LEISURE", occurredAt: offsetDateIso(0, 12), note: "" },
        { id: "tx_10", title: "Épargne sécurité", originalAmount: 75000, originalCurrency: "XOF", type: "EXPENSE", category: "SAVINGS", occurredAt: offsetDateIso(0, 15), note: "" },
        { id: "tx_11", title: "Salaire mensuel", originalAmount: 480000, originalCurrency: "XOF", type: "INCOME", category: "SALARY", occurredAt: offsetDateIso(1, 1), note: "" },
        { id: "tx_12", title: "Prestation freelance", originalAmount: 250, originalCurrency: "USD", type: "INCOME", category: "FREELANCE", occurredAt: offsetDateIso(1, 11), note: "Client US" },
        { id: "tx_13", title: "Loyer Cotonou", originalAmount: 120000, originalCurrency: "XOF", type: "EXPENSE", category: "HOUSING", occurredAt: offsetDateIso(1, 3), note: "" },
        { id: "tx_14", title: "Alimentation", originalAmount: 56000, originalCurrency: "XOF", type: "EXPENSE", category: "FOOD", occurredAt: offsetDateIso(1, 10), note: "" },
        { id: "tx_15", title: "SBEE & Fibre", originalAmount: 25000, originalCurrency: "XOF", type: "EXPENSE", category: "UTILITIES", occurredAt: offsetDateIso(1, 7), note: "" },
        { id: "tx_16", title: "Épargne sécurité", originalAmount: 75000, originalCurrency: "XOF", type: "EXPENSE", category: "SAVINGS", occurredAt: offsetDateIso(1, 20), note: "" },
        { id: "tx_17", title: "Salaire mensuel", originalAmount: 465000, originalCurrency: "XOF", type: "INCOME", category: "SALARY", occurredAt: offsetDateIso(2, 1), note: "" },
        { id: "tx_18", title: "Loyer Cotonou", originalAmount: 120000, originalCurrency: "XOF", type: "EXPENSE", category: "HOUSING", occurredAt: offsetDateIso(2, 3), note: "" },
        { id: "tx_19", title: "Alimentation", originalAmount: 52000, originalCurrency: "XOF", type: "EXPENSE", category: "FOOD", occurredAt: offsetDateIso(2, 12), note: "" },
        { id: "tx_20", title: "Pharmacie", originalAmount: 15000, originalCurrency: "XOF", type: "EXPENSE", category: "HEALTH", occurredAt: offsetDateIso(2, 21), note: "" },
      ],
      plans: [
        { id: "pl_daily", title: "Plafond dépenses du jour", period: "DAILY", spendingLimit: 10000, currencyCode: "XOF", strictControl: true, isActive: true, note: "Éviter les dépenses non prévues" },
        { id: "pl_weekly", title: "Budget hebdomadaire", period: "WEEKLY", spendingLimit: 65000, currencyCode: "XOF", strictControl: true, isActive: true, note: "Courses, transport et sorties" },
        { id: "pl_monthly", title: "Plafond mensuel global", period: "MONTHLY", spendingLimit: 350000, currencyCode: "XOF", strictControl: true, isActive: true, note: "Toutes charges comprises" },
        { id: "pl_annual", title: "Enveloppe annuelle", period: "ANNUAL", spendingLimit: 4200000, currencyCode: "XOF", strictControl: false, isActive: true, note: "Objectif annuel de discipline" },
      ],
      planActions: [
        { id: "ac_daily", title: "Noter toutes mes dépenses avant 21h", actionType: "REQUIREMENT", period: "DAILY", targetAmount: 0, currencyCode: "XOF", isRequired: true, isCompleted: false, lastCompletedPeriodKey: null, note: "Contrôle quotidien" },
        { id: "ac_weekly", title: "Mise de côté hebdomadaire", actionType: "SAVINGS", period: "WEEKLY", targetAmount: 15000, currencyCode: "XOF", isRequired: true, isCompleted: false, lastCompletedPeriodKey: null, note: "" },
        { id: "ac_tontine", title: "Cotisation tontine mensuelle", actionType: "CONTRIBUTION", period: "MONTHLY", targetAmount: 50000, currencyCode: "XOF", isRequired: true, isCompleted: false, lastCompletedPeriodKey: null, note: "Avant le 5 du mois" },
        { id: "ac_savings", title: "Épargne de sécurité", actionType: "SAVINGS", period: "MONTHLY", targetAmount: 75000, currencyCode: "XOF", isRequired: true, isCompleted: false, lastCompletedPeriodKey: null, note: "" },
        { id: "ac_invest", title: "Capital d'investissement annuel", actionType: "INVESTMENT", period: "ANNUAL", targetAmount: 900000, currencyCode: "XOF", isRequired: true, isCompleted: false, lastCompletedPeriodKey: null, note: "" },
      ],
    };
  }

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (parsed && typeof parsed === "object" && parsed.settings && Array.isArray(parsed.transactions)) {
          return parsed;
        }
      }
    } catch (_) {
      // Fallback to demo seed
    }
    const seed = createDemoState();
    saveState(seed);
    return seed;
  }

  function saveState(next) {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
    } catch (_) {
      showToast("Impossible d'enregistrer dans le stockage du navigateur.");
    }
  }

  let state = loadState();
  let activeTab = "home";
  let txSearch = "";
  let txFilterType = "ALL";
  let selectedPlanPeriod = "MONTHLY";
  let remoteTrendReport = null;
  let apiStatusMessage = "Aucune URL configurée — calcul local actif.";
  let apiStatusKind = "muted";

  function applyTheme() {
    document.documentElement.setAttribute("data-theme", state.settings.darkModeEnabled ? "dark" : "light");
    const meta = document.querySelector('meta[name="theme-color"]');
    if (meta) meta.setAttribute("content", state.settings.darkModeEnabled ? "#0D1412" : "#0F5C45");
  }

  let toastTimer = null;
  function showToast(msg) {
    const t = document.getElementById("toast");
    if (!t) return;
    t.textContent = msg;
    t.classList.remove("hidden");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => t.classList.add("hidden"), 3000);
  }

  function resolveCategory(rawKey) {
    const builtin = BUILTIN_CATEGORIES.find((c) => c.key === rawKey);
    if (builtin) return builtin;
    const custom = state.customCategories.find((c) => c.name.toLowerCase() === String(rawKey || "").toLowerCase());
    if (custom) {
      const iconObj = CUSTOM_ICONS.find((i) => i.key === custom.iconKey) || CUSTOM_ICONS[0];
      return { key: custom.name, label: custom.name, type: custom.type, color: custom.colorHex, icon: iconObj.emoji };
    }
    return { key: rawKey, label: rawKey || "Autre", type: "EXPENSE", color: "#4F646F", icon: "🏷️" };
  }

  function getSortedTransactions() {
    return [...state.transactions].sort((a, b) => (b.occurredAt || "").localeCompare(a.occurredAt || ""));
  }

  // --- Financial Calculations & Control Engine ---
  function evaluatePlans(activeCurrency) {
    const today = todayIso();
    return state.plans
      .filter((p) => p.isActive !== false)
      .map((plan) => {
        const key = periodKeyFor(plan.period, today);
        const spent = state.transactions
          .filter((tx) => tx.type === "EXPENSE" && periodKeyFor(plan.period, tx.occurredAt) === key)
          .reduce((acc, tx) => acc + convert(tx.originalAmount, tx.originalCurrency, activeCurrency), 0);
        const limit = convert(plan.spendingLimit, plan.currencyCode, activeCurrency);
        const ratio = limit > 0 ? Math.min(spent / limit, 1) : 0;
        const level = spent > limit ? "EXCEEDED" : (limit > 0 && spent / limit >= 0.8) ? "WARNING" : "OK";
        return { plan, key, spent, limit, remaining: limit - spent, ratio, level };
      });
  }

  function evaluateActions(activeCurrency) {
    const today = todayIso();
    return state.planActions.map((action) => {
      const key = periodKeyFor(action.period, today);
      const isDone = action.isCompleted && action.lastCompletedPeriodKey === key;
      const target = convert(action.targetAmount || 0, action.currencyCode, activeCurrency);
      return { action, key, isDone, target };
    });
  }

  function checkExpenseImpact(amount, entryCurr, dateIso, editingId) {
    const activeCurr = state.settings.currencyCode;
    const breaches = [];
    for (const plan of state.plans) {
      if (plan.isActive === false) continue;
      const targetKey = periodKeyFor(plan.period, dateIso);
      if (!targetKey) continue;
      const alreadySpent = state.transactions
        .filter((tx) => tx.id !== editingId && tx.type === "EXPENSE" && periodKeyFor(plan.period, tx.occurredAt) === targetKey)
        .reduce((acc, tx) => acc + convert(tx.originalAmount, tx.originalCurrency, activeCurr), 0);
      const added = convert(amount, entryCurr, activeCurr);
      const projected = alreadySpent + added;
      const limit = convert(plan.spendingLimit, plan.currencyCode, activeCurr);
      if (limit > 0 && projected >= limit * 0.85) {
        breaches.push({
          plan,
          projected,
          limit,
          isExceeded: projected > limit,
          overflow: Math.max(0, projected - limit),
        });
      }
    }
    const pendingRequired = evaluateActions(activeCurr).filter((a) => a.action.isRequired && !a.isDone);
    return {
      breaches,
      hasWarnings: breaches.length > 0,
      hasExceeded: breaches.some((b) => b.isExceeded),
      requiresStrictConfirmation: breaches.some((b) => b.isExceeded && b.plan.strictControl),
      pendingRequired,
    };
  }

  function computeLocalTrends(activeCurr) {
    const monthlyIncome = {};
    const monthlyExpense = {};
    const catTotals = {};
    const catByMonth = {};
    const expenses = [];

    for (const tx of state.transactions) {
      const amt = convert(tx.originalAmount, tx.originalCurrency, activeCurr);
      const ym = (tx.occurredAt || "").slice(0, 7);
      if (!ym) continue;
      if (tx.type === "INCOME") {
        monthlyIncome[ym] = (monthlyIncome[ym] || 0) + amt;
      } else {
        monthlyExpense[ym] = (monthlyExpense[ym] || 0) + amt;
        catTotals[tx.category] = (catTotals[tx.category] || 0) + amt;
        catByMonth[ym] = catByMonth[ym] || {};
        catByMonth[ym][tx.category] = (catByMonth[ym][tx.category] || 0) + amt;
        expenses.push({ title: tx.title, category: tx.category, date: tx.occurredAt, amount: amt });
      }
    }

    const months = [...new Set([...Object.keys(monthlyIncome), ...Object.keys(monthlyExpense)])].sort();
    const monthlySeries = months.map((m) => {
      const inc = monthlyIncome[m] || 0;
      const exp = monthlyExpense[m] || 0;
      return { month: m, income: inc, expenses: exp, net: inc - exp };
    });

    const totalIncome = Object.values(monthlyIncome).reduce((a, b) => a + b, 0);
    const totalExpenses = Object.values(monthlyExpense).reduce((a, b) => a + b, 0);
    const net = totalIncome - totalExpenses;
    const savingsRate = totalIncome > 0 ? (net / totalIncome) * 100 : 0;

    // Linear regression on expenses
    const n = monthlySeries.length;
    let slope = 0;
    let intercept = n === 1 ? monthlySeries[0].expenses : 0;
    if (n >= 2) {
      const meanX = (n - 1) / 2;
      const meanY = monthlySeries.reduce((s, p) => s + p.expenses, 0) / n;
      let num = 0;
      let den = 0;
      monthlySeries.forEach((p, i) => {
        num += (i - meanX) * (p.expenses - meanY);
        den += (i - meanX) ** 2;
      });
      slope = den > 0 ? num / den : 0;
      intercept = meanY - slope * meanX;
    }

    const categoryBreakdown = Object.entries(catTotals)
      .sort((a, b) => b[1] - a[1])
      .map(([cat, amt]) => ({
        category: cat,
        amount: amt,
        share: totalExpenses > 0 ? (amt / totalExpenses) * 100 : 0,
      }));

    // Z-score anomalies
    const anomalies = [];
    if (expenses.length >= 4) {
      const mean = expenses.reduce((s, e) => s + e.amount, 0) / expenses.length;
      const variance = expenses.reduce((s, e) => s + (e.amount - mean) ** 2, 0) / expenses.length;
      const std = Math.sqrt(variance);
      if (std > 1) {
        for (const e of expenses) {
          const z = (e.amount - mean) / std;
          if (z >= 1.8) anomalies.push({ ...e, z_score: z });
        }
        anomalies.sort((a, b) => b.z_score - a.z_score);
      }
    }

    const recommendations = [];
    if (totalIncome > 0) {
      if (savingsRate >= 20) {
        recommendations.push(`Excellent taux d'épargne (${savingsRate.toFixed(1)} %). Vous dépassez le seuil de 20 %.`);
      } else if (savingsRate >= 10) {
        recommendations.push(`Taux d'épargne solide (${savingsRate.toFixed(1)} %). Automatiser votre épargne en début de mois peut le renforcer.`);
      } else {
        recommendations.push(`Taux d'épargne faible (${savingsRate.toFixed(1)} %). Réduisez vos 2 principales catégories variables pour dégager de la marge.`);
      }
    }
    const target = state.settings.monthlyBudgetTarget || 0;
    const latestMonth = months[months.length - 1];
    const currentYm = todayIso().slice(0, 7);
    if (latestMonth === currentYm && target > 0) {
      const elapsed = Math.max(new Date().getDate(), 1);
      const projected = ((monthlyExpense[latestMonth] || 0) / elapsed) * 30;
      if (projected > target) {
        recommendations.push(`Projection fin de mois (${formatMoney(projected, activeCurr)}) supérieure à votre objectif (${formatMoney(target, activeCurr)}).`);
      }
    }
    if (anomalies.length > 0) {
      recommendations.push(`Dépense atypique repérée : « ${anomalies[0].title} » (${formatMoney(anomalies[0].amount, activeCurr)}).`);
    }
    if (recommendations.length === 0) {
      recommendations.push("Ajoutez des opérations sur plusieurs mois pour enrichir les prévisions.");
    }

    return {
      engine: "Calcul local (navigateur)",
      totalIncome,
      totalExpenses,
      net,
      savingsRate,
      slope,
      projectedNext: Math.max(0, intercept + slope * n),
      monthlySeries,
      categoryBreakdown,
      anomalies: anomalies.slice(0, 4),
      recommendations,
    };
  }

  // --- SVG Charts ---
  function buildMonthlyBarChart(series, activeCurr) {
    if (!series.length) {
      return el("p", { className: "text-muted", textContent: "Aucune donnée mensuelle à afficher." });
    }
    const width = Math.max(320, series.length * 90);
    const height = 190;
    const padL = 12;
    const padR = 12;
    const padT = 16;
    const padB = 34;
    const chartH = height - padT - padB;
    const maxVal = Math.max(1, ...series.flatMap((p) => [p.income, p.expenses]));
    const slotW = (width - padL - padR) / series.length;
    const barW = Math.min(26, slotW * 0.32);

    const svg = svgEl("svg", {
      viewBox: `0 0 ${width} ${height}`,
      style: `width:100%;max-width:${Math.max(520, width)}px;height:auto;display:block;`,
      role: "img",
      "aria-label": "Graphique revenus et dépenses mensuels",
    });

    for (let i = 0; i <= 3; i++) {
      const y = padT + (chartH / 3) * i;
      svg.appendChild(svgEl("line", {
        x1: padL, y1: y, x2: width - padR, y2: y,
        stroke: "var(--outline-subtle)", "stroke-width": "1",
      }));
    }

    series.forEach((p, idx) => {
      const cx = padL + slotW * idx + slotW / 2;
      const incH = Math.max(2, (p.income / maxVal) * chartH);
      const expH = Math.max(2, (p.expenses / maxVal) * chartH);

      const incRect = svgEl("rect", {
        x: cx - barW - 3, y: padT + chartH - incH,
        width: barW, height: incH, rx: 5, fill: "var(--income)",
      });
      incRect.appendChild(svgEl("title", {}, document.createTextNode(`${p.month} • Revenus : ${formatMoney(p.income, activeCurr)}`)));

      const expRect = svgEl("rect", {
        x: cx + 3, y: padT + chartH - expH,
        width: barW, height: expH, rx: 5, fill: "var(--expense)",
      });
      expRect.appendChild(svgEl("title", {}, document.createTextNode(`${p.month} • Dépenses : ${formatMoney(p.expenses, activeCurr)}`)));

      svg.appendChild(incRect);
      svg.appendChild(expRect);

      const label = svgEl("text", {
        x: cx, y: height - 10,
        "text-anchor": "middle",
        fill: "var(--ink-secondary)",
        "font-size": "11",
        "font-weight": "600",
      });
      label.textContent = p.month.slice(5) + "/" + p.month.slice(2, 4);
      svg.appendChild(label);
    });

    return el("div", { className: "chart-box" },
      svg,
      el("div", { className: "row-gap", style: "margin-top:8px;font-size:0.78rem;color:var(--ink-secondary);" },
        el("span", {}, el("span", { style: "display:inline-block;width:10px;height:10px;border-radius:3px;background:var(--income);margin-right:5px;" }), "Revenus"),
        el("span", {}, el("span", { style: "display:inline-block;width:10px;height:10px;border-radius:3px;background:var(--expense);margin-right:5px;" }), "Dépenses"),
      ),
    );
  }

  function buildCategoryDonut(breakdown, activeCurr) {
    if (!breakdown.length) {
      return el("p", { className: "text-muted", textContent: "Aucune dépense à répartir." });
    }
    const total = breakdown.reduce((s, b) => s + b.amount, 0) || 1;
    const size = 156;
    const r = 58;
    const cx = size / 2;
    const cy = size / 2;
    const circumference = 2 * Math.PI * r;

    const svg = svgEl("svg", {
      width: size, height: size, viewBox: `0 0 ${size} ${size}`,
      role: "img", "aria-label": "Répartition des dépenses par catégorie",
    });

    let offset = 0;
    const top = breakdown.slice(0, 7);
    top.forEach((item) => {
      const meta = resolveCategory(item.category);
      const frac = item.amount / total;
      const dash = frac * circumference;
      const circle = svgEl("circle", {
        cx, cy, r,
        fill: "transparent",
        stroke: meta.color,
        "stroke-width": 20,
        "stroke-dasharray": `${dash} ${circumference - dash}`,
        "stroke-dashoffset": -offset,
        transform: `rotate(-90 ${cx} ${cy})`,
      });
      circle.appendChild(svgEl("title", {}, document.createTextNode(`${meta.label} : ${formatMoney(item.amount, activeCurr)} (${item.share.toFixed(1)} %)`)));
      svg.appendChild(circle);
      offset += dash;
    });

    const centerText = svgEl("text", {
      x: cx, y: cy + 4,
      "text-anchor": "middle",
      fill: "var(--ink)",
      "font-size": "13",
      "font-weight": "800",
    });
    centerText.textContent = `${top.length} cat.`;
    svg.appendChild(centerText);

    const legend = el("div", { className: "legend-list" },
      top.map((item) => {
        const meta = resolveCategory(item.category);
        return el("div", { className: "legend-item" },
          el("span", { className: "legend-dot", style: `background:${meta.color};` }),
          el("span", { textContent: `${meta.label} (${item.share.toFixed(0)} %)` }),
          el("span", { className: "legend-val", textContent: formatMoney(item.amount, activeCurr) }),
        );
      }),
    );

    return el("div", { className: "donut-layout" }, svg, legend);
  }

  // --- Navigation ---
  function renderNav() {
    const rail = document.getElementById("rail-nav");
    const bottom = document.getElementById("bottom-nav");
    rail.replaceChildren();
    bottom.replaceChildren();

    TABS.forEach((tab) => {
      const active = activeTab === tab.key;
      rail.appendChild(el("button", {
        type: "button",
        className: `nav-btn${active ? " active" : ""}`,
        onClick: () => { activeTab = tab.key; render(); },
      },
        el("span", { className: "nav-ico", textContent: tab.icon }),
        el("span", { textContent: tab.label }),
      ));

      bottom.appendChild(el("button", {
        type: "button",
        className: `nav-btn${active ? " active" : ""}`,
        onClick: () => { activeTab = tab.key; render(); },
      },
        el("span", { className: "nav-ico", textContent: tab.icon }),
        el("span", { textContent: tab.label }),
      ));
    });

    const fab = document.getElementById("fab-add");
    fab.classList.toggle("hidden", activeTab === "settings" || activeTab === "planning");
  }

  // --- Screens ---
  function buildTxRow(tx, activeCurr) {
    const meta = resolveCategory(tx.category);
    const isInc = tx.type === "INCOME";
    const conv = convert(tx.originalAmount, tx.originalCurrency, activeCurr);
    const origDiffers = tx.originalCurrency && tx.originalCurrency !== activeCurr;

    return el("button", {
      type: "button",
      className: "tx-row",
      onClick: () => openTransactionModal(tx),
    },
      el("div", {
        className: "tx-avatar",
        style: `background:${meta.color}22;color:${meta.color};`,
        textContent: meta.icon,
      }),
      el("div", { className: "tx-info" },
        el("div", { className: "tx-title", textContent: tx.title }),
        el("div", { className: "tx-meta", textContent: `${meta.label} • ${tx.occurredAt}` }),
        origDiffers
          ? el("div", { className: "tx-orig", textContent: `Saisi : ${formatMoney(tx.originalAmount, tx.originalCurrency)}` })
          : null,
      ),
      el("div", {
        className: `tx-amount ${isInc ? "text-income" : "text-expense"}`,
        textContent: formatMoney(isInc ? conv : -conv, activeCurr, true),
      }),
    );
  }

  function renderHome() {
    const curr = state.settings.currencyCode;
    const currentYm = todayIso().slice(0, 7);
    const txs = getSortedTransactions();

    let monthInc = 0;
    let monthExp = 0;
    txs.forEach((tx) => {
      if ((tx.occurredAt || "").startsWith(currentYm)) {
        const val = convert(tx.originalAmount, tx.originalCurrency, curr);
        if (tx.type === "INCOME") monthInc += val;
        else monthExp += val;
      }
    });
    const balance = txs.reduce((acc, tx) => {
      const val = convert(tx.originalAmount, tx.originalCurrency, curr);
      return acc + (tx.type === "INCOME" ? val : -val);
    }, 0);
    const savingsRate = monthInc > 0 ? ((monthInc - monthExp) / monthInc) * 100 : 0;

    const plans = evaluatePlans(curr);
    const actions = evaluateActions(curr);
    const reqTotal = actions.filter((a) => a.action.isRequired).length;
    const reqDone = actions.filter((a) => a.action.isRequired && a.isDone).length;
    const exceeded = plans.filter((p) => p.level === "EXCEEDED").length;
    const trend = remoteTrendReport || computeLocalTrends(curr);

    const budgetTarget = state.settings.monthlyBudgetTarget || 0;
    const budgetRatio = budgetTarget > 0 ? Math.min(monthExp / budgetTarget, 1) : 0;

    return el("div", { className: "stack" },
      el("div", { className: "hero-card" },
        el("div", { className: "hero-label", textContent: `Solde global estimé (${getCurrency(curr).code})` }),
        el("div", { className: "hero-balance", textContent: formatMoney(balance, curr) }),
        el("div", { className: "hero-grid" },
          el("div", { className: "hero-stat" },
            el("div", { className: "hero-stat-label", textContent: "Revenus (mois)" }),
            el("div", { className: "hero-stat-val", textContent: formatMoney(monthInc, curr) }),
          ),
          el("div", { className: "hero-stat" },
            el("div", { className: "hero-stat-label", textContent: "Dépenses (mois)" }),
            el("div", { className: "hero-stat-val", textContent: formatMoney(monthExp, curr) }),
          ),
          el("div", { className: "hero-stat" },
            el("div", { className: "hero-stat-label", textContent: "Taux d'épargne" }),
            el("div", { className: "hero-stat-val", textContent: `${savingsRate.toFixed(1)} %` }),
          ),
        ),
      ),

      budgetTarget > 0
        ? el("div", { className: "card" },
            el("div", { className: "card-title-row" },
              el("h2", { className: "card-title", textContent: "Objectif mensuel global" }),
              el("span", {
                className: `pill ${monthExp > budgetTarget ? "pill-expense" : "pill-income"}`,
                textContent: `${Math.round(budgetRatio * 100)} %`,
              }),
            ),
            el("div", { className: "progress-track", style: "margin-bottom:8px;" },
              el("div", {
                className: "progress-fill",
                style: `width:${budgetRatio * 100}%;background:${monthExp > budgetTarget ? "var(--expense)" : "var(--primary)"};`,
              }),
            ),
            el("div", { className: "row-between", style: "font-size:0.84rem;" },
              el("span", { className: "text-muted", textContent: formatMoney(monthExp, curr) }),
              el("strong", { textContent: `Objectif : ${formatMoney(budgetTarget, curr)}` }),
            ),
          )
        : null,

      el("div", { className: "card" },
        el("div", { className: "card-title-row" },
          el("h2", { className: "card-title", textContent: "Contrôle & planification" }),
          el("button", { type: "button", className: "btn-text", textContent: "Ouvrir →", onClick: () => { activeTab = "planning"; render(); } }),
        ),
        el("div", { className: "kpi-grid" },
          el("div", { className: "card card-compact", style: "box-shadow:none;background:var(--surface-variant);border:none;" },
            el("div", { className: "kpi-label", textContent: "Plafonds dépassés" }),
            el("div", { className: `kpi-value ${exceeded > 0 ? "text-expense" : "text-income"}`, textContent: `${exceeded} / ${plans.length}` }),
          ),
          el("div", { className: "card card-compact", style: "box-shadow:none;background:var(--surface-variant);border:none;" },
            el("div", { className: "kpi-label", textContent: "Actions exigées" }),
            el("div", { className: "kpi-value text-savings", textContent: `${reqDone} / ${reqTotal}` }),
          ),
        ),
      ),

      el("div", { className: "card" },
        el("div", { className: "card-title-row" },
          el("h2", { className: "card-title", textContent: "Évolution mensuelle" }),
          el("button", { type: "button", className: "btn-text", textContent: "Analyser →", onClick: () => { activeTab = "trends"; render(); } }),
        ),
        buildMonthlyBarChart(trend.monthlySeries.slice(-6), curr),
      ),

      el("div", { className: "card" },
        el("div", { className: "card-title-row" },
          el("h2", { className: "card-title", textContent: "Opérations récentes" }),
          el("button", { type: "button", className: "btn-text", textContent: "Tout voir →", onClick: () => { activeTab = "transactions"; render(); } }),
        ),
        txs.length === 0
          ? el("p", { className: "text-muted", textContent: "Aucune opération enregistrée." })
          : el("div", { className: "tx-list" }, txs.slice(0, 5).map((tx) => buildTxRow(tx, curr))),
      ),
    );
  }

  function renderTransactions() {
    const curr = state.settings.currencyCode;
    const all = getSortedTransactions();
    const q = txSearch.trim().toLowerCase();
    const filtered = all.filter((tx) => {
      if (txFilterType !== "ALL" && tx.type !== txFilterType) return false;
      if (q) {
        const meta = resolveCategory(tx.category);
        return (
          (tx.title || "").toLowerCase().includes(q) ||
          meta.label.toLowerCase().includes(q) ||
          (tx.note || "").toLowerCase().includes(q)
        );
      }
      return true;
    });

    return el("div", { className: "stack" },
      el("div", { className: "screen-header" },
        el("div", {},
          el("h1", { className: "screen-title", textContent: "Opérations" }),
          el("p", { className: "screen-subtitle", textContent: `${filtered.length} opération(s) • Converties en ${curr}` }),
        ),
        el("button", { type: "button", className: "btn btn-primary btn-sm", textContent: "+ Ajouter", onClick: () => openTransactionModal(null) }),
      ),
      el("input", {
        type: "search",
        className: "input",
        placeholder: "Rechercher libellé, catégorie, note...",
        value: txSearch,
        onInput: (e) => {
          txSearch = e.target.value;
          const list = document.getElementById("tx-filtered-list");
          if (list) {
            const next = getSortedTransactions().filter((tx) => {
              if (txFilterType !== "ALL" && tx.type !== txFilterType) return false;
              const nq = txSearch.trim().toLowerCase();
              if (!nq) return true;
              const meta = resolveCategory(tx.category);
              return (
                (tx.title || "").toLowerCase().includes(nq) ||
                meta.label.toLowerCase().includes(nq) ||
                (tx.note || "").toLowerCase().includes(nq)
              );
            });
            list.replaceChildren(...(next.length ? next.map((tx) => buildTxRow(tx, curr)) : [el("p", { className: "text-muted", textContent: "Aucun résultat." })]));
          }
        },
      }),
      el("div", { className: "segmented" },
        [["ALL", "Tout"], ["INCOME", "Revenus"], ["EXPENSE", "Dépenses"]].map(([k, lbl]) =>
          el("button", {
            type: "button",
            className: `seg-btn${txFilterType === k ? " active" : ""}`,
            textContent: lbl,
            onClick: () => { txFilterType = k; render(); },
          }),
        ),
      ),
      el("div", { id: "tx-filtered-list", className: "tx-list" },
        filtered.length
          ? filtered.map((tx) => buildTxRow(tx, curr))
          : [el("div", { className: "card" }, el("p", { className: "text-muted", style: "margin:0;", textContent: "Aucune opération correspondante." }))],
      ),
    );
  }

  function renderPlanning() {
    const curr = state.settings.currencyCode;
    const allPlans = evaluatePlans(curr).filter((p) => p.plan.period === selectedPlanPeriod);
    const allActions = evaluateActions(curr).filter((a) => a.action.period === selectedPlanPeriod);
    const periodObj = PERIODS.find((p) => p.key === selectedPlanPeriod) || PERIODS[2];
    const reqCount = allActions.filter((a) => a.action.isRequired).length;
    const reqDone = allActions.filter((a) => a.action.isRequired && a.isDone).length;

    return el("div", { className: "stack" },
      el("div", { className: "screen-header" },
        el("div", {},
          el("h1", { className: "screen-title", textContent: "Planification financière" }),
          el("p", { className: "screen-subtitle", textContent: `Plafonds de contrôle & actions exigées • Devise : ${curr}` }),
        ),
      ),
      el("div", { className: "segmented" },
        PERIODS.map((p) => el("button", {
          type: "button",
          className: `seg-btn${selectedPlanPeriod === p.key ? " active" : ""}`,
          textContent: p.short,
          onClick: () => { selectedPlanPeriod = p.key; render(); },
        })),
      ),
      el("div", { className: "card" },
        el("div", { className: "row-between" },
          el("div", {},
            el("h2", { className: "card-title", textContent: periodObj.badge }),
            el("p", { className: "screen-subtitle", textContent: `Période active : ${periodKeyFor(selectedPlanPeriod, todayIso())}` }),
          ),
          el("span", { className: "pill pill-savings", textContent: `${reqDone}/${reqCount} exigées` }),
        ),
      ),

      // Plafonds
      el("div", { className: "row-between" },
        el("h2", { className: "card-title", textContent: "Plafonds de dépenses" }),
        el("button", { type: "button", className: "btn-text", textContent: "+ Nouveau plafond", onClick: () => openPlanModal(null) }),
      ),
      allPlans.length === 0
        ? el("div", { className: "card" }, el("p", { className: "text-muted", style: "margin:0;", textContent: `Aucun plafond ${periodObj.label.toLowerCase()}.` }))
        : allPlans.map((st) => {
            const color = st.level === "EXCEEDED" ? "var(--expense)" : st.level === "WARNING" ? "var(--warning)" : "var(--primary)";
            return el("div", { className: "card stack", style: "gap:10px;" },
              el("div", { className: "row-between" },
                el("div", {},
                  el("div", { style: "font-weight:700;", textContent: st.plan.title }),
                  st.plan.note ? el("div", { className: "tx-meta", textContent: st.plan.note }) : null,
                ),
                el("div", { className: "row-gap", style: "gap:4px;" },
                  el("button", {
                    type: "button",
                    className: "icon-btn",
                    title: st.plan.strictControl ? "Contrôle strict actif" : "Mode alerte souple",
                    textContent: st.plan.strictControl ? "🔒" : "🔓",
                    onClick: () => {
                      st.plan.strictControl = !st.plan.strictControl;
                      saveState(state);
                      showToast(st.plan.strictControl ? "Contrôle strict activé." : "Mode alerte souple activé.");
                      render();
                    },
                  }),
                  el("button", { type: "button", className: "icon-btn", title: "Modifier", textContent: "✏️", onClick: () => openPlanModal(st.plan) }),
                  el("button", {
                    type: "button",
                    className: "icon-btn",
                    title: "Supprimer",
                    textContent: "🗑️",
                    onClick: () => {
                      state.plans = state.plans.filter((p) => p.id !== st.plan.id);
                      saveState(state);
                      showToast("Plafond supprimé.");
                      render();
                    },
                  }),
                ),
              ),
              el("div", { className: "row-between" },
                el("div", {},
                  el("div", { className: "kpi-label", textContent: "Dépensé" }),
                  el("div", { style: `font-weight:800;font-size:1.1rem;color:${color};`, textContent: formatMoney(st.spent, curr) }),
                ),
                el("div", { style: "text-align:right;" },
                  el("div", { className: "kpi-label", textContent: `Plafond (${st.plan.strictControl ? "Strict" : "Alerte"})` }),
                  el("div", { style: "font-weight:700;", textContent: formatMoney(st.limit, curr) }),
                ),
              ),
              el("div", { className: "progress-track" },
                el("div", { className: "progress-fill", style: `width:${st.ratio * 100}%;background:${color};` }),
              ),
              el("div", { className: "row-between", style: "font-size:0.8rem;" },
                el("span", { style: `color:${color};font-weight:700;`, textContent: st.remaining >= 0 ? `Reste : ${formatMoney(st.remaining, curr)}` : `Dépassement : ${formatMoney(-st.remaining, curr)}` }),
                el("span", { className: "text-muted", textContent: `${Math.round(st.ratio * 100)} %` }),
              ),
            );
          }),

      // Actions exigées
      el("div", { className: "row-between", style: "margin-top:6px;" },
        el("h2", { className: "card-title", textContent: "Actions & exigences" }),
        el("button", { type: "button", className: "btn-text", textContent: "+ Nouvelle action", onClick: () => openActionModal(null) }),
      ),
      allActions.length === 0
        ? el("div", { className: "card" }, el("p", { className: "text-muted", style: "margin:0;", textContent: `Aucune action prévue (${periodObj.label.toLowerCase()}).` }))
        : allActions.map((st) => {
            const typeMeta = ACTION_TYPES.find((t) => t.key === st.action.actionType) || ACTION_TYPES[0];
            return el("div", { className: "card card-compact row-gap" },
              el("button", {
                type: "button",
                className: "icon-btn",
                style: "font-size:1.3rem;",
                "aria-label": st.isDone ? "Marquer non validée" : "Valider l'action",
                textContent: st.isDone ? "✅" : "⭕",
                onClick: () => {
                  const next = !st.isDone;
                  st.action.isCompleted = next;
                  st.action.lastCompletedPeriodKey = next ? st.key : null;
                  saveState(state);
                  showToast(next ? `Action validée : ${st.action.title}` : "Action remise en attente.");
                  render();
                },
              }),
              el("div", { className: "tx-info" },
                el("div", { className: "row-gap", style: "gap:6px;flex-wrap:wrap;" },
                  el("span", { className: "pill pill-savings", textContent: `${typeMeta.icon} ${typeMeta.label}` }),
                  st.action.isRequired ? el("span", { className: `pill ${st.isDone ? "pill-income" : "pill-expense"}`, textContent: st.isDone ? "Validée" : "Exigée" }) : null,
                ),
                el("div", {
                  style: `font-weight:700;margin-top:4px;${st.isDone ? "text-decoration:line-through;opacity:0.65;" : ""}`,
                  textContent: st.action.title,
                }),
                st.action.targetAmount > 0
                  ? el("div", { className: "tx-meta", textContent: `Objectif : ${formatMoney(st.target, curr)}` })
                  : null,
              ),
              el("button", { type: "button", className: "icon-btn", textContent: "✏️", onClick: () => openActionModal(st.action) }),
              el("button", {
                type: "button",
                className: "icon-btn",
                textContent: "🗑️",
                onClick: () => {
                  state.planActions = state.planActions.filter((a) => a.id !== st.action.id);
                  saveState(state);
                  showToast("Action supprimée.");
                  render();
                },
              }),
            );
          }),
    );
  }

  function renderTrends() {
    const curr = state.settings.currencyCode;
    const report = remoteTrendReport || computeLocalTrends(curr);

    return el("div", { className: "stack" },
      el("div", { className: "screen-header" },
        el("div", {},
          el("h1", { className: "screen-title", textContent: "Tendances & graphiques" }),
          el("p", { className: "screen-subtitle", textContent: `Moteur : ${report.engine}` }),
        ),
        el("button", {
          type: "button",
          className: "btn btn-outline btn-sm",
          textContent: "Actualiser",
          onClick: () => refreshPythonAnalysis(),
        }),
      ),
      el("div", { className: "kpi-grid" },
        el("div", { className: "card card-compact" },
          el("div", { className: "kpi-label", textContent: "Flux net cumulé" }),
          el("div", { className: `kpi-value ${report.net >= 0 ? "text-income" : "text-expense"}`, textContent: formatMoney(report.net, curr, true) }),
        ),
        el("div", { className: "card card-compact" },
          el("div", { className: "kpi-label", textContent: "Taux d'épargne" }),
          el("div", { className: "kpi-value text-primary", textContent: `${report.savingsRate.toFixed(1)} %` }),
        ),
        el("div", { className: "card card-compact" },
          el("div", { className: "kpi-label", textContent: "Pente dépenses/mois" }),
          el("div", { className: `kpi-value ${report.slope > 0 ? "text-expense" : "text-income"}`, textContent: formatMoney(report.slope, curr, true) }),
        ),
        el("div", { className: "card card-compact" },
          el("div", { className: "kpi-label", textContent: "Prévision mois prochain" }),
          el("div", { className: "kpi-value", textContent: formatMoney(report.projectedNext, curr) }),
        ),
      ),
      el("div", { className: "card" },
        el("h2", { className: "card-title", style: "margin-bottom:10px;", textContent: "Revenus vs Dépenses" }),
        buildMonthlyBarChart(report.monthlySeries, curr),
      ),
      el("div", { className: "card" },
        el("h2", { className: "card-title", style: "margin-bottom:10px;", textContent: "Répartition par catégorie" }),
        buildCategoryDonut(report.categoryBreakdown, curr),
      ),
      el("div", { className: "card stack", style: "gap:8px;" },
        el("h2", { className: "card-title", textContent: "Recommandations" }),
        report.recommendations.map((msg) => el("div", { className: "info-banner", textContent: msg })),
      ),
    );
  }

  function renderSettings() {
    const curr = state.settings.currencyCode;
    const activeObj = getCurrency(curr);
    let selectedCurr = curr;
    const budgetInput = el("input", {
      type: "text",
      inputmode: "decimal",
      className: "input",
      value: activeObj.decimals === 0 ? String(Math.round(state.settings.monthlyBudgetTarget || 0)) : String((state.settings.monthlyBudgetTarget || 0).toFixed(2)),
    });
    const apiInput = el("input", {
      type: "url",
      className: "input",
      placeholder: "https://clairbudget-api.run.app",
      value: state.settings.pythonApiBaseUrl || "",
    });
    const hintText = el("div", {
      className: "tx-meta",
      textContent: selectedCurr === "XOF"
        ? `Parité fixe : 1 EUR = 655,957 FCFA • ${rateHint("USD", "XOF")}`
        : `${rateHint(selectedCurr, "XOF")} • ${rateHint("EUR", selectedCurr)}`,
    });

    const currencyChips = el("div", { className: "chip-row" });
    function rebuildChips() {
      currencyChips.replaceChildren(...CURRENCIES.map((c) => el("button", {
        type: "button",
        className: `chip${selectedCurr === c.code ? " active" : ""}`,
        textContent: `${c.code} (${c.symbol})`,
        onClick: () => {
          if (c.code !== selectedCurr) {
            const curVal = parseMoneyInput(budgetInput.value);
            if (curVal !== null && curVal > 0) {
              const converted = convert(curVal, selectedCurr, c.code);
              budgetInput.value = c.decimals === 0 ? String(Math.round(converted)) : converted.toFixed(2);
            }
            selectedCurr = c.code;
            hintText.textContent = selectedCurr === "XOF"
              ? `Parité fixe : 1 EUR = 655,957 FCFA • ${rateHint("USD", "XOF")}`
              : `${rateHint(selectedCurr, "XOF")} • ${rateHint("EUR", selectedCurr)}`;
            rebuildChips();
          }
        },
      })));
    }
    rebuildChips();

    return el("div", { className: "stack" },
      el("h1", { className: "screen-title", textContent: "Réglages" }),

      el("div", { className: "card" },
        el("div", { className: "switch-row" },
          el("div", {},
            el("div", { style: "font-weight:700;", textContent: "Mode sombre (optionnel)" }),
            el("div", { className: "tx-meta", textContent: "Thème clair actif par défaut" }),
          ),
          el("label", { className: "switch" },
            el("input", {
              type: "checkbox",
              checked: !!state.settings.darkModeEnabled,
              onChange: (e) => {
                state.settings.darkModeEnabled = e.target.checked;
                saveState(state);
                applyTheme();
              },
            }),
            el("span", { className: "slider" }),
          ),
        ),
      ),

      el("div", { className: "card stack" },
        el("h2", { className: "card-title", textContent: "Devise & préférences" }),
        el("p", { className: "tx-meta", style: "margin:0;", textContent: "Franc CFA Bénin (XOF) par défaut. Le changement convertit automatiquement tous les montants tout en conservant la devise d'origine." }),
        currencyChips,
        el("div", { className: "info-banner" },
          el("strong", { textContent: getCurrency(selectedCurr).label }),
          hintText,
        ),
        el("div", { className: "field" },
          el("label", { textContent: "Objectif mensuel global" }),
          budgetInput,
        ),
        el("div", { className: "field" },
          el("label", { textContent: "URL API Python FastAPI (optionnelle)" }),
          apiInput,
          el("div", {
            className: `tx-meta ${apiStatusKind === "ok" ? "text-income" : apiStatusKind === "err" ? "text-expense" : ""}`,
            textContent: apiStatusMessage,
          }),
        ),
        el("div", { className: "row-gap" },
          el("button", {
            type: "button",
            className: "btn btn-outline",
            style: "flex:1;",
            textContent: "Tester l'API",
            onClick: () => testPythonApi(apiInput.value),
          }),
          el("button", {
            type: "button",
            className: "btn btn-primary",
            style: "flex:1;",
            textContent: "Appliquer",
            onClick: () => {
              const prev = state.settings.currencyCode;
              const target = parseMoneyInput(budgetInput.value) || 0;
              const rawUrl = apiInput.value.trim().replace(/\/+$/, "");
              if (rawUrl && !isAllowedApiUrl(rawUrl)) {
                showToast("Utilisez HTTPS (ou http://localhost pour tests).");
                return;
              }
              state.settings.currencyCode = selectedCurr;
              state.settings.monthlyBudgetTarget = Math.max(0, target);
              state.settings.pythonApiBaseUrl = rawUrl;
              remoteTrendReport = null;
              saveState(state);
              showToast(prev !== selectedCurr ? `Devise passée en ${selectedCurr} — conversion appliquée.` : "Paramètres enregistrés.");
              render();
            },
          }),
        ),
      ),

      el("div", { className: "card stack" },
        el("h2", { className: "card-title", textContent: "Données locales & export" }),
        el("button", {
          type: "button",
          className: "btn btn-outline btn-block",
          textContent: "Exporter mes opérations (CSV)",
          onClick: exportCsv,
        }),
        el("button", {
          type: "button",
          className: "btn btn-outline btn-block",
          textContent: "Recharger les données d'exemple",
          onClick: () => {
            state = createDemoState();
            remoteTrendReport = null;
            saveState(state);
            applyTheme();
            showToast("Jeu d'essai rechargé.");
            render();
          },
        }),
        el("button", {
          type: "button",
          className: "btn btn-danger-soft btn-block",
          textContent: "Supprimer toutes mes données locales",
          onClick: () => {
            if (window.confirm("Voulez-vous vraiment effacer toutes vos données stockées dans ce navigateur ?")) {
              state.transactions = [];
              state.plans = [];
              state.planActions = [];
              state.customCategories = [];
              remoteTrendReport = null;
              saveState(state);
              showToast("Toutes les données locales ont été supprimées.");
              render();
            }
          },
        }),
      ),
    );
  }

  // --- Python API Integration ---
  async function testPythonApi(rawUrl) {
    const clean = String(rawUrl || "").trim().replace(/\/+$/, "");
    if (!clean) {
      apiStatusKind = "muted";
      apiStatusMessage = "Aucune URL configurée — calcul local actif.";
      render();
      return;
    }
    if (!isAllowedApiUrl(clean)) {
      apiStatusKind = "err";
      apiStatusMessage = "URL invalide : utilisez HTTPS (ou localhost / 127.0.0.1).";
      render();
      return;
    }
    try {
      const resp = await fetch(`${clean}/health`);
      if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
      const data = await resp.json();
      apiStatusKind = "ok";
      apiStatusMessage = `Connectée • ${data.service || "API Python"} v${data.version || "1.0"}`;
      showToast("API Python connectée !");
    } catch (err) {
      apiStatusKind = "err";
      apiStatusMessage = `Injoignable (${err.message || "erreur réseau"}) — calcul local actif.`;
      showToast("API Python inaccessible.");
    }
    render();
  }

  async function refreshPythonAnalysis() {
    const clean = (state.settings.pythonApiBaseUrl || "").trim().replace(/\/+$/, "");
    if (!clean) {
      remoteTrendReport = null;
      showToast("Analyse locale actualisée.");
      render();
      return;
    }
    if (!isAllowedApiUrl(clean)) {
      showToast("URL API invalide.");
      return;
    }
    const curr = state.settings.currencyCode;
    try {
      const resp = await fetch(`${clean}/api/v1/trends/analyze`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          transactions: state.transactions.map((tx) => ({
            date: tx.occurredAt,
            amount: Math.max(0.01, convert(tx.originalAmount, tx.originalCurrency, curr)),
            type: tx.type,
            category: tx.category,
            title: tx.title,
          })),
          monthly_budget: state.settings.monthlyBudgetTarget || 0,
          currency_code: curr,
          forecast_months: 3,
        }),
      });
      if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
      const dto = await resp.json();
      remoteTrendReport = {
        engine: dto.engine || "API Python FastAPI",
        totalIncome: dto.summary.total_income,
        totalExpenses: dto.summary.total_expenses,
        net: dto.summary.net_cashflow,
        savingsRate: dto.summary.savings_rate,
        slope: dto.summary.expense_slope_per_month,
        projectedNext: dto.forecast && dto.forecast[0] ? dto.forecast[0].projected_expenses : 0,
        monthlySeries: (dto.monthly_series || []).map((p) => ({ month: p.month, income: p.income, expenses: p.expenses, net: p.net })),
        categoryBreakdown: (dto.category_breakdown || []).map((c) => ({ category: c.category, amount: c.amount, share: c.share_percent })),
        anomalies: dto.anomalies || [],
        recommendations: dto.recommendations || [],
      };
      showToast("Tendances actualisées via l'API Python.");
    } catch (_) {
      remoteTrendReport = null;
      showToast("API Python indisponible — calcul local utilisé.");
    }
    render();
  }

  // --- CSV Export ---
  function exportCsv() {
    const curr = state.settings.currencyCode;
    const esc = (s) => `"${String(s || "").replace(/"/g, '""')}"`;
    const header = ["Date", "Libelle", "Type", "Categorie", `Montant (${curr})`, "Montant origine", "Devise origine", "Note"].join(";");
    const rows = getSortedTransactions().map((tx) => [
      tx.occurredAt,
      esc(tx.title),
      tx.type === "INCOME" ? "Revenu" : "Dépense",
      esc(resolveCategory(tx.category).label),
      convert(tx.originalAmount, tx.originalCurrency, curr).toFixed(getCurrency(curr).decimals),
      tx.originalAmount,
      tx.originalCurrency,
      esc(tx.note || ""),
    ].join(";"));
    const csv = "\uFEFF" + [header, ...rows].join("\n");
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `clairbudget_export_${todayIso()}.csv`;
    a.click();
    URL.revokeObjectURL(url);
    showToast("Export CSV téléchargé.");
  }

  // --- Modals ---
  function closeModal() {
    document.getElementById("modal-root").replaceChildren();
  }

  function openTransactionModal(editing, draft = null) {
    const activeCurr = state.settings.currencyCode;
    let type = draft ? draft.type : (editing ? editing.type : "EXPENSE");
    let entryCurr = draft ? draft.entryCurr : (editing ? (editing.originalCurrency || activeCurr) : activeCurr);
    let selectedCat = draft ? draft.selectedCat : (editing ? editing.category : BUILTIN_CATEGORIES.find((c) => c.type === "EXPENSE").key);

    const amountInput = el("input", {
      type: "text",
      inputmode: "decimal",
      className: "input input-money",
      placeholder: getCurrency(entryCurr).decimals === 0 ? "0" : "0.00",
      value: draft ? draft.amount : (editing ? String(editing.originalAmount) : ""),
    });
    const titleInput = el("input", {
      type: "text",
      className: "input",
      maxlength: "80",
      placeholder: "Ex. Courses, Salaire, Tontine...",
      value: draft ? draft.title : (editing ? editing.title : ""),
    });
    const dateInput = el("input", {
      type: "date",
      className: "input",
      value: draft ? draft.date : (editing ? editing.occurredAt : todayIso()),
    });
    const noteInput = el("textarea", {
      className: "input",
      rows: "2",
      maxlength: "240",
      placeholder: "Détail, lieu, référence...",
    }, draft ? draft.note : (editing ? (editing.note || "") : ""));

    const conversionBanner = el("div", { className: "info-banner hidden" });
    const controlBanner = el("div", { className: "warn-banner hidden" });
    const errorBanner = el("div", { className: "error-banner hidden" });
    const typeRow = el("div", { className: "segmented" });
    const currChips = el("div", { className: "chip-row" });
    const quickChips = el("div", { className: "chip-row" });
    const catWrap = el("div", { className: "chip-wrap" });
    const saveBtn = el("button", { type: "button", className: "btn btn-block" });

    function updatePreviews() {
      const amt = parseMoneyInput(amountInput.value) || 0;
      if (entryCurr !== activeCurr) {
        conversionBanner.classList.remove("hidden");
        conversionBanner.textContent = amt > 0
          ? `Converti : ≈ ${formatMoney(convert(amt, entryCurr, activeCurr), activeCurr)} (${rateHint(entryCurr, activeCurr)})`
          : `Conversion auto vers ${activeCurr} (${rateHint(entryCurr, activeCurr)})`;
      } else {
        conversionBanner.classList.add("hidden");
      }

      if (type === "EXPENSE" && amt > 0) {
        const check = checkExpenseImpact(amt, entryCurr, dateInput.value, editing ? editing.id : null);
        if (check.hasWarnings) {
          controlBanner.classList.remove("hidden");
          controlBanner.className = check.hasExceeded ? "error-banner" : "warn-banner";
          controlBanner.textContent = check.breaches
            .map((b) => `${b.plan.title} : ${formatMoney(b.projected, activeCurr)} / ${formatMoney(b.limit, activeCurr)}`)
            .join(" • ");
        } else {
          controlBanner.classList.add("hidden");
        }
      } else {
        controlBanner.classList.add("hidden");
      }
    }

    function rebuildDynamic() {
      typeRow.replaceChildren(
        ["EXPENSE", "INCOME"].map((t) => el("button", {
          type: "button",
          className: `seg-btn${type === t ? " active" : ""}`,
          textContent: t === "INCOME" ? "Revenu" : "Dépense",
          onClick: () => {
            type = t;
            const allowed = [
              ...BUILTIN_CATEGORIES.filter((c) => c.type === type).map((c) => c.key),
              ...state.customCategories.filter((c) => c.type === type).map((c) => c.name),
            ];
            if (!allowed.includes(selectedCat)) selectedCat = allowed[0];
            rebuildDynamic();
          },
        })),
      );

      currChips.replaceChildren(...CURRENCIES.map((c) => el("button", {
        type: "button",
        className: `chip${entryCurr === c.code ? " active" : ""}`,
        textContent: `${c.code} (${c.symbol})`,
        onClick: () => { entryCurr = c.code; rebuildDynamic(); },
      })));

      quickChips.replaceChildren(...getCurrency(entryCurr).quick.map((delta) => el("button", {
        type: "button",
        className: "chip",
        textContent: `+${delta} ${getCurrency(entryCurr).symbol}`,
        onClick: () => {
          const cur = parseMoneyInput(amountInput.value) || 0;
          const next = cur + delta;
          amountInput.value = getCurrency(entryCurr).decimals === 0 ? String(Math.round(next)) : next.toFixed(2);
          errorBanner.classList.add("hidden");
          amountInput.classList.remove("input-error");
          updatePreviews();
        },
      })));

      const builtIns = BUILTIN_CATEGORIES.filter((c) => c.type === type);
      const customs = state.customCategories.filter((c) => c.type === type);
      catWrap.replaceChildren(
        ...customs.map((c) => {
          const iconObj = CUSTOM_ICONS.find((i) => i.key === c.iconKey) || CUSTOM_ICONS[0];
          return el("div", { className: `chip${selectedCat === c.name ? " active" : ""}` },
            el("button", {
              type: "button",
              style: "border:none;background:transparent;padding:0;font-weight:600;color:inherit;",
              textContent: `${iconObj.emoji} ${c.name}`,
              onClick: () => { selectedCat = c.name; rebuildDynamic(); },
            }),
            el("button", {
              type: "button",
              className: "chip-del",
              title: `Supprimer ${c.name}`,
              textContent: "×",
              onClick: () => {
                state.customCategories = state.customCategories.filter((x) => x.id !== c.id);
                if (selectedCat === c.name) selectedCat = builtIns[0].key;
                saveState(state);
                rebuildDynamic();
              },
            }),
          );
        }),
        ...builtIns.map((c) => el("button", {
          type: "button",
          className: `chip${selectedCat === c.key ? " active" : ""}`,
          textContent: `${c.icon} ${c.label}`,
          onClick: () => { selectedCat = c.key; rebuildDynamic(); },
        })),
      );

      saveBtn.className = `btn btn-block ${type === "INCOME" ? "btn-income" : "btn-expense"}`;
      saveBtn.textContent = editing
        ? "Mettre à jour l'opération"
        : type === "INCOME" ? "Enregistrer le revenu" : "Enregistrer la dépense";
      updatePreviews();
    }

    function commitSave(amount) {
      const payload = {
        id: editing ? editing.id : uid("tx"),
        title: titleInput.value.trim(),
        originalAmount: amount,
        originalCurrency: entryCurr,
        type,
        category: selectedCat,
        occurredAt: dateInput.value,
        note: noteInput.value.trim(),
      };
      if (editing) {
        state.transactions = state.transactions.map((t) => (t.id === editing.id ? payload : t));
      } else {
        state.transactions.unshift(payload);
      }
      remoteTrendReport = null;
      saveState(state);
      closeModal();
      showToast(editing ? "Opération mise à jour." : "Opération ajoutée.");
      render();
    }

    saveBtn.addEventListener("click", () => {
      const amount = parseMoneyInput(amountInput.value);
      amountInput.classList.remove("input-error");
      titleInput.classList.remove("input-error");
      dateInput.classList.remove("input-error");

      if (amount === null || amount <= 0) {
        amountInput.classList.add("input-error");
        errorBanner.textContent = "Veuillez saisir un montant strictement positif.";
        errorBanner.classList.remove("hidden");
        return;
      }
      if (!titleInput.value.trim()) {
        titleInput.classList.add("input-error");
        errorBanner.textContent = "Veuillez saisir un libellé.";
        errorBanner.classList.remove("hidden");
        return;
      }
      if (!/^\d{4}-\d{2}-\d{2}$/.test(dateInput.value)) {
        dateInput.classList.add("input-error");
        errorBanner.textContent = "Format de date attendu : aaaa-MM-jj.";
        errorBanner.classList.remove("hidden");
        return;
      }
      errorBanner.classList.add("hidden");

      if (type === "EXPENSE") {
        const check = checkExpenseImpact(amount, entryCurr, dateInput.value, editing ? editing.id : null);
        if (check.requiresStrictConfirmation) {
          const msg = check.breaches
            .filter((b) => b.isExceeded)
            .map((b) => `• ${b.plan.title} dépassé de ${formatMoney(b.overflow, activeCurr)}`)
            .join("\n");
          if (!window.confirm(`Contrôle strict déclenché :\n${msg}\n\nForcer quand même cette dépense ?`)) {
            return;
          }
        }
      }
      commitSave(amount);
    });

    amountInput.addEventListener("input", () => {
      errorBanner.classList.add("hidden");
      amountInput.classList.remove("input-error");
      updatePreviews();
    });
    titleInput.addEventListener("input", () => {
      errorBanner.classList.add("hidden");
      titleInput.classList.remove("input-error");
    });
    dateInput.addEventListener("change", updatePreviews);

    rebuildDynamic();

    const backdrop = el("div", { className: "modal-backdrop", onClick: (e) => { if (e.target === backdrop) closeModal(); } },
      el("div", { className: "modal-panel", role: "dialog", "aria-modal": "true" },
        el("div", { className: "modal-header" },
          el("h2", { textContent: editing ? "Modifier l'opération" : "Enregistrer une opération" }),
          el("div", { className: "row-gap", style: "gap:4px;" },
            editing
              ? el("button", {
                  type: "button",
                  className: "icon-btn text-expense",
                  title: "Supprimer",
                  textContent: "🗑️",
                  onClick: () => {
                    state.transactions = state.transactions.filter((t) => t.id !== editing.id);
                    remoteTrendReport = null;
                    saveState(state);
                    closeModal();
                    showToast("Opération supprimée.");
                    render();
                  },
                })
              : null,
            el("button", { type: "button", className: "icon-btn", textContent: "✕", onClick: closeModal }),
          ),
        ),
        el("div", { className: "modal-body" },
          typeRow,
          el("div", { className: "field" },
            el("label", { textContent: "Montant" }),
            amountInput,
          ),
          currChips,
          conversionBanner,
          quickChips,
          controlBanner,
          el("div", { className: "field" },
            el("label", { textContent: "Libellé" }),
            titleInput,
          ),
          el("div", { className: "field" },
            el("label", { textContent: "Date" }),
            dateInput,
            el("div", { className: "row-gap" },
              el("button", { type: "button", className: "chip", textContent: "Aujourd'hui", onClick: () => { dateInput.value = todayIso(); updatePreviews(); } }),
              el("button", { type: "button", className: "chip", textContent: "Hier", onClick: () => { dateInput.value = yesterdayIso(); updatePreviews(); } }),
            ),
          ),
          el("div", { className: "field" },
            el("div", { className: "row-between" },
              el("label", { textContent: "Catégorie" }),
              el("button", {
                type: "button",
                className: "btn-text",
                textContent: "+ Catégorie personnalisée",
                onClick: () => {
                  const snapshot = {
                    type,
                    entryCurr,
                    selectedCat,
                    amount: amountInput.value,
                    title: titleInput.value,
                    date: dateInput.value,
                    note: noteInput.value,
                  };
                  openCustomCategoryModal(type, (createdName) => {
                    openTransactionModal(editing, { ...snapshot, selectedCat: createdName });
                  });
                },
              }),
            ),
            catWrap,
          ),
          el("div", { className: "field" },
            el("label", { textContent: "Note optionnelle" }),
            noteInput,
          ),
        ),
        el("div", { className: "modal-footer" }, errorBanner, saveBtn),
      ),
    );
    document.getElementById("modal-root").replaceChildren(backdrop);
  }

  function openCustomCategoryModal(defaultType, onCreated) {
    let catType = defaultType || "EXPENSE";
    let colorHex = CUSTOM_COLORS[0];
    let iconKey = CUSTOM_ICONS[0].key;
    const nameInput = el("input", { type: "text", className: "input", maxlength: "36", placeholder: "Ex. Tontine, Voyage..." });
    const err = el("div", { className: "error-banner hidden" });
    const colorsRow = el("div", { className: "chip-wrap" });
    const iconsRow = el("div", { className: "chip-wrap" });

    function draw() {
      colorsRow.replaceChildren(...CUSTOM_COLORS.map((hex) => el("button", {
        type: "button",
        className: `color-swatch${colorHex === hex ? " active" : ""}`,
        style: `background:${hex};`,
        "aria-label": `Couleur ${hex}`,
        onClick: () => { colorHex = hex; draw(); },
      })));
      iconsRow.replaceChildren(...CUSTOM_ICONS.map((ic) => el("button", {
        type: "button",
        className: `chip${iconKey === ic.key ? " active" : ""}`,
        textContent: ic.emoji,
        title: ic.label,
        onClick: () => { iconKey = ic.key; draw(); },
      })));
    }
    draw();

    const backdrop = el("div", { className: "modal-backdrop", onClick: (e) => { if (e.target === backdrop) closeModal(); } },
      el("div", { className: "modal-panel" },
        el("div", { className: "modal-header" },
          el("h2", { textContent: "Nouvelle catégorie" }),
          el("button", { type: "button", className: "icon-btn", textContent: "✕", onClick: closeModal }),
        ),
        el("div", { className: "modal-body" },
          el("div", { className: "field" }, el("label", { textContent: "Nom" }), nameInput),
          el("div", { className: "field" }, el("label", { textContent: "Couleur" }), colorsRow),
          el("div", { className: "field" }, el("label", { textContent: "Icône" }), iconsRow),
        ),
        el("div", { className: "modal-footer" },
          err,
          el("button", {
            type: "button",
            className: "btn btn-primary btn-block",
            textContent: "Créer la catégorie",
            onClick: () => {
              const clean = nameInput.value.trim();
              if (!clean) {
                err.textContent = "Veuillez saisir un nom.";
                err.classList.remove("hidden");
                return;
              }
              state.customCategories.push({ id: uid("cat"), name: clean, type: catType, colorHex, iconKey });
              saveState(state);
              showToast(`Catégorie « ${clean} » créée.`);
              if (onCreated) onCreated(clean); else closeModal();
            },
          }),
        ),
      ),
    );
    document.getElementById("modal-root").replaceChildren(backdrop);
  }

  function openPlanModal(editing) {
    let period = editing ? editing.period : selectedPlanPeriod;
    let curr = editing ? editing.currencyCode : state.settings.currencyCode;
    const titleInput = el("input", { type: "text", className: "input", maxlength: "60", value: editing ? editing.title : "", placeholder: "Ex. Plafond quotidien" });
    const limitInput = el("input", { type: "text", inputmode: "decimal", className: "input", value: editing ? String(editing.spendingLimit) : "" });
    const noteInput = el("input", { type: "text", className: "input", maxlength: "200", value: editing ? (editing.note || "") : "" });
    const strictInput = el("input", { type: "checkbox", checked: editing ? !!editing.strictControl : true });
    const err = el("div", { className: "error-banner hidden" });
    const pRow = el("div", { className: "chip-row" });
    const cRow = el("div", { className: "chip-row" });

    function draw() {
      pRow.replaceChildren(...PERIODS.map((p) => el("button", {
        type: "button",
        className: `chip${period === p.key ? " active" : ""}`,
        textContent: p.short,
        onClick: () => { period = p.key; draw(); },
      })));
      cRow.replaceChildren(...CURRENCIES.map((c) => el("button", {
        type: "button",
        className: `chip${curr === c.code ? " active" : ""}`,
        textContent: c.code,
        onClick: () => { curr = c.code; draw(); },
      })));
    }
    draw();

    const backdrop = el("div", { className: "modal-backdrop", onClick: (e) => { if (e.target === backdrop) closeModal(); } },
      el("div", { className: "modal-panel" },
        el("div", { className: "modal-header" },
          el("h2", { textContent: editing ? "Modifier le plafond" : "Nouveau plafond" }),
          el("button", { type: "button", className: "icon-btn", textContent: "✕", onClick: closeModal }),
        ),
        el("div", { className: "modal-body" },
          el("div", { className: "field" }, el("label", { textContent: "Nom du plan" }), titleInput),
          el("div", { className: "field" }, el("label", { textContent: "Horizon" }), pRow),
          el("div", { className: "field" }, el("label", { textContent: "Devise" }), cRow),
          el("div", { className: "field" }, el("label", { textContent: "Limite de dépenses" }), limitInput),
          el("div", { className: "switch-row" },
            el("div", {}, el("strong", { textContent: "Contrôle strict" }), el("div", { className: "tx-meta", textContent: "Confirmation requise si dépassé" })),
            el("label", { className: "switch" }, strictInput, el("span", { className: "slider" })),
          ),
          el("div", { className: "field" }, el("label", { textContent: "Note optionnelle" }), noteInput),
        ),
        el("div", { className: "modal-footer" },
          err,
          el("button", {
            type: "button",
            className: "btn btn-primary btn-block",
            textContent: "Enregistrer",
            onClick: () => {
              const limit = parseMoneyInput(limitInput.value);
              if (!titleInput.value.trim() || limit === null || limit <= 0) {
                err.textContent = "Saisissez un nom et un plafond strictement positif.";
                err.classList.remove("hidden");
                return;
              }
              const obj = {
                id: editing ? editing.id : uid("pl"),
                title: titleInput.value.trim(),
                period,
                spendingLimit: limit,
                currencyCode: curr,
                strictControl: strictInput.checked,
                isActive: true,
                note: noteInput.value.trim(),
              };
              state.plans = editing ? state.plans.map((p) => (p.id === editing.id ? obj : p)) : [...state.plans, obj];
              selectedPlanPeriod = period;
              saveState(state);
              closeModal();
              showToast("Plafond enregistré.");
              render();
            },
          }),
        ),
      ),
    );
    document.getElementById("modal-root").replaceChildren(backdrop);
  }

  function openActionModal(editing) {
    let actionType = editing ? editing.actionType : "SAVINGS";
    let period = editing ? editing.period : selectedPlanPeriod;
    let curr = editing ? editing.currencyCode : state.settings.currencyCode;
    const titleInput = el("input", { type: "text", className: "input", maxlength: "80", value: editing ? editing.title : "", placeholder: "Ex. Cotisation tontine..." });
    const amountInput = el("input", { type: "text", inputmode: "decimal", className: "input", value: editing && editing.targetAmount > 0 ? String(editing.targetAmount) : "" });
    const reqInput = el("input", { type: "checkbox", checked: editing ? !!editing.isRequired : true });
    const noteInput = el("input", { type: "text", className: "input", maxlength: "200", value: editing ? (editing.note || "") : "" });
    const err = el("div", { className: "error-banner hidden" });
    const tRow = el("div", { className: "chip-row" });
    const pRow = el("div", { className: "chip-row" });

    function draw() {
      tRow.replaceChildren(...ACTION_TYPES.map((t) => el("button", {
        type: "button",
        className: `chip${actionType === t.key ? " active" : ""}`,
        textContent: `${t.icon} ${t.label}`,
        onClick: () => { actionType = t.key; draw(); },
      })));
      pRow.replaceChildren(...PERIODS.map((p) => el("button", {
        type: "button",
        className: `chip${period === p.key ? " active" : ""}`,
        textContent: p.short,
        onClick: () => { period = p.key; draw(); },
      })));
    }
    draw();

    const backdrop = el("div", { className: "modal-backdrop", onClick: (e) => { if (e.target === backdrop) closeModal(); } },
      el("div", { className: "modal-panel" },
        el("div", { className: "modal-header" },
          el("h2", { textContent: editing ? "Modifier l'action" : "Nouvelle action" }),
          el("button", { type: "button", className: "icon-btn", textContent: "✕", onClick: closeModal }),
        ),
        el("div", { className: "modal-body" },
          el("div", { className: "field" }, el("label", { textContent: "Libellé" }), titleInput),
          el("div", { className: "field" }, el("label", { textContent: "Type" }), tRow),
          el("div", { className: "field" }, el("label", { textContent: "Périodicité" }), pRow),
          el("div", { className: "field" }, el("label", { textContent: `Montant cible (${curr}, optionnel)` }), amountInput),
          el("div", { className: "switch-row" },
            el("div", {}, el("strong", { textContent: "Action obligatoire" }), el("div", { className: "tx-meta", textContent: "Rappelée dans votre suivi" })),
            el("label", { className: "switch" }, reqInput, el("span", { className: "slider" })),
          ),
          el("div", { className: "field" }, el("label", { textContent: "Note optionnelle" }), noteInput),
        ),
        el("div", { className: "modal-footer" },
          err,
          el("button", {
            type: "button",
            className: "btn btn-primary btn-block",
            textContent: "Enregistrer",
            onClick: () => {
              const target = amountInput.value.trim() ? parseMoneyInput(amountInput.value) : 0;
              if (!titleInput.value.trim() || target === null || target < 0) {
                err.textContent = "Saisissez un libellé et un montant valide (>= 0).";
                err.classList.remove("hidden");
                return;
              }
              const obj = {
                id: editing ? editing.id : uid("ac"),
                title: titleInput.value.trim(),
                actionType,
                period,
                targetAmount: target,
                currencyCode: curr,
                isRequired: reqInput.checked,
                isCompleted: editing ? editing.isCompleted : false,
                lastCompletedPeriodKey: editing ? editing.lastCompletedPeriodKey : null,
                note: noteInput.value.trim(),
              };
              state.planActions = editing ? state.planActions.map((a) => (a.id === editing.id ? obj : a)) : [...state.planActions, obj];
              selectedPlanPeriod = period;
              saveState(state);
              closeModal();
              showToast("Action enregistrée.");
              render();
            },
          }),
        ),
      ),
    );
    document.getElementById("modal-root").replaceChildren(backdrop);
  }

  function render() {
    applyTheme();
    renderNav();
    const container = document.getElementById("app-content");
    let view;
    if (activeTab === "home") view = renderHome();
    else if (activeTab === "transactions") view = renderTransactions();
    else if (activeTab === "planning") view = renderPlanning();
    else if (activeTab === "trends") view = renderTrends();
    else view = renderSettings();
    container.replaceChildren(view);
  }

  // --- Boot ---
  document.getElementById("fab-add").addEventListener("click", () => openTransactionModal(null));
  document.getElementById("rail-add-btn").addEventListener("click", () => openTransactionModal(null));
  render();

  if ("serviceWorker" in navigator && (location.protocol === "https:" || location.hostname === "localhost" || location.hostname === "127.0.0.1")) {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  }
})();

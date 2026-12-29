package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.BudgetGoal
import com.example.data.model.CurrencyOption
import com.example.data.model.CustomCategory
import com.example.data.model.CustomIconKey
import com.example.data.model.FinanceCategory
import com.example.data.model.FinanceTransaction
import com.example.data.model.FinancialPlan
import com.example.data.model.PlanAction
import com.example.data.model.PlanActionType
import com.example.data.model.PlanPeriod
import com.example.data.model.TransactionType
import com.example.data.model.UserSettings
import com.example.domain.CurrencyConverter
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class FinanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Connexion Google requise pour accéder à Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeTransactions(userId: String): Flow<List<FinanceTransaction>> = flow {
        require(userId.isNotBlank()) { "userId vide" }
        val path = "users/$userId/transactions"
        emitAll(
            userDoc(userId).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FinanceTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<FinanceTransaction> { it.occurredAt }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBudgets(userId: String): Flow<List<BudgetGoal>> = flow {
        require(userId.isNotBlank()) { "userId vide" }
        val path = "users/$userId/budgets"
        emitAll(
            userDoc(userId).collection("budgets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BudgetGoal::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.parsedCategory.labelFr }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePlans(userId: String): Flow<List<FinancialPlan>> = flow {
        require(userId.isNotBlank()) { "userId vide" }
        val path = "users/$userId/plans"
        emitAll(
            userDoc(userId).collection("plans")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FinancialPlan::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<FinancialPlan> { it.parsedPeriod.ordinal }.thenBy { it.title.lowercase(Locale.FRANCE) })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePlanActions(userId: String): Flow<List<PlanAction>> = flow {
        require(userId.isNotBlank()) { "userId vide" }
        val path = "users/$userId/planActions"
        emitAll(
            userDoc(userId).collection("planActions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PlanAction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<PlanAction> { it.parsedPeriod.ordinal }
                            .thenByDescending { it.isRequired }
                            .thenBy { it.title.lowercase(Locale.FRANCE) }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSettings(userId: String): Flow<UserSettings?> = flow {
        require(userId.isNotBlank()) { "userId vide" }
        val docRef = userDoc(userId).collection("settings").document(SETTINGS_DOC_ID)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeCustomCategories(userId: String): Flow<List<CustomCategory>> = flow {
        require(userId.isNotBlank()) { "userId vide" }
        val path = "users/$userId/categories"
        emitAll(
            userDoc(userId).collection("categories")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomCategory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase(Locale.FRANCE) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addCustomCategory(
        name: String,
        type: TransactionType,
        colorHex: String,
        iconKey: CustomIconKey,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/categories"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 1..36) { "Le nom de catégorie doit contenir entre 1 et 36 caractères." }
            val normalizedHex = colorHex.trim().uppercase(Locale.US)
            require(HEX_COLOR_REGEX.matches(normalizedHex)) { "Couleur hexadécimale invalide (#RRGGBB)." }

            val docRef = userDoc(uid).collection("categories").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "type" to type.name,
                    "colorHex" to normalizedHex,
                    "iconKey" to iconKey.key,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(cleanName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomCategory(categoryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/categories/$categoryId"
        return try {
            val uid = requireUserId()
            require(categoryId.isNotBlank()) { "Identifiant de catégorie invalide." }
            val docRef = userDoc(uid).collection("categories").document(categoryId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTransaction(
        title: String,
        originalAmount: Double,
        originalCurrency: CurrencyOption,
        activeCurrency: CurrencyOption,
        type: TransactionType,
        categoryKey: String,
        occurredAt: String,
        note: String?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanCat = categoryKey.trim()
            require(cleanTitle.length in 1..80) { "Le libellé doit contenir entre 1 et 80 caractères." }
            require(cleanCat.length in 1..40) { "Catégorie invalide." }
            require(originalAmount > 0.0 && originalAmount <= 10_000_000_000.0) { "Montant invalide." }
            require(DATE_REGEX.matches(occurredAt)) { "Format de date invalide (aaaa-MM-jj)." }
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }
            require(cleanNote == null || cleanNote.length <= 240) { "La note ne peut dépasser 240 caractères." }

            val rawConverted = CurrencyConverter.convert(originalAmount, originalCurrency, activeCurrency)
            val convertedAmount = if (rawConverted > 0.0) rawConverted else if (activeCurrency.decimals == 0) 1.0 else 0.01
            val docRef = userDoc(uid).collection("transactions").document()
            docPath = docRef.path
            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "title" to cleanTitle,
                "amount" to convertedAmount,
                "originalAmount" to originalAmount,
                "originalCurrency" to originalCurrency.code,
                "type" to type.name,
                "category" to cleanCat,
                "note" to cleanNote,
                "occurredAt" to occurredAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(
        transactionId: String,
        title: String,
        originalAmount: Double,
        originalCurrency: CurrencyOption,
        activeCurrency: CurrencyOption,
        type: TransactionType,
        categoryKey: String,
        occurredAt: String,
        note: String?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            require(transactionId.isNotBlank()) { "Identifiant d'opération invalide." }
            val cleanTitle = title.trim()
            val cleanCat = categoryKey.trim()
            require(cleanTitle.length in 1..80) { "Le libellé doit contenir entre 1 et 80 caractères." }
            require(cleanCat.length in 1..40) { "Catégorie invalide." }
            require(originalAmount > 0.0 && originalAmount <= 10_000_000_000.0) { "Montant invalide." }
            require(DATE_REGEX.matches(occurredAt)) { "Format de date invalide (aaaa-MM-jj)." }
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }
            require(cleanNote == null || cleanNote.length <= 240) { "La note ne peut dépasser 240 caractères." }

            val rawConverted = CurrencyConverter.convert(originalAmount, originalCurrency, activeCurrency)
            val convertedAmount = if (rawConverted > 0.0) rawConverted else if (activeCurrency.decimals == 0) 1.0 else 0.01
            val docRef = userDoc(uid).collection("transactions").document(transactionId)
            docPath = docRef.path
            val updates = linkedMapOf<String, Any>(
                "title" to cleanTitle,
                "amount" to convertedAmount,
                "originalAmount" to originalAmount,
                "originalCurrency" to originalCurrency.code,
                "type" to type.name,
                "category" to cleanCat,
                "occurredAt" to occurredAt,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanNote != null) {
                updates["note"] = cleanNote
            } else {
                updates["note"] = FieldValue.delete()
            }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(transactionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            require(transactionId.isNotBlank()) { "Identifiant d'opération invalide." }
            val docRef = userDoc(uid).collection("transactions").document(transactionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertBudgetGoal(
        category: FinanceCategory,
        monthlyLimit: Double,
        currency: CurrencyOption,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/budgets/${category.name}"
        return try {
            val uid = requireUserId()
            require(category.defaultType == TransactionType.EXPENSE) {
                "Seules les catégories de dépenses peuvent avoir un plafond."
            }
            require(monthlyLimit > 0.0 && monthlyLimit <= 10_000_000_000.0) {
                "Le plafond doit être supérieur à 0."
            }
            val docRef = userDoc(uid).collection("budgets").document(category.name)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "monthlyLimit" to monthlyLimit,
                        "currencyCode" to currency.code,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "category" to category.name,
                        "monthlyLimit" to monthlyLimit,
                        "currencyCode" to currency.code,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBudgetGoal(budgetId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/budgets/$budgetId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("budgets").document(budgetId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertFinancialPlan(
        existingId: String?,
        title: String,
        period: PlanPeriod,
        spendingLimit: Double,
        currency: CurrencyOption,
        strictControl: Boolean,
        isActive: Boolean,
        note: String?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/plans"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..60) { "Le nom du plan doit contenir entre 1 et 60 caractères." }
            require(spendingLimit > 0.0 && spendingLimit <= 10_000_000_000.0) { "Plafond invalide (> 0)." }
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }
            require(cleanNote == null || cleanNote.length <= 200) { "La note ne peut dépasser 200 caractères." }

            val col = userDoc(uid).collection("plans")
            val docRef = if (existingId.isNullOrBlank()) col.document() else col.document(existingId)
            docPath = docRef.path
            if (!existingId.isNullOrBlank()) {
                val updates = linkedMapOf<String, Any>(
                    "title" to cleanTitle,
                    "period" to period.name,
                    "spendingLimit" to spendingLimit,
                    "currencyCode" to currency.code,
                    "strictControl" to strictControl,
                    "isActive" to isActive,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                updates["note"] = cleanNote ?: FieldValue.delete()
                docRef.update(updates).await()
            } else {
                val payload = linkedMapOf<String, Any?>(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "period" to period.name,
                    "spendingLimit" to spendingLimit,
                    "currencyCode" to currency.code,
                    "strictControl" to strictControl,
                    "isActive" to isActive,
                    "note" to cleanNote,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFinancialPlan(planId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/plans/$planId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("plans").document(planId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertPlanAction(
        existingId: String?,
        title: String,
        actionType: PlanActionType,
        period: PlanPeriod,
        targetAmount: Double,
        currency: CurrencyOption,
        isRequired: Boolean,
        note: String?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/planActions"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..80) { "Le libellé doit contenir entre 1 et 80 caractères." }
            require(targetAmount >= 0.0 && targetAmount <= 10_000_000_000.0) { "Montant cible invalide." }
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }
            require(cleanNote == null || cleanNote.length <= 200) { "La note ne peut dépasser 200 caractères." }

            val col = userDoc(uid).collection("planActions")
            val docRef = if (existingId.isNullOrBlank()) col.document() else col.document(existingId)
            docPath = docRef.path
            if (!existingId.isNullOrBlank()) {
                val updates = linkedMapOf<String, Any>(
                    "title" to cleanTitle,
                    "actionType" to actionType.name,
                    "period" to period.name,
                    "targetAmount" to targetAmount,
                    "currencyCode" to currency.code,
                    "isRequired" to isRequired,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                updates["note"] = cleanNote ?: FieldValue.delete()
                docRef.update(updates).await()
            } else {
                val payload = linkedMapOf<String, Any?>(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "actionType" to actionType.name,
                    "period" to period.name,
                    "targetAmount" to targetAmount,
                    "currencyCode" to currency.code,
                    "isRequired" to isRequired,
                    "isCompleted" to false,
                    "note" to cleanNote,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePlanActionCompletion(
        actionId: String,
        completed: Boolean,
        periodKey: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/planActions/$actionId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("planActions").document(actionId)
            docPath = docRef.path
            val updates = linkedMapOf<String, Any>(
                "isCompleted" to completed,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (completed) {
                updates["lastCompletedPeriodKey"] = periodKey
            } else {
                updates["lastCompletedPeriodKey"] = FieldValue.delete()
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePlanAction(actionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/planActions/$actionId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("planActions").document(actionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSettings(
        currency: CurrencyOption,
        monthlyBudgetTarget: Double,
        darkModeEnabled: Boolean,
        pythonApiBaseUrl: String?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/$SETTINGS_DOC_ID"
        return try {
            val uid = requireUserId()
            require(monthlyBudgetTarget >= 0.0 && monthlyBudgetTarget <= 10_000_000_000.0) {
                "Objectif mensuel invalide."
            }
            val cleanUrl = pythonApiBaseUrl?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() }
            if (cleanUrl != null) {
                require(cleanUrl.length <= 300) { "URL API trop longue." }
                val lower = cleanUrl.lowercase(Locale.ROOT)
                require(
                    lower.startsWith("https://") ||
                        lower.startsWith("http://10.0.2.2") ||
                        lower.startsWith("http://localhost") ||
                        lower.startsWith("http://127.0.0.1")
                ) {
                    "Utilisez HTTPS (ou http://10.0.2.2 / localhost pour vos tests locaux)."
                }
            }

            val docRef = userDoc(uid).collection("settings").document(SETTINGS_DOC_ID)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = linkedMapOf<String, Any>(
                    "currencyCode" to currency.code,
                    "monthlyBudgetTarget" to monthlyBudgetTarget,
                    "darkModeEnabled" to darkModeEnabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanUrl != null) {
                    updates["pythonApiBaseUrl"] = cleanUrl
                } else {
                    updates["pythonApiBaseUrl"] = FieldValue.delete()
                }
                docRef.update(updates).await()
            } else {
                val payload = linkedMapOf<String, Any?>(
                    "userId" to uid,
                    "currencyCode" to currency.code,
                    "monthlyBudgetTarget" to monthlyBudgetTarget,
                    "darkModeEnabled" to darkModeEnabled,
                    "pythonApiBaseUrl" to cleanUrl,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Explicit user-triggered starter dataset (never silently auto-seeded).
     */
    suspend fun seedDemoDataset(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions"
        return try {
            val uid = requireUserId()
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            fun dateOffset(monthsAgo: Int, dayOfMonth: Int): String {
                val cal = Calendar.getInstance()
                cal.add(Calendar.MONTH, -monthsAgo)
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
                return fmt.format(cal.time)
            }

            data class SeedTx(
                val title: String,
                val amountXof: Double,
                val origAmount: Double,
                val origCurrency: CurrencyOption,
                val type: TransactionType,
                val category: FinanceCategory,
                val monthsAgo: Int,
                val day: Int,
                val note: String? = null,
            )

            val entries = listOf(
                SeedTx("Salaire mensuel", 450000.0, 450000.0, CurrencyOption.XOF, TransactionType.INCOME, FinanceCategory.SALARY, 0, 1),
                SeedTx("Loyer appartement Cotonou", 120000.0, 120000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.HOUSING, 0, 3),
                SeedTx("Courses marché & épicerie", 45000.0, 45000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.FOOD, 0, 6),
                SeedTx("SBEE & Fibre optique", 28500.0, 28500.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.UTILITIES, 0, 8),
                SeedTx("Essence & Zémidjan", 22000.0, 22000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.TRANSPORT, 0, 9),
                SeedTx("Logiciel cloud pro", 16399.0, 25.0, CurrencyOption.EUR, TransactionType.EXPENSE, FinanceCategory.OTHER, 0, 11, "Facturé en Euro"),
                SeedTx("Sortie restaurant", 18000.0, 18000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.LEISURE, 0, 14),
                SeedTx("Épargne mensuelle", 85000.0, 85000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.SAVINGS, 0, 15),

                SeedTx("Salaire mensuel", 450000.0, 450000.0, CurrencyOption.XOF, TransactionType.INCOME, FinanceCategory.SALARY, 1, 1),
                SeedTx("Mission freelance intl", 121000.0, 200.0, CurrencyOption.USD, TransactionType.INCOME, FinanceCategory.FREELANCE, 1, 12, "Client international"),
                SeedTx("Loyer appartement Cotonou", 120000.0, 120000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.HOUSING, 1, 3),
                SeedTx("Alimentation", 58000.0, 58000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.FOOD, 1, 10),
                SeedTx("SBEE & Fibre optique", 26000.0, 26000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.UTILITIES, 1, 8),
                SeedTx("Épargne mensuelle", 80000.0, 80000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.SAVINGS, 1, 20),

                SeedTx("Salaire mensuel", 435000.0, 435000.0, CurrencyOption.XOF, TransactionType.INCOME, FinanceCategory.SALARY, 2, 1),
                SeedTx("Loyer appartement Cotonou", 120000.0, 120000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.HOUSING, 2, 3),
                SeedTx("Alimentation", 54000.0, 54000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.FOOD, 2, 11),
                SeedTx("Pharmacie", 14500.0, 14500.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.HEALTH, 2, 22),
            )

            val batch = db.batch()
            val txCollection = userDoc(uid).collection("transactions")
            docPath = txCollection.path
            entries.forEach { seed ->
                val ref = txCollection.document()
                val map = linkedMapOf<String, Any?>(
                    "userId" to uid,
                    "title" to seed.title,
                    "amount" to seed.amountXof,
                    "originalAmount" to seed.origAmount,
                    "originalCurrency" to seed.origCurrency.code,
                    "type" to seed.type.name,
                    "category" to seed.category.name,
                    "note" to seed.note,
                    "occurredAt" to dateOffset(seed.monthsAgo, seed.day),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                batch.set(ref, map)
            }

            val budgets = listOf(
                FinanceCategory.HOUSING to 130000.0,
                FinanceCategory.FOOD to 75000.0,
                FinanceCategory.LEISURE to 30000.0,
                FinanceCategory.TRANSPORT to 35000.0,
                FinanceCategory.SAVINGS to 90000.0,
            )
            budgets.forEach { (cat, limit) ->
                val ref = userDoc(uid).collection("budgets").document(cat.name)
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "category" to cat.name,
                        "monthlyLimit" to limit,
                        "currencyCode" to CurrencyOption.XOF.code,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Google Play Data Safety / Account Deletion compliance:
     * Deletes all user-owned Firestore documents across all collections.
     */
    suspend fun deleteAllUserData(): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val collections = listOf("transactions", "budgets", "categories", "plans", "planActions", "settings")
            for (name in collections) {
                currentPath = "users/$uid/$name"
                val snap = userDoc(uid).collection(name).get().await()
                val chunks = snap.documents.chunked(400)
                for (chunk in chunks) {
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, currentPath)
            Result.failure(e)
        }
    }

    companion object {
        const val SETTINGS_DOC_ID = "preferences"
        val DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
        val HEX_COLOR_REGEX = Regex("^#[0-9A-F]{6}$")
    }
}

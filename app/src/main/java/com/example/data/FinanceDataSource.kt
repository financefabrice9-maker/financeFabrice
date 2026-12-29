package com.example.data

import com.example.data.firebase.FinanceRepository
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
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

interface FinanceDataSource {
    val isDemoMode: Boolean
    fun observeTransactions(userId: String): Flow<List<FinanceTransaction>>
    fun observeBudgets(userId: String): Flow<List<BudgetGoal>>
    fun observePlans(userId: String): Flow<List<FinancialPlan>>
    fun observePlanActions(userId: String): Flow<List<PlanAction>>
    fun observeSettings(userId: String): Flow<UserSettings?>
    fun observeCustomCategories(userId: String): Flow<List<CustomCategory>>

    suspend fun addCustomCategory(
        name: String,
        type: TransactionType,
        colorHex: String,
        iconKey: CustomIconKey,
    ): Result<String>

    suspend fun deleteCustomCategory(categoryId: String): Result<Unit>

    suspend fun addTransaction(
        title: String,
        originalAmount: Double,
        originalCurrency: CurrencyOption,
        activeCurrency: CurrencyOption,
        type: TransactionType,
        categoryKey: String,
        occurredAt: String,
        note: String?,
    ): Result<Unit>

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
    ): Result<Unit>

    suspend fun deleteTransaction(transactionId: String): Result<Unit>

    suspend fun upsertBudgetGoal(
        category: FinanceCategory,
        monthlyLimit: Double,
        currency: CurrencyOption,
    ): Result<Unit>

    suspend fun deleteBudgetGoal(budgetId: String): Result<Unit>

    suspend fun upsertFinancialPlan(
        existingId: String?,
        title: String,
        period: PlanPeriod,
        spendingLimit: Double,
        currency: CurrencyOption,
        strictControl: Boolean,
        isActive: Boolean,
        note: String?,
    ): Result<Unit>

    suspend fun deleteFinancialPlan(planId: String): Result<Unit>

    suspend fun upsertPlanAction(
        existingId: String?,
        title: String,
        actionType: PlanActionType,
        period: PlanPeriod,
        targetAmount: Double,
        currency: CurrencyOption,
        isRequired: Boolean,
        note: String?,
    ): Result<Unit>

    suspend fun togglePlanActionCompletion(
        actionId: String,
        completed: Boolean,
        periodKey: String,
    ): Result<Unit>

    suspend fun deletePlanAction(actionId: String): Result<Unit>

    suspend fun saveSettings(
        currency: CurrencyOption,
        monthlyBudgetTarget: Double,
        darkModeEnabled: Boolean,
        pythonApiBaseUrl: String?,
    ): Result<Unit>

    suspend fun seedDemoDataset(): Result<Unit>

    suspend fun deleteAllUserData(): Result<Unit>
}

class FirestoreFinanceSource(
    private val repository: FinanceRepository,
) : FinanceDataSource {
    override val isDemoMode: Boolean = false

    override fun observeTransactions(userId: String) = repository.observeTransactions(userId)
    override fun observeBudgets(userId: String) = repository.observeBudgets(userId)
    override fun observePlans(userId: String) = repository.observePlans(userId)
    override fun observePlanActions(userId: String) = repository.observePlanActions(userId)
    override fun observeSettings(userId: String) = repository.observeSettings(userId)
    override fun observeCustomCategories(userId: String) = repository.observeCustomCategories(userId)

    override suspend fun addCustomCategory(
        name: String,
        type: TransactionType,
        colorHex: String,
        iconKey: CustomIconKey,
    ) = repository.addCustomCategory(name, type, colorHex, iconKey)

    override suspend fun deleteCustomCategory(categoryId: String) =
        repository.deleteCustomCategory(categoryId)

    override suspend fun addTransaction(
        title: String,
        originalAmount: Double,
        originalCurrency: CurrencyOption,
        activeCurrency: CurrencyOption,
        type: TransactionType,
        categoryKey: String,
        occurredAt: String,
        note: String?,
    ) = repository.addTransaction(
        title, originalAmount, originalCurrency, activeCurrency, type, categoryKey, occurredAt, note
    )

    override suspend fun updateTransaction(
        transactionId: String,
        title: String,
        originalAmount: Double,
        originalCurrency: CurrencyOption,
        activeCurrency: CurrencyOption,
        type: TransactionType,
        categoryKey: String,
        occurredAt: String,
        note: String?,
    ) = repository.updateTransaction(
        transactionId, title, originalAmount, originalCurrency, activeCurrency, type, categoryKey, occurredAt, note
    )

    override suspend fun deleteTransaction(transactionId: String) =
        repository.deleteTransaction(transactionId)

    override suspend fun upsertBudgetGoal(
        category: FinanceCategory,
        monthlyLimit: Double,
        currency: CurrencyOption,
    ) = repository.upsertBudgetGoal(category, monthlyLimit, currency)

    override suspend fun deleteBudgetGoal(budgetId: String) =
        repository.deleteBudgetGoal(budgetId)

    override suspend fun upsertFinancialPlan(
        existingId: String?,
        title: String,
        period: PlanPeriod,
        spendingLimit: Double,
        currency: CurrencyOption,
        strictControl: Boolean,
        isActive: Boolean,
        note: String?,
    ) = repository.upsertFinancialPlan(existingId, title, period, spendingLimit, currency, strictControl, isActive, note)

    override suspend fun deleteFinancialPlan(planId: String) =
        repository.deleteFinancialPlan(planId)

    override suspend fun upsertPlanAction(
        existingId: String?,
        title: String,
        actionType: PlanActionType,
        period: PlanPeriod,
        targetAmount: Double,
        currency: CurrencyOption,
        isRequired: Boolean,
        note: String?,
    ) = repository.upsertPlanAction(existingId, title, actionType, period, targetAmount, currency, isRequired, note)

    override suspend fun togglePlanActionCompletion(
        actionId: String,
        completed: Boolean,
        periodKey: String,
    ) = repository.togglePlanActionCompletion(actionId, completed, periodKey)

    override suspend fun deletePlanAction(actionId: String) =
        repository.deletePlanAction(actionId)

    override suspend fun saveSettings(
        currency: CurrencyOption,
        monthlyBudgetTarget: Double,
        darkModeEnabled: Boolean,
        pythonApiBaseUrl: String?,
    ) = repository.saveSettings(currency, monthlyBudgetTarget, darkModeEnabled, pythonApiBaseUrl)

    override suspend fun seedDemoDataset() = repository.seedDemoDataset()

    override suspend fun deleteAllUserData() = repository.deleteAllUserData()
}

class DemoFinanceSource : FinanceDataSource {
    override val isDemoMode: Boolean = true

    private val transactionsFlow = MutableStateFlow(buildInitialTransactions())
    private val budgetsFlow = MutableStateFlow(buildInitialBudgets())
    private val categoriesFlow = MutableStateFlow(buildInitialCustomCategories())
    private val plansFlow = MutableStateFlow(buildInitialPlans())
    private val actionsFlow = MutableStateFlow(buildInitialPlanActions())
    private val settingsFlow = MutableStateFlow<UserSettings?>(
        UserSettings(
            id = "preferences",
            userId = DEMO_USER_ID,
            currencyCode = CurrencyOption.XOF.code,
            monthlyBudgetTarget = 350000.0,
            darkModeEnabled = false,
            pythonApiBaseUrl = null,
        )
    )

    override fun observeTransactions(userId: String): Flow<List<FinanceTransaction>> =
        transactionsFlow.asStateFlow()

    override fun observeBudgets(userId: String): Flow<List<BudgetGoal>> =
        budgetsFlow.asStateFlow()

    override fun observePlans(userId: String): Flow<List<FinancialPlan>> =
        plansFlow.asStateFlow()

    override fun observePlanActions(userId: String): Flow<List<PlanAction>> =
        actionsFlow.asStateFlow()

    override fun observeSettings(userId: String): Flow<UserSettings?> =
        settingsFlow.asStateFlow()

    override fun observeCustomCategories(userId: String): Flow<List<CustomCategory>> =
        categoriesFlow.asStateFlow()

    override suspend fun addCustomCategory(
        name: String,
        type: TransactionType,
        colorHex: String,
        iconKey: CustomIconKey,
    ): Result<String> = runCatching {
        val cleanName = name.trim()
        require(cleanName.length in 1..36) { "Le nom doit contenir entre 1 et 36 caractères." }
        val exists = categoriesFlow.value.any { it.name.equals(cleanName, ignoreCase = true) && it.parsedType == type }
        require(!exists) { "Cette catégorie existe déjà." }
        val now = Timestamp.now()
        val created = CustomCategory(
            id = "demo_cat_${UUID.randomUUID()}",
            userId = DEMO_USER_ID,
            name = cleanName,
            type = type.name,
            colorHex = colorHex.uppercase(Locale.US),
            iconKey = iconKey.key,
            createdAt = now,
            updatedAt = now,
        )
        categoriesFlow.update { list -> (list + created).sortedBy { it.name.lowercase(Locale.FRANCE) } }
        cleanName
    }

    override suspend fun deleteCustomCategory(categoryId: String): Result<Unit> = runCatching {
        categoriesFlow.update { list -> list.filterNot { it.id == categoryId } }
    }

    override suspend fun addTransaction(
        title: String,
        originalAmount: Double,
        originalCurrency: CurrencyOption,
        activeCurrency: CurrencyOption,
        type: TransactionType,
        categoryKey: String,
        occurredAt: String,
        note: String?,
    ): Result<Unit> = runCatching {
        val now = Timestamp.now()
        val rawConverted = CurrencyConverter.convert(originalAmount, originalCurrency, activeCurrency)
        val converted = if (rawConverted > 0.0) rawConverted else if (activeCurrency.decimals == 0) 1.0 else 0.01
        val tx = FinanceTransaction(
            id = "demo_${UUID.randomUUID()}",
            userId = DEMO_USER_ID,
            title = title.trim(),
            amount = converted,
            originalAmount = originalAmount,
            originalCurrency = originalCurrency.code,
            type = type.name,
            category = categoryKey.trim(),
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            occurredAt = occurredAt,
            createdAt = now,
            updatedAt = now,
        )
        transactionsFlow.update { current ->
            (listOf(tx) + current).sortedWith(
                compareByDescending<FinanceTransaction> { it.occurredAt }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
        }
    }

    override suspend fun updateTransaction(
        transactionId: String,
        title: String,
        originalAmount: Double,
        originalCurrency: CurrencyOption,
        activeCurrency: CurrencyOption,
        type: TransactionType,
        categoryKey: String,
        occurredAt: String,
        note: String?,
    ): Result<Unit> = runCatching {
        val now = Timestamp.now()
        val rawConverted = CurrencyConverter.convert(originalAmount, originalCurrency, activeCurrency)
        val converted = if (rawConverted > 0.0) rawConverted else if (activeCurrency.decimals == 0) 1.0 else 0.01
        transactionsFlow.update { list ->
            list.map { tx ->
                if (tx.id == transactionId) {
                    tx.copy(
                        title = title.trim(),
                        amount = converted,
                        originalAmount = originalAmount,
                        originalCurrency = originalCurrency.code,
                        type = type.name,
                        category = categoryKey.trim(),
                        occurredAt = occurredAt,
                        note = note?.trim()?.takeIf { it.isNotEmpty() },
                        updatedAt = now,
                    )
                } else {
                    tx
                }
            }.sortedWith(
                compareByDescending<FinanceTransaction> { it.occurredAt }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
        }
    }

    override suspend fun deleteTransaction(transactionId: String): Result<Unit> = runCatching {
        transactionsFlow.update { list -> list.filterNot { it.id == transactionId } }
    }

    override suspend fun upsertBudgetGoal(
        category: FinanceCategory,
        monthlyLimit: Double,
        currency: CurrencyOption,
    ): Result<Unit> = runCatching {
        require(category.defaultType == TransactionType.EXPENSE) {
            "Seules les catégories de dépenses peuvent avoir un plafond."
        }
        val now = Timestamp.now()
        budgetsFlow.update { list ->
            val without = list.filterNot { it.id == category.name }
            (without + BudgetGoal(
                id = category.name,
                userId = DEMO_USER_ID,
                category = category.name,
                monthlyLimit = monthlyLimit,
                currencyCode = currency.code,
                createdAt = now,
                updatedAt = now,
            )).sortedBy { it.parsedCategory.labelFr }
        }
    }

    override suspend fun deleteBudgetGoal(budgetId: String): Result<Unit> = runCatching {
        budgetsFlow.update { list -> list.filterNot { it.id == budgetId } }
    }

    override suspend fun upsertFinancialPlan(
        existingId: String?,
        title: String,
        period: PlanPeriod,
        spendingLimit: Double,
        currency: CurrencyOption,
        strictControl: Boolean,
        isActive: Boolean,
        note: String?,
    ): Result<Unit> = runCatching {
        val now = Timestamp.now()
        val id = existingId?.takeIf { it.isNotBlank() } ?: "demo_plan_${UUID.randomUUID()}"
        val plan = FinancialPlan(
            id = id,
            userId = DEMO_USER_ID,
            title = title.trim(),
            period = period.name,
            spendingLimit = spendingLimit,
            currencyCode = currency.code,
            strictControl = strictControl,
            isActive = isActive,
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = now,
            updatedAt = now,
        )
        plansFlow.update { list ->
            (list.filterNot { it.id == id } + plan).sortedWith(
                compareBy<FinancialPlan> { it.parsedPeriod.ordinal }.thenBy { it.title.lowercase(Locale.FRANCE) }
            )
        }
    }

    override suspend fun deleteFinancialPlan(planId: String): Result<Unit> = runCatching {
        plansFlow.update { list -> list.filterNot { it.id == planId } }
    }

    override suspend fun upsertPlanAction(
        existingId: String?,
        title: String,
        actionType: PlanActionType,
        period: PlanPeriod,
        targetAmount: Double,
        currency: CurrencyOption,
        isRequired: Boolean,
        note: String?,
    ): Result<Unit> = runCatching {
        val now = Timestamp.now()
        val id = existingId?.takeIf { it.isNotBlank() } ?: "demo_act_${UUID.randomUUID()}"
        val existing = actionsFlow.value.firstOrNull { it.id == id }
        val action = PlanAction(
            id = id,
            userId = DEMO_USER_ID,
            title = title.trim(),
            actionType = actionType.name,
            period = period.name,
            targetAmount = targetAmount,
            currencyCode = currency.code,
            isRequired = isRequired,
            isCompleted = existing?.isCompleted ?: false,
            lastCompletedPeriodKey = existing?.lastCompletedPeriodKey,
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        actionsFlow.update { list ->
            (list.filterNot { it.id == id } + action).sortedWith(
                compareBy<PlanAction> { it.parsedPeriod.ordinal }
                    .thenByDescending { it.isRequired }
                    .thenBy { it.title.lowercase(Locale.FRANCE) }
            )
        }
    }

    override suspend fun togglePlanActionCompletion(
        actionId: String,
        completed: Boolean,
        periodKey: String,
    ): Result<Unit> = runCatching {
        actionsFlow.update { list ->
            list.map { item ->
                if (item.id == actionId) {
                    item.copy(
                        isCompleted = completed,
                        lastCompletedPeriodKey = if (completed) periodKey else null,
                        updatedAt = Timestamp.now(),
                    )
                } else {
                    item
                }
            }
        }
    }

    override suspend fun deletePlanAction(actionId: String): Result<Unit> = runCatching {
        actionsFlow.update { list -> list.filterNot { it.id == actionId } }
    }

    override suspend fun saveSettings(
        currency: CurrencyOption,
        monthlyBudgetTarget: Double,
        darkModeEnabled: Boolean,
        pythonApiBaseUrl: String?,
    ): Result<Unit> = runCatching {
        val cleanUrl = pythonApiBaseUrl?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() }
        settingsFlow.value = UserSettings(
            id = "preferences",
            userId = DEMO_USER_ID,
            currencyCode = currency.code,
            monthlyBudgetTarget = monthlyBudgetTarget,
            darkModeEnabled = darkModeEnabled,
            pythonApiBaseUrl = cleanUrl,
            updatedAt = Timestamp.now(),
        )
    }

    override suspend fun seedDemoDataset(): Result<Unit> = runCatching {
        transactionsFlow.value = buildInitialTransactions()
        budgetsFlow.value = buildInitialBudgets()
        categoriesFlow.value = buildInitialCustomCategories()
        plansFlow.value = buildInitialPlans()
        actionsFlow.value = buildInitialPlanActions()
    }

    override suspend fun deleteAllUserData(): Result<Unit> = runCatching {
        transactionsFlow.value = emptyList()
        budgetsFlow.value = emptyList()
        categoriesFlow.value = emptyList()
        plansFlow.value = emptyList()
        actionsFlow.value = emptyList()
    }

    companion object {
        const val DEMO_USER_ID = "clairbudget_demo_local"
        const val DEMO_USER_NAME = "Compte Test"
        const val DEMO_USER_EMAIL = "demo@clairbudget.local"

        private fun dateOffset(monthsAgo: Int, dayOfMonth: Int): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            cal.add(Calendar.MONTH, -monthsAgo)
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            cal.set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
            return fmt.format(cal.time)
        }

        private fun todayIso(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)

        private fun buildInitialCustomCategories(): List<CustomCategory> {
            val now = Timestamp.now()
            return listOf(
                CustomCategory(
                    id = "demo_cat_abos",
                    userId = DEMO_USER_ID,
                    name = "Abonnements",
                    type = TransactionType.EXPENSE.name,
                    colorHex = "#157A8C",
                    iconKey = CustomIconKey.SUBS.key,
                    createdAt = now,
                    updatedAt = now,
                ),
                CustomCategory(
                    id = "demo_cat_tontine",
                    userId = DEMO_USER_ID,
                    name = "Tontine",
                    type = TransactionType.EXPENSE.name,
                    colorHex = "#7D4E7B",
                    iconKey = CustomIconKey.GIFT.key,
                    createdAt = now,
                    updatedAt = now,
                ),
                CustomCategory(
                    id = "demo_cat_bonus",
                    userId = DEMO_USER_ID,
                    name = "Prime & Bonus",
                    type = TransactionType.INCOME.name,
                    colorHex = "#3E9B7B",
                    iconKey = CustomIconKey.GIFT.key,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }

        private fun buildInitialPlans(): List<FinancialPlan> {
            val now = Timestamp.now()
            return listOf(
                FinancialPlan(
                    id = "demo_plan_daily",
                    userId = DEMO_USER_ID,
                    title = "Plafond dépenses du jour",
                    period = PlanPeriod.DAILY.name,
                    spendingLimit = 10000.0,
                    currencyCode = CurrencyOption.XOF.code,
                    strictControl = true,
                    isActive = true,
                    note = "Éviter les dépenses non prévues",
                    createdAt = now,
                    updatedAt = now,
                ),
                FinancialPlan(
                    id = "demo_plan_weekly",
                    userId = DEMO_USER_ID,
                    title = "Budget hebdomadaire",
                    period = PlanPeriod.WEEKLY.name,
                    spendingLimit = 65000.0,
                    currencyCode = CurrencyOption.XOF.code,
                    strictControl = true,
                    isActive = true,
                    note = "Courses, transport et sorties",
                    createdAt = now,
                    updatedAt = now,
                ),
                FinancialPlan(
                    id = "demo_plan_monthly",
                    userId = DEMO_USER_ID,
                    title = "Plafond mensuel global",
                    period = PlanPeriod.MONTHLY.name,
                    spendingLimit = 350000.0,
                    currencyCode = CurrencyOption.XOF.code,
                    strictControl = true,
                    isActive = true,
                    note = "Toutes charges comprises",
                    createdAt = now,
                    updatedAt = now,
                ),
                FinancialPlan(
                    id = "demo_plan_annual",
                    userId = DEMO_USER_ID,
                    title = "Enveloppe annuelle",
                    period = PlanPeriod.ANNUAL.name,
                    spendingLimit = 4200000.0,
                    currencyCode = CurrencyOption.XOF.code,
                    strictControl = false,
                    isActive = true,
                    note = "Objectif de discipline sur 12 mois",
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }

        private fun buildInitialPlanActions(): List<PlanAction> {
            val now = Timestamp.now()
            return listOf(
                PlanAction(
                    id = "demo_act_daily_check",
                    userId = DEMO_USER_ID,
                    title = "Noter toutes mes dépenses avant 21h",
                    actionType = PlanActionType.REQUIREMENT.name,
                    period = PlanPeriod.DAILY.name,
                    targetAmount = 0.0,
                    currencyCode = CurrencyOption.XOF.code,
                    isRequired = true,
                    isCompleted = false,
                    note = "Contrôle quotidien de trésorerie",
                    createdAt = now,
                    updatedAt = now,
                ),
                PlanAction(
                    id = "demo_act_weekly_save",
                    userId = DEMO_USER_ID,
                    title = "Mise de côté hebdomadaire",
                    actionType = PlanActionType.SAVINGS.name,
                    period = PlanPeriod.WEEKLY.name,
                    targetAmount = 15000.0,
                    currencyCode = CurrencyOption.XOF.code,
                    isRequired = true,
                    isCompleted = false,
                    createdAt = now,
                    updatedAt = now,
                ),
                PlanAction(
                    id = "demo_act_monthly_tontine",
                    userId = DEMO_USER_ID,
                    title = "Cotisation tontine mensuelle",
                    actionType = PlanActionType.CONTRIBUTION.name,
                    period = PlanPeriod.MONTHLY.name,
                    targetAmount = 50000.0,
                    currencyCode = CurrencyOption.XOF.code,
                    isRequired = true,
                    isCompleted = false,
                    note = "Versement avant le 5 du mois",
                    createdAt = now,
                    updatedAt = now,
                ),
                PlanAction(
                    id = "demo_act_monthly_epargne",
                    userId = DEMO_USER_ID,
                    title = "Épargne de sécurité",
                    actionType = PlanActionType.SAVINGS.name,
                    period = PlanPeriod.MONTHLY.name,
                    targetAmount = 75000.0,
                    currencyCode = CurrencyOption.XOF.code,
                    isRequired = true,
                    isCompleted = false,
                    createdAt = now,
                    updatedAt = now,
                ),
                PlanAction(
                    id = "demo_act_annual_invest",
                    userId = DEMO_USER_ID,
                    title = "Capital d'investissement annuel",
                    actionType = PlanActionType.INVESTMENT.name,
                    period = PlanPeriod.ANNUAL.name,
                    targetAmount = 900000.0,
                    currencyCode = CurrencyOption.XOF.code,
                    isRequired = true,
                    isCompleted = false,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }

        private fun buildInitialBudgets(): List<BudgetGoal> {
            val now = Timestamp.now()
            return listOf(
                FinanceCategory.HOUSING to 130000.0,
                FinanceCategory.FOOD to 75000.0,
                FinanceCategory.TRANSPORT to 35000.0,
                FinanceCategory.LEISURE to 30000.0,
                FinanceCategory.SAVINGS to 90000.0,
            ).map { (cat, limit) ->
                BudgetGoal(
                    id = cat.name,
                    userId = DEMO_USER_ID,
                    category = cat.name,
                    monthlyLimit = limit,
                    currencyCode = CurrencyOption.XOF.code,
                    createdAt = now,
                    updatedAt = now,
                )
            }.sortedBy { it.parsedCategory.labelFr }
        }

        private fun buildInitialTransactions(): List<FinanceTransaction> {
            data class Row(
                val title: String,
                val originalAmount: Double,
                val originalCurrency: CurrencyOption,
                val type: TransactionType,
                val category: String,
                val monthsAgo: Int,
                val day: Int,
                val note: String? = null,
                val useToday: Boolean = false,
            )

            val rows = listOf(
                Row("Repas midi", 3500.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.FOOD.name, 0, 1, useToday = true),
                Row("Salaire mensuel", 480000.0, CurrencyOption.XOF, TransactionType.INCOME, FinanceCategory.SALARY.name, 0, 1),
                Row("Loyer Cotonou", 120000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.HOUSING.name, 0, 3),
                Row("Courses marché Dantokpa", 38500.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.FOOD.name, 0, 5),
                Row("SBEE & Fibre", 27500.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.UTILITIES.name, 0, 7),
                Row("Transport & carburant", 24000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.TRANSPORT.name, 0, 8),
                Row("Streaming & Cloud", 19.99, CurrencyOption.EUR, TransactionType.EXPENSE, "Abonnements", 0, 9, "Facturé en EUR"),
                Row("Cotisation tontine", 50000.0, CurrencyOption.XOF, TransactionType.EXPENSE, "Tontine", 0, 10),
                Row("Dîner entre amis", 16000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.LEISURE.name, 0, 12),
                Row("Épargne sécurité", 75000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.SAVINGS.name, 0, 15),

                Row("Salaire mensuel", 480000.0, CurrencyOption.XOF, TransactionType.INCOME, FinanceCategory.SALARY.name, 1, 1),
                Row("Prestation freelance", 250.0, CurrencyOption.USD, TransactionType.INCOME, FinanceCategory.FREELANCE.name, 1, 11, "Client US"),
                Row("Loyer Cotonou", 120000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.HOUSING.name, 1, 3),
                Row("Alimentation", 56000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.FOOD.name, 1, 10),
                Row("SBEE & Fibre", 25000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.UTILITIES.name, 1, 7),
                Row("Streaming & Cloud", 19.99, CurrencyOption.EUR, TransactionType.EXPENSE, "Abonnements", 1, 9, "Facturé en EUR"),
                Row("Épargne sécurité", 75000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.SAVINGS.name, 1, 20),

                Row("Salaire mensuel", 465000.0, CurrencyOption.XOF, TransactionType.INCOME, FinanceCategory.SALARY.name, 2, 1),
                Row("Loyer Cotonou", 120000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.HOUSING.name, 2, 3),
                Row("Alimentation", 52000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.FOOD.name, 2, 12),
                Row("Pharmacie", 15000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.HEALTH.name, 2, 21),
                Row("Épargne sécurité", 65000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.SAVINGS.name, 2, 22),

                Row("Salaire mensuel", 465000.0, CurrencyOption.XOF, TransactionType.INCOME, FinanceCategory.SALARY.name, 3, 1),
                Row("Dividendes", 85.0, CurrencyOption.EUR, TransactionType.INCOME, FinanceCategory.INVESTMENT.name, 3, 15, "Versement en EUR"),
                Row("Loyer Cotonou", 120000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.HOUSING.name, 3, 3),
                Row("Alimentation", 49500.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.FOOD.name, 3, 9),
                Row("Sorties & loisirs", 22000.0, CurrencyOption.XOF, TransactionType.EXPENSE, FinanceCategory.LEISURE.name, 3, 18),
            )

            val now = Timestamp.now()
            return rows.mapIndexed { idx, row ->
                val xofAmt = CurrencyConverter.convert(row.originalAmount, row.originalCurrency, CurrencyOption.XOF)
                FinanceTransaction(
                    id = "demo_tx_$idx",
                    userId = DEMO_USER_ID,
                    title = row.title,
                    amount = xofAmt,
                    originalAmount = row.originalAmount,
                    originalCurrency = row.originalCurrency.code,
                    type = row.type.name,
                    category = row.category,
                    note = row.note,
                    occurredAt = if (row.useToday) todayIso() else dateOffset(row.monthsAgo, row.day),
                    createdAt = now,
                    updatedAt = now,
                )
            }.sortedWith(
                compareByDescending<FinanceTransaction> { it.occurredAt }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
        }
    }
}

package com.example.domain

import com.example.data.model.CurrencyOption
import com.example.data.model.FinanceTransaction
import com.example.data.model.FinancialPlan
import com.example.data.model.PlanAction
import com.example.data.model.PlanPeriod
import com.example.data.model.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class PlanAlertLevel {
    OK,
    WARNING,
    EXCEEDED,
}

data class PlanStatus(
    val plan: FinancialPlan,
    val spentInActiveCurrency: Double,
    val limitInActiveCurrency: Double,
    val remainingInActiveCurrency: Double,
    val ratio: Float,
    val alertLevel: PlanAlertLevel,
    val periodKey: String,
)

data class ActionStatus(
    val action: PlanAction,
    val targetInActiveCurrency: Double,
    val isCompletedForCurrentPeriod: Boolean,
    val periodKey: String,
)

data class PlanBreachInfo(
    val plan: FinancialPlan,
    val periodKey: String,
    val projectedSpent: Double,
    val limit: Double,
    val overflowAmount: Double,
    val isStrictBlock: Boolean,
    val isExceeded: Boolean,
)

data class ExpenseControlCheck(
    val breaches: List<PlanBreachInfo>,
    val pendingRequiredActions: List<ActionStatus>,
) {
    val hasWarnings: Boolean get() = breaches.isNotEmpty()
    val hasExceeded: Boolean get() = breaches.any { it.isExceeded }
    val requiresStrictConfirmation: Boolean get() = breaches.any { it.isExceeded && it.isStrictBlock }
}

object FinancialControlEngine {
    private val isoDateFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }

    fun todayIso(): String = isoDateFormat.get()!!.format(Date())

    fun periodKeyFor(period: PlanPeriod, isoDate: String): String {
        val safeDate = if (isoDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) isoDate else todayIso()
        return when (period) {
            PlanPeriod.DAILY -> safeDate
            PlanPeriod.MONTHLY -> safeDate.substring(0, 7)
            PlanPeriod.ANNUAL -> safeDate.substring(0, 4)
            PlanPeriod.WEEKLY -> {
                val parsed = runCatching { isoDateFormat.get()!!.parse(safeDate) }.getOrNull() ?: Date()
                val cal = Calendar.getInstance(Locale.FRANCE).apply {
                    firstDayOfWeek = Calendar.MONDAY
                    minimalDaysInFirstWeek = 4
                    time = parsed
                }
                val week = cal.get(Calendar.WEEK_OF_YEAR)
                val year = cal.get(Calendar.YEAR)
                // Handle ISO week boundary in late Dec / early Jan
                val month = cal.get(Calendar.MONTH)
                val isoYear = when {
                    month == Calendar.DECEMBER && week == 1 -> year + 1
                    month == Calendar.JANUARY && week >= 52 -> year - 1
                    else -> year
                }
                String.format(Locale.US, "%04d-W%02d", isoYear, week)
            }
        }
    }

    fun periodLabelFr(period: PlanPeriod, periodKey: String): String = when (period) {
        PlanPeriod.DAILY -> "Aujourd'hui ($periodKey)"
        PlanPeriod.WEEKLY -> "Semaine ${periodKey.substringAfter("-W")} (${periodKey.substringBefore("-")})"
        PlanPeriod.MONTHLY -> "${formatMonthShortFr(periodKey)} ${periodKey.substringBefore("-")}"
        PlanPeriod.ANNUAL -> "Année $periodKey"
    }

    fun evaluatePlans(
        plans: List<FinancialPlan>,
        transactions: List<FinanceTransaction>,
        activeCurrency: CurrencyOption,
        referenceDateIso: String = todayIso(),
    ): List<PlanStatus> {
        val expenses = transactions.filter { it.parsedType == TransactionType.EXPENSE }
        return plans.map { plan ->
            val key = periodKeyFor(plan.parsedPeriod, referenceDateIso)
            val spent = expenses
                .filter { periodKeyFor(plan.parsedPeriod, it.occurredAt) == key }
                .sumOf { CurrencyConverter.transactionAmountIn(it, activeCurrency) }
            val limit = CurrencyConverter.convert(plan.spendingLimit, plan.currency, activeCurrency)
            val remaining = limit - spent
            val ratio = if (limit > 0.0) (spent / limit).toFloat() else 0f
            val alert = when {
                spent > limit + 0.005 -> PlanAlertLevel.EXCEEDED
                ratio >= 0.8f -> PlanAlertLevel.WARNING
                else -> PlanAlertLevel.OK
            }
            PlanStatus(
                plan = plan,
                spentInActiveCurrency = spent,
                limitInActiveCurrency = limit,
                remainingInActiveCurrency = remaining,
                ratio = ratio.coerceIn(0f, 1f),
                alertLevel = alert,
                periodKey = key,
            )
        }
    }

    fun evaluateActions(
        actions: List<PlanAction>,
        activeCurrency: CurrencyOption,
        referenceDateIso: String = todayIso(),
    ): List<ActionStatus> = actions.map { action ->
        val key = periodKeyFor(action.parsedPeriod, referenceDateIso)
        val completed = action.isCompleted && action.lastCompletedPeriodKey == key
        val target = CurrencyConverter.convert(action.targetAmount, action.currency, activeCurrency)
        ActionStatus(
            action = action,
            targetInActiveCurrency = target,
            isCompletedForCurrentPeriod = completed,
            periodKey = key,
        )
    }

    fun checkExpenseImpact(
        plans: List<FinancialPlan>,
        actions: List<PlanAction>,
        transactions: List<FinanceTransaction>,
        newExpenseAmount: Double,
        newExpenseCurrency: CurrencyOption,
        newExpenseDateIso: String,
        editingTxId: String?,
        activeCurrency: CurrencyOption,
    ): ExpenseControlCheck {
        val activePlans = plans.filter { it.isActive }
        val newAmountConverted = CurrencyConverter.convert(newExpenseAmount, newExpenseCurrency, activeCurrency)
        val existingExpenses = transactions.filter {
            it.parsedType == TransactionType.EXPENSE && it.id != editingTxId
        }

        val breaches = activePlans.mapNotNull { plan ->
            val targetKey = periodKeyFor(plan.parsedPeriod, newExpenseDateIso)
            val currentSpent = existingExpenses
                .filter { periodKeyFor(plan.parsedPeriod, it.occurredAt) == targetKey }
                .sumOf { CurrencyConverter.transactionAmountIn(it, activeCurrency) }
            val projected = currentSpent + newAmountConverted
            val limit = CurrencyConverter.convert(plan.spendingLimit, plan.currency, activeCurrency)
            val isExceeded = projected > limit + 0.005
            val isWarning = limit > 0.0 && projected >= limit * 0.8
            if (isExceeded || isWarning) {
                PlanBreachInfo(
                    plan = plan,
                    periodKey = targetKey,
                    projectedSpent = projected,
                    limit = limit,
                    overflowAmount = (projected - limit).coerceAtLeast(0.0),
                    isStrictBlock = plan.strictControl,
                    isExceeded = isExceeded,
                )
            } else {
                null
            }
        }.sortedByDescending { it.isExceeded }

        val pendingRequired = evaluateActions(actions, activeCurrency, newExpenseDateIso)
            .filter { it.action.isRequired && !it.isCompletedForCurrentPeriod }

        return ExpenseControlCheck(
            breaches = breaches,
            pendingRequiredActions = pendingRequired,
        )
    }
}

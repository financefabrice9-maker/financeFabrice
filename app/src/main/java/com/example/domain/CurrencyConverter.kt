package com.example.domain

import com.example.data.model.BudgetGoal
import com.example.data.model.CurrencyOption
import com.example.data.model.FinanceTransaction
import java.util.Locale
import kotlin.math.round

object CurrencyConverter {
    /**
     * Converts [amount] from [from] currency to [to] currency using XOF as the canonical anchor.
     * Exact fixed BCEAO parity is preserved between EUR and XOF (1 EUR = 655.957 XOF).
     */
    fun convert(amount: Double, from: CurrencyOption, to: CurrencyOption): Double {
        if (from == to) return amount
        val inXof = amount * from.rateToXof
        val converted = inXof / to.rateToXof
        return if (to.decimals == 0) {
            round(converted)
        } else {
            round(converted * 100.0) / 100.0
        }
    }

    /**
     * Returns the exact unrounded exchange rate from [from] to [to] (1 unit of [from] in [to]).
     */
    fun rate(from: CurrencyOption, to: CurrencyOption): Double {
        if (from == to) return 1.0
        return from.rateToXof / to.rateToXof
    }

    /**
     * Human-readable rate caption, e.g. "1 EUR = 655,96 FCFA".
     */
    fun formatRateHint(from: CurrencyOption, to: CurrencyOption): String {
        val r = rate(from, to)
        val formatted = if (r >= 100.0) {
            String.format(Locale.FRANCE, "%.2f", r)
        } else if (r >= 1.0) {
            String.format(Locale.FRANCE, "%.3f", r)
        } else {
            String.format(Locale.FRANCE, "%.5f", r)
        }
        return "1 ${from.code} = $formatted ${to.symbol}"
    }

    /**
     * Converts a transaction's amount from its stored original currency into [targetCurrency].
     * Always converts from (originalAmount, originalCurrency) to prevent rounding drift on repeated switches.
     */
    fun transactionAmountIn(tx: FinanceTransaction, targetCurrency: CurrencyOption): Double =
        convert(tx.effectiveOriginalAmount, tx.effectiveOriginalCurrency, targetCurrency)

    /**
     * Returns a copy of [tx] whose `amount` field reflects [targetCurrency], keeping `originalAmount`
     * and `originalCurrency` untouched for history display.
     */
    fun mapTransactionToCurrency(
        tx: FinanceTransaction,
        targetCurrency: CurrencyOption,
    ): FinanceTransaction {
        val converted = transactionAmountIn(tx, targetCurrency)
        return tx.copy(
            amount = converted,
            originalAmount = tx.effectiveOriginalAmount,
            originalCurrency = tx.effectiveOriginalCurrency.code,
        )
    }

    fun budgetLimitIn(goal: BudgetGoal, targetCurrency: CurrencyOption): Double =
        convert(goal.monthlyLimit, goal.currency, targetCurrency)
}

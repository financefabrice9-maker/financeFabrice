package com.example.domain

import com.example.data.model.CurrencyOption
import com.example.data.model.FinanceCategory
import com.example.data.model.FinanceTransaction
import com.example.data.model.TransactionType
import com.example.data.remote.AnalyzeResponseDto
import com.example.data.remote.AnomalyAlertDto
import com.example.data.remote.CategoryInsightDto
import com.example.data.remote.ForecastPointDto
import com.example.data.remote.MonthlyPointDto
import com.example.data.remote.TrendSummaryDto
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round
import kotlin.math.sqrt

data class TrendReport(
    val sourceLabel: String,
    val isRemotePython: Boolean,
    val summary: TrendSummaryDto,
    val monthlySeries: List<MonthlyPointDto>,
    val categoryBreakdown: List<CategoryInsightDto>,
    val forecast: List<ForecastPointDto>,
    val anomalies: List<AnomalyAlertDto>,
    val recommendations: List<String>,
)

fun AnalyzeResponseDto.toTrendReport(): TrendReport = TrendReport(
    sourceLabel = "API Python connectée ($engine)",
    isRemotePython = true,
    summary = summary,
    monthlySeries = monthlySeries,
    categoryBreakdown = categoryBreakdown,
    forecast = forecast,
    anomalies = anomalies,
    recommendations = recommendations,
)

object LocalTrendAnalyzer {
    fun analyze(
        transactions: List<FinanceTransaction>,
        monthlyBudget: Double,
        currency: CurrencyOption,
        forecastMonths: Int = 3,
    ): TrendReport {
        if (transactions.isEmpty()) {
            return TrendReport(
                sourceLabel = "Calcul local (API Python optionnelle)",
                isRemotePython = false,
                summary = TrendSummaryDto(),
                monthlySeries = emptyList(),
                categoryBreakdown = emptyList(),
                forecast = emptyList(),
                anomalies = emptyList(),
                recommendations = listOf(
                    "Ajoutez vos premières opérations pour activer l'analyse statistique et les prévisions."
                ),
            )
        }

        val monthlyIncome = mutableMapOf<String, Double>()
        val monthlyExpense = mutableMapOf<String, Double>()
        val categoryTotals = mutableMapOf<String, Double>()
        val categoryByMonth = mutableMapOf<String, MutableMap<String, Double>>()
        val expenses = mutableListOf<FinanceTransaction>()

        transactions.forEach { tx ->
            val ym = if (tx.occurredAt.length >= 7) tx.occurredAt.substring(0, 7) else "2026-01"
            if (tx.parsedType == TransactionType.INCOME) {
                monthlyIncome[ym] = (monthlyIncome[ym] ?: 0.0) + tx.amount
            } else {
                monthlyExpense[ym] = (monthlyExpense[ym] ?: 0.0) + tx.amount
                categoryTotals[tx.category] = (categoryTotals[tx.category] ?: 0.0) + tx.amount
                val monthMap = categoryByMonth.getOrPut(ym) { mutableMapOf() }
                monthMap[tx.category] = (monthMap[tx.category] ?: 0.0) + tx.amount
                expenses.add(tx)
            }
        }

        val months = (monthlyIncome.keys + monthlyExpense.keys).toSortedSet().toList()
        val series = months.map { ym ->
            val inc = round2(monthlyIncome[ym] ?: 0.0)
            val exp = round2(monthlyExpense[ym] ?: 0.0)
            val net = round2(inc - exp)
            val rate = if (inc > 0.0) round1(((inc - exp) / inc) * 100.0) else 0.0
            MonthlyPointDto(ym, inc, exp, net, rate)
        }

        val totalIncome = round2(monthlyIncome.values.sum())
        val totalExpenses = round2(monthlyExpense.values.sum())
        val netCashflow = round2(totalIncome - totalExpenses)
        val savingsRate = if (totalIncome > 0.0) round1((netCashflow / totalIncome) * 100.0) else 0.0

        val latestMonth = months.last()
        val latestExpenses = monthlyExpense[latestMonth] ?: 0.0
        val cal = Calendar.getInstance()
        val currentYm = String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        val avgDaily: Double
        val projectedEom: Double
        if (latestMonth == currentYm) {
            val elapsed = max(cal.get(Calendar.DAY_OF_MONTH), 1)
            avgDaily = latestExpenses / elapsed
            projectedEom = avgDaily * 30.0
        } else {
            avgDaily = latestExpenses / 30.0
            projectedEom = latestExpenses
        }

        val expValues = series.map { it.expenses }
        val (slope, intercept) = linearRegression(expValues)
        val slopeThreshold = CurrencyConverter.convert(25.0, CurrencyOption.EUR, currency)
        val trendDir = when {
            slope > slopeThreshold -> "UP"
            slope < -slopeThreshold -> "DOWN"
            else -> "STABLE"
        }

        val forecast = (1..forecastMonths).map { step ->
            ForecastPointDto(
                month = nextMonthKey(latestMonth, step),
                projectedExpenses = max(0.0, round2(intercept + slope * (expValues.size - 1 + step))),
            )
        }

        val prevMonth = if (months.size >= 2) months[months.size - 2] else null
        val breakdown = categoryTotals.entries
            .sortedByDescending { it.value }
            .map { (cat, amt) ->
                val share = if (totalExpenses > 0.0) round1((amt / totalExpenses) * 100.0) else 0.0
                val currAmt = categoryByMonth[latestMonth]?.get(cat) ?: 0.0
                val prevAmt = if (prevMonth != null) categoryByMonth[prevMonth]?.get(cat) ?: 0.0 else 0.0
                val mom = if (prevMonth != null && prevAmt > 0.0) {
                    round1(((currAmt - prevAmt) / prevAmt) * 100.0)
                } else {
                    0.0
                }
                val catTrend = when {
                    mom > 8.0 -> "UP"
                    mom < -8.0 -> "DOWN"
                    else -> "STABLE"
                }
                CategoryInsightDto(cat, round2(amt), share, mom, catTrend)
            }

        val anomalies = if (expenses.size >= 4) {
            val mean = expenses.map { it.amount }.average()
            val variance = expenses.map { (it.amount - mean) * (it.amount - mean) }.average()
            val stdDev = sqrt(variance)
            if (stdDev > 1.0) {
                expenses.mapNotNull { tx ->
                    val z = (tx.amount - mean) / stdDev
                    if (z >= 1.8) {
                        AnomalyAlertDto(
                            title = tx.title.ifBlank { tx.parsedCategory.labelFr },
                            category = tx.category,
                            date = tx.occurredAt,
                            amount = round2(tx.amount),
                            zScore = round2(z),
                        )
                    } else null
                }.sortedByDescending { it.zScore }.take(5)
            } else emptyList()
        } else emptyList()

        val recommendations = buildList {
            when {
                savingsRate >= 20.0 -> add(
                    "Excellent rythme d'épargne ($savingsRate %). Vous dépassez le repère classique de 20 %."
                )
                savingsRate >= 10.0 -> add(
                    "Taux d'épargne solide ($savingsRate %). Automatiser un virement en début de mois peut le consolider."
                )
                totalIncome > 0.0 -> add(
                    "Taux d'épargne limité ($savingsRate %). Alléger vos 2 principales catégories variables libérera de la marge."
                )
            }
            if (trendDir == "UP") {
                add("Tendance haussière : +${abs(slope).toInt()} ${currency.code}/mois sur vos dépenses.")
            } else if (trendDir == "DOWN") {
                add("Vos dépenses reculent de ${abs(slope).toInt()} ${currency.code}/mois. Continuez ainsi.")
            }
            if (monthlyBudget > 0.0 && projectedEom > monthlyBudget) {
                val excess = (projectedEom - monthlyBudget).toInt()
                add("Au rythme actuel, la fin du mois dépassera votre objectif de $excess ${currency.code}.")
            }
            anomalies.firstOrNull()?.let { top ->
                add("Dépense atypique repérée : « ${top.title} » (${formatMoney(top.amount, currency)}, z=${top.zScore}).")
            }
            if (isEmpty()) {
                add("Vos flux mensuels restent stables. Poursuivez votre suivi régulier.")
            }
        }

        return TrendReport(
            sourceLabel = "Calcul local (API Python optionnelle)",
            isRemotePython = false,
            summary = TrendSummaryDto(
                totalIncome = totalIncome,
                totalExpenses = totalExpenses,
                netCashflow = netCashflow,
                savingsRate = savingsRate,
                averageDailySpend = round2(avgDaily),
                projectedMonthEndSpend = round2(projectedEom),
                expenseSlopePerMonth = round2(slope),
                trendDirection = trendDir,
            ),
            monthlySeries = series,
            categoryBreakdown = breakdown,
            forecast = forecast,
            anomalies = anomalies,
            recommendations = recommendations,
        )
    }

    private fun linearRegression(values: List<Double>): Pair<Double, Double> {
        val n = values.size
        if (n < 2) return 0.0 to (values.firstOrNull() ?: 0.0)
        val meanX = (n - 1) / 2.0
        val meanY = values.average()
        var num = 0.0
        var den = 0.0
        for (i in values.indices) {
            val dx = i - meanX
            num += dx * (values[i] - meanY)
            den += dx * dx
        }
        val slope = if (den > 0.0) num / den else 0.0
        val intercept = meanY - slope * meanX
        return slope to intercept
    }

    private fun nextMonthKey(ym: String, offset: Int): String {
        val year = ym.substring(0, 4).toIntOrNull() ?: 2026
        val month = ym.substring(5, 7).toIntOrNull() ?: 1
        val total = (year * 12 + (month - 1)) + offset
        return String.format(Locale.US, "%04d-%02d", total / 12, (total % 12) + 1)
    }

    private fun round2(value: Double): Double = round(value * 100.0) / 100.0
    private fun round1(value: Double): Double = round(value * 10.0) / 10.0
}

fun formatMoney(amount: Double, currency: CurrencyOption, showSign: Boolean = false): String {
    val formatter = NumberFormat.getNumberInstance(Locale.FRANCE).apply {
        minimumFractionDigits = currency.decimals
        maximumFractionDigits = currency.decimals
    }
    val absFormatted = formatter.format(abs(amount))
    val sign = when {
        amount < -0.005 -> "−"
        showSign && amount > 0.005 -> "+"
        else -> ""
    }
    return "$sign$absFormatted ${currency.symbol}"
}

fun formatMonthShortFr(ym: String): String {
    if (ym.length < 7) return ym
    val labels = listOf("Jan", "Fév", "Mar", "Avr", "Mai", "Jun", "Jul", "Aoû", "Sep", "Oct", "Nov", "Déc")
    val m = ym.substring(5, 7).toIntOrNull() ?: 1
    return labels.getOrElse(m - 1) { ym }
}

fun exportTransactionsCsv(
    transactions: List<FinanceTransaction>,
    activeCurrency: CurrencyOption = CurrencyOption.DEFAULT,
): String {
    val header = "Date;Type;Catégorie;Libellé;Montant converti;Devise active;Montant d'origine;Devise d'origine;Note"
    val rows = transactions.map { tx ->
        val safeTitle = tx.title.replace(";", ",").replace("\n", " ")
        val safeNote = (tx.note ?: "").replace(";", ",").replace("\n", " ")
        val catLabel = com.example.data.model.formatCategoryDisplayLabel(tx.category)
        val converted = CurrencyConverter.transactionAmountIn(tx, activeCurrency)
        "${tx.occurredAt};${tx.parsedType.labelFr};$catLabel;$safeTitle;$converted;${activeCurrency.code};${tx.effectiveOriginalAmount};${tx.effectiveOriginalCurrency.code};$safeNote"
    }
    return (listOf(header) + rows).joinToString("\n")
}


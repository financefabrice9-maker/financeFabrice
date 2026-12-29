package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class HealthResponseDto(
    @param:Json(name = "status") val status: String = "",
    @param:Json(name = "service") val service: String = "",
    @param:Json(name = "version") val version: String = "",
)

@JsonClass(generateAdapter = true)
data class TransactionPayloadDto(
    @param:Json(name = "date") val date: String,
    @param:Json(name = "amount") val amount: Double,
    @param:Json(name = "type") val type: String,
    @param:Json(name = "category") val category: String,
    @param:Json(name = "title") val title: String = "",
)

@JsonClass(generateAdapter = true)
data class AnalyzeRequestDto(
    @param:Json(name = "transactions") val transactions: List<TransactionPayloadDto>,
    @param:Json(name = "monthly_budget") val monthlyBudget: Double,
    @param:Json(name = "currency_code") val currencyCode: String,
    @param:Json(name = "forecast_months") val forecastMonths: Int = 3,
)

@JsonClass(generateAdapter = true)
data class TrendSummaryDto(
    @param:Json(name = "total_income") val totalIncome: Double = 0.0,
    @param:Json(name = "total_expenses") val totalExpenses: Double = 0.0,
    @param:Json(name = "net_cashflow") val netCashflow: Double = 0.0,
    @param:Json(name = "savings_rate") val savingsRate: Double = 0.0,
    @param:Json(name = "average_daily_spend") val averageDailySpend: Double = 0.0,
    @param:Json(name = "projected_month_end_spend") val projectedMonthEndSpend: Double = 0.0,
    @param:Json(name = "expense_slope_per_month") val expenseSlopePerMonth: Double = 0.0,
    @param:Json(name = "trend_direction") val trendDirection: String = "STABLE",
)

@JsonClass(generateAdapter = true)
data class MonthlyPointDto(
    @param:Json(name = "month") val month: String,
    @param:Json(name = "income") val income: Double,
    @param:Json(name = "expenses") val expenses: Double,
    @param:Json(name = "net") val net: Double,
    @param:Json(name = "savings_rate") val savingsRate: Double,
)

@JsonClass(generateAdapter = true)
data class CategoryInsightDto(
    @param:Json(name = "category") val category: String,
    @param:Json(name = "amount") val amount: Double,
    @param:Json(name = "share_percent") val sharePercent: Double,
    @param:Json(name = "mom_change_percent") val momChangePercent: Double,
    @param:Json(name = "trend") val trend: String,
)

@JsonClass(generateAdapter = true)
data class ForecastPointDto(
    @param:Json(name = "month") val month: String,
    @param:Json(name = "projected_expenses") val projectedExpenses: Double,
)

@JsonClass(generateAdapter = true)
data class AnomalyAlertDto(
    @param:Json(name = "title") val title: String,
    @param:Json(name = "category") val category: String,
    @param:Json(name = "date") val date: String,
    @param:Json(name = "amount") val amount: Double,
    @param:Json(name = "z_score") val zScore: Double,
)

@JsonClass(generateAdapter = true)
data class AnalyzeResponseDto(
    @param:Json(name = "engine") val engine: String = "python-fastapi",
    @param:Json(name = "summary") val summary: TrendSummaryDto = TrendSummaryDto(),
    @param:Json(name = "monthly_series") val monthlySeries: List<MonthlyPointDto> = emptyList(),
    @param:Json(name = "category_breakdown") val categoryBreakdown: List<CategoryInsightDto> = emptyList(),
    @param:Json(name = "forecast") val forecast: List<ForecastPointDto> = emptyList(),
    @param:Json(name = "anomalies") val anomalies: List<AnomalyAlertDto> = emptyList(),
    @param:Json(name = "recommendations") val recommendations: List<String> = emptyList(),
)

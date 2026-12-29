package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ChartEmerald
import com.example.ui.theme.ChartGold
import com.example.ui.theme.ChartOlive
import com.example.ui.theme.ChartPlum
import com.example.ui.theme.ChartSage
import com.example.ui.theme.ChartSlate
import com.example.ui.theme.ChartTeal
import com.example.ui.theme.ChartTerracotta
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TransactionType(val labelFr: String) {
    INCOME("Revenu"),
    EXPENSE("Dépense");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class FinanceCategory(
    val labelFr: String,
    val defaultType: TransactionType,
    val chartColor: Color,
) {
    SALARY("Salaire", TransactionType.INCOME, ChartEmerald),
    FREELANCE("Freelance", TransactionType.INCOME, ChartSage),
    INVESTMENT("Placements", TransactionType.INCOME, ChartTeal),
    HOUSING("Logement", TransactionType.EXPENSE, ChartSlate),
    FOOD("Alimentation", TransactionType.EXPENSE, ChartEmerald),
    TRANSPORT("Transport", TransactionType.EXPENSE, ChartTeal),
    HEALTH("Santé", TransactionType.EXPENSE, ChartSage),
    LEISURE("Loisirs", TransactionType.EXPENSE, ChartGold),
    UTILITIES("Factures", TransactionType.EXPENSE, ChartOlive),
    SHOPPING("Achats", TransactionType.EXPENSE, ChartTerracotta),
    SAVINGS("Épargne", TransactionType.EXPENSE, ChartPlum),
    OTHER("Autre", TransactionType.EXPENSE, ChartSlate);

    companion object {
        val incomeCategories: List<FinanceCategory> =
            entries.filter { it.defaultType == TransactionType.INCOME }

        val expenseCategories: List<FinanceCategory> =
            entries.filter { it.defaultType == TransactionType.EXPENSE }

        fun fromRawOrNull(raw: String): FinanceCategory? =
            entries.firstOrNull { it.name == raw }

        fun fromRaw(raw: String): FinanceCategory =
            fromRawOrNull(raw) ?: OTHER
    }
}

enum class CustomIconKey(val key: String, val labelFr: String) {
    TAG("TAG", "Étiquette"),
    PETS("PETS", "Animaux"),
    FLIGHT("FLIGHT", "Voyage"),
    SCHOOL("SCHOOL", "Éducation"),
    FITNESS("FITNESS", "Sport"),
    COFFEE("COFFEE", "Café"),
    SUBS("SUBS", "Abonnements"),
    GIFT("GIFT", "Cadeau"),
    TOOLS("TOOLS", "Travaux");

    companion object {
        fun fromRaw(raw: String): CustomIconKey =
            entries.firstOrNull { it.key == raw } ?: TAG
    }
}

val CustomCategoryColorPalette: List<String> = listOf(
    "#0F5C45", // Emerald
    "#3E9B7B", // Sage
    "#157A8C", // Teal
    "#C9963B", // Gold
    "#C8553D", // Terracotta
    "#4F646F", // Slate
    "#7D4E7B", // Plum
    "#6F8F3D", // Olive
)

fun parseHexColor(hex: String, fallback: Color = ChartEmerald): Color =
    try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }

@Keep
@IgnoreExtraProperties
data class CustomCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val type: String = TransactionType.EXPENSE.name,
    val colorHex: String = "#0F5C45",
    val iconKey: String = CustomIconKey.TAG.key,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedType: TransactionType get() = TransactionType.fromRaw(type)
    val parsedIconKey: CustomIconKey get() = CustomIconKey.fromRaw(iconKey)
    val parsedColor: Color get() = parseHexColor(colorHex)
}

/**
 * Supported currencies anchored on Franc CFA Bénin (XOF / BCEAO).
 * Fixed BCEAO peg: 1 EUR = 655.957 XOF (and 1 XAF = 1 XOF).
 */
enum class CurrencyOption(
    val code: String,
    val symbol: String,
    val labelFr: String,
    val rateToXof: Double,
    val decimals: Int = 2,
    val quickIncrements: List<Int> = listOf(10, 25, 50, 100, 500),
) {
    XOF("XOF", "FCFA", "Franc CFA Bénin (XOF)", 1.0, decimals = 0, quickIncrements = listOf(500, 1000, 5000, 10000, 25000)),
    EUR("EUR", "€", "Euro (EUR)", 655.957, decimals = 2, quickIncrements = listOf(5, 10, 25, 50, 100)),
    USD("USD", "$", "Dollar US (USD)", 605.0, decimals = 2, quickIncrements = listOf(5, 10, 25, 50, 100)),
    XAF("XAF", "FCFA", "Franc CFA CEMAC (XAF)", 1.0, decimals = 0, quickIncrements = listOf(500, 1000, 5000, 10000, 25000)),
    GBP("GBP", "£", "Livre sterling (GBP)", 768.0, decimals = 2, quickIncrements = listOf(5, 10, 25, 50, 100)),
    CHF("CHF", "CHF", "Franc suisse (CHF)", 696.0, decimals = 2, quickIncrements = listOf(5, 10, 25, 50, 100)),
    CAD("CAD", "CA$", "Dollar canadien (CAD)", 442.0, decimals = 2, quickIncrements = listOf(10, 25, 50, 100, 250)),
    MAD("MAD", "DH", "Dirham marocain (MAD)", 60.8, decimals = 2, quickIncrements = listOf(20, 50, 100, 250, 500)),
    NGN("NGN", "₦", "Naira nigérian (NGN)", 0.39, decimals = 0, quickIncrements = listOf(1000, 5000, 10000, 25000, 50000)),
    GHS("GHS", "₵", "Cedi ghanéen (GHS)", 40.5, decimals = 2, quickIncrements = listOf(20, 50, 100, 250, 500));

    companion object {
        val DEFAULT: CurrencyOption = XOF

        fun fromCode(code: String?): CurrencyOption =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: DEFAULT
    }
}

enum class PlanPeriod(val labelFr: String, val shortFr: String, val badgeFr: String) {
    DAILY("Journalier", "Jour", "Plan du jour"),
    WEEKLY("Hebdomadaire", "Semaine", "Plan hebdo"),
    MONTHLY("Mensuel", "Mois", "Plan mensuel"),
    ANNUAL("Annuel", "Année", "Plan annuel");

    companion object {
        fun fromRaw(raw: String?): PlanPeriod =
            entries.firstOrNull { it.name == raw } ?: MONTHLY
    }
}

enum class PlanActionType(val labelFr: String) {
    SAVINGS("Épargne"),
    CONTRIBUTION("Cotisation"),
    REQUIREMENT("Exigence"),
    REPAYMENT("Remboursement"),
    INVESTMENT("Investissement");

    companion object {
        fun fromRaw(raw: String?): PlanActionType =
            entries.firstOrNull { it.name == raw } ?: REQUIREMENT
    }
}

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val originalAmount: Double? = null,
    val originalCurrency: String? = null,
    val type: String = TransactionType.EXPENSE.name,
    val category: String = FinanceCategory.OTHER.name,
    val note: String? = null,
    val occurredAt: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedType: TransactionType get() = TransactionType.fromRaw(type)
    val parsedCategory: FinanceCategory get() = FinanceCategory.fromRaw(category)
    val effectiveOriginalAmount: Double get() = originalAmount ?: amount
    val effectiveOriginalCurrency: CurrencyOption
        get() = originalCurrency?.let(CurrencyOption::fromCode) ?: CurrencyOption.DEFAULT
}

@Keep
@IgnoreExtraProperties
data class BudgetGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = FinanceCategory.FOOD.name,
    val monthlyLimit: Double = 0.0,
    val currencyCode: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedCategory: FinanceCategory get() = FinanceCategory.fromRaw(category)
    val currency: CurrencyOption
        get() = currencyCode?.let(CurrencyOption::fromCode) ?: CurrencyOption.DEFAULT
}

@Keep
@IgnoreExtraProperties
data class FinancialPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val period: String = PlanPeriod.MONTHLY.name,
    val spendingLimit: Double = 0.0,
    val currencyCode: String = CurrencyOption.DEFAULT.code,
    val strictControl: Boolean = true,
    val isActive: Boolean = true,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedPeriod: PlanPeriod get() = PlanPeriod.fromRaw(period)
    val currency: CurrencyOption get() = CurrencyOption.fromCode(currencyCode)
}

@Keep
@IgnoreExtraProperties
data class PlanAction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val actionType: String = PlanActionType.SAVINGS.name,
    val period: String = PlanPeriod.MONTHLY.name,
    val targetAmount: Double = 0.0,
    val currencyCode: String = CurrencyOption.DEFAULT.code,
    val isRequired: Boolean = true,
    val isCompleted: Boolean = false,
    val lastCompletedPeriodKey: String? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedActionType: PlanActionType get() = PlanActionType.fromRaw(actionType)
    val parsedPeriod: PlanPeriod get() = PlanPeriod.fromRaw(period)
    val currency: CurrencyOption get() = CurrencyOption.fromCode(currencyCode)
}

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val currencyCode: String = CurrencyOption.DEFAULT.code,
    val monthlyBudgetTarget: Double = 350000.0,
    val darkModeEnabled: Boolean = false,
    val pythonApiBaseUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val currency: CurrencyOption get() = CurrencyOption.fromCode(currencyCode)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun formatCategoryDisplayLabel(rawCategory: String): String =
    FinanceCategory.fromRawOrNull(rawCategory)?.labelFr ?: rawCategory

fun parseMoneyInput(raw: String): Double? {
    val normalized = raw
        .replace("\u00A0", "")
        .replace("\u202F", "")
        .replace(" ", "")
        .replace(',', '.')
        .trim()
    if (normalized.isEmpty()) return null
    return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
}


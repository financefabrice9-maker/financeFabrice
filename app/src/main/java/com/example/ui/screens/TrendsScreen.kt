package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BudgetGoal
import com.example.data.model.CurrencyOption
import com.example.data.model.CustomCategory
import com.example.data.model.FinanceTransaction
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.domain.CurrencyConverter
import com.example.domain.TrendReport
import com.example.domain.formatMoney
import com.example.ui.ApiHealthState
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.EmptyFinanceStateCard
import com.example.ui.components.TrendForecastLineChart
import com.example.ui.components.resolveCategoryMeta
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MoneyBodyStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.SavingsTeal
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TrendsScreen(
    transactionsState: UiState<List<FinanceTransaction>>,
    budgetsState: UiState<List<BudgetGoal>>,
    trendReport: TrendReport,
    apiHealth: ApiHealthState,
    isAnalyzingRemote: Boolean,
    currency: CurrencyOption,
    customCategories: List<CustomCategory> = emptyList(),
    onRefreshAnalysis: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddBudgetClick: () -> Unit,
    onDeleteBudget: (String) -> Unit,
    onAddTransactionClick: () -> Unit,
    onLoadDemoData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    val currentYm = remember { SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) }
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val budgets = (budgetsState as? UiState.Success)?.data.orEmpty()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tendances",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Analyse statistique & prévisions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onRefreshAnalysis,
                        enabled = !isAnalyzingRemote,
                        modifier = Modifier.testTag("refresh_trends_button"),
                    ) {
                        if (isAnalyzingRemote) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Actualiser l'analyse Python")
                        }
                    }
                }
            }

            // Honest Python API Status Banner
            item {
                val isConnected = trendReport.isRemotePython
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSettings)
                        .testTag("python_api_status_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isConnected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isConnected) Icons.Outlined.CheckCircle else Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = if (isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = trendReport.sourceLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = apiHealth.detailMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "Configurer",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (transactions.isEmpty()) {
                item {
                    EmptyFinanceStateCard(
                        title = "Données insuffisantes",
                        subtitle = "Ajoutez des opérations ou chargez un jeu d'essai pour calculer vos courbes de tendance et anomalies.",
                        primaryButtonLabel = "Ajouter une opération",
                        onPrimaryClick = onAddTransactionClick,
                        secondaryButtonLabel = "Charger un jeu d'essai",
                        onSecondaryClick = onLoadDemoData,
                    )
                }
            } else {
                // KPI Summary 2x2 Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile(
                                label = "Taux d'épargne",
                                value = "${String.format(Locale.FRANCE, "%.1f", trendReport.summary.savingsRate)} %",
                                accent = if (trendReport.summary.savingsRate >= 15.0) IncomeGreen else WarningAmber,
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                label = "Dépense / jour",
                                value = formatMoney(trendReport.summary.averageDailySpend, currency),
                                accent = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile(
                                label = "Projection fin de mois",
                                value = formatMoney(trendReport.summary.projectedMonthEndSpend, currency),
                                accent = SavingsTeal,
                                modifier = Modifier.weight(1f),
                            )
                            val slope = trendReport.summary.expenseSlopePerMonth
                            MetricTile(
                                label = "Pente mensuelle",
                                value = formatMoney(slope, currency, showSign = true),
                                accent = if (slope > 25.0) ExpenseTerracotta else IncomeGreen,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Forecast Line Chart Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Trajectoire des dépenses",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "Régression linéaire & prévision 3 mois",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            TrendForecastLineChart(
                                monthlySeries = trendReport.monthlySeries,
                                forecast = trendReport.forecast,
                            )
                        }
                    }
                }

                // Category Breakdown Donut Card
                if (trendReport.categoryBreakdown.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "Répartition par catégorie",
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    text = "Appuyez sur une catégorie pour l'isoler",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                CategoryDonutChart(
                                    categories = trendReport.categoryBreakdown,
                                    totalExpenses = trendReport.summary.totalExpenses,
                                    currency = currency,
                                    selectedCategory = selectedCategory,
                                    customCategories = customCategories,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    trendReport.categoryBreakdown.forEach { item ->
                                        val meta = resolveCategoryMeta(item.category, customCategories)
                                        val isSelected = selectedCategory == item.category
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedCategory = if (isSelected) null else item.category
                                                },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) {
                                                meta.color.copy(alpha = 0.14f)
                                            } else {
                                                MaterialTheme.colorScheme.background
                                            },
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .background(meta.color, CircleShape),
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = meta.label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (item.momChangePercent != 0.0) {
                                                    val sign = if (item.momChangePercent > 0) "+" else ""
                                                    Text(
                                                        text = "$sign${item.momChangePercent.toInt()} %",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (item.momChangePercent > 0) ExpenseTerracotta else IncomeGreen,
                                                        modifier = Modifier.padding(end = 10.dp),
                                                    )
                                                }
                                                Text(
                                                    text = formatMoney(item.amount, currency),
                                                    style = MoneyBodyStyle,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Recommendations Card
                if (trendReport.recommendations.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lightbulb,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Points clés & conseils",
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                }
                                trendReport.recommendations.forEach { tip ->
                                    Text(
                                        text = "• $tip",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Anomaly Alerts Card
                if (trendReport.anomalies.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = ExpenseTerracotta,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Dépenses atypiques détectées",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                                trendReport.anomalies.forEach { anomaly ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = anomaly.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                            )
                                            Text(
                                                text = "${anomaly.date} • écart z = ${anomaly.zScore}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                                            )
                                        }
                                        Text(
                                            text = formatMoney(anomaly.amount, currency),
                                            style = MoneyBodyStyle,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Monthly Category Budgets Section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Plafonds mensuels",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            TextButton(
                                onClick = onAddBudgetClick,
                                modifier = Modifier.testTag("add_budget_button"),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Plafond")
                            }
                        }
                        if (budgets.isEmpty()) {
                            Text(
                                text = "Définissez un plafond par catégorie pour suivre vos écarts en temps réel ce mois-ci.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            budgets.forEach { goal ->
                                val spent = transactions.filter {
                                    it.parsedType == TransactionType.EXPENSE &&
                                        it.category == goal.category &&
                                        it.occurredAt.startsWith(currentYm)
                                }.sumOf { it.amount }
                                val limit = CurrencyConverter.budgetLimitIn(goal, currency)
                                val ratio = if (limit > 0.0) {
                                    (spent / limit).toFloat().coerceIn(0f, 1f)
                                } else 0f
                                val over = spent > limit
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = goal.parsedCategory.labelFr,
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "${formatMoney(spent, currency)} / ${formatMoney(limit, currency)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (over) ExpenseTerracotta else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        IconButton(
                                            onClick = { onDeleteBudget(goal.id) },
                                            modifier = Modifier.testTag("delete_budget_${goal.category.lowercase()}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Supprimer le plafond ${goal.parsedCategory.labelFr}",
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ratio)
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(
                                                    if (over) ExpenseTerracotta else goal.parsedCategory.chartColor,
                                                ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MoneyMediumStyle,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyOption
import com.example.data.model.CustomCategory
import com.example.data.model.FinanceTransaction
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.domain.TrendReport
import com.example.domain.formatMoney
import com.example.ui.components.CashflowBarChart
import com.example.ui.components.EmptyFinanceStateCard
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MoneyBodyStyle
import com.example.ui.theme.MoneyDisplayStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.PinePrimary
import com.example.ui.theme.PinePrimaryDark
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.WarningAmber
import com.example.domain.ActionStatus
import com.example.domain.PlanAlertLevel
import com.example.domain.PlanStatus
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.WarningAmber

@Composable
fun HomeOverviewScreen(
    transactionsState: UiState<List<FinanceTransaction>>,
    trendReport: TrendReport,
    currency: CurrencyOption,
    monthlyBudgetTarget: Double,
    userFirstName: String,
    customCategories: List<CustomCategory> = emptyList(),
    planStatuses: List<PlanStatus> = emptyList(),
    actionStatuses: List<ActionStatus> = emptyList(),
    isDemoMode: Boolean = false,
    onAddTransactionClick: () -> Unit,
    onEditTransaction: (FinanceTransaction) -> Unit,
    onOpenTrends: () -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenPlanning: () -> Unit = {},
    onLoadDemoData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentYm = remember { SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        when (transactionsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = transactionsState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            is UiState.Success -> {
                val transactions = transactionsState.data
                val monthIncome = remember(transactions, currentYm) {
                    transactions.filter { it.occurredAt.startsWith(currentYm) && it.parsedType == TransactionType.INCOME }
                        .sumOf { it.amount }
                }
                val monthExpenses = remember(transactions, currentYm) {
                    transactions.filter { it.occurredAt.startsWith(currentYm) && it.parsedType == TransactionType.EXPENSE }
                        .sumOf { it.amount }
                }
                val totalBalance = remember(transactions) {
                    transactions.sumOf {
                        if (it.parsedType == TransactionType.INCOME) it.amount else -it.amount
                    }
                }
                val recent = remember(transactions) { transactions.take(5) }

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
                            Column {
                                Text(
                                    text = "Bonjour $userFirstName",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Vue d'ensemble",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            if (isDemoMode) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    modifier = Modifier.testTag("demo_mode_badge"),
                                ) {
                                    Text(
                                        text = "Mode test local",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Editorial Emerald Hero Balance Card
                    item {
                        BalanceHeroCard(
                            totalBalance = totalBalance,
                            monthIncome = monthIncome,
                            monthExpenses = monthExpenses,
                            savingsRate = trendReport.summary.savingsRate,
                            budgetTarget = monthlyBudgetTarget,
                            currency = currency,
                        )
                    }

                    // Active Financial Control & Required Actions Summary
                    if (planStatuses.isNotEmpty() || actionStatuses.isNotEmpty()) {
                        item {
                            val exceeded = planStatuses.count { it.alertLevel == PlanAlertLevel.EXCEEDED }
                            val warned = planStatuses.count { it.alertLevel == PlanAlertLevel.WARNING }
                            val pendingReq = actionStatuses.count {
                                it.action.isRequired && !it.isCompletedForCurrentPeriod
                            }
                            val accent = when {
                                exceeded > 0 -> ExpenseTerracotta
                                warned > 0 || pendingReq > 0 -> WarningAmber
                                else -> IncomeGreen
                            }
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_planning_summary_card"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(accent.copy(alpha = 0.14f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (exceeded > 0 || warned > 0) Icons.Outlined.WarningAmber else Icons.Outlined.GppGood,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = when {
                                                exceeded > 0 -> "$exceeded plafond(s) dépassé(s)"
                                                warned > 0 -> "$warned plafond(s) proche(s) de la limite"
                                                else -> "Contrôle budgétaire maîtrisé"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = if (pendingReq > 0) {
                                                "$pendingReq action(s) exigée(s) en attente"
                                            } else {
                                                "Toutes les exigences du plan sont validées"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    TextButton(
                                        onClick = onOpenPlanning,
                                        modifier = Modifier.testTag("home_open_planning_button"),
                                    ) {
                                        Text("Plan")
                                    }
                                }
                            }
                        }
                    }

                    if (transactions.isEmpty()) {
                        item {
                            EmptyFinanceStateCard(
                                title = "Commencez votre suivi financier",
                                subtitle = "Ajoutez vos revenus et dépenses pour visualiser vos graphiques mensuels et activer l'analyse des tendances.",
                                primaryButtonLabel = "Ajouter une opération",
                                onPrimaryClick = onAddTransactionClick,
                                secondaryButtonLabel = "Charger un jeu d'essai",
                                onSecondaryClick = onLoadDemoData,
                            )
                        }
                    } else {
                        // Quick Actions Row
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = onAddTransactionClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("home_add_tx_button"),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ajouter")
                                }
                                FilledTonalButton(
                                    onClick = onOpenTrends,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("home_open_trends_button"),
                                ) {
                                    Icon(Icons.Outlined.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tendances")
                                }
                            }
                        }

                        // Cashflow Bar Chart Card
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(
                                                text = "Flux mensuels",
                                                style = MaterialTheme.typography.titleLarge,
                                            )
                                            Text(
                                                text = "Revenus vs dépenses",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.AutoGraph,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (trendReport.isRemotePython) "API Python" else "Local",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    CashflowBarChart(monthlySeries = trendReport.monthlySeries)
                                }
                            }
                        }

                        // Recent Operations Header
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Dernières opérations",
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                TextButton(
                                    onClick = onOpenTransactions,
                                    modifier = Modifier.testTag("home_see_all_tx_button"),
                                ) {
                                    Text("Tout voir")
                                }
                            }
                        }

                        items(recent, key = { it.id }) { tx ->
                            TransactionRowCard(
                                transaction = tx,
                                currency = currency,
                                customCategories = customCategories,
                                onClick = { onEditTransaction(tx) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceHeroCard(
    totalBalance: Double,
    monthIncome: Double,
    monthExpenses: Double,
    savingsRate: Double,
    budgetTarget: Double,
    currency: CurrencyOption,
) {
    val budgetRatio = if (budgetTarget > 0.0) (monthExpenses / budgetTarget).toFloat().coerceIn(0f, 1f) else 0f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(PinePrimaryDark, PinePrimary, Color(0xFF177A5C))
                )
            )
            .padding(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Solde global net",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.78f),
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = "Épargne ${String.format(Locale.FRANCE, "%.1f", savingsRate)} %",
                        style = MaterialTheme.typography.labelSmall,
                        color = MintAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = formatMoney(totalBalance, currency, showSign = totalBalance < 0),
                style = MoneyDisplayStyle,
                color = Color.White,
                maxLines = 1,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeroFlowPill(
                    label = "Revenus du mois",
                    amount = formatMoney(monthIncome, currency),
                    isIncome = true,
                    modifier = Modifier.weight(1f),
                )
                HeroFlowPill(
                    label = "Dépenses du mois",
                    amount = formatMoney(monthExpenses, currency),
                    isIncome = false,
                    modifier = Modifier.weight(1f),
                )
            }

            if (budgetTarget > 0.0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Budget mensuel utilisé",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f),
                        )
                        Text(
                            text = "${(budgetRatio * 100).toInt()} % de ${formatMoney(budgetTarget, currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.18f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(budgetRatio)
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (monthExpenses > budgetTarget) Color(0xFFFF8A65) else MintAccent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroFlowPill(
    label: String,
    amount: String,
    isIncome: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.11f),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        if (isIncome) MintAccent.copy(alpha = 0.22f) else Color(0xFFFF8A65).copy(alpha = 0.22f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                    contentDescription = null,
                    tint = if (isIncome) MintAccent else Color(0xFFFFAB91),
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                )
                Text(
                    text = amount,
                    style = if (amount.length > 11) MoneyBodyStyle else MoneyMediumStyle.copy(fontSize = MoneyBodyStyle.fontSize),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

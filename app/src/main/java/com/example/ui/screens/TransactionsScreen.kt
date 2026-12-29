package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyOption
import com.example.data.model.CustomCategory
import com.example.data.model.FinanceCategory
import com.example.data.model.FinanceTransaction
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.data.model.formatCategoryDisplayLabel
import com.example.domain.formatMoney
import com.example.ui.components.EmptyFinanceStateCard
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MoneyBodyStyle

@Composable
fun TransactionsScreen(
    transactionsState: UiState<List<FinanceTransaction>>,
    currency: CurrencyOption,
    customCategories: List<CustomCategory> = emptyList(),
    onAddTransactionClick: () -> Unit,
    onEditTransaction: (FinanceTransaction) -> Unit,
    onLoadDemoData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var selectedCategoryKey by remember { mutableStateOf<String?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        when (transactionsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(transactionsState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val all = transactionsState.data
                val filtered = remember(all, searchQuery, selectedTypeFilter, selectedCategoryKey) {
                    val q = searchQuery.trim().lowercase()
                    all.filter { tx ->
                        val matchesType = selectedTypeFilter == null || tx.parsedType == selectedTypeFilter
                        val matchesCat = selectedCategoryKey == null || tx.category.equals(selectedCategoryKey, ignoreCase = true)
                        val label = formatCategoryDisplayLabel(tx.category).lowercase()
                        val matchesQuery = q.isEmpty() ||
                            tx.title.lowercase().contains(q) ||
                            label.contains(q) ||
                            (tx.originalCurrency?.lowercase()?.contains(q) == true) ||
                            (tx.note?.lowercase()?.contains(q) == true)
                        matchesType && matchesCat && matchesQuery
                    }
                }
                val filteredIncome = remember(filtered) {
                    filtered.filter { it.parsedType == TransactionType.INCOME }.sumOf { it.amount }
                }
                val filteredExpense = remember(filtered) {
                    filtered.filter { it.parsedType == TransactionType.EXPENSE }.sumOf { it.amount }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text(
                            text = "Opérations",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    if (all.isEmpty()) {
                        item {
                            EmptyFinanceStateCard(
                                title = "Aucune opération enregistrée",
                                subtitle = "Saisissez vos premières dépenses et recettes pour alimenter votre historique et vos graphiques.",
                                primaryButtonLabel = "Ajouter une opération",
                                onPrimaryClick = onAddTransactionClick,
                                secondaryButtonLabel = "Charger un jeu d'essai",
                                onSecondaryClick = onLoadDemoData,
                            )
                        }
                    } else {
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Rechercher un libellé, une catégorie...") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Outlined.Close, contentDescription = "Effacer la recherche")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tx_search_input"),
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = selectedTypeFilter == null && selectedCategoryKey == null,
                                    onClick = {
                                        selectedTypeFilter = null
                                        selectedCategoryKey = null
                                    },
                                    label = { Text("Tout") },
                                    modifier = Modifier.testTag("filter_all"),
                                )
                                FilterChip(
                                    selected = selectedTypeFilter == TransactionType.INCOME,
                                    onClick = {
                                        selectedTypeFilter =
                                            if (selectedTypeFilter == TransactionType.INCOME) null else TransactionType.INCOME
                                    },
                                    label = { Text("Revenus") },
                                    modifier = Modifier.testTag("filter_income"),
                                )
                                FilterChip(
                                    selected = selectedTypeFilter == TransactionType.EXPENSE,
                                    onClick = {
                                        selectedTypeFilter =
                                            if (selectedTypeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                                    },
                                    label = { Text("Dépenses") },
                                    modifier = Modifier.testTag("filter_expense"),
                                )
                                customCategories.forEach { custom ->
                                    FilterChip(
                                        selected = selectedCategoryKey == custom.name,
                                        onClick = {
                                            selectedCategoryKey = if (selectedCategoryKey == custom.name) null else custom.name
                                        },
                                        label = { Text(custom.name) },
                                    )
                                }
                                FinanceCategory.expenseCategories.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategoryKey == cat.name,
                                        onClick = {
                                            selectedCategoryKey = if (selectedCategoryKey == cat.name) null else cat.name
                                        },
                                        label = { Text(cat.labelFr) },
                                    )
                                }
                            }
                        }

                        // Filtered Summary Strip
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column {
                                        Text(
                                            text = "${filtered.size} opération(s)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = formatMoney(filteredIncome, currency, showSign = true),
                                            style = MoneyBodyStyle,
                                            color = IncomeGreen,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Total dépenses",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = formatMoney(-filteredExpense, currency),
                                            style = MoneyBodyStyle,
                                            color = ExpenseTerracotta,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }

                        if (filtered.isEmpty()) {
                            item {
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Aucun résultat ne correspond à vos filtres.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { tx ->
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
}

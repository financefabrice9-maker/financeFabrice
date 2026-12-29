package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CurrencyOption
import com.example.data.model.CustomCategory
import com.example.data.model.CustomIconKey
import com.example.data.model.FinanceCategory
import com.example.data.model.FinanceTransaction
import com.example.data.model.TransactionType
import com.example.data.model.parseMoneyInput
import com.example.domain.formatMoney
import com.example.ui.theme.ChartSlate
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MoneyBodyStyle
import java.util.Locale

data class ResolvedCategoryMeta(
    val label: String,
    val color: androidx.compose.ui.graphics.Color,
    val icon: ImageVector,
)

fun customIconForKey(key: CustomIconKey): ImageVector = when (key) {
    CustomIconKey.TAG -> Icons.Outlined.Label
    CustomIconKey.PETS -> Icons.Outlined.Pets
    CustomIconKey.FLIGHT -> Icons.Outlined.Flight
    CustomIconKey.SCHOOL -> Icons.Outlined.School
    CustomIconKey.FITNESS -> Icons.Outlined.FitnessCenter
    CustomIconKey.COFFEE -> Icons.Outlined.Coffee
    CustomIconKey.SUBS -> Icons.Outlined.Subscriptions
    CustomIconKey.GIFT -> Icons.Outlined.CardGiftcard
    CustomIconKey.TOOLS -> Icons.Outlined.Build
}

fun categoryIcon(category: FinanceCategory): ImageVector = when (category) {
    FinanceCategory.SALARY -> Icons.Outlined.AccountBalance
    FinanceCategory.FREELANCE -> Icons.Outlined.WorkOutline
    FinanceCategory.INVESTMENT -> Icons.Outlined.TrendingUp
    FinanceCategory.HOUSING -> Icons.Outlined.Home
    FinanceCategory.FOOD -> Icons.Outlined.Restaurant
    FinanceCategory.TRANSPORT -> Icons.Outlined.DirectionsCar
    FinanceCategory.HEALTH -> Icons.Outlined.FavoriteBorder
    FinanceCategory.LEISURE -> Icons.Outlined.TheaterComedy
    FinanceCategory.UTILITIES -> Icons.Outlined.Bolt
    FinanceCategory.SHOPPING -> Icons.Outlined.ShoppingBag
    FinanceCategory.SAVINGS -> Icons.Outlined.Savings
    FinanceCategory.OTHER -> Icons.Outlined.Category
}

fun resolveCategoryMeta(
    rawCategory: String,
    customCategories: List<CustomCategory>,
): ResolvedCategoryMeta {
    val builtIn = FinanceCategory.fromRawOrNull(rawCategory)
    if (builtIn != null) {
        return ResolvedCategoryMeta(
            label = builtIn.labelFr,
            color = builtIn.chartColor,
            icon = categoryIcon(builtIn),
        )
    }
    val custom = customCategories.firstOrNull { it.name.equals(rawCategory, ignoreCase = true) }
    if (custom != null) {
        return ResolvedCategoryMeta(
            label = custom.name,
            color = custom.parsedColor,
            icon = customIconForKey(custom.parsedIconKey),
        )
    }
    return ResolvedCategoryMeta(
        label = rawCategory.ifBlank { FinanceCategory.OTHER.labelFr },
        color = ChartSlate,
        icon = Icons.Outlined.Label,
    )
}

@Composable
fun TransactionRowCard(
    transaction: FinanceTransaction,
    currency: CurrencyOption,
    customCategories: List<CustomCategory> = emptyList(),
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val meta = remember(transaction.category, customCategories) {
        resolveCategoryMeta(transaction.category, customCategories)
    }
    val isIncome = transaction.parsedType == TransactionType.INCOME
    val amountColor = if (isIncome) IncomeGreen else ExpenseTerracotta
    val signedAmount = if (isIncome) transaction.amount else -transaction.amount

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("transaction_item_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(meta.color.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = meta.icon,
                    contentDescription = meta.label,
                    tint = meta.color,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${meta.label} • ${transaction.occurredAt}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val origCode = transaction.originalCurrency
                if (!origCode.isNullOrBlank() && !origCode.equals(currency.code, ignoreCase = true)) {
                    val origCurr = transaction.effectiveOriginalCurrency
                    Text(
                        text = "Saisi : ${formatMoney(transaction.effectiveOriginalAmount, origCurr)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = formatMoney(signedAmount, currency, showSign = true),
                style = MoneyBodyStyle,
                color = amountColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun EmptyFinanceStateCard(
    title: String,
    subtitle: String,
    primaryButtonLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryButtonLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_finance_1798464667859)
    } else {
        null
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AsyncImage(
                model = R.drawable.img_empty_finance_1798464667859,
                contentDescription = "Illustration de suivi financier vide",
                placeholder = previewPainter,
                error = previewPainter,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onPrimaryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_state_primary_button"),
            ) {
                Text(primaryButtonLabel)
            }
            if (secondaryButtonLabel != null && onSecondaryClick != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onSecondaryClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("empty_state_secondary_button"),
                ) {
                    Text(secondaryButtonLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetEditorSheet(
    currency: CurrencyOption,
    initialCategory: FinanceCategory = FinanceCategory.FOOD,
    initialLimit: Double? = null,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (FinanceCategory, Double) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember { mutableStateOf(initialCategory) }
    var limitText by remember { mutableStateOf(initialLimit?.let { "%.0f".format(Locale.US, it) } ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Définir un plafond mensuel",
                style = MaterialTheme.typography.headlineSmall,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FinanceCategory.expenseCategories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.labelFr) },
                    )
                }
            }
            OutlinedTextField(
                value = limitText,
                onValueChange = { limitText = it.replace("\u00A0", "").replace("\u202F", "").replace(" ", "").replace(',', '.') },
                label = { Text("Limite mensuelle (${currency.symbol})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("budget_limit_input"),
            )
            errorMsg?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    val value = parseMoneyInput(limitText)
                    if (value == null || value <= 0.0) {
                        errorMsg = "Saisissez un montant strictement positif."
                    } else {
                        errorMsg = null
                        onSave(category, value)
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_budget_button"),
            ) {
                Text("Enregistrer le plafond")
            }
        }
    }
}

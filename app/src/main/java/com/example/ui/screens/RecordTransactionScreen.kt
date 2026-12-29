package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyOption
import com.example.data.model.CustomCategory
import com.example.data.model.CustomCategoryColorPalette
import com.example.data.model.CustomIconKey
import com.example.data.model.FinanceCategory
import com.example.data.model.FinanceTransaction
import com.example.data.model.FinancialPlan
import com.example.data.model.PlanAction
import com.example.data.model.TransactionType
import com.example.data.model.parseHexColor
import com.example.data.model.parseMoneyInput
import com.example.domain.CurrencyConverter
import com.example.domain.ExpenseControlCheck
import com.example.domain.FinancialControlEngine
import com.example.domain.formatMoney
import com.example.ui.components.categoryIcon
import com.example.ui.components.customIconForKey
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MoneyDisplayStyle
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordTransactionScreen(
    editing: FinanceTransaction?,
    customCategories: List<CustomCategory>,
    activeCurrency: CurrencyOption,
    plans: List<FinancialPlan> = emptyList(),
    planActions: List<PlanAction> = emptyList(),
    existingTransactions: List<FinanceTransaction> = emptyList(),
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onSave: (
        title: String,
        originalAmount: Double,
        originalCurrency: CurrencyOption,
        type: TransactionType,
        categoryKey: String,
        occurredAt: String,
        note: String?,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
    onCreateCustomCategory: (
        name: String,
        type: TransactionType,
        colorHex: String,
        iconKey: CustomIconKey,
        onCreated: (String) -> Unit,
    ) -> Unit,
    onDeleteCustomCategory: (categoryId: String, categoryName: String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val today = remember { dateFormatter.format(Calendar.getInstance().time) }
    val yesterday = remember {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -1) }
        dateFormatter.format(cal.time)
    }

    var type by remember(editing) { mutableStateOf(editing?.parsedType ?: TransactionType.EXPENSE) }
    var entryCurrency by remember(editing, activeCurrency) {
        mutableStateOf(editing?.effectiveOriginalCurrency ?: activeCurrency)
    }
    var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
    var amountText by remember(editing) {
        mutableStateOf(
            editing?.effectiveOriginalAmount?.let {
                val curr = editing.effectiveOriginalCurrency
                if (curr.decimals == 0) "%.0f".format(Locale.US, it) else "%.2f".format(Locale.US, it)
            } ?: ""
        )
    }
    var dateText by remember(editing) {
        mutableStateOf(editing?.occurredAt?.ifBlank { today } ?: today)
    }
    var noteText by remember(editing) { mutableStateOf(editing?.note ?: "") }
    var selectedCategoryKey by remember(editing) {
        mutableStateOf(
            editing?.category ?: FinanceCategory.expenseCategories.first().name
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var invalidField by remember { mutableStateOf<String?>(null) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var strictBlockCheck by remember { mutableStateOf<ExpenseControlCheck?>(null) }

    val parsedAmount = parseMoneyInput(amountText) ?: 0.0
    val convertedPreview = remember(parsedAmount, entryCurrency, activeCurrency) {
        CurrencyConverter.convert(parsedAmount, entryCurrency, activeCurrency)
    }

    val liveControlCheck = remember(
        type, parsedAmount, entryCurrency, dateText, plans, planActions, existingTransactions, activeCurrency, editing
    ) {
        if (type == TransactionType.EXPENSE && parsedAmount > 0.0 && plans.isNotEmpty()) {
            FinancialControlEngine.checkExpenseImpact(
                plans = plans,
                actions = planActions,
                transactions = existingTransactions,
                newExpenseAmount = parsedAmount,
                newExpenseCurrency = entryCurrency,
                newExpenseDateIso = dateText.trim(),
                editingTxId = editing?.id,
                activeCurrency = activeCurrency,
            )
        } else {
            null
        }
    }

    val builtInForType = remember(type) {
        if (type == TransactionType.INCOME) {
            FinanceCategory.incomeCategories
        } else {
            FinanceCategory.expenseCategories
        }
    }
    val customForType = remember(customCategories, type) {
        customCategories.filter { it.parsedType == type }
    }

    val accentColor = if (type == TransactionType.INCOME) IncomeGreen else ExpenseTerracotta

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("record_tx_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Retour",
                        )
                    }
                },
                title = {
                    Text(
                        text = if (editing == null) "Enregistrer une opération" else "Modifier l'opération",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    if (editing != null && onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_transaction_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Supprimer l'opération",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    validationError?.let { msg ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                                .testTag("tx_validation_error"),
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val amount = parseMoneyInput(amountText)
                            when {
                                amount == null || amount <= 0.0 -> {
                                    invalidField = "amount"
                                    validationError = "Veuillez saisir un montant strictement positif."
                                }
                                title.trim().isEmpty() -> {
                                    invalidField = "title"
                                    validationError = "Veuillez saisir un libellé."
                                }
                                selectedCategoryKey.isBlank() -> {
                                    invalidField = "category"
                                    validationError = "Veuillez sélectionner une catégorie."
                                }
                                !Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateText.trim()) -> {
                                    invalidField = "date"
                                    validationError = "Format de date attendu : aaaa-MM-jj."
                                }
                                else -> {
                                    invalidField = null
                                    validationError = null
                                    if (liveControlCheck != null && liveControlCheck.requiresStrictConfirmation) {
                                        strictBlockCheck = liveControlCheck
                                    } else {
                                        onSave(
                                            title.trim(),
                                            amount,
                                            entryCurrency,
                                            type,
                                            selectedCategoryKey,
                                            dateText.trim(),
                                            noteText.trim().takeIf { it.isNotEmpty() },
                                        )
                                    }
                                }
                            }
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .height(52.dp)
                            .testTag("save_transaction_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Enregistrement...",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        } else {
                            Text(
                                text = when {
                                    editing != null -> "Mettre à jour l'opération"
                                    type == TransactionType.INCOME -> "Enregistrer le revenu"
                                    else -> "Enregistrer la dépense"
                                },
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Revenu / Dépense toggle
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TransactionType.entries.forEachIndexed { index, item ->
                        SegmentedButton(
                            selected = type == item,
                            onClick = {
                                type = item
                                val builtIns = if (item == TransactionType.INCOME) {
                                    FinanceCategory.incomeCategories.map { it.name }
                                } else {
                                    FinanceCategory.expenseCategories.map { it.name }
                                }
                                val customs = customCategories.filter { it.parsedType == item }.map { it.name }
                                if (selectedCategoryKey !in builtIns && selectedCategoryKey !in customs) {
                                    selectedCategoryKey = builtIns.first()
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index, TransactionType.entries.size),
                            modifier = Modifier.testTag("tx_type_${item.name.lowercase()}"),
                        ) {
                            Text(item.labelFr, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Prominent Monetary Amount Card with Currency Picker & Live Conversion
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (type == TransactionType.INCOME) "Montant encaissé" else "Montant dépensé",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { raw ->
                                val clean = raw
                                    .replace("\u00A0", "")
                                    .replace("\u202F", "")
                                    .replace(" ", "")
                                    .replace(',', '.')
                                if (clean.matches(Regex("^\\d{0,10}(\\.\\d{0,2})?$"))) {
                                    amountText = clean
                                    if (invalidField == "amount") {
                                        invalidField = null
                                        validationError = null
                                    }
                                }
                            },
                            isError = invalidField == "amount",
                            supportingText = if (invalidField == "amount") {
                                { Text("Saisissez un montant supérieur à 0.") }
                            } else null,
                            textStyle = MoneyDisplayStyle.copy(color = accentColor),
                            placeholder = {
                                Text(
                                    if (entryCurrency.decimals == 0) "0" else "0.00",
                                    style = MoneyDisplayStyle,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                            },
                            suffix = {
                                Text(
                                    text = entryCurrency.symbol,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_amount_input"),
                        )

                        // Currency picker for this entry
                        Text(
                            text = "Devise d'ajout (mémorisée dans l'historique)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CurrencyOption.entries.forEach { option ->
                                FilterChip(
                                    selected = entryCurrency == option,
                                    onClick = { entryCurrency = option },
                                    label = { Text("${option.code} (${option.symbol})") },
                                    modifier = Modifier.testTag("entry_currency_${option.code.lowercase()}"),
                                )
                            }
                        }

                        // Live conversion badge when entry currency != active currency
                        if (entryCurrency != activeCurrency) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("live_conversion_banner"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CurrencyExchange,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column {
                                        Text(
                                            text = if (parsedAmount > 0.0) {
                                                "Converti : ≈ ${formatMoney(convertedPreview, activeCurrency)}"
                                            } else {
                                                "Conversion auto vers ${activeCurrency.code}"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                        Text(
                                            text = CurrencyConverter.formatRateHint(entryCurrency, activeCurrency),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                        )
                                    }
                                }
                            }
                        }

                        // Quick increment chips tailored to chosen currency
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            entryCurrency.quickIncrements.forEach { delta ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val current = parseMoneyInput(amountText) ?: 0.0
                                        val next = current + delta
                                        amountText = if (entryCurrency.decimals == 0) {
                                            "%.0f".format(Locale.US, next)
                                        } else {
                                            "%.2f".format(Locale.US, next)
                                        }
                                        if (invalidField == "amount") {
                                            invalidField = null
                                            validationError = null
                                        }
                                    },
                                    label = { Text("+$delta ${entryCurrency.symbol}") },
                                )
                            }
                        }
                    }
                }

                // Live Financial Control Warning Banner (when expense approaches/exceeds plan limit)
                if (liveControlCheck != null && liveControlCheck.hasWarnings) {
                    val isOver = liveControlCheck.hasExceeded
                    val bannerColor = if (isOver) ExpenseTerracotta else WarningAmber
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("expense_control_banner"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = bannerColor.copy(alpha = 0.12f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = bannerColor,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = if (isOver) "Plafond de planification dépassé" else "Approche du plafond",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = bannerColor,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            liveControlCheck.breaches.forEach { breach ->
                                val detail = if (breach.isExceeded) {
                                    "• ${breach.plan.title} (${breach.plan.parsedPeriod.shortFr}) : ${formatMoney(breach.projectedSpent, activeCurrency)} / ${formatMoney(breach.limit, activeCurrency)} (+${formatMoney(breach.overflowAmount, activeCurrency)})"
                                } else {
                                    "• ${breach.plan.title} (${breach.plan.parsedPeriod.shortFr}) : ${formatMoney(breach.projectedSpent, activeCurrency)} / ${formatMoney(breach.limit, activeCurrency)}"
                                }
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // Title & Date Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                if (it.length <= 80) {
                                    title = it
                                    if (invalidField == "title") {
                                        invalidField = null
                                        validationError = null
                                    }
                                }
                            },
                            isError = invalidField == "title",
                            supportingText = if (invalidField == "title") {
                                { Text("Ce champ est requis.") }
                            } else null,
                            label = { Text("Libellé") },
                            placeholder = {
                                Text(
                                    if (type == TransactionType.INCOME) "Ex. Salaire, Vente..." else "Ex. Courses, Tontine..."
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_title_input"),
                        )

                        OutlinedTextField(
                            value = dateText,
                            onValueChange = {
                                if (it.length <= 10) {
                                    dateText = it
                                    if (invalidField == "date") {
                                        invalidField = null
                                        validationError = null
                                    }
                                }
                            },
                            isError = invalidField == "date",
                            supportingText = if (invalidField == "date") {
                                { Text("Utilisez le format aaaa-MM-jj.") }
                            } else null,
                            label = { Text("Date (aaaa-MM-jj)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_date_input"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = dateText == today,
                                onClick = { dateText = today },
                                label = { Text("Aujourd'hui") },
                            )
                            FilterChip(
                                selected = dateText == yesterday,
                                onClick = { dateText = yesterday },
                                label = { Text("Hier") },
                            )
                        }
                    }
                }

                // Categories Section (Custom + Built-in + Creator button)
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
                                text = "Catégories",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            TextButton(
                                onClick = { showNewCategoryDialog = true },
                                modifier = Modifier.testTag("add_custom_category_button"),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Nouvelle catégorie")
                            }
                        }

                        if (customForType.isNotEmpty()) {
                            Text(
                                text = "Vos catégories personnalisées",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                customForType.forEach { custom ->
                                    val isSelected = selectedCategoryKey == custom.name
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedCategoryKey = custom.name },
                                        label = { Text(custom.name) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = customIconForKey(custom.parsedIconKey),
                                                contentDescription = null,
                                                tint = custom.parsedColor,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = {
                                                    onDeleteCustomCategory(custom.id, custom.name)
                                                    if (selectedCategoryKey == custom.name) {
                                                        selectedCategoryKey = builtInForType.first().name
                                                    }
                                                },
                                                modifier = Modifier.testTag("delete_custom_cat_${custom.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "Supprimer la catégorie ${custom.name}",
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = custom.parsedColor.copy(alpha = 0.16f),
                                        ),
                                        modifier = Modifier.testTag("custom_cat_${custom.name.lowercase()}"),
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Catégories intégrées",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            builtInForType.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategoryKey == cat.name,
                                    onClick = { selectedCategoryKey = cat.name },
                                    label = { Text(cat.labelFr) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = categoryIcon(cat),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    modifier = Modifier.testTag("tx_cat_${cat.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }

                // Optional Note
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 240) noteText = it },
                    label = { Text("Note optionnelle") },
                    placeholder = { Text("Détail, référence, lieu...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_note_input"),
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // Strict Spending Control Block Dialog
    strictBlockCheck?.let { check ->
        AlertDialog(
            onDismissRequest = { strictBlockCheck = null },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = ExpenseTerracotta,
                )
            },
            title = { Text("Contrôle strict déclenché") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Cette dépense dépasse un ou plusieurs plafonds stricts de votre planification :",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    check.breaches.filter { it.isExceeded }.forEach { b ->
                        Text(
                            "• ${b.plan.title} (${b.plan.parsedPeriod.labelFr}) : dépassé de ${formatMoney(b.overflowAmount, activeCurrency)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ExpenseTerracotta,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (check.pendingRequiredActions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Actions exigées encore non validées :",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        check.pendingRequiredActions.take(3).forEach { act ->
                            Text(
                                "• ${act.action.title}" +
                                    if (act.targetInActiveCurrency > 0.0) " (${formatMoney(act.targetInActiveCurrency, activeCurrency)})" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { strictBlockCheck = null },
                    modifier = Modifier.testTag("control_adjust_button"),
                ) {
                    Text("Ajuster ma dépense")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        strictBlockCheck = null
                        val amount = parseMoneyInput(amountText)
                        if (amount == null || amount <= 0.0) {
                            invalidField = "amount"
                            validationError = "Veuillez saisir un montant strictement positif."
                            return@TextButton
                        }
                        onSave(
                            title.trim(),
                            amount,
                            entryCurrency,
                            type,
                            selectedCategoryKey,
                            dateText.trim(),
                            noteText.trim().takeIf { it.isNotEmpty() },
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("control_override_button"),
                ) {
                    Text("Forcer quand même", color = ExpenseTerracotta)
                }
            },
        )
    }

    if (showNewCategoryDialog) {
        CreateCustomCategoryDialog(
            initialType = type,
            isBusy = isBusy,
            onDismiss = { showNewCategoryDialog = false },
            onCreate = { name, catType, colorHex, iconKey ->
                onCreateCustomCategory(name, catType, colorHex, iconKey) { createdName ->
                    if (catType == type) {
                        selectedCategoryKey = createdName
                    } else {
                        type = catType
                        selectedCategoryKey = createdName
                    }
                    showNewCategoryDialog = false
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateCustomCategoryDialog(
    initialType: TransactionType,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, TransactionType, String, CustomIconKey) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var catType by remember { mutableStateOf(initialType) }
    var selectedHex by remember { mutableStateOf(CustomCategoryColorPalette.first()) }
    var selectedIcon by remember { mutableStateOf(CustomIconKey.TAG) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle catégorie") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 36) name = it },
                    label = { Text("Nom de la catégorie") },
                    placeholder = { Text("Ex. Tontine, Voyage, Bonus...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_cat_name_input"),
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TransactionType.entries.forEachIndexed { idx, item ->
                        SegmentedButton(
                            selected = catType == item,
                            onClick = { catType = item },
                            shape = SegmentedButtonDefaults.itemShape(idx, TransactionType.entries.size),
                        ) {
                            Text(item.labelFr)
                        }
                    }
                }

                Text("Couleur", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CustomCategoryColorPalette.forEach { hex ->
                        val color = parseHexColor(hex)
                        val selected = selectedHex == hex
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedHex = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(color, CircleShape)
                                    .then(
                                        if (selected) {
                                            Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Couleur sélectionnée",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Text("Icône", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CustomIconKey.entries.forEach { key ->
                        val selected = selectedIcon == key
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) parseHexColor(selectedHex).copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { selectedIcon = key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = customIconForKey(key),
                                contentDescription = key.labelFr,
                                tint = if (selected) parseHexColor(selectedHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = name.trim()
                    if (clean.isEmpty()) {
                        errorMsg = "Veuillez saisir un nom."
                    } else {
                        errorMsg = null
                        onCreate(clean, catType, selectedHex, selectedIcon)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("confirm_custom_cat_button"),
            ) {
                Text("Créer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        },
    )
}

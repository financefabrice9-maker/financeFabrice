package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyOption
import com.example.data.model.FinancialPlan
import com.example.data.model.PlanAction
import com.example.data.model.PlanActionType
import com.example.data.model.PlanPeriod
import com.example.data.model.parseMoneyInput
import com.example.domain.ActionStatus
import com.example.domain.CurrencyConverter
import com.example.domain.FinancialControlEngine
import com.example.domain.PlanAlertLevel
import com.example.domain.PlanStatus
import com.example.domain.formatMoney
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MoneyBodyStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.SavingsTeal
import com.example.ui.theme.WarningAmber
import java.util.Locale

private fun actionTypeIcon(type: PlanActionType): ImageVector = when (type) {
    PlanActionType.SAVINGS -> Icons.Outlined.Savings
    PlanActionType.CONTRIBUTION -> Icons.Outlined.Groups
    PlanActionType.REQUIREMENT -> Icons.Outlined.AssignmentTurnedIn
    PlanActionType.REPAYMENT -> Icons.Outlined.AccountBalanceWallet
    PlanActionType.INVESTMENT -> Icons.Outlined.TrendingUp
}

@Composable
fun PlanningScreen(
    planStatuses: List<PlanStatus>,
    actionStatuses: List<ActionStatus>,
    activeCurrency: CurrencyOption,
    isBusy: Boolean,
    onSavePlan: (
        existingId: String?,
        title: String,
        period: PlanPeriod,
        spendingLimit: Double,
        currency: CurrencyOption,
        strictControl: Boolean,
        isActive: Boolean,
        note: String?,
        onDone: () -> Unit,
    ) -> Unit,
    onTogglePlanStrict: (FinancialPlan) -> Unit,
    onDeletePlan: (String) -> Unit,
    onSaveAction: (
        existingId: String?,
        title: String,
        actionType: PlanActionType,
        period: PlanPeriod,
        targetAmount: Double,
        currency: CurrencyOption,
        isRequired: Boolean,
        note: String?,
        onDone: () -> Unit,
    ) -> Unit,
    onToggleActionDone: (ActionStatus) -> Unit,
    onDeleteAction: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedPeriod by remember { mutableStateOf(PlanPeriod.MONTHLY) }
    var editingPlan by remember { mutableStateOf<FinancialPlan?>(null) }
    var showPlanDialog by remember { mutableStateOf(false) }
    var editingAction by remember { mutableStateOf<PlanAction?>(null) }
    var showActionDialog by remember { mutableStateOf(false) }

    val periodPlans = remember(planStatuses, selectedPeriod) {
        planStatuses.filter { it.plan.parsedPeriod == selectedPeriod }
    }
    val periodActions = remember(actionStatuses, selectedPeriod) {
        actionStatuses.filter { it.action.parsedPeriod == selectedPeriod }
    }
    val todayKey = remember(selectedPeriod) {
        FinancialControlEngine.periodKeyFor(selectedPeriod, FinancialControlEngine.todayIso())
    }
    val requiredActionsCount = remember(periodActions) {
        periodActions.count { it.action.isRequired }
    }
    val completedRequiredCount = remember(periodActions) {
        periodActions.count { it.action.isRequired && it.isCompletedForCurrentPeriod }
    }
    val exceededCount = remember(periodPlans) {
        periodPlans.count { it.alertLevel == PlanAlertLevel.EXCEEDED }
    }
    val warningCount = remember(periodPlans) {
        periodPlans.count { it.alertLevel == PlanAlertLevel.WARNING }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Planification financière",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Plafonds de contrôle & actions exigées • Devise active : ${activeCurrency.code}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Period Selector: Jour / Semaine / Mois / Année
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    PlanPeriod.entries.forEachIndexed { index, period ->
                        SegmentedButton(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            shape = SegmentedButtonDefaults.itemShape(index, PlanPeriod.entries.size),
                            modifier = Modifier.testTag("plan_period_${period.name.lowercase()}"),
                        ) {
                            Text(
                                text = period.shortFr,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Control Summary Card
            item {
                val (statusLabel, statusColor, statusIcon) = when {
                    exceededCount > 0 -> Triple(
                        "$exceededCount plafond(s) dépassé(s)",
                        ExpenseTerracotta,
                        Icons.Outlined.WarningAmber,
                    )
                    warningCount > 0 -> Triple(
                        "$warningCount plafond(s) proche(s) de la limite",
                        WarningAmber,
                        Icons.Outlined.Shield,
                    )
                    else -> Triple(
                        "Contrôle financier maîtrisé",
                        IncomeGreen,
                        Icons.Outlined.GppGood,
                    )
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(statusColor.copy(alpha = 0.14f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = statusIcon,
                                        contentDescription = null,
                                        tint = statusColor,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = selectedPeriod.badgeFr,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = FinancialControlEngine.periodLabelFr(selectedPeriod, todayKey),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = statusColor.copy(alpha = 0.12f),
                            ) {
                                Text(
                                    text = "$completedRequiredCount/$requiredActionsCount exig.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusColor,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = statusColor,
                            fontWeight = FontWeight.Medium,
                        )

                        if (requiredActionsCount > 0) {
                            val actRatio = (completedRequiredCount.toFloat() / requiredActionsCount.toFloat()).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Actions exigées validées",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "${(actRatio * 100).toInt()} %",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(actRatio)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (actRatio >= 1f) IncomeGreen else SavingsTeal),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 1: Plafonds de dépenses (Plans)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Plafonds de dépenses",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    TextButton(
                        onClick = {
                            editingPlan = null
                            showPlanDialog = true
                        },
                        modifier = Modifier.testTag("add_plan_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nouveau plafond")
                    }
                }
            }

            if (periodPlans.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Aucun plafond ${selectedPeriod.labelFr.lowercase()}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Définissez un plafond pour bloquer ou alerter automatiquement dès que vos dépenses dépassent votre plan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = {
                                    editingPlan = null
                                    showPlanDialog = true
                                },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Créer un plafond ${selectedPeriod.shortFr.lowercase()}")
                            }
                        }
                    }
                }
            } else {
                items(periodPlans, key = { it.plan.id }) { status ->
                    PlanLimitCard(
                        status = status,
                        activeCurrency = activeCurrency,
                        onEdit = {
                            editingPlan = status.plan
                            showPlanDialog = true
                        },
                        onToggleStrict = { onTogglePlanStrict(status.plan) },
                        onDelete = { onDeletePlan(status.plan.id) },
                    )
                }
            }

            // Section 2: Actions exigées & objectifs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Actions & exigences",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    TextButton(
                        onClick = {
                            editingAction = null
                            showActionDialog = true
                        },
                        modifier = Modifier.testTag("add_plan_action_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nouvelle action")
                    }
                }
            }

            if (periodActions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Aucune action prévue (${selectedPeriod.labelFr.lowercase()})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Ajoutez des exigences d'épargne, cotisations (tontine), remboursements ou règles à accomplir à chaque période.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = {
                                    editingAction = null
                                    showActionDialog = true
                                },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Ajouter une action exigée")
                            }
                        }
                    }
                }
            } else {
                items(periodActions, key = { it.action.id }) { status ->
                    PlanActionCard(
                        status = status,
                        activeCurrency = activeCurrency,
                        onToggleComplete = { onToggleActionDone(status) },
                        onEdit = {
                            editingAction = status.action
                            showActionDialog = true
                        },
                        onDelete = { onDeleteAction(status.action.id) },
                    )
                }
            }
        }
    }

    if (showPlanDialog) {
        PlanEditorDialog(
            editing = editingPlan,
            defaultPeriod = selectedPeriod,
            defaultCurrency = activeCurrency,
            isBusy = isBusy,
            onDismiss = {
                showPlanDialog = false
                editingPlan = null
            },
            onSave = { title, period, limit, curr, strict, active, note ->
                onSavePlan(editingPlan?.id, title, period, limit, curr, strict, active, note) {
                    showPlanDialog = false
                    editingPlan = null
                    selectedPeriod = period
                }
            },
        )
    }

    if (showActionDialog) {
        PlanActionEditorDialog(
            editing = editingAction,
            defaultPeriod = selectedPeriod,
            defaultCurrency = activeCurrency,
            isBusy = isBusy,
            onDismiss = {
                showActionDialog = false
                editingAction = null
            },
            onSave = { title, actionType, period, target, curr, isRequired, note ->
                onSaveAction(editingAction?.id, title, actionType, period, target, curr, isRequired, note) {
                    showActionDialog = false
                    editingAction = null
                    selectedPeriod = period
                }
            },
        )
    }
}

@Composable
private fun PlanLimitCard(
    status: PlanStatus,
    activeCurrency: CurrencyOption,
    onEdit: () -> Unit,
    onToggleStrict: () -> Unit,
    onDelete: () -> Unit,
) {
    val plan = status.plan
    val accent = when (status.alertLevel) {
        PlanAlertLevel.EXCEEDED -> ExpenseTerracotta
        PlanAlertLevel.WARNING -> WarningAmber
        PlanAlertLevel.OK -> MaterialTheme.colorScheme.primary
    }
    val originalDiffers = plan.currency != activeCurrency

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plan_card_${plan.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plan.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!plan.note.isNullOrBlank()) {
                        Text(
                            text = plan.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onToggleStrict,
                    modifier = Modifier.testTag("toggle_strict_${plan.id}"),
                ) {
                    Icon(
                        imageVector = if (plan.strictControl) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                        contentDescription = if (plan.strictControl) "Contrôle strict actif" else "Mode alerte souple",
                        tint = if (plan.strictControl) ExpenseTerracotta else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Modifier le plan ${plan.title}",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Supprimer le plan ${plan.title}",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text(
                        text = "Dépensé",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatMoney(status.spentInActiveCurrency, activeCurrency),
                        style = MoneyMediumStyle,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Plafond (${if (plan.strictControl) "Strict" else "Alerte"})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatMoney(status.limitInActiveCurrency, activeCurrency),
                        style = MoneyBodyStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (originalDiffers) {
                        Text(
                            text = "Fixé à ${formatMoney(plan.spendingLimit, plan.currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(status.ratio)
                        .height(9.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(accent),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (status.remainingInActiveCurrency >= 0.0) {
                        "Reste autorisé : ${formatMoney(status.remainingInActiveCurrency, activeCurrency)}"
                    } else {
                        "Dépassement : ${formatMoney(-status.remainingInActiveCurrency, activeCurrency)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "${(status.ratio * 100).toInt()} %",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PlanActionCard(
    status: ActionStatus,
    activeCurrency: CurrencyOption,
    onToggleComplete: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val action = status.action
    val done = status.isCompletedForCurrentPeriod
    val tint = if (done) IncomeGreen else if (action.isRequired) SavingsTeal else MaterialTheme.colorScheme.primary
    val originalDiffers = action.targetAmount > 0.0 && action.currency != activeCurrency

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleComplete)
            .testTag("plan_action_card_${action.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier.testTag("toggle_action_${action.id}"),
            ) {
                Icon(
                    imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (done) "Marquer non accomplie" else "Valider l'action",
                    tint = if (done) IncomeGreen else tint,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = actionTypeIcon(action.parsedActionType),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = action.parsedActionType.labelFr,
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (action.isRequired) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (done) IncomeGreen.copy(alpha = 0.14f) else ExpenseTerracotta.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = if (done) "Validée" else "Exigée",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (done) IncomeGreen else ExpenseTerracotta,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = action.title,
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                if (action.targetAmount > 0.0) {
                    val amountText = formatMoney(status.targetInActiveCurrency, activeCurrency)
                    val origSuffix = if (originalDiffers) " (fixé : ${formatMoney(action.targetAmount, action.currency)})" else ""
                    Text(
                        text = "Objectif : $amountText$origSuffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!action.note.isNullOrBlank()) {
                    Text(
                        text = action.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Modifier l'action ${action.title}",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Supprimer l'action ${action.title}",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PlanEditorDialog(
    editing: FinancialPlan?,
    defaultPeriod: PlanPeriod,
    defaultCurrency: CurrencyOption,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, PlanPeriod, Double, CurrencyOption, Boolean, Boolean, String?) -> Unit,
) {
    var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
    var period by remember(editing) { mutableStateOf(editing?.parsedPeriod ?: defaultPeriod) }
    var currency by remember(editing) { mutableStateOf(editing?.currency ?: defaultCurrency) }
    var limitText by remember(editing) {
        mutableStateOf(
            editing?.spendingLimit?.let {
                if (currency.decimals == 0) "%.0f".format(Locale.US, it) else "%.2f".format(Locale.US, it)
            } ?: ""
        )
    }
    var strictControl by remember(editing) { mutableStateOf(editing?.strictControl ?: true) }
    var note by remember(editing) { mutableStateOf(editing?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Nouveau plafond" else "Modifier le plafond") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 60) title = it },
                    label = { Text("Nom du plan") },
                    placeholder = { Text("Ex. Plafond quotidien") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plan_title_input"),
                )
                Text("Horizon", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PlanPeriod.entries.forEach { p ->
                        FilterChip(
                            selected = period == p,
                            onClick = { period = p },
                            label = { Text(p.shortFr) },
                        )
                    }
                }
                Text("Devise du plafond", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CurrencyOption.entries.forEach { option ->
                        FilterChip(
                            selected = currency == option,
                            onClick = {
                                val currVal = parseMoneyInput(limitText)
                                if (currVal != null && currVal > 0.0 && option != currency) {
                                    val converted = CurrencyConverter.convert(currVal, currency, option)
                                    limitText = if (option.decimals == 0) {
                                        "%.0f".format(Locale.US, converted)
                                    } else {
                                        "%.2f".format(Locale.US, converted)
                                    }
                                }
                                currency = option
                            },
                            label = { Text(option.code) },
                        )
                    }
                }
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.replace("\u00A0", "").replace("\u202F", "").replace(" ", "").replace(',', '.') },
                    label = { Text("Limite de dépenses (${currency.symbol})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plan_limit_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Contrôle strict", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Bloque avec alerte forte si dépassé",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = strictControl,
                        onCheckedChange = { strictControl = it },
                        modifier = Modifier.testTag("plan_strict_switch"),
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 200) note = it },
                    label = { Text("Note optionnelle") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val limit = parseMoneyInput(limitText)
                    when {
                        title.trim().isEmpty() -> errorMsg = "Veuillez saisir un nom."
                        limit == null || limit <= 0.0 -> errorMsg = "Montant invalide (> 0)."
                        else -> {
                            errorMsg = null
                            onSave(
                                title.trim(),
                                period,
                                limit,
                                currency,
                                strictControl,
                                true,
                                note.trim().takeIf { it.isNotEmpty() },
                            )
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("save_plan_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}

@Composable
private fun PlanActionEditorDialog(
    editing: PlanAction?,
    defaultPeriod: PlanPeriod,
    defaultCurrency: CurrencyOption,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, PlanActionType, PlanPeriod, Double, CurrencyOption, Boolean, String?) -> Unit,
) {
    var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
    var actionType by remember(editing) { mutableStateOf(editing?.parsedActionType ?: PlanActionType.SAVINGS) }
    var period by remember(editing) { mutableStateOf(editing?.parsedPeriod ?: defaultPeriod) }
    var currency by remember(editing) { mutableStateOf(editing?.currency ?: defaultCurrency) }
    var amountText by remember(editing) {
        mutableStateOf(
            editing?.targetAmount?.takeIf { it > 0.0 }?.let {
                if (currency.decimals == 0) "%.0f".format(Locale.US, it) else "%.2f".format(Locale.US, it)
            } ?: ""
        )
    }
    var isRequired by remember(editing) { mutableStateOf(editing?.isRequired ?: true) }
    var note by remember(editing) { mutableStateOf(editing?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Nouvelle action" else "Modifier l'action") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("Libellé de l'action") },
                    placeholder = { Text("Ex. Cotisation tontine, Épargne...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("action_title_input"),
                )
                Text("Type d'action", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PlanActionType.entries.forEach { t ->
                        FilterChip(
                            selected = actionType == t,
                            onClick = { actionType = t },
                            label = { Text(t.labelFr) },
                        )
                    }
                }
                Text("Périodicité", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PlanPeriod.entries.forEach { p ->
                        FilterChip(
                            selected = period == p,
                            onClick = { period = p },
                            label = { Text(p.shortFr) },
                        )
                    }
                }
                Text("Devise", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CurrencyOption.entries.forEach { option ->
                        FilterChip(
                            selected = currency == option,
                            onClick = { currency = option },
                            label = { Text(option.code) },
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.replace("\u00A0", "").replace("\u202F", "").replace(" ", "").replace(',', '.') },
                    label = { Text("Montant cible (${currency.symbol}, optionnel)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("action_amount_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Action obligatoire", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Rappelée lors de vos contrôles",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = isRequired,
                        onCheckedChange = { isRequired = it },
                        modifier = Modifier.testTag("action_required_switch"),
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 200) note = it },
                    label = { Text("Note optionnelle") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = if (amountText.trim().isEmpty()) 0.0 else parseMoneyInput(amountText)
                    when {
                        title.trim().isEmpty() -> errorMsg = "Veuillez saisir un libellé."
                        amount == null || amount < 0.0 -> errorMsg = "Montant invalide (>= 0)."
                        else -> {
                            errorMsg = null
                            onSave(
                                title.trim(),
                                actionType,
                                period,
                                amount,
                                currency,
                                isRequired,
                                note.trim().takeIf { it.isNotEmpty() },
                            )
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("save_action_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}

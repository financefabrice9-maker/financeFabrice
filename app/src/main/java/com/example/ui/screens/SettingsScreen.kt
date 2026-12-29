package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyOption
import com.example.data.model.FinanceTransaction
import com.example.data.model.UserSettings
import com.example.data.model.parseMoneyInput
import com.example.domain.CurrencyConverter
import com.example.domain.exportTransactionsCsv
import com.example.ui.ApiConnectionStatus
import com.example.ui.ApiHealthState
import java.util.Locale

@Composable
fun SettingsScreen(
    userEmail: String,
    userName: String,
    settings: UserSettings,
    transactions: List<FinanceTransaction>,
    apiHealth: ApiHealthState,
    isBusy: Boolean,
    isDemoMode: Boolean = false,
    onToggleDarkMode: (Boolean) -> Unit,
    onSaveSettings: (CurrencyOption, Double, Boolean, String?) -> Unit,
    onTestPythonApi: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccountData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    var selectedCurrency by remember(settings.currencyCode) { mutableStateOf(settings.currency) }
    var budgetText by remember(settings.monthlyBudgetTarget, settings.currencyCode) {
        mutableStateOf(formatBudgetInput(settings.monthlyBudgetTarget, settings.currency))
    }
    var apiUrlText by remember(settings.pythonApiBaseUrl) {
        mutableStateOf(settings.pythonApiBaseUrl ?: "")
    }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(settings.currencyCode, settings.monthlyBudgetTarget, settings.pythonApiBaseUrl) {
        selectedCurrency = settings.currency
        budgetText = formatBudgetInput(settings.monthlyBudgetTarget, settings.currency)
        apiUrlText = settings.pythonApiBaseUrl ?: ""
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
                Text(
                    text = "Réglages",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            // Account Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val initial = userName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "C"
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userName.ifBlank { "Utilisateur Google" },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = if (isDemoMode) "$userEmail • Local" else userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isDemoMode) "Quitter" else "Sortir")
                        }
                    }
                }
            }

            // Appearance Card (Light Mode by default, Dark Mode optional)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DarkMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mode sombre (optionnel)",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Thème clair actif par défaut",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.darkModeEnabled,
                            onCheckedChange = onToggleDarkMode,
                            modifier = Modifier.testTag("dark_mode_switch"),
                        )
                    }
                }
            }

            // Preferences, Currency Conversion & Python API Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Devise & préférences",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Devise par défaut : Franc CFA Bénin (XOF). Changer de devise convertit automatiquement tous les montants.",
                            style = MaterialTheme.typography.bodySmall,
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
                                    selected = selectedCurrency == option,
                                    onClick = {
                                        if (option != selectedCurrency) {
                                            val currentBudget = parseMoneyInput(budgetText)
                                            if (currentBudget != null && currentBudget > 0.0) {
                                                val converted = CurrencyConverter.convert(
                                                    currentBudget,
                                                    selectedCurrency,
                                                    option,
                                                )
                                                budgetText = formatBudgetInput(converted, option)
                                            }
                                            selectedCurrency = option
                                        }
                                    },
                                    label = { Text("${option.code} (${option.symbol})") },
                                    modifier = Modifier.testTag("currency_${option.code.lowercase()}"),
                                )
                            }
                        }

                        // Reference rate info badge
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(),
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
                                        text = selectedCurrency.labelFr,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    val hint = if (selectedCurrency == CurrencyOption.XOF) {
                                        "Parité fixe : 1 EUR = 655,957 FCFA • ${CurrencyConverter.formatRateHint(CurrencyOption.USD, CurrencyOption.XOF)}"
                                    } else {
                                        "${CurrencyConverter.formatRateHint(selectedCurrency, CurrencyOption.XOF)} • ${CurrencyConverter.formatRateHint(CurrencyOption.EUR, selectedCurrency)}"
                                    }
                                    Text(
                                        text = hint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = budgetText,
                            onValueChange = { budgetText = it.replace(',', '.') },
                            label = { Text("Objectif mensuel global (${selectedCurrency.symbol})") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("global_budget_input"),
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.CloudSync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "API Python d'analyse (FastAPI)",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Text(
                            text = "Renseignez l'URL HTTPS de votre serveur Python (ou http://10.0.2.2:8080 en local). Sans URL, l'analyse mathématique reste calculée sur l'appareil.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = apiUrlText,
                            onValueChange = { apiUrlText = it },
                            label = { Text("URL de base API Python") },
                            placeholder = { Text("https://clairbudget-api.run.app") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("python_api_url_input"),
                        )
                        Text(
                            text = apiHealth.detailMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = when (apiHealth.status) {
                                ApiConnectionStatus.CONNECTED -> MaterialTheme.colorScheme.primary
                                ApiConnectionStatus.UNREACHABLE -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onTestPythonApi(apiUrlText) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("test_python_api_button"),
                            ) {
                                Text("Tester")
                            }
                            Button(
                                onClick = {
                                    val target = parseMoneyInput(budgetText) ?: 0.0
                                    onSaveSettings(
                                        selectedCurrency,
                                        target,
                                        settings.darkModeEnabled,
                                        apiUrlText.trim().takeIf { it.isNotEmpty() },
                                    )
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("save_settings_button"),
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text("Appliquer")
                            }
                        }
                    }
                }
            }

            // Google Play Compliance & Data Controls
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Données & conformité Google Play",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        OutlinedButton(
                            onClick = {
                                val csv = exportTransactionsCsv(transactions, settings.currency)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "Export ClairBudget CSV")
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                context.startActivity(
                                    Intent.createChooser(sendIntent, "Exporter vos opérations")
                                )
                            },
                            enabled = transactions.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("export_csv_button"),
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Exporter mes opérations (CSV)")
                        }
                        OutlinedButton(
                            onClick = { showPrivacyDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("privacy_policy_button"),
                        ) {
                            Icon(Icons.Outlined.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Confidentialité & sécurité")
                        }
                        Button(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("delete_account_data_button"),
                        ) {
                            Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Supprimer toutes mes données")
                        }
                        Text(
                            text = "ClairBudget v1.0.0 • Aucune publicité, aucune permission intrusive.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Confidentialité ClairBudget") },
            text = {
                Text(
                    "Vos opérations, plans financiers, exigences, budgets et réglages sont stockés de façon isolée sous votre identifiant Google (Firebase Firestore avec règles zéro-trust). " +
                        "L'application n'accède ni à vos SMS, ni à vos photos, ni à votre position, ni à vos contacts. " +
                        "Si vous configurez votre propre API Python, les transactions sont transmises en HTTPS uniquement pour le calcul statistique des tendances. " +
                        "Vous pouvez exporter ou supprimer intégralement vos données depuis cet écran à tout moment."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Fermer")
                }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Supprimer toutes vos données ?") },
            text = {
                Text(
                    if (isDemoMode) {
                        "Cette action vide les données locales du compte test et revient à l'écran de connexion."
                    } else {
                        "Cette action efface définitivement toutes vos transactions, vos plans financiers, vos plafonds budgétaires et vos préférences dans le cloud, puis vous déconnecte."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountData()
                    },
                ) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Annuler")
                }
            },
        )
    }
}

private fun formatBudgetInput(value: Double, currency: CurrencyOption): String =
    if (currency.decimals == 0) "%.0f".format(Locale.US, value) else "%.2f".format(Locale.US, value)

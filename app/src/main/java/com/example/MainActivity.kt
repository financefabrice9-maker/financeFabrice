package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.DemoFinanceSource
import com.example.data.FirestoreFinanceSource
import com.example.data.firebase.FinanceRepository
import com.example.data.model.FinanceTransaction
import com.example.data.model.UiState
import com.example.ui.FinanceViewModel
import com.example.ui.components.BudgetEditorSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeOverviewScreen
import com.example.ui.screens.PlanningScreen
import com.example.ui.screens.RecordTransactionScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.TrendsScreen
import com.example.ui.theme.ClairBudgetTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("Accueil", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_home"),
    TRANSACTIONS("Opérations", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_transactions"),
    PLANNING("Plan", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_planning"),
    TRENDS("Tendances", Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_trends"),
    SETTINGS("Réglages", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings"),
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ClairBudgetRoot()
        }
    }
}

@Composable
private fun ClairBudgetRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isDemoSession by remember { mutableStateOf(false) }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                ClairBudgetAuthenticatedApp(
                    sessionKey = user.uid,
                    userEmail = user.email.orEmpty(),
                    userName = user.displayName.orEmpty(),
                    isDemoMode = false,
                    onExitDemo = { },
                )
            }
        }
        isDemoSession -> {
            key(DemoFinanceSource.DEMO_USER_ID) {
                ClairBudgetAuthenticatedApp(
                    sessionKey = DemoFinanceSource.DEMO_USER_ID,
                    userEmail = DemoFinanceSource.DEMO_USER_EMAIL,
                    userName = DemoFinanceSource.DEMO_USER_NAME,
                    isDemoMode = true,
                    onExitDemo = { isDemoSession = false },
                )
            }
        }
        else -> {
            ClairBudgetTheme(darkTheme = false) {
                AuthScreen(
                    onAuthSuccess = { isDemoSession = false },
                    onStartDemoAccount = { isDemoSession = true },
                )
            }
        }
    }
}

@Composable
private fun ClairBudgetAuthenticatedApp(
    sessionKey: String,
    userEmail: String,
    userName: String,
    isDemoMode: Boolean,
    onExitDemo: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: FinanceViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dataSource = if (isDemoMode) {
                    DemoFinanceSource()
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    FirestoreFinanceSource(FinanceRepository(db))
                }
                FinanceViewModel(dataSource, sessionKey)
            }
        },
    )

    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val budgetsState by viewModel.budgetsState.collectAsStateWithLifecycle()
    val customCategories by viewModel.customCategoriesState.collectAsStateWithLifecycle()
    val plans by viewModel.plansState.collectAsStateWithLifecycle()
    val planActions by viewModel.planActionsState.collectAsStateWithLifecycle()
    val planStatuses by viewModel.planStatusesState.collectAsStateWithLifecycle()
    val actionStatuses by viewModel.actionStatusesState.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val trendReport by viewModel.trendReport.collectAsStateWithLifecycle()
    val apiHealth by viewModel.apiHealth.collectAsStateWithLifecycle()
    val isAnalyzingRemote by viewModel.isAnalyzingRemote.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    ClairBudgetTheme(darkTheme = settings.darkModeEnabled) {
        var currentTab by remember { mutableStateOf(AppTab.HOME) }
        var showTxScreen by remember { mutableStateOf(false) }
        var editingTx by remember { mutableStateOf<FinanceTransaction?>(null) }
        var showBudgetSheet by remember { mutableStateOf(false) }

        val snackbarHostState = remember { SnackbarHostState() }
        LaunchedEffect(viewModel) {
            viewModel.events.collect { message ->
                snackbarHostState.showSnackbar(message)
            }
        }

        val allTransactions = (transactionsState as? UiState.Success)?.data.orEmpty()

        if (showTxScreen) {
            RecordTransactionScreen(
                editing = editingTx,
                customCategories = customCategories,
                activeCurrency = settings.currency,
                plans = plans,
                planActions = planActions,
                existingTransactions = allTransactions,
                isBusy = isBusy,
                snackbarHostState = snackbarHostState,
                onBack = {
                    showTxScreen = false
                    editingTx = null
                },
                onSave = { title, origAmount, origCurrency, type, categoryKey, occurredAt, note ->
                    viewModel.saveTransaction(
                        existingId = editingTx?.id,
                        title = title,
                        originalAmount = origAmount,
                        originalCurrency = origCurrency,
                        type = type,
                        categoryKey = categoryKey,
                        occurredAt = occurredAt,
                        note = note,
                        onDone = {
                            showTxScreen = false
                            editingTx = null
                        },
                    )
                },
                onDelete = editingTx?.let { target ->
                    {
                        viewModel.deleteTransaction(target.id) {
                            showTxScreen = false
                            editingTx = null
                        }
                    }
                },
                onCreateCustomCategory = { name, catType, colorHex, iconKey, onCreated ->
                    viewModel.createCustomCategory(name, catType, colorHex, iconKey, onCreated)
                },
                onDeleteCustomCategory = { catId, catName ->
                    viewModel.deleteCustomCategory(catId, catName)
                },
            )
            return@ClairBudgetTheme
        }

        BackHandler(enabled = currentTab != AppTab.HOME) {
            currentTab = AppTab.HOME
        }

        val firstName = remember(userName, userEmail, isDemoMode) {
            if (isDemoMode) {
                "Invité"
            } else {
                userName.trim().substringBefore(" ").ifBlank {
                    userEmail.substringBefore("@").ifBlank { "vous" }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (currentTab != AppTab.SETTINGS && currentTab != AppTab.PLANNING) {
                        FloatingActionButton(
                            onClick = {
                                editingTx = null
                                showTxScreen = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("add_transaction_fab"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Ajouter une opération")
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab) {
                            AppTab.HOME -> HomeOverviewScreen(
                                transactionsState = transactionsState,
                                trendReport = trendReport,
                                currency = settings.currency,
                                monthlyBudgetTarget = settings.monthlyBudgetTarget,
                                userFirstName = firstName,
                                customCategories = customCategories,
                                planStatuses = planStatuses,
                                actionStatuses = actionStatuses,
                                isDemoMode = isDemoMode,
                                onAddTransactionClick = {
                                    editingTx = null
                                    showTxScreen = true
                                },
                                onEditTransaction = { tx ->
                                    editingTx = tx
                                    showTxScreen = true
                                },
                                onOpenTrends = { currentTab = AppTab.TRENDS },
                                onOpenTransactions = { currentTab = AppTab.TRANSACTIONS },
                                onOpenPlanning = { currentTab = AppTab.PLANNING },
                                onLoadDemoData = { viewModel.loadDemoDataset() },
                            )

                            AppTab.TRANSACTIONS -> TransactionsScreen(
                                transactionsState = transactionsState,
                                currency = settings.currency,
                                customCategories = customCategories,
                                onAddTransactionClick = {
                                    editingTx = null
                                    showTxScreen = true
                                },
                                onEditTransaction = { tx ->
                                    editingTx = tx
                                    showTxScreen = true
                                },
                                onLoadDemoData = { viewModel.loadDemoDataset() },
                            )

                            AppTab.PLANNING -> PlanningScreen(
                                planStatuses = planStatuses,
                                actionStatuses = actionStatuses,
                                activeCurrency = settings.currency,
                                isBusy = isBusy,
                                onSavePlan = { id, title, period, limit, curr, strict, active, note, onDone ->
                                    viewModel.saveFinancialPlan(id, title, period, limit, curr, strict, active, note, onDone)
                                },
                                onTogglePlanStrict = { viewModel.togglePlanStrictControl(it) },
                                onDeletePlan = { viewModel.deleteFinancialPlan(it) },
                                onSaveAction = { id, title, actionType, period, target, curr, req, note, onDone ->
                                    viewModel.savePlanAction(id, title, actionType, period, target, curr, req, note, onDone)
                                },
                                onToggleActionDone = { viewModel.togglePlanActionCompletion(it) },
                                onDeleteAction = { viewModel.deletePlanAction(it) },
                            )

                            AppTab.TRENDS -> TrendsScreen(
                                transactionsState = transactionsState,
                                budgetsState = budgetsState,
                                trendReport = trendReport,
                                apiHealth = apiHealth,
                                isAnalyzingRemote = isAnalyzingRemote,
                                currency = settings.currency,
                                customCategories = customCategories,
                                onRefreshAnalysis = { viewModel.refreshTrendAnalysis() },
                                onOpenSettings = { currentTab = AppTab.SETTINGS },
                                onAddBudgetClick = { showBudgetSheet = true },
                                onDeleteBudget = { viewModel.deleteBudgetGoal(it) },
                                onAddTransactionClick = {
                                    editingTx = null
                                    showTxScreen = true
                                },
                                onLoadDemoData = { viewModel.loadDemoDataset() },
                            )

                            AppTab.SETTINGS -> SettingsScreen(
                                userEmail = userEmail,
                                userName = userName,
                                settings = settings,
                                transactions = allTransactions,
                                apiHealth = apiHealth,
                                isBusy = isBusy,
                                isDemoMode = isDemoMode,
                                onToggleDarkMode = { enabled -> viewModel.setDarkMode(enabled) },
                                onSaveSettings = { currency, target, darkMode, url ->
                                    viewModel.saveSettings(currency, target, darkMode, url) {
                                        if (!url.isNullOrBlank()) viewModel.refreshTrendAnalysis()
                                    }
                                },
                                onTestPythonApi = { url -> viewModel.testPythonApiHealth(url) },
                                onSignOut = {
                                    if (isDemoMode) onExitDemo()
                                    else signOutUser(credentialManager, scope)
                                },
                                onDeleteAccountData = {
                                    viewModel.deleteAllDataAndNotify {
                                        if (isDemoMode) onExitDemo()
                                        else signOutUser(credentialManager, scope)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        if (showBudgetSheet) {
            BudgetEditorSheet(
                currency = settings.currency,
                isBusy = isBusy,
                onDismiss = { showBudgetSheet = false },
                onSave = { category, limit ->
                    viewModel.saveBudgetGoal(category, limit) {
                        showBudgetSheet = false
                    }
                },
            )
        }
    }
}

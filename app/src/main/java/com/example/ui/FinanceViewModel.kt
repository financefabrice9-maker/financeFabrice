package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FinanceDataSource
import com.example.data.firebase.friendlyFirestoreMessage
import com.example.data.model.BudgetGoal
import com.example.data.model.CurrencyOption
import com.example.data.model.CustomCategory
import com.example.data.model.CustomIconKey
import com.example.data.model.FinanceCategory
import com.example.data.model.FinanceTransaction
import com.example.data.model.FinancialPlan
import com.example.data.model.PlanAction
import com.example.data.model.PlanActionType
import com.example.data.model.PlanPeriod
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.data.remote.AnalyzeRequestDto
import com.example.data.remote.TransactionPayloadDto
import com.example.data.remote.TrendApiClient
import com.example.domain.ActionStatus
import com.example.domain.CurrencyConverter
import com.example.domain.FinancialControlEngine
import com.example.domain.LocalTrendAnalyzer
import com.example.domain.PlanStatus
import com.example.domain.TrendReport
import com.example.domain.toTrendReport
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ApiConnectionStatus {
    NOT_CONFIGURED,
    CHECKING,
    CONNECTED,
    UNREACHABLE,
}

data class ApiHealthState(
    val status: ApiConnectionStatus = ApiConnectionStatus.NOT_CONFIGURED,
    val detailMessage: String = "Aucune URL configurée — calcul local actif.",
)

class FinanceViewModel(
    private val repository: FinanceDataSource,
    private val currentUserId: String,
) : ViewModel() {

    val isDemoMode: Boolean = repository.isDemoMode

    val settingsState: StateFlow<UserSettings> =
        repository.observeSettings(currentUserId)
            .map { it ?: UserSettings(userId = currentUserId) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing settings", firestoreError ?: error)
                emit(UserSettings(userId = currentUserId))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UserSettings(userId = currentUserId),
            )

    private val rawTransactionsState: StateFlow<UiState<List<FinanceTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<FinanceTransaction>, UiState<List<FinanceTransaction>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing transactions", rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    /**
     * Transactions automatically converted into the user's active currency,
     * while preserving `originalAmount` & `originalCurrency` for history display.
     */
    val transactionsState: StateFlow<UiState<List<FinanceTransaction>>> = combine(
        rawTransactionsState,
        settingsState,
    ) { state, settings ->
        when (state) {
            is UiState.Success -> UiState.Success(
                state.data.map { tx ->
                    CurrencyConverter.mapTransactionToCurrency(tx, settings.currency)
                }
            )
            else -> state
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
    )

    val budgetsState: StateFlow<UiState<List<BudgetGoal>>> =
        repository.observeBudgets(currentUserId)
            .map<List<BudgetGoal>, UiState<List<BudgetGoal>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing budgets", rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val plansState: StateFlow<List<FinancialPlan>> =
        repository.observePlans(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing financial plans", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList(),
            )

    val planActionsState: StateFlow<List<PlanAction>> =
        repository.observePlanActions(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing plan actions", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList(),
            )

    val planStatusesState: StateFlow<List<PlanStatus>> = combine(
        plansState,
        rawTransactionsState,
        settingsState,
    ) { plans, txState, settings ->
        val txs = (txState as? UiState.Success)?.data.orEmpty()
        FinancialControlEngine.evaluatePlans(plans, txs, settings.currency)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )

    val actionStatusesState: StateFlow<List<ActionStatus>> = combine(
        planActionsState,
        settingsState,
    ) { actions, settings ->
        FinancialControlEngine.evaluateActions(actions, settings.currency)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )

    val customCategoriesState: StateFlow<List<CustomCategory>> =
        repository.observeCustomCategories(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing custom categories", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList(),
            )

    private val _remoteTrendReport = MutableStateFlow<TrendReport?>(null)
    private val _isAnalyzingRemote = MutableStateFlow(false)
    val isAnalyzingRemote: StateFlow<Boolean> = _isAnalyzingRemote.asStateFlow()

    private val _apiHealth = MutableStateFlow(ApiHealthState())
    val apiHealth: StateFlow<ApiHealthState> = _apiHealth.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val trendReport: StateFlow<TrendReport> = combine(
        transactionsState,
        settingsState,
        _remoteTrendReport,
    ) { txState, settings, remote ->
        val txs = (txState as? UiState.Success)?.data.orEmpty()
        if (remote != null && !settings.pythonApiBaseUrl.isNullOrBlank()) {
            remote
        } else {
            LocalTrendAnalyzer.analyze(
                transactions = txs,
                monthlyBudget = settings.monthlyBudgetTarget,
                currency = settings.currency,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = LocalTrendAnalyzer.analyze(emptyList(), 350000.0, CurrencyOption.DEFAULT),
    )

    fun refreshTrendAnalysis() {
        val settings = settingsState.value
        val baseUrl = settings.pythonApiBaseUrl?.trim().orEmpty()
        val txs = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        if (baseUrl.isEmpty()) {
            _remoteTrendReport.value = null
            _apiHealth.value = ApiHealthState(
                status = ApiConnectionStatus.NOT_CONFIGURED,
                detailMessage = "Aucune URL configurée — calcul local actif.",
            )
            _events.tryEmit("Analyse locale actualisée.")
            return
        }
        viewModelScope.launch {
            _isAnalyzingRemote.value = true
            _apiHealth.value = ApiHealthState(
                status = ApiConnectionStatus.CHECKING,
                detailMessage = "Interrogation de l'API Python...",
            )
            val request = AnalyzeRequestDto(
                transactions = txs.map { tx ->
                    TransactionPayloadDto(
                        date = tx.occurredAt,
                        amount = tx.amount,
                        type = tx.type,
                        category = tx.category,
                        title = tx.title,
                    )
                },
                monthlyBudget = settings.monthlyBudgetTarget,
                currencyCode = settings.currencyCode,
            )
            val result = TrendApiClient.analyze(baseUrl, request)
            _isAnalyzingRemote.value = false
            result.onSuccess { dto ->
                _remoteTrendReport.value = dto.toTrendReport()
                _apiHealth.value = ApiHealthState(
                    status = ApiConnectionStatus.CONNECTED,
                    detailMessage = "Connectée (${dto.engine})",
                )
                _events.tryEmit("Tendances actualisées via l'API Python.")
            }.onFailure { err ->
                _remoteTrendReport.value = null
                _apiHealth.value = ApiHealthState(
                    status = ApiConnectionStatus.UNREACHABLE,
                    detailMessage = "Injoignable (${err.localizedMessage ?: "erreur réseau"}) — calcul local actif.",
                )
                _events.tryEmit("API Python indisponible, calcul local utilisé.")
            }
        }
    }

    fun testPythonApiHealth(candidateUrl: String) {
        val clean = candidateUrl.trim().trimEnd('/')
        if (clean.isEmpty()) {
            _apiHealth.value = ApiHealthState(
                status = ApiConnectionStatus.NOT_CONFIGURED,
                detailMessage = "Saisissez une URL HTTPS (ou http://10.0.2.2:8080 en local).",
            )
            return
        }
        if (!TrendApiClient.isAllowedBaseUrl(clean)) {
            _apiHealth.value = ApiHealthState(
                status = ApiConnectionStatus.UNREACHABLE,
                detailMessage = "URL invalide : utilisez HTTPS (ou localhost / 10.0.2.2).",
            )
            return
        }
        viewModelScope.launch {
            _apiHealth.value = ApiHealthState(
                status = ApiConnectionStatus.CHECKING,
                detailMessage = "Test de /health en cours...",
            )
            val result = TrendApiClient.checkHealth(clean)
            result.onSuccess { resp ->
                _apiHealth.value = ApiHealthState(
                    status = ApiConnectionStatus.CONNECTED,
                    detailMessage = "OK • ${resp.service.ifBlank { "API Python" }} v${resp.version.ifBlank { "1.0" }}",
                )
                _events.tryEmit("Connexion à l'API Python réussie.")
            }.onFailure { err ->
                _apiHealth.value = ApiHealthState(
                    status = ApiConnectionStatus.UNREACHABLE,
                    detailMessage = "Échec : ${err.localizedMessage ?: "serveur inaccessible"}",
                )
                _events.tryEmit("Impossible de joindre l'API Python.")
            }
        }
    }

    fun createCustomCategory(
        name: String,
        type: TransactionType,
        colorHex: String,
        iconKey: CustomIconKey,
        onCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addCustomCategory(name, type, colorHex, iconKey)
            _isBusy.value = false
            result.onSuccess { createdLabel ->
                _events.tryEmit("Catégorie « $createdLabel » créée.")
                onCreated(createdLabel)
            }.onFailure { err ->
                _events.tryEmit(err.message ?: friendlyFirestoreMessage(err))
            }
        }
    }

    fun deleteCustomCategory(categoryId: String, categoryName: String) {
        viewModelScope.launch {
            val result = repository.deleteCustomCategory(categoryId)
            result.onSuccess {
                _events.tryEmit("Catégorie « $categoryName » supprimée.")
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun saveTransaction(
        existingId: String?,
        title: String,
        originalAmount: Double,
        originalCurrency: CurrencyOption,
        type: TransactionType,
        categoryKey: String,
        occurredAt: String,
        note: String?,
        onDone: () -> Unit,
    ) {
        val activeCurrency = settingsState.value.currency
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = if (existingId.isNullOrBlank()) {
                    repository.addTransaction(
                        title = title,
                        originalAmount = originalAmount,
                        originalCurrency = originalCurrency,
                        activeCurrency = activeCurrency,
                        type = type,
                        categoryKey = categoryKey,
                        occurredAt = occurredAt,
                        note = note,
                    )
                } else {
                    repository.updateTransaction(
                        transactionId = existingId,
                        title = title,
                        originalAmount = originalAmount,
                        originalCurrency = originalCurrency,
                        activeCurrency = activeCurrency,
                        type = type,
                        categoryKey = categoryKey,
                        occurredAt = occurredAt,
                        note = note,
                    )
                }
                result.onSuccess {
                    _remoteTrendReport.value = null
                    val msg = if (existingId.isNullOrBlank()) "Opération ajoutée." else "Opération mise à jour."
                    _events.tryEmit(msg)
                    onDone()
                }.onFailure { err ->
                    _events.tryEmit(err.message ?: friendlyFirestoreMessage(err))
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteTransaction(transactionId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteTransaction(transactionId)
            _isBusy.value = false
            result.onSuccess {
                _remoteTrendReport.value = null
                _events.tryEmit("Opération supprimée.")
                onDone()
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun saveBudgetGoal(category: FinanceCategory, monthlyLimit: Double, onDone: () -> Unit) {
        val currency = settingsState.value.currency
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.upsertBudgetGoal(category, monthlyLimit, currency)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Plafond ${category.labelFr} enregistré.")
                onDone()
            }.onFailure { err ->
                _events.tryEmit(err.message ?: friendlyFirestoreMessage(err))
            }
        }
    }

    fun deleteBudgetGoal(budgetId: String) {
        viewModelScope.launch {
            val result = repository.deleteBudgetGoal(budgetId)
            result.onSuccess {
                _events.tryEmit("Plafond supprimé.")
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun saveFinancialPlan(
        existingId: String?,
        title: String,
        period: PlanPeriod,
        spendingLimit: Double,
        currency: CurrencyOption,
        strictControl: Boolean,
        isActive: Boolean,
        note: String?,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.upsertFinancialPlan(
                existingId, title, period, spendingLimit, currency, strictControl, isActive, note
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Plan financier enregistré.")
                onDone()
            }.onFailure { err ->
                _events.tryEmit(err.message ?: friendlyFirestoreMessage(err))
            }
        }
    }

    fun togglePlanStrictControl(plan: FinancialPlan) {
        viewModelScope.launch {
            val result = repository.upsertFinancialPlan(
                existingId = plan.id,
                title = plan.title,
                period = plan.parsedPeriod,
                spendingLimit = plan.spendingLimit,
                currency = plan.currency,
                strictControl = !plan.strictControl,
                isActive = plan.isActive,
                note = plan.note,
            )
            result.onSuccess {
                _events.tryEmit(
                    if (!plan.strictControl) "Contrôle strict activé pour « ${plan.title} »."
                    else "Contrôle passé en mode alerte pour « ${plan.title} »."
                )
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun deleteFinancialPlan(planId: String) {
        viewModelScope.launch {
            val result = repository.deleteFinancialPlan(planId)
            result.onSuccess {
                _events.tryEmit("Plan supprimé.")
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun savePlanAction(
        existingId: String?,
        title: String,
        actionType: PlanActionType,
        period: PlanPeriod,
        targetAmount: Double,
        currency: CurrencyOption,
        isRequired: Boolean,
        note: String?,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.upsertPlanAction(
                existingId, title, actionType, period, targetAmount, currency, isRequired, note
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Action enregistrée dans votre planification.")
                onDone()
            }.onFailure { err ->
                _events.tryEmit(err.message ?: friendlyFirestoreMessage(err))
            }
        }
    }

    fun togglePlanActionCompletion(status: ActionStatus) {
        val next = !status.isCompletedForCurrentPeriod
        viewModelScope.launch {
            val result = repository.togglePlanActionCompletion(
                actionId = status.action.id,
                completed = next,
                periodKey = status.periodKey,
            )
            result.onSuccess {
                _events.tryEmit(
                    if (next) "Action validée : ${status.action.title}"
                    else "Action remise en attente."
                )
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun deletePlanAction(actionId: String) {
        viewModelScope.launch {
            val result = repository.deletePlanAction(actionId)
            result.onSuccess {
                _events.tryEmit("Action supprimée.")
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun saveSettings(
        currency: CurrencyOption,
        monthlyBudgetTarget: Double,
        darkModeEnabled: Boolean,
        pythonApiBaseUrl: String?,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val previousCurrency = settingsState.value.currency
            val result = repository.saveSettings(currency, monthlyBudgetTarget, darkModeEnabled, pythonApiBaseUrl)
            _isBusy.value = false
            result.onSuccess {
                _remoteTrendReport.value = null
                if (previousCurrency != currency) {
                    _events.tryEmit("Devise passée en ${currency.code} — conversion automatique appliquée partout.")
                } else {
                    _events.tryEmit("Paramètres enregistrés.")
                }
                onDone()
            }.onFailure { err ->
                _events.tryEmit(err.message ?: friendlyFirestoreMessage(err))
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        val current = settingsState.value
        saveSettings(
            currency = current.currency,
            monthlyBudgetTarget = current.monthlyBudgetTarget,
            darkModeEnabled = enabled,
            pythonApiBaseUrl = current.pythonApiBaseUrl,
        )
    }

    fun loadDemoDataset() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.seedDemoDataset()
            _isBusy.value = false
            result.onSuccess {
                _remoteTrendReport.value = null
                _events.tryEmit("Jeu d'essai ajouté (CFA Bénin + multi-devises + plans).")
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    fun deleteAllDataAndNotify(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteAllUserData()
            _isBusy.value = false
            result.onSuccess {
                _remoteTrendReport.value = null
                _events.tryEmit("Toutes vos données ont été supprimées.")
                onDeleted()
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err))
            }
        }
    }

    private companion object {
        const val TAG = "FinanceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

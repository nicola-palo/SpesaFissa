package it.casachiara.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import it.casachiara.app.R
import it.casachiara.app.data.AppDatabase
import it.casachiara.app.data.AppSettings
import it.casachiara.app.data.CsvImportSummary
import it.casachiara.app.data.PaymentEntity
import it.casachiara.app.data.PaymentRepository
import it.casachiara.app.data.SettingsManager
import it.casachiara.app.notifications.ReminderManager
import it.casachiara.app.util.CsvExporter
import it.casachiara.app.util.CsvImporter
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PaymentRepository(AppDatabase.getInstance(application), application)
    private val settingsManager = SettingsManager(application)
    private val reminderManager = ReminderManager(application)

    val uiState: StateFlow<SpesaFissaUiState> = combine(
        repository.payments,
        repository.occurrences
    ) { payments, occurrences ->
        SpesaFissaUiState(
            payments = payments,
            occurrences = occurrences,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpesaFissaUiState()
    )

    val settings: StateFlow<AppSettings> = settingsManager.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _pendingCsv = MutableStateFlow<String?>(null)
    val pendingCsv: StateFlow<String?> = _pendingCsv.asStateFlow()

    private val _importResult = MutableStateFlow<CsvImportSummary?>(null)
    val importResult: StateFlow<CsvImportSummary?> = _importResult.asStateFlow()

    init {
        viewModelScope.launch {
            val currentSettings = settingsManager.settings.first()
            reminderManager.updateSchedule(currentSettings.notificationsEnabled)
            repository.ensureOccurrences()
        }
    }

    fun ensureOccurrences() = launchOperation {
        repository.ensureOccurrences()
    }

    fun addPayment(payment: PaymentEntity, onSaved: (Long) -> Unit) = launchSavingOperation {
        val paymentId = repository.addPayment(payment)
        onSaved(paymentId)
    }

    fun updatePayment(payment: PaymentEntity, onSaved: () -> Unit) = launchSavingOperation {
        repository.updatePayment(payment)
        onSaved()
    }

    fun deletePayment(paymentId: Long, onDeleted: () -> Unit) = launchOperation {
        repository.deletePayment(paymentId)
        onDeleted()
    }

    fun setPaid(occurrenceId: Long, paid: Boolean, paidDate: LocalDate? = null) = launchOperation {
        repository.setPaid(occurrenceId, paid, paidDate = paidDate)
    }

    fun setNotificationsEnabled(enabled: Boolean) = launchOperation {
        settingsManager.setNotificationsEnabled(enabled)
        reminderManager.updateSchedule(enabled)
    }

    fun setDefaultReminderDays(days: Int) = launchOperation {
        settingsManager.setDefaultReminderDays(days)
    }

    fun setDarkModeEnabled(enabled: Boolean) = launchOperation {
        settingsManager.setDarkModeEnabled(enabled)
    }

    suspend fun exportCsv(periods: Set<YearMonth>): String {
        val rows = repository.exportRows(periods)
        return CsvExporter.create(rows, LocalDate.now())
    }

    fun importCsv(uri: Uri) = launchSavingOperation {
        _importResult.value = null
        val csv = withContext(Dispatchers.IO) {
            getApplication<Application>().contentResolver.openInputStream(uri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: throw IllegalArgumentException(getApplication<Application>().getString(R.string.main_error_import_open_file))
        }
        val rows = CsvImporter.parse(csv, getApplication())
        _importResult.value = repository.importCsv(rows)
    }

    fun clearImportResult() {
        _importResult.value = null
    }

    fun setPendingCsv(csv: String?) {
        _pendingCsv.value = csv
    }

    fun clearError() {
        _errorMessage.value = null
    }

    private fun launchSavingOperation(block: suspend () -> Unit) {
        if (_isSaving.value) return
        _isSaving.value = true
        viewModelScope.launch {
            try {
                block()
            } catch (error: Exception) {
                _errorMessage.value = error.localizedMessage ?: getApplication<Application>().getString(R.string.main_error_operation_failed)
            } finally {
                _isSaving.value = false
            }
        }
    }

    private fun launchOperation(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (error: Exception) {
                _errorMessage.value = error.localizedMessage ?: getApplication<Application>().getString(R.string.main_error_operation_failed)
            }
        }
    }
}

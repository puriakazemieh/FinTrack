package com.kazemieh.backup_export.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.backup_export.BackupManager
import com.kazemieh.backup_export.PlatformExporter
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.kazemieh.designsystem.component.model.UiText
import fintrack.core.designsystem.generated.resources.*
import kotlin.time.Clock
import com.kazemieh.common.model.PageRequest
import com.kazemieh.common.model.TransactionFilterParams
import com.kazemieh.common.model.TransactionWithRelations
import com.kazemieh.domain.repository.TransactionRepository
import com.kazemieh.designsystem.CalendarSystem
import com.kazemieh.common.DateFilterHelper
import com.kazemieh.common.DateFilterType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Job
import kotlinx.datetime.*

data class BackupExportState(
    val includePeople: Boolean = false,
    val calendar: CalendarSystem = CalendarSystem.JALALI,
    val currencies: List<String> = emptyList(),
    val filter: TransactionFilterParams? = null,
    val selectedRange: DateRange = DateRange.ALL,
    val isLoading: Boolean = false,
    val transactionCount: Int = 0
)

sealed interface BackupExportEffect {
    data class ShowMessage(val message: UiText) : BackupExportEffect
}

sealed interface BackupExportIntent {
    data class ShowPeople(val enabled: Boolean) : BackupExportIntent
    data class Configure(val system: CalendarSystem, val filter: TransactionFilterParams?) : BackupExportIntent
    data class ChangeRange(val range: DateRange) : BackupExportIntent
    data object ExportJson : BackupExportIntent
    data object ExportCsv : BackupExportIntent
    data object ExportExcel : BackupExportIntent
    data object ExportPdf : BackupExportIntent
    data class ImportJson(val content: String) : BackupExportIntent
}

class BackupExportViewModel(
    private val analytics: com.kazemieh.common.analytics.AnalyticsService,
    private val backupManager: BackupManager,
    private val ledger: TransactionRepository,
    private val platformExporter: PlatformExporter
) : ViewModel() {

    private val _state = MutableStateFlow(BackupExportState())
    val state = _state.asStateFlow()

    private val _effect = Channel<BackupExportEffect>()
    val effect = _effect.receiveAsFlow()

    private var loadingStats: Job? = null

    private suspend fun rows(): List<TransactionWithRelations> {
        val (start, end) = getTimestampsFromRange(state.value.selectedRange)
        return ledger.observeTransactions(state.value.filter ?: TransactionFilterParams(fromTimestamp = start, toTimestamp = end),
            PageRequest(Int.MAX_VALUE, 0)).first().items
    }

    private fun loadStats() {
        loadingStats?.cancel()
        loadingStats = viewModelScope.launch {
            val records = try {
                rows()
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                _effect.send(BackupExportEffect.ShowMessage(UiText.StringResourceText(Res.string.backup_export_failed,
                    listOf("CSV"))))
                return@launch
            }
            _state.update { it.copy(transactionCount = records.size,
                currencies = records.map { row -> row.transaction.currencyCode }.distinct()) }
        }
    }

    private suspend fun documentRows() = rows().map { row ->
        if (!state.value.includePeople || row.persons.isEmpty()) row.transaction
        else row.transaction.copy(description = listOfNotNull(row.transaction.description,
            row.persons.joinToString { it.name }).joinToString(" • "))
    }

    fun onIntent(intent: BackupExportIntent) {
        when (intent) {
            is BackupExportIntent.ShowPeople -> _state.update { it.copy(includePeople = intent.enabled) }
            is BackupExportIntent.Configure -> {
                _state.update { it.copy(calendar = intent.system, filter = intent.filter, includePeople = false, transactionCount = 0, currencies = emptyList()) }
                loadStats()
            }
            is BackupExportIntent.ChangeRange -> {
                _state.update { it.copy(selectedRange = intent.range) }
                loadStats()
            }
            BackupExportIntent.ExportJson -> if (state.value.filter == null) exportJson()
            BackupExportIntent.ExportCsv -> exportCsv()
            BackupExportIntent.ExportExcel -> exportExcel()
            BackupExportIntent.ExportPdf -> exportPdf()
            is BackupExportIntent.ImportJson -> importJson(intent.content)
        }
    }

    private fun importJson(content: String) {
        if (_state.value.isLoading) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                backupManager.importFromJson(content)
                analytics.track(com.kazemieh.common.analytics.ProductEvent.BackupRestored)
                _effect.send(BackupExportEffect.ShowMessage(UiText.StringResourceText(Res.string.backup_restore_success)))
                loadStats()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _effect.send(BackupExportEffect.ShowMessage(UiText.StringResourceText(Res.string.backup_restore_failed)))
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun exportJson() {
        if (_state.value.isLoading) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                val json = backupManager.exportToJson()
                platformExporter.shareText(json, "FinTrack Backup JSON")
                analytics.track(com.kazemieh.common.analytics.ProductEvent.BackupExportedLocal)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _effect.send(BackupExportEffect.ShowMessage(UiText.StringResourceText(Res.string.backup_export_failed, listOf("JSON"))))
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun exportCsv() {
        if (_state.value.isLoading) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                val csv = backupManager.exportToCsv(rows(), state.value.includePeople)
                val path = platformExporter.exportToCsv(csv)
                if (path != null) platformExporter.shareFile(path)
                else platformExporter.shareText(csv, "Darabin.csv")
                analytics.track(com.kazemieh.common.analytics.ProductEvent.BackupExportedLocal)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _effect.send(BackupExportEffect.ShowMessage(UiText.StringResourceText(Res.string.backup_export_failed, listOf("CSV"))))
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun exportExcel() {
        if (_state.value.isLoading) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                val transactions = documentRows()
                val path = platformExporter.exportToExcel(transactions)
                if (path != null) {
                    platformExporter.shareFile(path)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.BackupExportedLocal)
                } else {
                    _effect.send(BackupExportEffect.ShowMessage(UiText.StringResourceText(Res.string.backup_export_failed, listOf("Excel"))))
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _effect.send(BackupExportEffect.ShowMessage(UiText.StringResourceText(Res.string.backup_export_failed, listOf("Excel"))))
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun exportPdf() {
        if (_state.value.isLoading) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                val transactions = documentRows()
                val path = platformExporter.exportToPdf(transactions)
                if (path != null) {
                    platformExporter.shareFile(path)
                    analytics.track(com.kazemieh.common.analytics.ProductEvent.BackupExportedLocal)
                } else {
                    _effect.send(BackupExportEffect.ShowMessage(UiText.StringResourceText(Res.string.backup_export_failed, listOf("PDF"))))
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _effect.send(BackupExportEffect.ShowMessage(UiText.StringResourceText(Res.string.backup_export_failed, listOf("PDF"))))
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun getTimestampsFromRange(range: DateRange): Pair<Long?, Long?> {
        if (range == DateRange.ALL) return null to null
        val zone = TimeZone.currentSystemDefault()
        val today = Clock.System.todayIn(zone)
        val end = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds()
        val start = when (range) {
            DateRange.THIS_MONTH, DateRange.THIS_YEAR -> {
                val month = range == DateRange.THIS_MONTH
                if (state.value.calendar == CalendarSystem.JALALI)
                    DateFilterHelper.getRange(if (month) DateFilterType.THIS_MONTH else DateFilterType.THIS_YEAR)?.start
                else LocalDate(today.year, if (month) today.monthNumber else 1, 1).atStartOfDayIn(zone).toEpochMilliseconds()
            }
            else -> today.minus(if (range == DateRange.THREE_MONTHS) 3 else 6,
                DateTimeUnit.MONTH).atStartOfDayIn(zone).toEpochMilliseconds()
        }
        return start to end
    }
}

package com.nomoney.feature.backup

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomoney.backup.domain.RestoreResult
import com.nomoney.backup.usecase.CreateBackupUseCase
import com.nomoney.backup.usecase.RestoreBackupUseCase
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.reporting.export.ReportExportService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class BackupUiState(
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class BackupViewModel(
    private val createBackupUseCase: CreateBackupUseCase,
    private val restoreBackupUseCase: RestoreBackupUseCase,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val reportExportService: ReportExportService,
) : ViewModel() {

    private val _state = MutableStateFlow(BackupUiState())
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    fun exportBackup(onWriteJson: (String) -> Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            try {
                val json = createBackupUseCase()
                val written = onWriteJson(json)
                _state.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = if (written) "Respaldo JSON exportado" else null,
                        errorMessage = if (!written) "No se pudo guardar el archivo" else null,
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (err: Throwable) {
                _state.update {
                    it.copy(isBusy = false, errorMessage = err.message ?: "Error al exportar respaldo")
                }
            }
        }
    }

    fun exportCsv(onWriteCsv: (String) -> Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            try {
                val activeEntries = ledgerEntryRepository.getAll().first().filter { it.archivedAt == null }
                val csv = reportExportService.exportEntriesToCsv(activeEntries)
                val written = onWriteCsv(csv)
                _state.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = if (written) "Movimientos CSV exportados (${activeEntries.size})" else null,
                        errorMessage = if (!written) "No se pudo guardar el archivo CSV" else null,
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (err: Throwable) {
                _state.update {
                    it.copy(isBusy = false, errorMessage = err.message ?: "Error al exportar CSV")
                }
            }
        }
    }

    fun restoreBackup(json: String, confirmMissingMetadata: Boolean = false) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            try {
                when (val result = restoreBackupUseCase(json, confirmMissingMetadata)) {
                    RestoreResult.Success -> _state.update {
                        it.copy(isBusy = false, statusMessage = "Datos restaurados correctamente")
                    }
                    is RestoreResult.Failed -> _state.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = "Fallo al restaurar (${result.failedModule.name})",
                        )
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (err: Throwable) {
                _state.update {
                    it.copy(isBusy = false, errorMessage = err.message ?: "Archivo de respaldo inválido")
                }
            }
        }
    }
}

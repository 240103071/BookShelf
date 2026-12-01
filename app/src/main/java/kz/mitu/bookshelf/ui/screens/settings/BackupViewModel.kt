package kz.mitu.bookshelf.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.mitu.bookshelf.BookShelfApp
import kz.mitu.bookshelf.data.backup.BackupFormatException
import kz.mitu.bookshelf.data.backup.BackupRepository

sealed interface BackupMessage {
    data class Exported(val count: Int) : BackupMessage
    data class Imported(val added: Int, val skipped: Int) : BackupMessage
    data object ExportFailed : BackupMessage
    data object ImportFailed : BackupMessage
    data object InvalidFile : BackupMessage
}

data class BackupUiState(
    val isWorking: Boolean = false,
    val message: BackupMessage? = null
)

class BackupViewModel(
    private val backupRepository: BackupRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    fun exportLibrary(uri: String) {
        if (_uiState.value.isWorking) return
        _uiState.update { it.copy(isWorking = true, message = null) }
        viewModelScope.launch {
            val message = try {
                BackupMessage.Exported(backupRepository.exportLibrary(uri))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                BackupMessage.ExportFailed
            }
            _uiState.update { it.copy(isWorking = false, message = message) }
        }
    }

    fun importLibrary(uri: String) {
        if (_uiState.value.isWorking) return
        _uiState.update { it.copy(isWorking = true, message = null) }
        viewModelScope.launch {
            val message = try {
                val result = backupRepository.importLibrary(uri)
                BackupMessage.Imported(added = result.added, skipped = result.skipped)
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackupFormatException) {
                BackupMessage.InvalidFile
            } catch (e: Exception) {
                BackupMessage.ImportFailed
            }
            _uiState.update { it.copy(isWorking = false, message = message) }
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as BookShelfApp
                BackupViewModel(app.backupRepository)
            }
        }
    }
}

package kz.mitu.bookshelf.ui.screens.settings

import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kz.mitu.bookshelf.MainDispatcherRule
import kz.mitu.bookshelf.data.backup.BackupFormatException
import kz.mitu.bookshelf.data.backup.FakeBackupRepository
import kz.mitu.bookshelf.data.backup.ImportResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BackupViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeBackupRepository()
    private val viewModel = BackupViewModel(repository)

    @Test
    fun initialState_isIdle() {
        assertFalse(viewModel.uiState.value.isWorking)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun export_success_showsBookCount() {
        repository.exportCount = 12

        viewModel.exportLibrary("content://backup.json")

        assertEquals("content://backup.json", repository.lastUri)
        assertEquals(BackupMessage.Exported(12), viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.isWorking)
    }

    @Test
    fun export_failure_showsExportFailed() {
        repository.error = IOException("disk full")

        viewModel.exportLibrary("content://backup.json")

        assertEquals(BackupMessage.ExportFailed, viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.isWorking)
    }

    @Test
    fun import_success_showsImportedCount() {
        repository.importResult = ImportResult(added = 5, skipped = 0)

        viewModel.importLibrary("content://backup.json")

        assertEquals(BackupMessage.Imported(added = 5, skipped = 0), viewModel.uiState.value.message)
    }

    @Test
    fun import_withBooksAlreadyInLibrary_showsSkippedCount() {
        repository.importResult = ImportResult(added = 2, skipped = 3)

        viewModel.importLibrary("content://backup.json")

        assertEquals(BackupMessage.Imported(added = 2, skipped = 3), viewModel.uiState.value.message)
    }

    @Test
    fun import_wrongFile_showsInvalidFile() {
        repository.error = BackupFormatException("not a backup")

        viewModel.importLibrary("content://notes.json")

        assertEquals(BackupMessage.InvalidFile, viewModel.uiState.value.message)
    }

    @Test
    fun import_readError_showsImportFailed() {
        repository.error = IOException("cannot open")

        viewModel.importLibrary("content://backup.json")

        assertEquals(BackupMessage.ImportFailed, viewModel.uiState.value.message)
    }

    @Test
    fun whileWorking_showsProgress_andIgnoresSecondRequest() {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        repository.exportCount = 3

        viewModel.exportLibrary("content://first.json")
        viewModel.importLibrary("content://second.json")

        assertTrue(viewModel.uiState.value.isWorking)
        assertEquals(1, repository.callCount)

        gate.complete(Unit)

        assertFalse(viewModel.uiState.value.isWorking)
        assertEquals(BackupMessage.Exported(3), viewModel.uiState.value.message)
    }

    @Test
    fun onMessageShown_clearsMessage() {
        viewModel.exportLibrary("content://backup.json")

        viewModel.onMessageShown()

        assertNull(viewModel.uiState.value.message)
    }
}

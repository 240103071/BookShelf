package kz.mitu.bookshelf.data.backup

import kotlinx.coroutines.CompletableDeferred

class FakeBackupRepository : BackupRepository {
    var exportCount = 0
    var importResult = ImportResult(added = 0, skipped = 0)
    var error: Exception? = null
    var gate: CompletableDeferred<Unit>? = null
    var lastUri: String? = null
        private set
    var callCount = 0
        private set

    override suspend fun exportLibrary(uri: String): Int {
        before(uri)
        return exportCount
    }

    override suspend fun importLibrary(uri: String): ImportResult {
        before(uri)
        return importResult
    }

    private suspend fun before(uri: String) {
        callCount++
        lastUri = uri
        gate?.await()
        error?.let { throw it }
    }
}

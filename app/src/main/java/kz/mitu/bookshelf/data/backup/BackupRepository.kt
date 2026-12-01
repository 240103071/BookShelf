package kz.mitu.bookshelf.data.backup

import android.content.ContentResolver
import android.net.Uri
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface BackupRepository {
    suspend fun exportLibrary(uri: String): Int

    suspend fun importLibrary(uri: String): ImportResult
}

class FileBackupRepository(
    private val contentResolver: ContentResolver,
    private val libraryBackup: LibraryBackup
) : BackupRepository {
    override suspend fun exportLibrary(uri: String): Int = withContext(Dispatchers.IO) {
        val output = contentResolver.openOutputStream(Uri.parse(uri))
            ?: throw IOException("Cannot open the file")
        output.use { libraryBackup.exportTo(it) }
    }

    override suspend fun importLibrary(uri: String): ImportResult = withContext(Dispatchers.IO) {
        val input = contentResolver.openInputStream(Uri.parse(uri))
            ?: throw IOException("Cannot open the file")
        input.use { libraryBackup.importFrom(it) }
    }
}

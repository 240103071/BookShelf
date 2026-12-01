package kz.mitu.bookshelf.data.backup

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonParseException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.flow.first
import kz.mitu.bookshelf.data.model.Book
import kz.mitu.bookshelf.data.repository.BookRepository

class BackupFormatException(message: String) : Exception(message)

data class ImportResult(val added: Int, val skipped: Int)

class LibraryBackup(
    private val bookRepository: BookRepository,
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()
) {
    suspend fun exportTo(output: OutputStream): Int {
        val books = bookRepository.books.first()
        val backup = LibraryBackupDto(
            app = BACKUP_APP_NAME,
            version = BACKUP_VERSION,
            books = books.map { it.toBackupDto() }
        )
        output.bufferedWriter().use { writer -> gson.toJson(backup, writer) }
        return books.size
    }

    suspend fun importFrom(input: InputStream): ImportResult {
        val books = read(input)
        val existing = bookRepository.books.first().map { it.matchKey() }.toMutableSet()
        var added = 0
        var skipped = 0
        books.forEach { book ->
            if (existing.add(book.matchKey())) {
                bookRepository.addBook(book)
                added++
            } else {
                skipped++
            }
        }
        return ImportResult(added = added, skipped = skipped)
    }

    private fun read(input: InputStream): List<Book> {
        val backup = try {
            input.bufferedReader().use { reader -> gson.fromJson(reader, LibraryBackupDto::class.java) }
        } catch (e: JsonParseException) {
            throw BackupFormatException("The file is not valid JSON")
        }
        if (backup == null || backup.app != BACKUP_APP_NAME || backup.books == null) {
            throw BackupFormatException("The file is not a BookShelf backup")
        }
        return backup.books.mapNotNull { it.toBookOrNull() }
    }

    private fun Book.matchKey(): String =
        "${title.trim().lowercase()}|${author.trim().lowercase()}"
}

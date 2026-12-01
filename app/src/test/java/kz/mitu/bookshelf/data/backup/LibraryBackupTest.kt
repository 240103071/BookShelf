package kz.mitu.bookshelf.data.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.test.runTest
import kz.mitu.bookshelf.data.local.sampleBooks
import kz.mitu.bookshelf.data.model.BookStatus
import kz.mitu.bookshelf.data.repository.FakeBookRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class LibraryBackupTest {

    private suspend fun exportJson(repository: FakeBookRepository): String {
        val output = ByteArrayOutputStream()
        LibraryBackup(repository).exportTo(output)
        return output.toString(Charsets.UTF_8.name())
    }

    private suspend fun importJson(repository: FakeBookRepository, json: String): ImportResult =
        LibraryBackup(repository).importFrom(ByteArrayInputStream(json.toByteArray(Charsets.UTF_8)))

    @Test
    fun export_returnsBookCount_andWritesBackupHeader() = runTest {
        val repository = FakeBookRepository()
        val output = ByteArrayOutputStream()

        val count = LibraryBackup(repository).exportTo(output)

        assertEquals(sampleBooks.size, count)
        val json = output.toString(Charsets.UTF_8.name())
        assertTrue(json.contains("\"app\": \"BookShelf\""))
        assertTrue(json.contains("Crime and Punishment"))
    }

    @Test
    fun exportThenImport_intoEmptyLibrary_restoresAllBooks() = runTest {
        val json = exportJson(FakeBookRepository())
        val target = FakeBookRepository(initialBooks = emptyList())

        val result = importJson(target, json)

        assertEquals(ImportResult(added = sampleBooks.size, skipped = 0), result)
        assertEquals(sampleBooks.map { it.title }, target.currentBooks.map { it.title })
        assertEquals(sampleBooks.map { it.status }, target.currentBooks.map { it.status })
        assertEquals(sampleBooks.map { it.rating }, target.currentBooks.map { it.rating })
    }

    @Test
    fun import_skipsBooksAlreadyInLibrary() = runTest {
        val repository = FakeBookRepository()
        val json = exportJson(repository)

        val result = importJson(repository, json)

        assertEquals(ImportResult(added = 0, skipped = sampleBooks.size), result)
        assertEquals(sampleBooks.size, repository.currentBooks.size)
    }

    @Test
    fun import_fixesBadValues_andSkipsBooksWithoutTitle() = runTest {
        val json = """
            {
              "app": "BookShelf",
              "version": 1,
              "books": [
                { "title": "Abai Zholy", "author": "Mukhtar Auezov", "pages": -3, "rating": 9, "status": "LOST" },
                { "title": "   ", "author": "Nobody" }
              ]
            }
        """.trimIndent()
        val repository = FakeBookRepository(initialBooks = emptyList())

        val result = importJson(repository, json)

        assertEquals(ImportResult(added = 1, skipped = 0), result)
        val book = repository.currentBooks.single()
        assertEquals("Abai Zholy", book.title)
        assertEquals(0, book.pages)
        assertEquals(5, book.rating)
        assertEquals(BookStatus.WANT_TO_READ, book.status)
    }

    @Test
    fun import_notJson_throwsBackupFormatException() = runTest {
        assertFormatError("hello, this is not json")
    }

    @Test
    fun import_otherJson_throwsBackupFormatException() = runTest {
        assertFormatError("""{ "name": "my notes" }""")
    }

    @Test
    fun import_emptyFile_throwsBackupFormatException() = runTest {
        assertFormatError("")
    }

    private suspend fun assertFormatError(json: String) {
        val repository = FakeBookRepository(initialBooks = emptyList())
        try {
            importJson(repository, json)
            fail("BackupFormatException expected")
        } catch (e: BackupFormatException) {
            assertTrue(repository.currentBooks.isEmpty())
        }
    }
}

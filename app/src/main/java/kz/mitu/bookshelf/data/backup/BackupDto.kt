package kz.mitu.bookshelf.data.backup

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName
import kz.mitu.bookshelf.data.model.Book
import kz.mitu.bookshelf.data.model.BookStatus

const val BACKUP_APP_NAME = "BookShelf"
const val BACKUP_VERSION = 1

@Keep
data class LibraryBackupDto(
    @SerializedName("app") val app: String?,
    @SerializedName("version") val version: Int?,
    @SerializedName("books") val books: List<BookBackupDto>?
)

@Keep
data class BookBackupDto(
    @SerializedName("title") val title: String?,
    @SerializedName("author") val author: String?,
    @SerializedName("genre") val genre: String?,
    @SerializedName("pages") val pages: Int?,
    @SerializedName("rating") val rating: Int?,
    @SerializedName("status") val status: String?,
    @SerializedName("description") val description: String?
)

fun Book.toBackupDto(): BookBackupDto = BookBackupDto(
    title = title,
    author = author,
    genre = genre,
    pages = pages,
    rating = rating,
    status = status.name,
    description = description
)

fun BookBackupDto.toBookOrNull(): Book? {
    val title = title?.trim()
    if (title.isNullOrEmpty()) return null
    return Book(
        id = 0,
        title = title,
        author = author?.trim().orEmpty(),
        genre = genre?.trim().orEmpty(),
        pages = (pages ?: 0).coerceAtLeast(0),
        rating = (rating ?: 0).coerceIn(0, 5),
        status = BookStatus.entries.firstOrNull { it.name == status } ?: BookStatus.WANT_TO_READ,
        description = description.orEmpty()
    )
}

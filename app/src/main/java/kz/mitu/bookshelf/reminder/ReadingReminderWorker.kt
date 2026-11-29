package kz.mitu.bookshelf.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kz.mitu.bookshelf.BookShelfApp
import kz.mitu.bookshelf.data.model.BookStatus
import kz.mitu.bookshelf.data.repository.BookRepository

/**
 * Daily background task: counts the books with the "Reading" status in Room
 * and shows a reminder notification with that number.
 */
class ReadingReminderWorker(
    context: Context,
    params: WorkerParameters,
    private val bookRepository: BookRepository
) : CoroutineWorker(context, params) {

    // WorkManager creates workers with this constructor.
    constructor(context: Context, params: WorkerParameters) : this(
        context,
        params,
        (context.applicationContext as BookShelfApp).bookRepository
    )

    override suspend fun doWork(): Result = try {
        val readingCount = bookRepository.countByStatus(BookStatus.READING)
        val shown = ReminderNotifications.show(applicationContext, readingCount)
        Result.success(
            workDataOf(
                KEY_READING_COUNT to readingCount,
                KEY_NOTIFICATION_SHOWN to shown
            )
        )
    } catch (e: Exception) {
        if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
    }

    companion object {
        const val KEY_READING_COUNT = "reading_count"
        const val KEY_NOTIFICATION_SHOWN = "notification_shown"
        private const val MAX_ATTEMPTS = 3
    }
}

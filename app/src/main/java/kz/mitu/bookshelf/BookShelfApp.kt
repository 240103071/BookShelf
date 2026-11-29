package kz.mitu.bookshelf

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kz.mitu.bookshelf.data.local.BookDatabase
import kz.mitu.bookshelf.data.local.sampleBooks
import kz.mitu.bookshelf.data.local.toEntity
import kz.mitu.bookshelf.data.repository.BookRepository
import kz.mitu.bookshelf.data.repository.RoomBookRepository
import kz.mitu.bookshelf.data.settings.DataStoreSettingsRepository
import kz.mitu.bookshelf.data.settings.SettingsRepository
import kz.mitu.bookshelf.reminder.ReminderNotifications
import kz.mitu.bookshelf.reminder.ReminderScheduler
import kz.mitu.bookshelf.reminder.WorkManagerReminderScheduler

class BookShelfApp : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: BookDatabase by lazy { BookDatabase.getInstance(this) }

    val bookRepository: BookRepository by lazy { RoomBookRepository(database.bookDao()) }

    val settingsRepository: SettingsRepository by lazy { DataStoreSettingsRepository(this) }

    val reminderScheduler: ReminderScheduler by lazy { WorkManagerReminderScheduler(this) }

    override fun onCreate() {
        super.onCreate()
        ReminderNotifications.createChannel(this)
        seedDatabaseIfEmpty()
        restoreReminder()
    }

    private fun restoreReminder() {
        applicationScope.launch {
            if (settingsRepository.reminderEnabled.first()) reminderScheduler.schedule()
        }
    }

    private fun seedDatabaseIfEmpty() {
        applicationScope.launch {
            val dao = database.bookDao()
            if (dao.count() == 0) {
                dao.insertAll(sampleBooks.map { it.copy(id = 0).toEntity() })
            }
        }
    }
}

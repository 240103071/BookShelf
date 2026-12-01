package kz.mitu.bookshelf

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kz.mitu.bookshelf.data.backup.BackupRepository
import kz.mitu.bookshelf.data.backup.FileBackupRepository
import kz.mitu.bookshelf.data.backup.LibraryBackup
import kz.mitu.bookshelf.data.local.BookDatabase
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

    val backupRepository: BackupRepository by lazy {
        FileBackupRepository(contentResolver, LibraryBackup(bookRepository))
    }

    override fun onCreate() {
        super.onCreate()
        ReminderNotifications.createChannel(this)
        restoreReminder()
    }

    private fun restoreReminder() {
        applicationScope.launch {
            if (settingsRepository.reminderEnabled.first()) reminderScheduler.schedule()
        }
    }
}

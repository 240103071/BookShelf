package kz.mitu.bookshelf.reminder

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.test.runTest
import kz.mitu.bookshelf.data.local.sampleBooks
import kz.mitu.bookshelf.data.model.BookStatus
import kz.mitu.bookshelf.data.repository.BookRepository
import kz.mitu.bookshelf.data.repository.FakeBookRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ReadingReminderWorkerTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ReminderNotifications.createChannel(context)
    }

    private fun workerFactory(repository: BookRepository) = object : WorkerFactory() {
        override fun createWorker(
            appContext: Context,
            workerClassName: String,
            workerParameters: WorkerParameters
        ): ListenableWorker = ReadingReminderWorker(appContext, workerParameters, repository)
    }

    private fun buildWorker(repository: BookRepository): ReadingReminderWorker =
        TestListenableWorkerBuilder<ReadingReminderWorker>(context)
            .setWorkerFactory(workerFactory(repository))
            .build()

    private fun grantNotificationPermission() {
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun postedNotifications() =
        shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications

    @Test
    fun doWork_countsReadingBooks_andShowsNotification() = runTest {
        grantNotificationPermission()
        val repository = FakeBookRepository()
        val expected = sampleBooks.count { it.status == BookStatus.READING }

        val result = buildWorker(repository).doWork()

        assertTrue(result is ListenableWorker.Result.Success)
        val output = (result as ListenableWorker.Result.Success).outputData
        assertEquals(expected, output.getInt(ReadingReminderWorker.KEY_READING_COUNT, -1))
        assertTrue(output.getBoolean(ReadingReminderWorker.KEY_NOTIFICATION_SHOWN, false))

        val notifications = postedNotifications()
        assertEquals(1, notifications.size)
        val text = shadowOf(notifications.first()).contentText.toString()
        assertTrue(text, text.contains("$expected"))
    }

    @Test
    fun doWork_usesCurrentRoomData() = runTest {
        grantNotificationPermission()
        val repository = FakeBookRepository()
        repository.currentBooks.forEach { repository.updateStatus(it.id, BookStatus.READING) }

        val result = buildWorker(repository).doWork() as ListenableWorker.Result.Success

        assertEquals(
            sampleBooks.size,
            result.outputData.getInt(ReadingReminderWorker.KEY_READING_COUNT, -1)
        )
    }

    @Test
    fun doWork_withoutPermission_succeedsWithoutNotification() = runTest {
        shadowOf(context as Application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val result = buildWorker(FakeBookRepository()).doWork() as ListenableWorker.Result.Success

        assertFalse(result.outputData.getBoolean(ReadingReminderWorker.KEY_NOTIFICATION_SHOWN, true))
        assertTrue(postedNotifications().isEmpty())
    }

    @Test
    fun scheduler_enqueuesUniqueDailyWork_andCancelsIt() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder()
                .setExecutor(SynchronousExecutor())
                .setWorkerFactory(workerFactory(FakeBookRepository()))
                .build()
        )
        val workManager = WorkManager.getInstance(context)
        val scheduler = WorkManagerReminderScheduler(context)

        scheduler.schedule()
        scheduler.schedule() // KEEP: second call must not add a new request

        val infos = workManager
            .getWorkInfosForUniqueWork(WorkManagerReminderScheduler.WORK_NAME).get()
        assertEquals(1, infos.size)
        assertEquals(WorkInfo.State.ENQUEUED, infos.first().state)
        assertEquals(24 * 60 * 60 * 1000L, infos.first().periodicityInfo?.repeatIntervalMillis)

        scheduler.cancel()

        val afterCancel = workManager
            .getWorkInfosForUniqueWork(WorkManagerReminderScheduler.WORK_NAME).get()
        assertEquals(WorkInfo.State.CANCELLED, afterCancel.first().state)
    }
}

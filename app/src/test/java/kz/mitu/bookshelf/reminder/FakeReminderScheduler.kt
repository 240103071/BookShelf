package kz.mitu.bookshelf.reminder

class FakeReminderScheduler(scheduled: Boolean = false) : ReminderScheduler {
    var isScheduled: Boolean = scheduled
        private set

    var scheduleCalls: Int = 0
        private set

    var cancelCalls: Int = 0
        private set

    override fun schedule() {
        scheduleCalls++
        isScheduled = true
    }

    override fun cancel() {
        cancelCalls++
        isScheduled = false
    }
}

package space.sawn.reminder

import android.app.Application
import space.sawn.reminder.data.ReminderDatabase
import space.sawn.reminder.data.ReminderRepository
import space.sawn.reminder.data.SettingsStore
import space.sawn.reminder.reminders.ReminderNotifications
import space.sawn.reminder.reminders.ReminderScheduler

class ReminderApplication : Application() {
    val database by lazy { ReminderDatabase.create(this) }
    val settings by lazy { SettingsStore(this) }
    val scheduler by lazy { ReminderScheduler(this) }
    val repository by lazy { ReminderRepository(database.reminderDao(), scheduler, settings) }

    override fun onCreate() {
        super.onCreate()
        ReminderNotifications.createChannel(this)
    }
}

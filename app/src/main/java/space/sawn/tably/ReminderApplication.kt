package space.sawn.tably

import android.app.Application
import space.sawn.tably.data.ReminderDatabase
import space.sawn.tably.data.ReminderRepository
import space.sawn.tably.data.SettingsStore
import space.sawn.tably.reminders.ReminderNotifications
import space.sawn.tably.reminders.ReminderScheduler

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

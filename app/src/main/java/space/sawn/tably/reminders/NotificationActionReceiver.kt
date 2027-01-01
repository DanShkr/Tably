package space.sawn.tably.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import space.sawn.tably.ReminderApplication
import space.sawn.tably.data.DoseStatus

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TAKEN && intent.action != ACTION_SNOOZE) return
        val medicationId = intent.getLongExtra(ReminderReceiver.EXTRA_MEDICATION_ID, 0L)
        val scheduledFor = intent.getLongExtra(ReminderReceiver.EXTRA_SCHEDULED_FOR, 0L)
        if (medicationId == 0L || scheduledFor == 0L) return
        val app = context.applicationContext as ReminderApplication
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_TAKEN -> app.repository.markDose(medicationId, scheduledFor, DoseStatus.TAKEN)
                    ACTION_SNOOZE -> {
                        app.scheduler.snooze(medicationId, scheduledFor)
                        ReminderNotifications.cancel(context, medicationId, scheduledFor)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TAKEN = "space.sawn.tably.action.TAKEN"
        const val ACTION_SNOOZE = "space.sawn.tably.action.SNOOZE"
    }
}

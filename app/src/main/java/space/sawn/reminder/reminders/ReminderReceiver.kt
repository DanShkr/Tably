package space.sawn.reminder.reminders

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import space.sawn.reminder.ReminderApplication

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMIND) return
        val medicationId = intent.getLongExtra(EXTRA_MEDICATION_ID, 0L)
        val scheduledFor = intent.getLongExtra(EXTRA_SCHEDULED_FOR, 0L)
        if (medicationId == 0L || scheduledFor == 0L) return
        val pendingResult = goAsync()
        val app = context.applicationContext as ReminderApplication
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app.repository.medication(medicationId)?.let { medication ->
                    app.scheduler.scheduleNext(medication)
                    val notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                        PackageManager.PERMISSION_GRANTED
                    if (medication.enabled && notificationsGranted) {
                        ReminderNotifications.show(
                            context = context,
                            medication = medication,
                            scheduledFor = scheduledFor,
                            showName = app.settings.showMedicationNames.first(),
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "space.sawn.reminder.action.REMIND"
        const val EXTRA_MEDICATION_ID = "medication_id"
        const val EXTRA_SCHEDULED_FOR = "scheduled_for"
        const val EXTRA_SNOOZE = "snooze"
    }
}

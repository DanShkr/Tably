package space.sawn.tably.reminders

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
import space.sawn.tably.ReminderApplication
import space.sawn.tably.data.hasEnded
import java.time.LocalDate

class RefillReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REFILL) return
        val medicationId = intent.getLongExtra(EXTRA_MEDICATION_ID, 0L)
        if (medicationId == 0L) return
        val pendingResult = goAsync()
        val app = context.applicationContext as ReminderApplication
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val medication = app.repository.medication(medicationId) ?: return@launch
                val notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
                if (medication.enabled && !medication.hasEnded(LocalDate.now()) && notificationsGranted) {
                    ReminderNotifications.showRefill(
                        context = context,
                        medication = medication,
                        showName = app.settings.showMedicationNames.first(),
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFILL = "space.sawn.tably.action.REFILL"
        const val EXTRA_MEDICATION_ID = "medication_id"
    }
}

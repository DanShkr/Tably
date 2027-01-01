package space.sawn.tably.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import space.sawn.tably.data.MedicationEntity
import space.sawn.tably.data.nextOccurrence
import space.sawn.tably.data.refillReminderAt
import java.time.ZonedDateTime

class ReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun scheduleNext(medication: MedicationEntity, after: ZonedDateTime, completed: Set<Long>) {
        pendingIntent(medication.id, 0, false).cancel()
        if (!medication.enabled || medication.reminderTimes.isEmpty()) return
        val next = runCatching { nextOccurrence(medication, after, completed) }.getOrNull() ?: return
        schedule(
            triggerAt = next.toInstant().toEpochMilli(),
            pendingIntent = pendingIntent(medication.id, next.toInstant().toEpochMilli(), false),
        )
    }

    fun scheduleRefill(medication: MedicationEntity, after: ZonedDateTime, completed: Set<Long>) {
        refillPendingIntent(medication.id).cancel()
        if (!medication.enabled) return
        val next = refillReminderAt(medication, after, completed) ?: return
        schedule(next.toInstant().toEpochMilli(), refillPendingIntent(medication.id))
    }

    fun snooze(medicationId: Long, scheduledFor: Long) {
        val triggerAt = System.currentTimeMillis() + SNOOZE_MILLIS
        schedule(
            triggerAt = triggerAt,
            pendingIntent = pendingIntent(medicationId, scheduledFor, true),
        )
    }

    fun dismiss(medicationId: Long, scheduledFor: Long) {
        ReminderNotifications.cancel(context, medicationId, scheduledFor)
    }

    fun cancel(medicationId: Long) {
        pendingIntent(medicationId, 0, false).cancel()
        pendingIntent(medicationId, 0, true).cancel()
        refillPendingIntent(medicationId).cancel()
    }

    private fun refillPendingIntent(medicationId: Long): PendingIntent {
        val intent = Intent(context, RefillReceiver::class.java).apply {
            action = RefillReceiver.ACTION_REFILL
            data = Uri.parse("reminder://refill/$medicationId")
            putExtra(RefillReceiver.EXTRA_MEDICATION_ID, medicationId)
        }
        return PendingIntent.getBroadcast(
            context,
            medicationId.hashCode() + REFILL_REQUEST_OFFSET,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun schedule(triggerAt: Long, pendingIntent: PendingIntent) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    private fun pendingIntent(medicationId: Long, scheduledFor: Long, snooze: Boolean): PendingIntent {
        val kind = if (snooze) "snooze" else "reminder"
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_REMIND
            data = Uri.parse("reminder://$kind/$medicationId")
            putExtra(ReminderReceiver.EXTRA_MEDICATION_ID, medicationId)
            putExtra(ReminderReceiver.EXTRA_SCHEDULED_FOR, scheduledFor)
            putExtra(ReminderReceiver.EXTRA_SNOOZE, snooze)
        }
        val requestCode = medicationId.hashCode() + if (snooze) SNOOZE_REQUEST_OFFSET else 0
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun PendingIntent.cancel() {
        alarmManager.cancel(this)
        cancel()
    }

    companion object {
        const val SNOOZE_MILLIS = 10 * 60 * 1000L
        private const val SNOOZE_REQUEST_OFFSET = 1_000_000
        private const val REFILL_REQUEST_OFFSET = 2_000_000
    }
}

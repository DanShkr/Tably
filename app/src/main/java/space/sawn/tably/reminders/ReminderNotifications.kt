package space.sawn.tably.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import space.sawn.tably.MainActivity
import space.sawn.tably.R
import space.sawn.tably.data.MedicationEntity
import space.sawn.tably.data.doseNote

object ReminderNotifications {
    private const val CHANNEL_ID = "medication_reminders"
    private const val REFILL_NOTIFICATION_OFFSET = 100_000

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_description)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun show(context: Context, medication: MedicationEntity, scheduledFor: Long, showName: Boolean) {
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val pills = medication.pillsPerDose
        val details = if (medication.pillCount != null) {
            listOf(medication.name, context.resources.getQuantityString(R.plurals.pills, pills, pills), medication.dose.doseNote(pills))
        } else {
            listOf(medication.name, medication.dose)
        }.filter { it.isNotBlank() }.joinToString(" · ")
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(if (showName) details else context.getString(R.string.notification_body))
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    if (showName) details else context.getString(R.string.notification_body),
                ),
            )
            .setContentIntent(contentIntent)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .addAction(
                R.drawable.lucide_clock,
                context.getString(R.string.snooze_action),
                actionIntent(context, medication.id, scheduledFor, NotificationActionReceiver.ACTION_SNOOZE),
            )
            .addAction(
                R.drawable.lucide_check,
                context.getString(R.string.taken),
                actionIntent(context, medication.id, scheduledFor, NotificationActionReceiver.ACTION_TAKEN),
            )
            .build()
        context.getSystemService(NotificationManager::class.java).notify(notificationId(medication.id, scheduledFor), notification)
    }

    fun showRefill(context: Context, medication: MedicationEntity, showName: Boolean) {
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.refill_notification_title))
            .setContentText(if (showName) medication.name else context.getString(R.string.refill_notification_body))
            .setContentIntent(contentIntent)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java)
            .notify(REFILL_NOTIFICATION_OFFSET + medication.id.hashCode(), notification)
    }

    fun cancel(context: Context, medicationId: Long, scheduledFor: Long) {
        context.getSystemService(NotificationManager::class.java).cancel(notificationId(medicationId, scheduledFor))
    }

    private fun actionIntent(context: Context, medicationId: Long, scheduledFor: Long, action: String): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            data = Uri.parse("reminder://action/$action/$medicationId/$scheduledFor")
            putExtra(ReminderReceiver.EXTRA_MEDICATION_ID, medicationId)
            putExtra(ReminderReceiver.EXTRA_SCHEDULED_FOR, scheduledFor)
        }
        return PendingIntent.getBroadcast(
            context,
            notificationId(medicationId, scheduledFor) + action.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun notificationId(medicationId: Long, scheduledFor: Long): Int =
        (medicationId * 1_000_003L xor scheduledFor).hashCode()
}

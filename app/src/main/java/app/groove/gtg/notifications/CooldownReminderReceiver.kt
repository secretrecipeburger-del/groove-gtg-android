package app.groove.gtg.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.groove.gtg.MainActivity
import app.groove.gtg.R

class CooldownReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val exerciseName = intent.getStringExtra(EXTRA_EXERCISE_NAME) ?: "your next set"
        val targetReps = intent.getIntExtra(EXTRA_TARGET_REPS, 0)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ReminderScheduler.ensureChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = if (targetReps > 0) {
            "Ready for $targetReps fresh reps of $exerciseName. Keep it crisp!"
        } else {
            "You're rested for $exerciseName. Keep it sub-maximal and crisp!"
        }

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_groove)
            .setContentTitle("Groove: Rest Complete")
            .setContentText(bodyText)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    companion object {
        const val EXTRA_EXERCISE_NAME = "extra_exercise_name"
        const val EXTRA_TARGET_REPS = "extra_target_reps"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}

object ReminderScheduler {
    const val CHANNEL_ID = "gtg_set_reminders"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.reminder_channel_description)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun scheduleReminder(
        context: Context,
        exerciseId: String,
        exerciseName: String,
        targetReps: Int,
        triggerAtMillis: Long
    ) {
        ensureChannel(context)
        val requestCode = exerciseId.hashCode()
        val intent = Intent(context, CooldownReminderReceiver::class.java).apply {
            putExtra(CooldownReminderReceiver.EXTRA_EXERCISE_NAME, exerciseName)
            putExtra(CooldownReminderReceiver.EXTRA_TARGET_REPS, targetReps)
            putExtra(CooldownReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    fun cancelReminder(context: Context, exerciseId: String) {
        val requestCode = exerciseId.hashCode()
        val intent = Intent(context, CooldownReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }
}

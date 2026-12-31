package com.isaacthevibecoder.focusdiscipline.platform

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import com.isaacthevibecoder.focusdiscipline.FocusDisciplineApplication
import com.isaacthevibecoder.focusdiscipline.MainActivity
import com.isaacthevibecoder.focusdiscipline.R
import com.isaacthevibecoder.focusdiscipline.data.Commitment
import com.isaacthevibecoder.focusdiscipline.data.DayRecord
import com.isaacthevibecoder.focusdiscipline.data.ReminderSync
import com.isaacthevibecoder.focusdiscipline.data.TaskType
import com.isaacthevibecoder.focusdiscipline.domain.nextReminder
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

private const val CHANNEL = "reminders"
private const val EXTRA_ID = "commitmentId"
private const val EXTRA_DATE = "date"

/** Sets one Android alarm per task, for its next reminder. */
class AlarmReminders(private val context: Context) : ReminderSync {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    override fun sync(commitment: Commitment, records: List<DayRecord>, after: LocalDateTime) {
        val at = nextReminder(commitment, records, after)
        if (at == null) {
            cancel(commitment.id)
            return
        }
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = alarmIntent(commitment.id, at.toLocalDate())
        // Android 12 and newer may not allow exact alarms. The reminder can then be late.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, intent)
        }
    }

    override fun cancel(commitmentId: Long) {
        alarms.cancel(alarmIntent(commitmentId, null))
    }

    private fun alarmIntent(id: Long, date: LocalDate?): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setData(Uri.parse("focusdiscipline://reminder/$id"))
            .putExtra(EXTRA_ID, id)
        if (date != null) intent.putExtra(EXTRA_DATE, date.toEpochDay())
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

fun createReminderChannel(context: Context) {
    val channel = NotificationChannel(
        CHANNEL,
        context.getString(R.string.reminder_channel),
        NotificationManager.IMPORTANCE_HIGH,
    )
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}

private fun showReminder(context: Context, commitment: Commitment) {
    val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
    val time = commitment.time?.format(DateTimeFormatter.ofPattern(pattern))
    val text = when {
        commitment.type == TaskType.SCHEDULED && time != null ->
            context.getString(R.string.reminder_scheduled, time)
        commitment.type == TaskType.DEADLINE && time != null ->
            context.getString(R.string.reminder_deadline, time)
        else -> context.getString(R.string.reminder_anytime)
    }
    val open = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = Notification.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_notification)
        .setColor(context.getColor(R.color.burgundy))
        .setContentTitle(commitment.title)
        .setContentText(text)
        .setContentIntent(open)
        .setAutoCancel(true)
        .build()
    try {
        context.getSystemService(NotificationManager::class.java)
            .notify(commitment.id.toInt(), notification)
    } catch (denied: SecurityException) {
        // The user has turned notifications off.
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, -1)
        val date = LocalDate.ofEpochDay(intent.getLongExtra(EXTRA_DATE, 0))
        val app = context.applicationContext as FocusDisciplineApplication
        val pending = goAsync()
        app.scope.launch {
            try {
                app.repository.reminderDue(id, date)?.let { showReminder(app, it) }
            } finally {
                pending.finish()
            }
        }
    }
}

/** Android forgets alarms on restart, so they are set again here. */
class RestoreRemindersReceiver : BroadcastReceiver() {
    private val handled = setOf(
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
        Intent.ACTION_TIME_CHANGED,
        Intent.ACTION_TIMEZONE_CHANGED,
    )

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in handled) return
        val app = context.applicationContext as FocusDisciplineApplication
        val pending = goAsync()
        app.scope.launch {
            try {
                app.repository.syncReminders()
            } finally {
                pending.finish()
            }
        }
    }
}

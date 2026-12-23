package com.example.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.AgendaItemEntity
import com.example.data.model.AlertMode
import com.example.data.model.ChecklistTaskEntity
import com.example.util.DateTimeUtils
import kotlin.math.abs

data class TaskReminderPlan(
    val twoDayFireAtMillis: Long?,
    val fourHourFireAtMillis: Long?,
    val fireImmediately: Boolean
)

class AlarmScheduler(private val context: Context) {

    companion object {
        const val CHANNEL_REMINDERS = "memento_reminders_v2"
        const val CHANNEL_ALARMS = "memento_alarms_v2"
        private const val LEGACY_CHANNEL_REMINDERS = "aura_reminders_channel"
        private const val LEGACY_CHANNEL_ALARMS = "aura_alarms_channel"

        const val EXTRA_ITEM_ID = "extra_item_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_NOTES = "extra_notes"
        const val EXTRA_ALERT_MODE = "extra_alert_mode"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val EXTRA_SOUND_URI = "extra_sound_uri"

        const val EXTRA_IS_TASK_SPOILER = "extra_is_task_spoiler"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TASK_DUE_MILLIS = "extra_task_due_millis"

        const val SPOILER_MESSAGE = "¡Spoiler: vas tarde!"
        const val MEMENTO_RED_COLOR = 0xFFEF233C.toInt()
        const val TWO_DAYS_MILLIS = 48L * 3_600_000L
        const val FOUR_HOURS_MILLIS = 4L * 3_600_000L
        private const val TASK_REQUEST_CODE_BASE = 1_000_000

        fun defaultMementoAlarmUriString(context: Context): String =
            "android.resource://${context.packageName}/${R.raw.alarm_pulso_memento}"

        fun computeTaskReminderPlan(
            dueAtMillis: Long,
            nowMillis: Long = System.currentTimeMillis()
        ): TaskReminderPlan {
            val remaining = dueAtMillis - nowMillis
            if (remaining <= 0L) {
                return TaskReminderPlan(
                    twoDayFireAtMillis = null,
                    fourHourFireAtMillis = null,
                    fireImmediately = false
                )
            }
            return when {
                remaining <= FOUR_HOURS_MILLIS -> TaskReminderPlan(
                    twoDayFireAtMillis = null,
                    fourHourFireAtMillis = null,
                    fireImmediately = true
                )
                remaining <= TWO_DAYS_MILLIS -> TaskReminderPlan(
                    twoDayFireAtMillis = null,
                    fourHourFireAtMillis = dueAtMillis - FOUR_HOURS_MILLIS,
                    fireImmediately = false
                )
                else -> TaskReminderPlan(
                    twoDayFireAtMillis = dueAtMillis - TWO_DAYS_MILLIS,
                    fourHourFireAtMillis = dueAtMillis - FOUR_HOURS_MILLIS,
                    fireImmediately = false
                )
            }
        }
    }

    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        // Remove old channels so Android 8+ applies updated sound and audio attributes
        runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_REMINDERS) }
        runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_ALARMS) }

        val reminderSound = runCatching {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }.getOrNull() ?: runCatching {
            Uri.parse("android.resource://${context.packageName}/${R.raw.alarm_campana_zen}")
        }.getOrNull()
        val reminderAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_reminders_desc)
            setSound(reminderSound, reminderAttributes)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 220, 120, 220)
        }

        val alarmSound = runCatching {
            Uri.parse(defaultMementoAlarmUriString(context))
        }.getOrNull() ?: runCatching {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }.getOrNull()
        val alarmAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARMS,
            context.getString(R.string.channel_alarms_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_alarms_desc)
            setSound(alarmSound, alarmAttributes)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 250, 500, 250, 500)
        }

        manager.createNotificationChannel(reminderChannel)
        manager.createNotificationChannel(alarmChannel)
    }

    fun ensureAlarmChannelForSound(soundUriString: String?): String {
        if (soundUriString.isNullOrBlank() || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            ensureNotificationChannels()
            return CHANNEL_ALARMS
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return CHANNEL_ALARMS
        val channelId = "${CHANNEL_ALARMS}_${abs(soundUriString.hashCode())}"
        if (manager.getNotificationChannel(channelId) == null) {
            val parsedUri = runCatching { Uri.parse(soundUriString) }.getOrNull()
                ?: Uri.parse(defaultMementoAlarmUriString(context))
            val alarmAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                channelId,
                context.getString(R.string.channel_alarms_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_alarms_desc)
                setSound(parsedUri, alarmAttributes)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 250, 500, 250, 500)
            }
            manager.createNotificationChannel(channel)
        }
        return channelId
    }

    fun hasNotificationPermission(): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        if (!runtimeGranted) return false
        return runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(true)
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager?.canScheduleExactAlarms() == true
        } else {
            true
        }
    }

    fun schedule(item: AgendaItemEntity) {
        cancel(item.id)
        if (!item.isAlarmActive || item.isCompleted) return
        val fireAtMillis = item.scheduledFireAtMillis
        if (fireAtMillis <= System.currentTimeMillis()) return

        scheduleInternal(
            itemId = item.id,
            title = item.title,
            notes = item.notes,
            alertMode = item.alertMode,
            fireAtMillis = fireAtMillis,
            soundUri = item.soundUri,
            isSnooze = false
        )
    }

    fun scheduleSnooze(
        itemId: Long,
        title: String,
        notes: String,
        alertMode: AlertMode,
        soundUri: String = "",
        minutes: Int = 10
    ) {
        val fireAt = System.currentTimeMillis() + minutes * 60_000L
        scheduleInternal(
            itemId = itemId,
            title = title,
            notes = notes,
            alertMode = alertMode,
            fireAtMillis = fireAt,
            soundUri = soundUri,
            isSnooze = true
        )
    }

    fun scheduleChecklistTask(
        task: ChecklistTaskEntity,
        triggerImmediateIfUnder4Hours: Boolean = true
    ) {
        cancelChecklistTaskAlarms(task.id)
        if (task.isCompleted) return
        val dueAtMillis = task.dueAtMillis ?: return

        val plan = computeTaskReminderPlan(dueAtMillis = dueAtMillis)
        if (plan.fireImmediately && triggerImmediateIfUnder4Hours) {
            showTaskSpoilerNotification(
                taskId = task.id,
                taskTitle = task.title,
                dueAtMillis = dueAtMillis,
                notifIdOffset = 1
            )
            return
        }

        plan.twoDayFireAtMillis?.let { fireAt ->
            scheduleTaskSpoilerAlarm(
                taskId = task.id,
                taskTitle = task.title,
                dueAtMillis = dueAtMillis,
                fireAtMillis = fireAt,
                slotOffset = 0
            )
        }
        plan.fourHourFireAtMillis?.let { fireAt ->
            scheduleTaskSpoilerAlarm(
                taskId = task.id,
                taskTitle = task.title,
                dueAtMillis = dueAtMillis,
                fireAtMillis = fireAt,
                slotOffset = 1
            )
        }
    }

    fun cancelChecklistTaskAlarms(taskId: Long) {
        val manager = alarmManager ?: return
        for (slotOffset in 0..1) {
            val requestCode = TASK_REQUEST_CODE_BASE + (taskId.toInt() * 2) + slotOffset
            val intent = Intent(context, ReminderBroadcastReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                manager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    fun showTaskSpoilerNotification(
        taskId: Long,
        taskTitle: String,
        dueAtMillis: Long,
        notifIdOffset: Int
    ): Boolean {
        ensureNotificationChannels()
        if (!hasNotificationPermission()) return false

        val notificationId = TASK_REQUEST_CODE_BASE + (taskId.toInt() * 2) + notifIdOffset
        val openAppIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dueText = if (dueAtMillis > 0L) {
            " · Vence: ${DateTimeUtils.formatTaskDueLima(dueAtMillis)}"
        } else {
            ""
        }
        val bodyText = "$taskTitle$dueText"

        val reminderSound = runCatching {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }.getOrNull() ?: runCatching {
            Uri.parse("android.resource://${context.packageName}/${R.raw.alarm_campana_zen}")
        }.getOrNull()

        val customNotification = runCatching {
            val customView = RemoteViews(context.packageName, R.layout.notification_memento_task).apply {
                setTextViewText(R.id.notif_task_header, "MEMENTO · RECORDATORIO")
                setTextViewText(R.id.notif_task_title, SPOILER_MESSAGE)
                setTextViewText(R.id.notif_task_body, bodyText)
            }
            NotificationCompat.Builder(context, CHANNEL_REMINDERS)
                .setSmallIcon(R.drawable.ic_stat_memento)
                .setColor(MEMENTO_RED_COLOR)
                .setContentTitle(SPOILER_MESSAGE)
                .setContentText(bodyText)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(customView)
                .setCustomBigContentView(customView)
                .setContentIntent(openAppIntent)
                .setAutoCancel(true)
                .setSound(reminderSound)
                .setVibrate(longArrayOf(0, 220, 120, 220))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build()
        }.getOrNull()

        val fallbackNotification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_memento)
            .setColor(MEMENTO_RED_COLOR)
            .setContentTitle(SPOILER_MESSAGE)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setSound(reminderSound)
            .setVibrate(longArrayOf(0, 220, 120, 220))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val nm = NotificationManagerCompat.from(context)
        return try {
            nm.cancel(notificationId)
            nm.notify(notificationId, customNotification ?: fallbackNotification)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            runCatching {
                nm.notify(notificationId, fallbackNotification)
                true
            }.getOrDefault(false)
        }
    }

    fun showPreviewAlarmNotification(
        title: String,
        notes: String,
        soundUriString: String
    ): Boolean {
        ensureNotificationChannels()
        if (!hasNotificationPermission()) return false

        val previewId = TASK_REQUEST_CODE_BASE + 900_002
        val effectiveSoundUri = soundUriString.ifBlank { defaultMementoAlarmUriString(context) }
        val channelId = ensureAlarmChannelForSound(effectiveSoundUri)

        val openAppIntent = PendingIntent.getActivity(
            context,
            previewId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmSound = runCatching { Uri.parse(effectiveSoundUri) }.getOrNull()
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val customNotification = runCatching {
            val customAlarmView = RemoteViews(context.packageName, R.layout.notification_memento_alarm).apply {
                setTextViewText(R.id.notif_alarm_header, "MEMENTO · ALARMA")
                setTextViewText(R.id.notif_alarm_title, "Alarma: $title")
                setTextViewText(R.id.notif_alarm_body, notes)
            }
            NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_memento)
                .setColor(MEMENTO_RED_COLOR)
                .setContentTitle("Alarma: $title")
                .setContentText(notes)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(customAlarmView)
                .setCustomBigContentView(customAlarmView)
                .setContentIntent(openAppIntent)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setSound(alarmSound)
                .setVibrate(longArrayOf(0, 500, 250, 500))
                .addAction(
                    android.R.drawable.ic_popup_reminder,
                    context.getString(R.string.action_snooze_10),
                    openAppIntent
                )
                .addAction(
                    android.R.drawable.checkbox_on_background,
                    context.getString(R.string.action_dismiss_alarm),
                    openAppIntent
                )
                .build()
        }.getOrNull()

        val fallbackNotification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_memento)
            .setColor(MEMENTO_RED_COLOR)
            .setContentTitle("Alarma: $title")
            .setContentText(notes)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notes))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(alarmSound)
            .setVibrate(longArrayOf(0, 500, 250, 500))
            .addAction(
                android.R.drawable.ic_popup_reminder,
                context.getString(R.string.action_snooze_10),
                openAppIntent
            )
            .addAction(
                android.R.drawable.checkbox_on_background,
                context.getString(R.string.action_dismiss_alarm),
                openAppIntent
            )
            .build()

        val nm = NotificationManagerCompat.from(context)
        return try {
            nm.cancel(previewId)
            nm.notify(previewId, customNotification ?: fallbackNotification)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            runCatching {
                nm.notify(previewId, fallbackNotification)
                true
            }.getOrDefault(false)
        }
    }

    fun playPreviewNotificationSound(): SoundPlaybackResult =
        MementoSoundPlayer.playNotification(context)

    fun playPreviewAlarmSound(soundUriString: String): SoundPlaybackResult =
        MementoSoundPlayer.playAlarm(
            context = context,
            soundUriString = soundUriString,
            looping = false,
            maxDurationMs = 8_000L,
            isPreview = true
        )

    fun stopActiveSound() {
        MementoSoundPlayer.stop()
    }

    private fun scheduleTaskSpoilerAlarm(
        taskId: Long,
        taskTitle: String,
        dueAtMillis: Long,
        fireAtMillis: Long,
        slotOffset: Int
    ) {
        val manager = alarmManager ?: return
        ensureNotificationChannels()

        val requestCode = TASK_REQUEST_CODE_BASE + (taskId.toInt() * 2) + slotOffset
        val receiverIntent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            putExtra(EXTRA_IS_TASK_SPOILER, true)
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TITLE, taskTitle)
            putExtra(EXTRA_TASK_DUE_MILLIS, dueAtMillis)
            putExtra(EXTRA_IS_SNOOZE, slotOffset == 1)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (canScheduleExactAlarms()) {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    fireAtMillis,
                    pendingIntent
                )
            } else {
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    fireAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                fireAtMillis,
                pendingIntent
            )
        }
    }

    private fun scheduleInternal(
        itemId: Long,
        title: String,
        notes: String,
        alertMode: AlertMode,
        fireAtMillis: Long,
        soundUri: String,
        isSnooze: Boolean
    ) {
        val manager = alarmManager ?: return
        ensureNotificationChannels()
        if (alertMode == AlertMode.ALARM && soundUri.isNotBlank()) {
            ensureAlarmChannelForSound(soundUri)
        }

        val receiverIntent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            putExtra(EXTRA_ITEM_ID, itemId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_NOTES, notes)
            putExtra(EXTRA_ALERT_MODE, alertMode.name)
            putExtra(EXTRA_SOUND_URI, soundUri)
            putExtra(EXTRA_IS_SNOOZE, isSnooze)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            itemId.toInt(),
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            itemId.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_ITEM_ID, itemId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = canScheduleExactAlarms()
        try {
            if (canExact) {
                if (alertMode == AlertMode.ALARM) {
                    manager.setAlarmClock(
                        AlarmManager.AlarmClockInfo(fireAtMillis, showIntent),
                        pendingIntent
                    )
                } else {
                    manager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        fireAtMillis,
                        pendingIntent
                    )
                }
            } else {
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    fireAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                fireAtMillis,
                pendingIntent
            )
        }
    }

    fun cancel(itemId: Long) {
        val manager = alarmManager ?: return
        val intent = Intent(context, ReminderBroadcastReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            itemId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            manager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}

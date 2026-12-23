package com.example.alarm

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AuraDatabase
import com.example.data.model.AlertMode
import com.example.data.model.RepeatRule
import com.example.util.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val scheduler = AlarmScheduler(context)
        scheduler.ensureNotificationChannels()

        if (intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_TASK_SPOILER, false)) {
            val taskId = intent.getLongExtra(AlarmScheduler.EXTRA_TASK_ID, -1L)
            val taskTitle = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE)
                ?: context.getString(R.string.app_name)
            val dueMillis = intent.getLongExtra(AlarmScheduler.EXTRA_TASK_DUE_MILLIS, 0L)
            val isFourHourSlot = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)
            if (taskId > 0L) {
                scheduler.showTaskSpoilerNotification(
                    taskId = taskId,
                    taskTitle = taskTitle,
                    dueAtMillis = dueMillis,
                    notifIdOffset = if (isFourHourSlot) 1 else 0
                )
                MementoSoundPlayer.playNotification(context)
            }
            return
        }

        val itemId = intent.getLongExtra(AlarmScheduler.EXTRA_ITEM_ID, -1L)
        if (itemId <= 0L) return

        val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE)
            ?: context.getString(R.string.app_name)
        val notes = intent.getStringExtra(AlarmScheduler.EXTRA_NOTES).orEmpty()
        val modeName = intent.getStringExtra(AlarmScheduler.EXTRA_ALERT_MODE)
            ?: AlertMode.NOTIFICATION.name
        val alertMode = AlertMode.entries.firstOrNull { it.name == modeName }
            ?: AlertMode.NOTIFICATION
        val rawSoundUri = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_URI).orEmpty()
        val soundUriString = if (alertMode == AlertMode.ALARM && rawSoundUri.isBlank()) {
            AlarmScheduler.defaultMementoAlarmUriString(context)
        } else {
            rawSoundUri
        }
        val isSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED
        ) {
            val openAppIntent = PendingIntent.getActivity(
                context,
                itemId.toInt(),
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(AlarmScheduler.EXTRA_ITEM_ID, itemId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val snoozeIntent = PendingIntent.getBroadcast(
                context,
                (itemId * 10 + 1).toInt(),
                Intent(context, AlarmActionReceiver::class.java).apply {
                    action = AlarmActionReceiver.ACTION_SNOOZE
                    putExtra(AlarmScheduler.EXTRA_ITEM_ID, itemId)
                    putExtra(AlarmScheduler.EXTRA_TITLE, title)
                    putExtra(AlarmScheduler.EXTRA_NOTES, notes)
                    putExtra(AlarmScheduler.EXTRA_ALERT_MODE, alertMode.name)
                    putExtra(AlarmScheduler.EXTRA_SOUND_URI, soundUriString)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val completeIntent = PendingIntent.getBroadcast(
                context,
                (itemId * 10 + 2).toInt(),
                Intent(context, AlarmActionReceiver::class.java).apply {
                    action = AlarmActionReceiver.ACTION_DISMISS_COMPLETE
                    putExtra(AlarmScheduler.EXTRA_ITEM_ID, itemId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val channelId = if (alertMode == AlertMode.ALARM) {
                scheduler.ensureAlarmChannelForSound(soundUriString)
            } else {
                AlarmScheduler.CHANNEL_REMINDERS
            }

            val prefix = if (alertMode == AlertMode.ALARM) "Alarma" else "Recordatorio"
            val bodyText = when {
                isSnooze -> "Pospuesto · $notes".trim().trimEnd('·').trim()
                notes.isNotBlank() -> notes
                else -> "$prefix programado en Memento"
            }

            val customView = if (alertMode == AlertMode.ALARM) {
                RemoteViews(context.packageName, R.layout.notification_memento_alarm).apply {
                    setTextViewText(R.id.notif_alarm_header, "MEMENTO · ALARMA")
                    setTextViewText(R.id.notif_alarm_title, "$prefix: $title")
                    setTextViewText(R.id.notif_alarm_body, bodyText)
                }
            } else {
                RemoteViews(context.packageName, R.layout.notification_memento_task).apply {
                    setTextViewText(R.id.notif_task_header, "MEMENTO · RECORDATORIO")
                    setTextViewText(R.id.notif_task_title, "$prefix: $title")
                    setTextViewText(R.id.notif_task_body, bodyText)
                }
            }

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_memento)
                .setColor(AlarmScheduler.MEMENTO_RED_COLOR)
                .setContentTitle("$prefix: $title")
                .setContentText(bodyText)
                .setContentIntent(openAppIntent)
                .setAutoCancel(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .addAction(
                    android.R.drawable.ic_popup_reminder,
                    context.getString(R.string.action_snooze_10),
                    snoozeIntent
                )
                .addAction(
                    android.R.drawable.checkbox_on_background,
                    if (alertMode == AlertMode.ALARM) {
                        context.getString(R.string.action_dismiss_alarm)
                    } else {
                        context.getString(R.string.action_complete)
                    },
                    completeIntent
                )

            val styledCustom = runCatching {
                builder
                    .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                    .setCustomContentView(customView)
                    .setCustomBigContentView(customView)
            }.isSuccess
            if (!styledCustom) {
                builder.setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            }

            if (alertMode == AlertMode.ALARM) {
                val alarmSound = soundUriString.takeIf { it.isNotBlank() }?.let {
                    runCatching { Uri.parse(it) }.getOrNull()
                } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                builder
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setSound(alarmSound)
                    .setVibrate(longArrayOf(0, 500, 250, 500, 250, 500))
            } else {
                builder
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
            }

            val notification = builder.build().apply {
                if (alertMode == AlertMode.ALARM) {
                    flags = flags or Notification.FLAG_INSISTENT
                }
            }

            try {
                NotificationManagerCompat.from(context).notify(itemId.toInt(), notification)
            } catch (_: SecurityException) {
                // Permission revoked mid-flight; fail safely without crashing receiver
            } catch (_: Exception) {
                // Fall back to standard text notification if RemoteViews fails
                val fallback = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_stat_memento)
                    .setColor(AlarmScheduler.MEMENTO_RED_COLOR)
                    .setContentTitle("$prefix: $title")
                    .setContentText(bodyText)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
                    .setContentIntent(openAppIntent)
                    .setAutoCancel(true)
                    .build()
                runCatching {
                    NotificationManagerCompat.from(context).notify(itemId.toInt(), fallback)
                }
            }

            if (alertMode == AlertMode.ALARM) {
                MementoSoundPlayer.playAlarm(
                    context = context,
                    soundUriString = soundUriString,
                    looping = true,
                    maxDurationMs = 120_000L
                )
            } else {
                MementoSoundPlayer.playNotification(context)
            }
        }

        // Reschedule recurring events automatically
        if (!isSnooze) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = AuraDatabase.getInstance(context).agendaDao()
                    val item = dao.getItemById(itemId)
                    if (item != null && item.repeatRule != RepeatRule.NONE && item.isAlarmActive && !item.isCompleted) {
                        val nextMillis = DateTimeUtils.nextOccurrenceMillis(
                            currentTriggerMillis = item.triggerAtMillis,
                            rule = item.repeatRule
                        )
                        if (nextMillis != null) {
                            val updated = item.copy(triggerAtMillis = nextMillis)
                            dao.updateItem(updated)
                            scheduler.schedule(updated)
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

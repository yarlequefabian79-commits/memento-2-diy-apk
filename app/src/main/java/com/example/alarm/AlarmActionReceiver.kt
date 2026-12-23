package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.local.AuraDatabase
import com.example.data.model.AlertMode
import com.example.data.model.RepeatRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_SNOOZE = "com.example.action.SNOOZE"
        const val ACTION_DISMISS_COMPLETE = "com.example.action.DISMISS_COMPLETE"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val itemId = intent.getLongExtra(AlarmScheduler.EXTRA_ITEM_ID, -1L)
        if (itemId <= 0L) return

        NotificationManagerCompat.from(context).cancel(itemId.toInt())
        MementoSoundPlayer.stop()

        when (intent.action) {
            ACTION_SNOOZE -> {
                val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE).orEmpty()
                val notes = intent.getStringExtra(AlarmScheduler.EXTRA_NOTES).orEmpty()
                val modeName = intent.getStringExtra(AlarmScheduler.EXTRA_ALERT_MODE)
                    ?: AlertMode.ALARM.name
                val alertMode = AlertMode.entries.firstOrNull { it.name == modeName }
                    ?: AlertMode.ALARM
                val soundUri = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_URI).orEmpty()
                AlarmScheduler(context).scheduleSnooze(
                    itemId = itemId,
                    title = title,
                    notes = notes,
                    alertMode = alertMode,
                    soundUri = soundUri,
                    minutes = 10
                )
            }

            ACTION_DISMISS_COMPLETE -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val dao = AuraDatabase.getInstance(context).agendaDao()
                        val item = dao.getItemById(itemId)
                        if (item != null && item.repeatRule == RepeatRule.NONE) {
                            dao.updateItem(item.copy(isCompleted = true))
                            AlarmScheduler(context).cancel(itemId)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}

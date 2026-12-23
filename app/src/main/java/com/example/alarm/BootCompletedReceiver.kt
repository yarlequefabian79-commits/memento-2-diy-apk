package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AuraDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AuraDatabase.getInstance(context)
                val scheduler = AlarmScheduler(context)
                val activeItems = db.agendaDao().getActiveScheduledItems()
                activeItems.forEach { scheduler.schedule(it) }

                val pendingTasks = db.checklistDao().getPendingTasksWithDue()
                pendingTasks.forEach {
                    scheduler.scheduleChecklistTask(it, triggerImmediateIfUnder4Hours = false)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

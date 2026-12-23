package com.example.data.repository

import com.example.alarm.AlarmScheduler
import com.example.data.local.AgendaDao
import com.example.data.local.ChecklistDao
import com.example.data.model.AgendaItemEntity
import com.example.data.model.ChecklistMode
import com.example.data.model.ChecklistTaskEntity
import kotlinx.coroutines.flow.Flow

class AgendaRepository(
    private val agendaDao: AgendaDao,
    private val checklistDao: ChecklistDao,
    private val alarmScheduler: AlarmScheduler
) {
    val allItems: Flow<List<AgendaItemEntity>> = agendaDao.observeAllItems()
    val checklistTasks: Flow<List<ChecklistTaskEntity>> = checklistDao.observeAllTasks()

    suspend fun saveItem(item: AgendaItemEntity): Long {
        val savedId = agendaDao.insertItem(item)
        val resolvedId = if (item.id > 0L) item.id else savedId
        val savedEntity = item.copy(id = resolvedId)
        alarmScheduler.schedule(savedEntity)
        return resolvedId
    }

    suspend fun toggleComplete(item: AgendaItemEntity) {
        val updated = item.copy(isCompleted = !item.isCompleted)
        agendaDao.updateItem(updated)
        if (updated.isCompleted) {
            alarmScheduler.cancel(updated.id)
        } else {
            alarmScheduler.schedule(updated)
        }
    }

    suspend fun toggleAlarmActive(item: AgendaItemEntity) {
        val updated = item.copy(isAlarmActive = !item.isAlarmActive)
        agendaDao.updateItem(updated)
        if (updated.isAlarmActive && !updated.isCompleted) {
            alarmScheduler.schedule(updated)
        } else {
            alarmScheduler.cancel(updated.id)
        }
    }

    suspend fun deleteItem(itemId: Long) {
        alarmScheduler.cancel(itemId)
        agendaDao.deleteById(itemId)
    }

    suspend fun addChecklistTask(
        title: String,
        note: String = "",
        isHighPriority: Boolean = false,
        mode: ChecklistMode = ChecklistMode.CREATIVE,
        dueAtMillis: Long? = null
    ): Long {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return 0L
        val entity = ChecklistTaskEntity(
            title = trimmed,
            note = note.trim(),
            isHighPriority = isHighPriority,
            mode = mode,
            dueAtMillis = dueAtMillis
        )
        val newId = checklistDao.insertTask(entity)
        val saved = entity.copy(id = newId)
        alarmScheduler.scheduleChecklistTask(saved, triggerImmediateIfUnder4Hours = true)
        return newId
    }

    suspend fun saveChecklistTask(task: ChecklistTaskEntity): Long {
        val savedId = checklistDao.insertTask(task)
        val resolvedId = if (task.id > 0L) task.id else savedId
        val saved = task.copy(id = resolvedId)
        if (saved.isCompleted) {
            alarmScheduler.cancelChecklistTaskAlarms(resolvedId)
        } else {
            alarmScheduler.scheduleChecklistTask(saved, triggerImmediateIfUnder4Hours = true)
        }
        return resolvedId
    }

    suspend fun updateChecklistTaskDue(task: ChecklistTaskEntity, dueAtMillis: Long?) {
        val updated = task.copy(dueAtMillis = dueAtMillis)
        checklistDao.updateTask(updated)
        if (updated.isCompleted) {
            alarmScheduler.cancelChecklistTaskAlarms(updated.id)
        } else {
            alarmScheduler.scheduleChecklistTask(updated, triggerImmediateIfUnder4Hours = true)
        }
    }

    suspend fun toggleChecklistTask(task: ChecklistTaskEntity) {
        val nowCompleted = !task.isCompleted
        val updated = task.copy(
            isCompleted = nowCompleted,
            completedAtMillis = if (nowCompleted) System.currentTimeMillis() else null
        )
        checklistDao.updateTask(updated)
        if (nowCompleted) {
            alarmScheduler.cancelChecklistTaskAlarms(task.id)
        } else {
            alarmScheduler.scheduleChecklistTask(updated, triggerImmediateIfUnder4Hours = false)
        }
    }

    suspend fun deleteChecklistTask(taskId: Long) {
        alarmScheduler.cancelChecklistTaskAlarms(taskId)
        checklistDao.deleteById(taskId)
    }

    suspend fun clearCompletedChecklistTasks(mode: ChecklistMode? = null) {
        if (mode == null) {
            checklistDao.deleteCompletedTasks()
        } else {
            checklistDao.deleteCompletedTasksByMode(mode)
        }
    }
}

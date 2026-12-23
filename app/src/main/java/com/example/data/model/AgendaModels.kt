package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AlertMode(val label: String) {
    NOTIFICATION("Notificación"),
    ALARM("Alarma")
}

enum class RepeatRule(val label: String) {
    NONE("Una vez"),
    DAILY("Diario"),
    WEEKLY("Semanal"),
    MONTHLY("Mensual")
}

enum class AgendaCategory(val label: String) {
    PERSONAL("Personal"),
    TRABAJO("Trabajo"),
    SALUD("Salud"),
    ESTUDIO("Estudio"),
    URGENTE("Urgente")
}

enum class ChecklistMode(
    val label: String,
    val description: String
) {
    CREATIVE(
        label = "Creativo",
        description = "Cambios ilimitados: edita, reprograma, borra y desmarca libremente."
    ),
    SURVIVAL(
        label = "Supervivencia",
        description = "1 solo cambio permitido. Luego no podrás editar ni borrar la tarea."
    ),
    HARDCORE(
        label = "Hardcore",
        description = "0 cambios permitidos. Al guardarla no podrás editarla ni borrarla."
    )
}

@Entity(tableName = "agenda_items")
data class AgendaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val triggerAtMillis: Long,
    val leadMinutes: Int = 0,
    val alertMode: AlertMode = AlertMode.NOTIFICATION,
    val repeatRule: RepeatRule = RepeatRule.NONE,
    val category: AgendaCategory = AgendaCategory.PERSONAL,
    val isCompleted: Boolean = false,
    val isAlarmActive: Boolean = true,
    val soundUri: String = "",
    val soundTitle: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val scheduledFireAtMillis: Long
        get() = (triggerAtMillis - leadMinutes * 60_000L).coerceAtLeast(0L)
}

@Entity(tableName = "checklist_tasks")
data class ChecklistTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val note: String = "",
    val isCompleted: Boolean = false,
    val isHighPriority: Boolean = false,
    val mode: ChecklistMode = ChecklistMode.CREATIVE,
    val dueAtMillis: Long? = null,
    val rescheduleCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val isUser: Boolean,
    val content: String,
    val isSampleAi: Boolean = false,
    val suggestedTitle: String? = null,
    val suggestedTriggerMillis: Long? = null,
    val suggestedAlertMode: AlertMode? = null,
    val suggestedCategory: AgendaCategory? = null,
    val suggestionApplied: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

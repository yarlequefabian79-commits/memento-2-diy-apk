package com.example.ai

import com.example.data.model.ChecklistMode
import com.example.data.model.ChecklistTaskEntity
import com.example.util.DateTimeUtils
import kotlin.math.abs
import kotlin.math.ceil

data class OrganizedTask(
    val rank: Int,
    val task: ChecklistTaskEntity,
    val isOverdue: Boolean,
    val isLostHardcore: Boolean = false,
    val minutesRemaining: Long? = null,
    val weightedScore: Double = Double.POSITIVE_INFINITY,
    val dueLabel: String,
    val timeDeltaLabel: String,
    val timeSpanLabel: String,
    val canReschedule: Boolean,
    val canDelete: Boolean
)

data class AssistantPlan(
    val suggestedTasks: List<OrganizedTask>,
    val lostHardcoreTasks: List<OrganizedTask>,
    val summary: String,
    val firstReason: String
)

object TaskOrganizer {

    private const val SCORE_EPSILON = 1e-6
    const val LOST_HARDCORE_LABEL = "Perdida: ya venció y está bloqueada"

    fun modeWeight(mode: ChecklistMode): Double = when (mode) {
        ChecklistMode.HARDCORE -> 2.0
        ChecklistMode.SURVIVAL -> 1.5
        ChecklistMode.CREATIVE -> 1.0
    }

    private fun modePriority(mode: ChecklistMode): Int = when (mode) {
        ChecklistMode.HARDCORE -> 3
        ChecklistMode.SURVIVAL -> 2
        ChecklistMode.CREATIVE -> 1
    }

    /**
     * Pure, local, deterministic priority planner using America/Lima time.
     *
     * Rules:
     * 1. Excludes completed tasks.
     * 2. Overdue Hardcore tasks are locked and placed separately in [AssistantPlan.lostHardcoreTasks].
     * 3. Overdue recoverable tasks (Creativo / Supervivencia) appear before upcoming tasks.
     * 4. Each task's minutes remaining (in America/Lima) is divided by its mode weight:
     *    Hardcore = 2.0, Supervivencia = 1.5, Creativo = 1.0.
     * 5. Sorted ascending by weighted score (smallest first).
     * 6. Ties break by mode: Hardcore > Supervivencia > Creativo, then due time, then id.
     */
    fun buildPlan(
        tasks: List<ChecklistTaskEntity>,
        nowMillis: Long
    ): AssistantPlan {
        val nowLimaMillis = DateTimeUtils.limaCalendar(nowMillis).timeInMillis
        val pending = tasks.filter { !it.isCompleted }

        val lostHardcoreEntities = mutableListOf<ChecklistTaskEntity>()
        val activeEntities = mutableListOf<ChecklistTaskEntity>()

        for (task in pending) {
            val due = task.dueAtMillis
            val isOverdue = due != null && DateTimeUtils.limaCalendar(due).timeInMillis <= nowLimaMillis
            if (isOverdue && task.mode == ChecklistMode.HARDCORE) {
                lostHardcoreEntities.add(task)
            } else {
                activeEntities.add(task)
            }
        }

        data class ScoredTask(
            val task: ChecklistTaskEntity,
            val group: Int,
            val isOverdue: Boolean,
            val minutesRemaining: Long?,
            val weightedScore: Double
        )

        val scoredActive = activeEntities.map { task ->
            val due = task.dueAtMillis
            if (due == null) {
                ScoredTask(
                    task = task,
                    group = 2,
                    isOverdue = false,
                    minutesRemaining = null,
                    weightedScore = Double.POSITIVE_INFINITY
                )
            } else {
                val dueLimaMillis = DateTimeUtils.limaCalendar(due).timeInMillis
                val diffMillis = dueLimaMillis - nowLimaMillis
                if (diffMillis <= 0L) {
                    val elapsedMinutes = (abs(diffMillis) / 60_000L).coerceAtLeast(1L)
                    val score = -elapsedMinutes.toDouble() / modeWeight(task.mode)
                    ScoredTask(
                        task = task,
                        group = 0,
                        isOverdue = true,
                        minutesRemaining = -elapsedMinutes,
                        weightedScore = score
                    )
                } else {
                    val remainingMinutes = ceil(diffMillis / 60_000.0).toLong().coerceAtLeast(1L)
                    val score = remainingMinutes.toDouble() / modeWeight(task.mode)
                    ScoredTask(
                        task = task,
                        group = 1,
                        isOverdue = false,
                        minutesRemaining = remainingMinutes,
                        weightedScore = score
                    )
                }
            }
        }

        val sortedActive = scoredActive.sortedWith { a, b ->
            if (a.group != b.group) return@sortedWith a.group.compareTo(b.group)

            if (a.group == 2) {
                val modeCmp = modePriority(b.task.mode).compareTo(modePriority(a.task.mode))
                if (modeCmp != 0) return@sortedWith modeCmp

                val createdCmp = a.task.createdAtMillis.compareTo(b.task.createdAtMillis)
                if (createdCmp != 0) return@sortedWith createdCmp

                return@sortedWith a.task.id.compareTo(b.task.id)
            }

            if (abs(a.weightedScore - b.weightedScore) >= SCORE_EPSILON) {
                return@sortedWith a.weightedScore.compareTo(b.weightedScore)
            }

            val modeCmp = modePriority(b.task.mode).compareTo(modePriority(a.task.mode))
            if (modeCmp != 0) return@sortedWith modeCmp

            val aDue = a.task.dueAtMillis ?: Long.MAX_VALUE
            val bDue = b.task.dueAtMillis ?: Long.MAX_VALUE
            val dueCmp = aDue.compareTo(bDue)
            if (dueCmp != 0) return@sortedWith dueCmp

            a.task.id.compareTo(b.task.id)
        }

        val suggestedTasks = sortedActive.mapIndexed { index, scored ->
            val task = scored.task
            val due = task.dueAtMillis
            val span = scored.minutesRemaining?.let { formatTimeSpan(abs(it)) } ?: "Sin vencimiento"
            val deltaLabel = when {
                due == null -> "Sin vencimiento"
                scored.isOverdue -> "Venció hace $span"
                else -> "Faltan $span"
            }
            val canReschedule = when (task.mode) {
                ChecklistMode.CREATIVE -> true
                ChecklistMode.SURVIVAL -> task.rescheduleCount < 1
                ChecklistMode.HARDCORE -> false
            }
            val canDelete = task.mode == ChecklistMode.CREATIVE

            OrganizedTask(
                rank = index + 1,
                task = task,
                isOverdue = scored.isOverdue,
                isLostHardcore = false,
                minutesRemaining = scored.minutesRemaining,
                weightedScore = scored.weightedScore,
                dueLabel = due?.let { DateTimeUtils.formatTaskDueLima(it) } ?: "Sin fecha",
                timeDeltaLabel = deltaLabel,
                timeSpanLabel = span,
                canReschedule = canReschedule,
                canDelete = canDelete
            )
        }

        val lostHardcoreTasks = lostHardcoreEntities
            .sortedWith(
                compareByDescending<ChecklistTaskEntity> { it.dueAtMillis ?: 0L }
                    .thenBy { it.id }
            )
            .map { task ->
                val due = task.dueAtMillis!!
                val elapsedMinutes = (abs(DateTimeUtils.limaCalendar(due).timeInMillis - nowLimaMillis) / 60_000L)
                    .coerceAtLeast(1L)
                val span = formatTimeSpan(elapsedMinutes)
                OrganizedTask(
                    rank = 0,
                    task = task,
                    isOverdue = true,
                    isLostHardcore = true,
                    minutesRemaining = -elapsedMinutes,
                    weightedScore = Double.POSITIVE_INFINITY,
                    dueLabel = DateTimeUtils.formatTaskDueLima(due),
                    timeDeltaLabel = "Venció hace $span",
                    timeSpanLabel = span,
                    canReschedule = false,
                    canDelete = false
                )
            }

        return AssistantPlan(
            suggestedTasks = suggestedTasks,
            lostHardcoreTasks = lostHardcoreTasks,
            summary = buildSummary(suggestedTasks),
            firstReason = suggestedTasks.firstOrNull()?.let { buildFirstReason(it) }.orEmpty()
        )
    }

    fun organizePendingTasks(
        tasks: List<ChecklistTaskEntity>,
        nowMillis: Long
    ): List<OrganizedTask> = buildPlan(tasks, nowMillis).suggestedTasks

    fun formatTimeSpan(totalMinutes: Long): String {
        val safeMinutes = totalMinutes.coerceAtLeast(1L)
        val days = safeMinutes / (24L * 60L)
        val hours = (safeMinutes % (24L * 60L)) / 60L
        val minutes = safeMinutes % 60L

        return when {
            days >= 2L -> "$days días"
            days == 1L && hours > 0L -> "1 día y $hours h"
            days == 1L -> "1 día"
            hours >= 1L && minutes > 0L -> "$hours h y $minutes min"
            hours >= 1L -> "$hours h"
            else -> "$minutes min"
        }
    }

    fun buildSummary(suggested: List<OrganizedTask>): String {
        if (suggested.isEmpty()) {
            return "Todo al día. No tienes tareas pendientes."
        }
        val n = suggested.size
        val first = suggested.first()
        val overdueCount = suggested.count { it.isOverdue }
        val taskWord = if (n == 1) "tarea pendiente" else "tareas pendientes"

        val base = when {
            first.minutesRemaining == null ->
                "Tienes $n $taskWord. La más urgente es '${first.task.title}', sin fecha de vencimiento."
            first.isOverdue ->
                "Tienes $n $taskWord. La más urgente es '${first.task.title}', venció hace ${first.timeSpanLabel}."
            else ->
                "Tienes $n $taskWord. La más urgente es '${first.task.title}', vence en ${first.timeSpanLabel}."
        }

        return if (overdueCount > 0) {
            val suffix = if (overdueCount == 1) {
                " 1 está vencida: reprográmala."
            } else {
                " $overdueCount están vencidas: reprográmalas."
            }
            base + suffix
        } else {
            base
        }
    }

    fun buildFirstReason(first: OrganizedTask): String = when {
        first.minutesRemaining == null -> when (first.task.mode) {
            ChecklistMode.HARDCORE ->
                "Es Hardcore sin fecha asignada. Si vence, se bloquea."
            ChecklistMode.SURVIVAL ->
                "Es Supervivencia sin fecha asignada. Solo puedes reprogramarla una vez."
            ChecklistMode.CREATIVE ->
                "Sin fecha asignada. Aún puedes reprogramarla."
        }
        first.isOverdue && first.task.mode == ChecklistMode.SURVIVAL ->
            if (first.canReschedule) {
                "Es Supervivencia y venció hace ${first.timeSpanLabel}. Solo puedes reprogramarla una vez."
            } else {
                "Es Supervivencia y venció hace ${first.timeSpanLabel}. Ya usaste tu reprogramación."
            }
        first.isOverdue ->
            "Ya venció hace ${first.timeSpanLabel}. Aún puedes reprogramarla."
        first.task.mode == ChecklistMode.HARDCORE ->
            "Es Hardcore y vence en ${first.timeSpanLabel}. Si vence, se bloquea."
        first.task.mode == ChecklistMode.SURVIVAL ->
            "Es Supervivencia y vence en ${first.timeSpanLabel}. Solo puedes reprogramarla una vez."
        else ->
            "Es la que vence más pronto (${first.timeSpanLabel}). Aún puedes reprogramarla."
    }
}

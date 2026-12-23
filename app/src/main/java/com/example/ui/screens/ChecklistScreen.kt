package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChecklistMode
import com.example.data.model.ChecklistTaskEntity
import com.example.ui.components.TutorialTarget
import com.example.ui.state.AgendaUiState
import com.example.ui.state.ChecklistSection
import com.example.ui.state.TaskEditorState
import com.example.ui.theme.BubbleRed
import com.example.ui.theme.MementoColors
import com.example.ui.theme.ModeCreativeBlue
import com.example.ui.theme.ModeCreativeBlueBorder
import com.example.ui.theme.ModeCreativeBlueTint
import com.example.ui.theme.ModeHardcoreRed
import com.example.ui.theme.ModeHardcoreRedBorder
import com.example.ui.theme.ModeHardcoreRedTint
import com.example.ui.theme.ModeSurvivalGreen
import com.example.ui.theme.ModeSurvivalGreenBorder
import com.example.ui.theme.ModeSurvivalGreenTint
import com.example.ui.theme.RedPrimary
import com.example.util.AgendaDate
import com.example.util.AgendaTime
import com.example.util.DateTimeUtils
import java.util.Calendar
import java.util.TimeZone

data class ModeStyleColors(
    val accent: Color,
    val tint: Color,
    val border: Color
)

fun checklistModeColors(mode: ChecklistMode): ModeStyleColors = when (mode) {
    ChecklistMode.CREATIVE -> ModeStyleColors(
        accent = ModeCreativeBlue,
        tint = ModeCreativeBlueTint,
        border = ModeCreativeBlueBorder
    )
    ChecklistMode.SURVIVAL -> ModeStyleColors(
        accent = ModeSurvivalGreen,
        tint = ModeSurvivalGreenTint,
        border = ModeSurvivalGreenBorder
    )
    ChecklistMode.HARDCORE -> ModeStyleColors(
        accent = ModeHardcoreRed,
        tint = ModeHardcoreRedTint,
        border = ModeHardcoreRedBorder
    )
}

@Composable
fun ChecklistScreen(
    uiState: AgendaUiState,
    onSelectSection: (ChecklistSection) -> Unit,
    onOpenNewTask: () -> Unit,
    onEditTask: (ChecklistTaskEntity) -> Unit,
    onToggleTask: (ChecklistTaskEntity) -> Unit,
    onDeleteTask: (ChecklistTaskEntity) -> Unit,
    onClearCompleted: (ChecklistSection) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    isTutorialCheckboxStep: Boolean = false,
    onRegisterTutorialTarget: (TutorialTarget, Rect) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    val nowMillis = uiState.nowMillis
    val activeSection = uiState.checklistSection

    val sectionTasks = remember(uiState.checklistTasks, activeSection) {
        val targetMode = activeSection.mode
        if (targetMode == null) {
            uiState.checklistTasks
        } else {
            uiState.checklistTasks.filter { it.mode == targetMode }
        }
    }

    // Show ONLY pending tasks ("que ya no salgan las cosas que lograste o que vencieron y solo que las que estan pendientes")
    val orderedTasks = remember(sectionTasks, nowMillis) {
        sectionTasks
            .filter { task ->
                val isOverdue = task.dueAtMillis != null && task.dueAtMillis <= nowMillis
                !task.isCompleted && !isOverdue
            }
            .sortedWith(
                compareBy<ChecklistTaskEntity> { it.dueAtMillis ?: Long.MAX_VALUE }
                    .thenByDescending { it.createdAtMillis }
            )
    }

    val isTaskPending: (ChecklistTaskEntity) -> Boolean = { task ->
        val isOverdue = task.dueAtMillis != null && task.dueAtMillis <= nowMillis
        !task.isCompleted && !isOverdue
    }

    val sectionCounts = remember(uiState.checklistTasks, nowMillis) {
        mapOf(
            ChecklistSection.ALL to uiState.checklistTasks.count(isTaskPending),
            ChecklistSection.CREATIVE to uiState.checklistTasks.count { it.mode == ChecklistMode.CREATIVE && isTaskPending(it) },
            ChecklistSection.SURVIVAL to uiState.checklistTasks.count { it.mode == ChecklistMode.SURVIVAL && isTaskPending(it) },
            ChecklistSection.HARDCORE to uiState.checklistTasks.count { it.mode == ChecklistMode.HARDCORE && isTaskPending(it) }
        )
    }

    val totalCount = sectionTasks.size
    val completedCount = remember(sectionTasks) { sectionTasks.count { it.isCompleted } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("checklist_list"),
            contentPadding = PaddingValues(bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Main clean card container: counter + 4 Checklist sections
            item(key = "memento_top_card") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            onRegisterTutorialTarget(TutorialTarget.LIST_SECTIONS, coords.boundsInRoot())
                        },
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    color = colors.cardGlass,
                    border = BorderStroke(1.dp, colors.divider)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Franja con el contador en ámbar translúcido + botón Vaciar para cada check list
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.amberTint)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$completedCount de $totalCount realizadas",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.amberText,
                                    modifier = Modifier.testTag("checklist_counter_text")
                                )
                                Text(
                                    text = DateTimeUtils.currentLimaTimeLabel(nowMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted
                                )
                            }

                            OutlinedButton(
                                onClick = { onClearCompleted(activeSection) },
                                border = BorderStroke(
                                    1.dp,
                                    if (completedCount > 0) colors.redBorder else colors.divider
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("checklist_vaciar_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    tint = if (completedCount > 0) colors.redBright else colors.muted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.checklist_clear_completed),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (completedCount > 0) colors.redBright else colors.muted
                                )
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = colors.divider)

                        // Cuatro secciones: Todas, Creativo, Supervivencia, Hardcore
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        onRegisterTutorialTarget(TutorialTarget.MODE_SELECTOR, coords.boundsInRoot())
                                    }
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ChecklistSection.entries.forEach { section ->
                                    val selected = activeSection == section
                                    val sectionCount = sectionCounts[section] ?: 0
                                    val (accent, tint, borderCol) = when (section) {
                                        ChecklistSection.ALL -> Triple(
                                            colors.amberAccent,
                                            colors.amberTint,
                                            colors.amberBorder
                                        )
                                        ChecklistSection.CREATIVE -> Triple(
                                            ModeCreativeBlue,
                                            ModeCreativeBlueTint,
                                            ModeCreativeBlueBorder
                                        )
                                        ChecklistSection.SURVIVAL -> Triple(
                                            ModeSurvivalGreen,
                                            ModeSurvivalGreenTint,
                                            ModeSurvivalGreenBorder
                                        )
                                        ChecklistSection.HARDCORE -> Triple(
                                            ModeHardcoreRed,
                                            ModeHardcoreRedTint,
                                            ModeHardcoreRedBorder
                                        )
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectSection(section) }
                                            .testTag("checklist_section_${section.name.lowercase()}"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) tint else colors.grayTint,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) accent else borderCol.copy(alpha = 0.35f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(accent)
                                            )
                                            Text(
                                                text = "${section.label} ($sectionCount)",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) colors.inkPrimary else colors.muted
                                            )
                                        }
                                    }
                                }
                            }

                            val sectionHint = activeSection.mode?.description
                                ?: "Todas tus actividades en Creativo (azul), Supervivencia (verde) y Hardcore (rojo)."
                            Text(
                                text = sectionHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }

                        if (!uiState.hasNotificationPermission) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 12.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = colors.amberTint,
                                border = BorderStroke(1.dp, colors.amberBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsOff,
                                        contentDescription = null,
                                        tint = colors.amberText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Activa las notificaciones para recibir avisos antes de vencer.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = onRequestNotificationPermission,
                                        modifier = Modifier.testTag("checklist_enable_notif_btn")
                                    ) {
                                        Text("Permitir", color = colors.redBright)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = colors.divider)
                    }
                }
            }

            if (orderedTasks.isEmpty() && isTutorialCheckboxStep) {
                item(key = "tutorial_sample_task") {
                    val sampleTask = remember {
                        ChecklistTaskEntity(
                            id = -99L,
                            title = "Ejemplo de misión",
                            note = "",
                            isCompleted = false,
                            mode = ChecklistMode.CREATIVE,
                            dueAtMillis = nowMillis + 2 * 3_600_000L
                        )
                    }
                    ChecklistTaskRowCard(
                        task = sampleTask,
                        isOverdue = false,
                        onToggle = {},
                        onEdit = {},
                        onDelete = {},
                        onCheckboxPositioned = { rect ->
                            onRegisterTutorialTarget(TutorialTarget.TASK_CHECKBOX, rect)
                        },
                        modifier = Modifier.testTag("tutorial_sample_task_row")
                    )
                }
            } else if (orderedTasks.isEmpty()) {
                item(key = "empty_checklist_unified") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.cardGlass
                    ) {
                        Text(
                            text = "No tienes tareas pendientes en ${activeSection.label}. Toca + para crear una.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                        )
                    }
                }
            } else {
                items(
                    items = orderedTasks,
                    key = { "task_${it.id}" }
                ) { task ->
                    val isOverdue = !task.isCompleted &&
                        task.dueAtMillis != null &&
                        task.dueAtMillis <= nowMillis
                    val isFirst = orderedTasks.firstOrNull()?.id == task.id
                    ChecklistTaskRowCard(
                        task = task,
                        isOverdue = isOverdue,
                        onToggle = { onToggleTask(task) },
                        onEdit = { onEditTask(task) },
                        onDelete = { onDeleteTask(task) },
                        onCheckboxPositioned = if (isFirst) {
                            { rect -> onRegisterTutorialTarget(TutorialTarget.TASK_CHECKBOX, rect) }
                        } else {
                            null
                        },
                        modifier = Modifier.animateItem()
                    )
                }
            }

            item(key = "memento_bottom_cap") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                    color = colors.cardGlass,
                    border = BorderStroke(1.dp, colors.divider)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Button(
                            onClick = onOpenNewTask,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RedPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checklist_new_task_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Nueva tarea")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistTaskRowCard(
    task: ChecklistTaskEntity,
    isOverdue: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCheckboxPositioned: ((Rect) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    val mode = task.mode
    val modeColors = checklistModeColors(mode)
    val isLockedHardcore = mode == ChecklistMode.HARDCORE
    val isSurvivalExhausted = mode == ChecklistMode.SURVIVAL && task.rescheduleCount >= 1
    val isLockedForChanges = isLockedHardcore || isSurvivalExhausted
    val canDelete = !isLockedForChanges
    val canToggle = !(mode == ChecklistMode.HARDCORE && task.isCompleted)

    val modeLimitText = when (mode) {
        ChecklistMode.CREATIVE -> "Creativo · Cambios ilimitados"
        ChecklistMode.SURVIVAL -> if (task.rescheduleCount >= 1) {
            "Supervivencia · 0 de 1 cambios restantes"
        } else {
            "Supervivencia · Te queda 1 cambio"
        }
        ChecklistMode.HARDCORE -> if (isOverdue && !task.isCompleted) {
            "Hardcore · 0 cambios permitidos · Perdida"
        } else {
            "Hardcore · 0 cambios permitidos"
        }
    }
    val modeLimitColor = when {
        task.isCompleted -> colors.completed
        isSurvivalExhausted -> colors.muted
        mode == ChecklistMode.HARDCORE && isOverdue -> colors.overdueRed
        else -> modeColors.accent
    }

    val dueFormatted = remember(task.dueAtMillis) {
        task.dueAtMillis?.let { DateTimeUtils.formatTaskDueLima(it) } ?: "Sin fecha asignada"
    }

    val (outcomeLabel, outcomeBg, outcomeFg, outcomeBorder) = when {
        task.isCompleted -> Quadruple(
            "Se logró",
            colors.greenTint,
            colors.doneEmerald,
            colors.greenTint
        )
        isOverdue -> Quadruple(
            "Se venció",
            colors.redTint,
            colors.overdueRed,
            colors.redBorder
        )
        else -> Quadruple(
            "Por realizar",
            colors.amberTint,
            colors.amberWarmText,
            colors.amberBorder
        )
    }

    val rowBackground = if (task.isCompleted) colors.cardSoft else colors.cardGlass

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = rowBackground
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !task.isCompleted, onClick = onEdit)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .testTag("checklist_row_task_${task.id}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Color-coded mode bar
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (task.isCompleted) colors.completed else modeColors.accent)
                )

                // Square checkbox on the left (48dp touch target)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .then(
                            if (onCheckboxPositioned != null) {
                                Modifier.onGloballyPositioned { coords ->
                                    onCheckboxPositioned(coords.boundsInRoot())
                                }
                            } else {
                                Modifier
                            }
                        )
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = canToggle, onClick = onToggle)
                        .testTag("checklist_toggle_task_${task.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                when {
                                    task.isCompleted -> modeColors.accent
                                    isOverdue -> colors.redTint
                                    else -> Color.Transparent
                                }
                            )
                            .border(
                                width = 2.dp,
                                color = when {
                                    task.isCompleted -> modeColors.accent
                                    isOverdue -> colors.overdueRed
                                    else -> modeColors.accent
                                },
                                shape = RoundedCornerShape(5.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (task.isCompleted) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Realizada",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (task.isCompleted) colors.completed else colors.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = dueFormatted,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (task.isCompleted) colors.completed else colors.muted
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = modeLimitText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = modeLimitColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("checklist_mode_limit_${task.id}")
                    )

                    if (task.note.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = task.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (task.isCompleted) colors.completed else colors.muted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Side badge showing only what happened: Se logró / Se venció / Por realizar
                Surface(
                    color = outcomeBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, outcomeBorder),
                    modifier = Modifier.testTag("checklist_status_badge_${task.id}")
                ) {
                    Text(
                        text = outcomeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = outcomeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (isLockedForChanges) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("checklist_lock_task_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = if (isLockedHardcore) {
                                "Hardcore: 0 cambios permitidos"
                            } else {
                                "Supervivencia: 0 de 1 cambios restantes"
                            },
                            tint = if (isLockedHardcore) modeColors.accent else colors.completed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("checklist_delete_task_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = colors.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = colors.divider,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorBottomSheet(
    state: TaskEditorState,
    onUpdate: ((TaskEditorState) -> TaskEditorState) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MementoColors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val roundedShape = RoundedCornerShape(14.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.redPrimary,
        unfocusedBorderColor = colors.divider,
        focusedContainerColor = colors.cardGlass,
        unfocusedContainerColor = colors.cardGlass,
        focusedTextColor = colors.inkPrimary,
        unfocusedTextColor = colors.inkPrimary,
        focusedLabelColor = colors.redBright,
        unfocusedLabelColor = colors.muted
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (state.editingTaskId > 0L) "Editar tarea" else "Nueva tarea",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.inkPrimary
            )

            HorizontalDivider(thickness = 1.dp, color = colors.divider)

            // Campo "Tarea" con borde redondeado
            OutlinedTextField(
                value = state.title,
                onValueChange = { value -> onUpdate { it.copy(title = value) } },
                label = { Text("Tarea") },
                placeholder = { Text("¿Qué tienes que hacer?") },
                singleLine = true,
                shape = roundedShape,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_editor_title_input")
            )

            // Selector de modo de tarea (solo editable en «Todas» al crear o en tareas Creativo)
            val lockedMode = when {
                state.editingTaskId > 0L && state.originalMode == ChecklistMode.SURVIVAL -> ChecklistMode.SURVIVAL
                state.editingTaskId == 0L -> state.lockedModeForCreation
                else -> null
            }
            val selectedModeColors = checklistModeColors(lockedMode ?: state.mode)
            val activeDisplayMode = lockedMode ?: state.mode
            val modeRuleMessage = when (activeDisplayMode) {
                ChecklistMode.CREATIVE ->
                    "Creativo: cambios ilimitados. Puedes editar fecha, hora o eliminar cuando quieras."
                ChecklistMode.SURVIVAL -> if (state.editingTaskId > 0L) {
                    "Supervivencia: te queda 1 cambio disponible (0 tras guardar). No podrás cambiar de modo ni borrarla después."
                } else {
                    "Supervivencia: 1 solo cambio permitido. Después de modificarla 1 vez, quedará bloqueada."
                }
                ChecklistMode.HARDCORE ->
                    "Hardcore: 0 cambios permitidos. Al guardarla no podrás editarla ni borrarla. Si vence, se pierde."
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Modo",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inkPrimary
                    )
                    if (lockedMode != null && state.editingTaskId == 0L) {
                        Text(
                            text = "Fijo en ${lockedMode.label} (usa «Todas» para elegir)",
                            style = MaterialTheme.typography.labelSmall,
                            color = selectedModeColors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("task_editor_mode_locked_hint")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChecklistMode.entries.forEach { mode ->
                        val selected = activeDisplayMode == mode
                        val chipEnabled = lockedMode == null || mode == lockedMode
                        val modeColors = checklistModeColors(mode)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = chipEnabled) { onUpdate { it.copy(mode = mode) } }
                                .testTag("task_editor_mode_${mode.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) modeColors.tint else colors.grayTint,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) modeColors.accent else colors.divider
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (chipEnabled) modeColors.accent else colors.completed
                                        )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        !chipEnabled -> colors.completed
                                        selected -> colors.inkPrimary
                                        else -> colors.muted
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_editor_mode_rule_notice"),
                    shape = RoundedCornerShape(12.dp),
                    color = selectedModeColors.tint,
                    border = BorderStroke(1.dp, selectedModeColors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(selectedModeColors.accent)
                        )
                        Text(
                            text = modeRuleMessage,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = colors.inkPrimary
                        )
                    }
                }
            }

            // Campos "Fecha" (dd-MM-yyyy) y "Hora" (12h a. m. / p. m.) con borde redondeado
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(roundedShape)
                        .clickable { showDatePicker = true }
                        .border(1.dp, colors.divider, roundedShape)
                        .testTag("task_editor_date_btn"),
                    color = colors.cardGlass,
                    shape = roundedShape
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = "Elegir fecha",
                            tint = colors.redBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Fecha",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                            Text(
                                text = DateTimeUtils.formatDateDdMmYyyy(state.date),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(roundedShape)
                        .clickable { showTimePicker = true }
                        .border(1.dp, colors.divider, roundedShape)
                        .testTag("task_editor_time_btn"),
                    color = colors.cardGlass,
                    shape = roundedShape
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = "Elegir hora",
                            tint = colors.redBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Hora (Lima)",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                            Text(
                                text = state.time.format12h(),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary
                            )
                        }
                    }
                }
            }

            // Cuadro grande "Observaciones" con borde redondeado (opcional)
            OutlinedTextField(
                value = state.observations,
                onValueChange = { value -> onUpdate { it.copy(observations = value) } },
                label = { Text("Observaciones (opcional)") },
                placeholder = { Text("Notas adicionales, pasos o detalles") },
                minLines = 3,
                maxLines = 5,
                shape = roundedShape,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_editor_notes_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = roundedShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.action_cancel), color = colors.muted)
                }
                Button(
                    onClick = onSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.redPrimary,
                        contentColor = Color.White
                    ),
                    shape = roundedShape,
                    modifier = Modifier
                        .weight(1.5f)
                        .testTag("task_editor_save_btn")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }

    if (showDatePicker) {
        val initialUtcMillis = remember(state.date) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                set(state.date.year, state.date.month - 1, state.date.day, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        val pickerColors = DatePickerDefaults.colors(
            containerColor = colors.datePickerSurface,
            titleContentColor = colors.inkPrimary,
            headlineContentColor = colors.inkPrimary,
            weekdayContentColor = colors.datePickerSecondaryText,
            subheadContentColor = colors.inkPrimary,
            navigationContentColor = colors.inkPrimary,
            yearContentColor = colors.datePickerSecondaryText,
            currentYearContentColor = colors.amberText,
            selectedYearContentColor = Color.White,
            selectedYearContainerColor = BubbleRed,
            dayContentColor = colors.inkPrimary,
            selectedDayContentColor = Color.White,
            selectedDayContainerColor = BubbleRed,
            todayContentColor = colors.amberText,
            todayDateBorderColor = colors.todayRing
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = pickerColors,
            shape = RoundedCornerShape(24.dp),
            confirmButton = {
                Button(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            val picked = AgendaDate(
                                year = cal.get(Calendar.YEAR),
                                month = cal.get(Calendar.MONTH) + 1,
                                day = cal.get(Calendar.DAY_OF_MONTH)
                            )
                            onUpdate { it.copy(date = picked) }
                        }
                        showDatePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BubbleRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("date_picker_confirm_btn")
                ) {
                    Text(
                        text = "Confirmar",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDatePicker = false },
                    border = BorderStroke(1.dp, colors.dialogCancelBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("date_picker_cancel_btn")
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = pickerColors
            )
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = state.time.hour,
            initialMinute = state.time.minute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = colors.datePickerSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Hora de vencimiento (Lima)", color = colors.inkPrimary) },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(
                        state = timePickerState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = colors.timePickerDialBg,
                            selectorColor = BubbleRed,
                            clockDialSelectedContentColor = Color.White,
                            clockDialUnselectedContentColor = colors.inkPrimary,
                            timeSelectorSelectedContainerColor = BubbleRed.copy(alpha = 0.25f),
                            timeSelectorSelectedContentColor = if (colors.isDark) Color.White else BubbleRed,
                            timeSelectorUnselectedContainerColor = colors.timePickerDialBg,
                            timeSelectorUnselectedContentColor = colors.datePickerSecondaryText,
                            periodSelectorSelectedContainerColor = BubbleRed,
                            periodSelectorSelectedContentColor = Color.White,
                            periodSelectorUnselectedContainerColor = colors.timePickerDialBg,
                            periodSelectorUnselectedContentColor = colors.inkPrimary
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdate {
                            it.copy(time = AgendaTime(timePickerState.hour, timePickerState.minute))
                        }
                        showTimePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BubbleRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Confirmar", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showTimePicker = false },
                    border = BorderStroke(1.dp, colors.dialogCancelBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        )
    }
}

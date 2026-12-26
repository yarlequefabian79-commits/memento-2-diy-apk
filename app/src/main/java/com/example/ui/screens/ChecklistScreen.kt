package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import kotlin.math.roundToInt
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.ui.components.WheelTimePicker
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

    val progress = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "checklist_progress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp)
                .testTag("checklist_list"),
            contentPadding = PaddingValues(top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "memento_top_card") {
                ChecklistHeaderCard(
                    completedCount = completedCount,
                    totalCount = totalCount,
                    progress = animatedProgress,
                    nowMillis = nowMillis,
                    activeSection = activeSection,
                    sectionCounts = sectionCounts,
                    hasNotificationPermission = uiState.hasNotificationPermission,
                    onSelectSection = onSelectSection,
                    onClearCompleted = onClearCompleted,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onRegisterTutorialTarget = onRegisterTutorialTarget
                )
            }

            item(key = "pending_label") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Pendientes",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.inkPrimary
                    )
                    Surface(
                        shape = CircleShape,
                        color = colors.cardGlass,
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Text(
                            text = "${orderedTasks.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.inkPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                        )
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
                    ChecklistEmptyState(
                        sectionLabel = activeSection.label,
                        modifier = Modifier.animateItem()
                    )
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
                Button(
                    onClick = onOpenNewTask,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RedPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .testTag("checklist_new_task_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Nueva tarea",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun sectionStyleColors(section: ChecklistSection): ModeStyleColors {
    val colors = MementoColors
    return when (section) {
        ChecklistSection.ALL -> ModeStyleColors(
            accent = colors.amberAccent,
            tint = colors.amberTint,
            border = colors.amberBorder
        )
        ChecklistSection.CREATIVE -> checklistModeColors(ChecklistMode.CREATIVE)
        ChecklistSection.SURVIVAL -> checklistModeColors(ChecklistMode.SURVIVAL)
        ChecklistSection.HARDCORE -> checklistModeColors(ChecklistMode.HARDCORE)
    }
}

@Composable
private fun ChecklistHeaderCard(
    completedCount: Int,
    totalCount: Int,
    progress: Float,
    nowMillis: Long,
    activeSection: ChecklistSection,
    sectionCounts: Map<ChecklistSection, Int>,
    hasNotificationPermission: Boolean,
    onSelectSection: (ChecklistSection) -> Unit,
    onClearCompleted: (ChecklistSection) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRegisterTutorialTarget: (TutorialTarget, Rect) -> Unit
) {
    val colors = MementoColors
    val activeColors = sectionStyleColors(activeSection)
    val ringColor by animateColorAsState(
        targetValue = activeColors.accent,
        animationSpec = tween(durationMillis = 400),
        label = "checklist_ring_color"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                onRegisterTutorialTarget(TutorialTarget.LIST_SECTIONS, coords.boundsInRoot())
            },
        shape = RoundedCornerShape(24.dp),
        color = colors.cardGlass,
        border = BorderStroke(1.dp, colors.cardBorder),
        shadowElevation = if (colors.isDark) 0.dp else 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Tu progreso",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.muted
                )
                val canClear = completedCount > 0
                OutlinedButton(
                    onClick = { onClearCompleted(activeSection) },
                    border = BorderStroke(1.dp, if (canClear) colors.redBorder else colors.cardBorder),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("checklist_vaciar_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        tint = if (canClear) colors.redBright else colors.muted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.checklist_clear_completed),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (canClear) colors.redBright else colors.muted
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "$completedCount de $totalCount realizadas",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.inkPrimary,
                        modifier = Modifier.testTag("checklist_counter_text")
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = colors.muted,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = DateTimeUtils.currentLimaTimeLabel(nowMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted
                        )
                    }
                }

                Box(
                    modifier = Modifier.size(64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(64.dp),
                        color = ringColor,
                        strokeWidth = 6.dp,
                        trackColor = colors.cardSoft,
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = "${(progress * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.inkPrimary
                    )
                }
            }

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
                    ChecklistSectionChip(
                        section = section,
                        selected = activeSection == section,
                        count = sectionCounts[section] ?: 0,
                        onClick = { onSelectSection(section) }
                    )
                }
            }

            Crossfade(
                targetState = activeSection,
                animationSpec = tween(durationMillis = 300),
                label = "checklist_section_hint",
                modifier = Modifier.fillMaxWidth()
            ) { section ->
                Text(
                    text = section.mode?.description
                        ?: "Todas tus actividades en Creativo (azul), Supervivencia (verde) y Hardcore (rojo).",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }

            if (!hasNotificationPermission) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.amberTint,
                    border = BorderStroke(1.dp, colors.amberBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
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
        }
    }
}

@Composable
private fun ChecklistSectionChip(
    section: ChecklistSection,
    selected: Boolean,
    count: Int,
    onClick: () -> Unit
) {
    val colors = MementoColors
    val style = sectionStyleColors(section)
    val chipSpec = tween<Color>(durationMillis = 250)
    val container by animateColorAsState(
        targetValue = if (selected) style.accent else colors.cardSoft,
        animationSpec = chipSpec,
        label = "chip_container_${section.name}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) style.accent else colors.cardBorder,
        animationSpec = chipSpec,
        label = "chip_border_${section.name}"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else colors.inkPrimary,
        animationSpec = chipSpec,
        label = "chip_text_${section.name}"
    )
    val subTextColor by animateColorAsState(
        targetValue = if (selected) Color.White.copy(alpha = 0.85f) else colors.muted,
        animationSpec = chipSpec,
        label = "chip_subtext_${section.name}"
    )

    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClickLabel = "Ver ${section.label}", onClick = onClick)
            .testTag("checklist_section_${section.name.lowercase()}"),
        shape = RoundedCornerShape(16.dp),
        color = container,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (selected) 3.dp else 0.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (selected) Color.White else style.accent)
                )
                Text(
                    text = section.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = subTextColor,
                    maxLines = 1
                )
            }
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = textColor
            )
        }
    }
}

@Composable
private fun ChecklistEmptyState(
    sectionLabel: String,
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardGlass,
        border = BorderStroke(1.dp, colors.cardBorder),
        shadowElevation = if (colors.isDark) 0.dp else 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(colors.amberTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = colors.amberText,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = "Todo al día",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkPrimary
            )
            Text(
                text = "No tienes tareas pendientes en $sectionLabel. Toca + para crear una.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                textAlign = TextAlign.Center
            )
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

    val checkScale by animateFloatAsState(
        targetValue = if (task.isCompleted) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "check_scale_${task.id}"
    )
    val checkFill by animateColorAsState(
        targetValue = when {
            task.isCompleted -> modeColors.accent
            isOverdue -> colors.redTint
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 220),
        label = "check_fill_${task.id}"
    )
    val checkBorder = if (isOverdue && !task.isCompleted) colors.overdueRed else modeColors.accent
    val rowBackground = if (task.isCompleted) colors.cardSoft else colors.cardGlass

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = rowBackground,
        border = BorderStroke(1.dp, if (colors.isDark) modeColors.border.copy(alpha = 0.5f) else colors.cardBorder),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !task.isCompleted, onClickLabel = "Editar tarea", onClick = onEdit)
                .padding(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 12.dp)
                .testTag("checklist_row_task_${task.id}"),
            verticalAlignment = Alignment.Top
        ) {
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
                    .clip(CircleShape)
                    .clickable(
                        enabled = canToggle,
                        onClickLabel = if (task.isCompleted) "Marcar como pendiente" else "Marcar como realizada",
                        onClick = onToggle
                    )
                    .testTag("checklist_toggle_task_${task.id}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(checkFill)
                        .border(width = 2.dp, color = checkBorder, shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = if (task.isCompleted) "Realizada" else null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer {
                                scaleX = checkScale
                                scaleY = checkScale
                                alpha = checkScale.coerceIn(0f, 1f)
                            }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 12.dp, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (task.isCompleted) colors.completed else colors.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = outcomeBg,
                        shape = CircleShape,
                        border = BorderStroke(0.8.dp, outcomeBorder),
                        modifier = Modifier.testTag("checklist_status_badge_${task.id}")
                    ) {
                        Text(
                            text = outcomeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = outcomeFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = if (isOverdue) colors.overdueRed else colors.muted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = dueFormatted,
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            task.isCompleted -> colors.completed
                            isOverdue -> colors.overdueRed
                            else -> colors.muted
                        }
                    )
                }

                if (task.note.isNotBlank()) {
                    Text(
                        text = task.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (task.isCompleted) colors.completed else colors.muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (task.isCompleted) colors.grayTint else modeColors.tint
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isLockedForChanges) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = modeLimitColor,
                                modifier = Modifier.size(12.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(modeLimitColor)
                            )
                        }
                        Text(
                            text = modeLimitText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = modeLimitColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("checklist_mode_limit_${task.id}")
                        )
                    }
                }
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
                        contentDescription = "Eliminar tarea",
                        tint = colors.muted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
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
        var tempTime by remember(state.time) { mutableStateOf(state.time) }
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = colors.datePickerSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Hora de vencimiento (Lima)", color = colors.inkPrimary) },
            text = {
                WheelTimePicker(
                    initialTime = state.time,
                    onTimeChanged = { tempTime = it }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdate {
                            it.copy(time = tempTime)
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

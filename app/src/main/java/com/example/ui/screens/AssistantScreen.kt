package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.OrganizedTask
import com.example.ai.TaskChangePermission
import com.example.ai.TaskCommandEvaluation
import com.example.ai.TaskCommandMatch
import com.example.ai.TaskNameChangeParser
import com.example.ai.TaskOrganizer
import com.example.data.model.ChecklistMode
import com.example.data.model.ChecklistTaskEntity
import com.example.ui.state.AgendaUiState
import com.example.ui.theme.BubbleRed
import com.example.ui.theme.MementoColors
import com.example.ui.theme.ModeCreativeBlue
import com.example.ui.theme.ModeHardcoreRed
import com.example.ui.theme.ModeSurvivalGreen
import com.example.util.AgendaDate
import com.example.util.AgendaTime
import com.example.util.DateTimeUtils
import com.example.ui.components.GuidedTaskDraft
import com.example.ui.components.GuidedTaskWizardSheet
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.delay

private fun modeDotColor(mode: ChecklistMode): Color = when (mode) {
    ChecklistMode.CREATIVE -> ModeCreativeBlue
    ChecklistMode.SURVIVAL -> ModeSurvivalGreen
    ChecklistMode.HARDCORE -> ModeHardcoreRed
}

@Composable
fun AssistantScreen(
    uiState: AgendaUiState,
    onQuickFocusFirst: () -> Unit,
    onReorganize: () -> Unit,
    onToggleTask: (ChecklistTaskEntity) -> Unit,
    onRescheduleTask: (ChecklistTaskEntity, AgendaDate, AgendaTime) -> Unit,
    onDeleteTask: (ChecklistTaskEntity) -> Unit,
    onCreateGuidedTask: (GuidedTaskDraft) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    val organized = uiState.organizedTasks
    val assistantState = uiState.assistantState
    val lostHardcore = assistantState.lostHardcoreTasks
    val firstTask = organized.firstOrNull()
    val nextTasks = if (organized.size > 1) organized.drop(1) else emptyList()

    val listState = rememberLazyListState()
    var isFirstHighlighted by remember { mutableStateOf(false) }

    var changeQuery by remember { mutableStateOf("") }
    val allIncompleteCandidates = remember(organized, lostHardcore) {
        organized + lostHardcore
    }
    val commandEvaluation = remember(changeQuery, allIncompleteCandidates, uiState.nowMillis) {
        TaskNameChangeParser.evaluateCommand(
            rawQuery = changeQuery,
            allCandidates = allIncompleteCandidates,
            nowMillis = uiState.nowMillis
        )
    }

    var reschedulingTask by remember { mutableStateOf<ChecklistTaskEntity?>(null) }
    var pickedDateForReschedule by remember { mutableStateOf<AgendaDate?>(null) }
    var showTimePickerForReschedule by remember { mutableStateOf(false) }
    var rescheduleDateOnly by remember { mutableStateOf(false) }
    var showGuidedWizard by remember { mutableStateOf(false) }

    LaunchedEffect(assistantState.highlightFirstTrigger) {
        if (assistantState.highlightFirstTrigger > 0 && firstTask != null) {
            listState.animateScrollToItem(index = 4)
            isFirstHighlighted = true
            delay(1_400L)
            isFirstHighlighted = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
            .testTag("assistant_screen")
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .testTag("assistant_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Title: "A S I S T E N T E" + amber "Tu plan de hoy"
            item(key = "assistant_header") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.assistant_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Light,
                            fontSize = 18.sp,
                            letterSpacing = 5.sp
                        ),
                        color = colors.topBarTitle,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("assistant_header_title")
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.assistant_subtitle),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.4.sp
                        ),
                        color = colors.amberAccent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("assistant_header_subtitle")
                    )
                }
            }

            // Local deterministic summary card (no refresh button, no AI)
            item(key = "assistant_summary_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardGlass,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assistant_summary_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Asistente",
                                tint = colors.amberAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Resumen de tus pendientes",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.amberText
                            )
                        }

                        Text(
                            text = assistantState.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkPrimary,
                            modifier = Modifier.testTag("assistant_summary_text")
                        )
                    }
                }
            }

            // Guided conversational task creation wizard CTA
            item(key = "assistant_guided_wizard_cta") {
                Button(
                    onClick = { showGuidedWizard = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.redPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("assistant_open_wizard_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Crear tarea guiada")
                }
            }

            // Local change-by-name assistant command card (Step 1: task name -> Step 2: day or hour / dead if locked)
            item(key = "assistant_change_by_name") {
                ChangeByNameCard(
                    query = changeQuery,
                    onQueryChanged = { changeQuery = it },
                    availableTasks = allIncompleteCandidates,
                    evaluation = commandEvaluation,
                    onApplyParsedChange = { match ->
                        val change = match.proposedChange ?: return@ChangeByNameCard
                        onRescheduleTask(match.item.task, change.resolvedDate, change.resolvedTime)
                        changeQuery = ""
                    },
                    onPickDateOnly = { task ->
                        reschedulingTask = task
                        val baseMillis = task.dueAtMillis ?: (System.currentTimeMillis() + 3_600_000L)
                        pickedDateForReschedule = AgendaDate.fromMillis(baseMillis)
                        rescheduleDateOnly = true
                        showTimePickerForReschedule = false
                    },
                    onPickTimeOnly = { task ->
                        reschedulingTask = task
                        val baseMillis = task.dueAtMillis ?: (System.currentTimeMillis() + 3_600_000L)
                        pickedDateForReschedule = AgendaDate.fromMillis(baseMillis)
                        rescheduleDateOnly = false
                        showTimePickerForReschedule = true
                    },
                    onDeleteTask = { task ->
                        onDeleteTask(task)
                        changeQuery = ""
                    }
                )
            }

            if (firstTask == null) {
                item(key = "assistant_empty") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.cardSoft,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Todo al día",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary
                            )
                            Text(
                                text = "No tienes tareas pendientes. Cuando agregues tareas en Check list, aquí verás exactamente qué hacer primero.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // Featured #1 task card: amber border + "HAZ ESTO PRIMERO"
                item(key = "assistant_first_${firstTask.task.id}") {
                    FirstPriorityCard(
                        item = firstTask,
                        reason = assistantState.firstReason,
                        isHighlighted = isFirstHighlighted,
                        onToggleComplete = { onToggleTask(firstTask.task) },
                        onReschedule = {
                            reschedulingTask = firstTask.task
                            val baseMillis = firstTask.task.dueAtMillis ?: (System.currentTimeMillis() + 3_600_000L)
                            pickedDateForReschedule = AgendaDate.fromMillis(baseMillis)
                            showTimePickerForReschedule = false
                        },
                        onDelete = { onDeleteTask(firstTask.task) }
                    )
                }

                // Remaining tasks under "DESPUÉS"
                if (nextTasks.isNotEmpty()) {
                    item(key = "assistant_later_label") {
                        Text(
                            text = "DESPUÉS",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.6.sp
                            ),
                            color = colors.muted,
                            modifier = Modifier
                                .padding(top = 6.dp, start = 4.dp)
                                .testTag("assistant_later_label")
                        )
                    }

                    items(
                        items = nextTasks,
                        key = { "assistant_next_${it.task.id}" }
                    ) { nextItem ->
                        LaterPriorityRow(
                            item = nextItem,
                            onToggleComplete = { onToggleTask(nextItem.task) },
                            onReschedule = {
                                reschedulingTask = nextItem.task
                                val baseMillis = nextItem.task.dueAtMillis ?: (System.currentTimeMillis() + 3_600_000L)
                                pickedDateForReschedule = AgendaDate.fromMillis(baseMillis)
                                showTimePickerForReschedule = false
                            },
                            onDelete = { onDeleteTask(nextItem.task) }
                        )
                    }
                }
            }

            // Locked overdue Hardcore tasks shown separately at the end
            if (lostHardcore.isNotEmpty()) {
                item(key = "assistant_lost_divider") {
                    HorizontalDivider(
                        color = colors.divider,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                    )
                }

                item(key = "assistant_lost_label") {
                    Text(
                        text = "BLOQUEADAS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.6.sp
                        ),
                        color = colors.overdueRed,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .testTag("assistant_lost_label")
                    )
                }

                items(
                    items = lostHardcore,
                    key = { "assistant_lost_${it.task.id}" }
                ) { lostItem ->
                    LostHardcoreRow(item = lostItem)
                }
            }
        }

        // Bottom quick-action bar replacing the chat input and send button
        Surface(
            color = colors.cardGlass,
            border = BorderStroke(1.dp, colors.divider),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onQuickFocusFirst,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.amberAccent,
                        contentColor = colors.onAmberButton
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("assistant_quick_focus_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "¿Qué hago ahora?",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onReorganize,
                    border = BorderStroke(1.dp, colors.amberBorder),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("assistant_quick_reorganize_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = colors.amberText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "Reorganizar",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = colors.amberText,
                        maxLines = 1
                    )
                }
            }
        }
    }

    // Reschedule Date -> Time picker flow (America/Lima)
    val taskToReschedule = reschedulingTask
    if (taskToReschedule != null && !showTimePickerForReschedule) {
        AssistantRescheduleDateDialog(
            initialDate = pickedDateForReschedule ?: AgendaDate.today(),
            onConfirmDate = { date ->
                if (rescheduleDateOnly) {
                    val baseMillis = taskToReschedule.dueAtMillis ?: (System.currentTimeMillis() + 3_600_000L)
                    onRescheduleTask(taskToReschedule, date, AgendaTime.fromMillis(baseMillis))
                    reschedulingTask = null
                    pickedDateForReschedule = null
                    rescheduleDateOnly = false
                    showTimePickerForReschedule = false
                } else {
                    pickedDateForReschedule = date
                    showTimePickerForReschedule = true
                }
            },
            onDismiss = {
                reschedulingTask = null
                pickedDateForReschedule = null
                rescheduleDateOnly = false
                showTimePickerForReschedule = false
            }
        )
    }

    if (taskToReschedule != null && showTimePickerForReschedule) {
        val baseMillis = taskToReschedule.dueAtMillis ?: (System.currentTimeMillis() + 3_600_000L)
        AssistantRescheduleTimeDialog(
            initialTime = AgendaTime.fromMillis(baseMillis),
            onConfirmTime = { time ->
                val date = pickedDateForReschedule ?: AgendaDate.fromMillis(baseMillis)
                onRescheduleTask(taskToReschedule, date, time)
                reschedulingTask = null
                pickedDateForReschedule = null
                rescheduleDateOnly = false
                showTimePickerForReschedule = false
            },
            onDismiss = {
                reschedulingTask = null
                pickedDateForReschedule = null
                rescheduleDateOnly = false
                showTimePickerForReschedule = false
            }
        )
    }

    if (showGuidedWizard) {
        GuidedTaskWizardSheet(
            nowMillis = uiState.nowMillis,
            onSave = { draft ->
                showGuidedWizard = false
                onCreateGuidedTask(draft)
            },
            onDismiss = { showGuidedWizard = false }
        )
    }
}

@Composable
private fun FirstPriorityCard(
    item: OrganizedTask,
    reason: String,
    isHighlighted: Boolean,
    onToggleComplete: () -> Unit,
    onReschedule: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MementoColors
    val dotColor = modeDotColor(item.task.mode)
    val borderWidth by animateDpAsState(
        targetValue = if (isHighlighted) 3.2.dp else 1.8.dp,
        animationSpec = tween(durationMillis = 220),
        label = "first_border_width"
    )
    val cardBg by animateColorAsState(
        targetValue = if (isHighlighted) colors.amberTint else colors.cardGlass,
        animationSpec = tween(durationMillis = 260),
        label = "first_card_bg"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (isHighlighted) 1.02f else 1f,
        animationSpec = tween(durationMillis = 220),
        label = "first_card_scale"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(borderWidth, colors.amberAccent),
        modifier = Modifier
            .fillMaxWidth()
            .scale(cardScale)
            .testTag("assistant_first_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.amberTint,
                    border = BorderStroke(1.dp, colors.amberBorder)
                ) {
                    Text(
                        text = "HAZ ESTO PRIMERO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = colors.amberText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = item.task.mode.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = dotColor
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier.testTag("assistant_first_toggle_${item.task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckBoxOutlineBlank,
                        contentDescription = "Marcar como realizada",
                        tint = colors.amberAccent,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.task.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp
                        ),
                        color = colors.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("assistant_first_title")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = if (item.isOverdue) colors.overdueRed else colors.muted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${item.dueLabel} · ${item.timeDeltaLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (item.isOverdue) colors.overdueRed else colors.muted
                        )
                    }
                }
            }

            if (reason.isNotBlank()) {
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = colors.topBarTitle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp)
                        .testTag("assistant_first_reason")
                )
            }

            ModeActionsRow(
                item = item,
                onReschedule = onReschedule,
                onDelete = onDelete
            )
        }
    }
}

@Composable
private fun LaterPriorityRow(
    item: OrganizedTask,
    onToggleComplete: () -> Unit,
    onReschedule: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MementoColors
    val dotColor = modeDotColor(item.task.mode)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardSoft,
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag("assistant_row_${item.task.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(dotColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${item.rank}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = dotColor
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.task.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = "${item.dueLabel} · ${item.timeDeltaLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.isOverdue) colors.overdueRed else colors.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier.testTag("assistant_toggle_${item.task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckBoxOutlineBlank,
                        contentDescription = "Marcar como realizada",
                        tint = colors.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            ModeActionsRow(
                item = item,
                onReschedule = onReschedule,
                onDelete = onDelete
            )
        }
    }
}

@Composable
private fun ModeActionsRow(
    item: OrganizedTask,
    onReschedule: () -> Unit,
    onDelete: () -> Unit
) {
    if (!item.canReschedule && !item.canDelete) return

    val colors = MementoColors
    val rescheduleLabel = if (item.task.mode == ChecklistMode.SURVIVAL) {
        "Reprogramar (1 vez)"
    } else {
        "Reprogramar"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (item.canReschedule) {
            TextButton(
                onClick = onReschedule,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("assistant_reschedule_${item.task.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = colors.amberText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = rescheduleLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.amberText
                )
            }
        }

        if (item.canDelete) {
            TextButton(
                onClick = onDelete,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("assistant_delete_${item.task.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = null,
                    tint = colors.overdueRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = "Quitar",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.overdueRed
                )
            }
        }
    }
}

@Composable
private fun LostHardcoreRow(item: OrganizedTask) {
    val colors = MementoColors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardSoft.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, ModeHardcoreRed.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("assistant_lost_row_${item.task.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(ModeHardcoreRed.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Bloqueada",
                    tint = ModeHardcoreRed,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.task.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = TaskOrganizer.LOST_HARDCORE_LABEL,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ModeHardcoreRed
                )
                Text(
                    text = "${item.dueLabel} · ${item.timeDeltaLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChangeByNameCard(
    query: String,
    onQueryChanged: (String) -> Unit,
    availableTasks: List<OrganizedTask>,
    evaluation: TaskCommandEvaluation,
    onApplyParsedChange: (TaskCommandMatch) -> Unit,
    onPickDateOnly: (ChecklistTaskEntity) -> Unit,
    onPickTimeOnly: (ChecklistTaskEntity) -> Unit,
    onDeleteTask: (ChecklistTaskEntity) -> Unit
) {
    val colors = MementoColors
    val trimmed = query.trim()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardGlass,
        border = BorderStroke(1.dp, if (trimmed.isNotEmpty()) colors.amberBorder else colors.divider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("assistant_change_by_name_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EditCalendar,
                    contentDescription = "Cambiar tarea por nombre",
                    tint = colors.amberAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Paso 1 · Dime el nombre de la tarea",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.amberText
                )
            }

            Text(
                text = "Primero dime qué tarea buscas; luego te preguntaré si deseas cambiar el día o la hora según su modo.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted
            )

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChanged,
                placeholder = {
                    Text(
                        text = "Nombre de la tarea (ej. ensayo)",
                        color = colors.muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    val firstActionable = evaluation.matches.firstOrNull {
                        it.proposedChange != null &&
                            (it.permission == TaskChangePermission.CREATIVE_ALLOWED ||
                                it.permission == TaskChangePermission.SURVIVAL_ONCE_ALLOWED)
                    }
                    if (firstActionable != null) {
                        onApplyParsedChange(firstActionable)
                    }
                }),
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChanged("") },
                            modifier = Modifier.testTag("assistant_change_clear_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Limpiar",
                                tint = colors.muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.amberAccent,
                    unfocusedBorderColor = colors.divider,
                    focusedTextColor = colors.inkPrimary,
                    unfocusedTextColor = colors.inkPrimary,
                    cursorColor = colors.amberAccent
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("assistant_change_input")
            )

            if (trimmed.isEmpty() && availableTasks.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableTasks.take(4).forEach { candidate ->
                        val chipColor = modeDotColor(candidate.task.mode)
                        Surface(
                            onClick = { onQueryChanged(candidate.task.title) },
                            shape = RoundedCornerShape(12.dp),
                            color = colors.cardSoft,
                            border = BorderStroke(1.dp, chipColor.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("assistant_quick_task_chip_${candidate.task.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(chipColor)
                                )
                                Text(
                                    text = candidate.task.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (trimmed.isNotEmpty()) {
                if (evaluation.matches.isEmpty()) {
                    Text(
                        text = "No encontré ninguna tarea pendiente con ese nombre.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.testTag("assistant_change_empty")
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Paso 2 · Elige qué deseas cambiar:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.amberText,
                            modifier = Modifier.testTag("assistant_change_step2_label")
                        )
                        evaluation.matches.take(4).forEach { match ->
                            CommandMatchCard(
                                match = match,
                                onApplyParsedChange = { onApplyParsedChange(match) },
                                onPickDateOnly = { onPickDateOnly(match.item.task) },
                                onPickTimeOnly = { onPickTimeOnly(match.item.task) },
                                onDeleteTask = { onDeleteTask(match.item.task) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommandMatchCard(
    match: TaskCommandMatch,
    onApplyParsedChange: () -> Unit,
    onPickDateOnly: () -> Unit,
    onPickTimeOnly: () -> Unit,
    onDeleteTask: () -> Unit
) {
    val colors = MementoColors
    val dotColor = modeDotColor(match.item.task.mode)
    val canEdit = match.permission == TaskChangePermission.CREATIVE_ALLOWED ||
        match.permission == TaskChangePermission.SURVIVAL_ONCE_ALLOWED
    val canDelete = match.permission == TaskChangePermission.CREATIVE_ALLOWED
    val isSurvival = match.item.task.mode == ChecklistMode.SURVIVAL

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.cardSoft,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("assistant_change_match_${match.item.task.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = match.item.task.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = match.item.task.mode.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = dotColor
                    )
                }
            }

            Text(
                text = "Actual: ${match.item.dueLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted
            )

            if (!canEdit) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ModeHardcoreRed.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ModeHardcoreRed.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assistant_change_dead_badge_${match.item.task.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Bloqueada",
                            tint = ModeHardcoreRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Upss, estás muerto",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ModeHardcoreRed
                            )
                            Text(
                                text = match.modeExplanation,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkPrimary,
                                modifier = Modifier.testTag("assistant_change_mode_msg_${match.item.task.id}")
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = match.modeExplanation,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.topBarTitle,
                    modifier = Modifier.testTag("assistant_change_mode_msg_${match.item.task.id}")
                )
            }

            val proposed = match.proposedChange
            if (proposed != null && canEdit) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.amberTint,
                    border = BorderStroke(1.dp, colors.amberBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nuevo horario (Lima): ${DateTimeUtils.formatTaskDueLima(proposed.resolvedMillis)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.amberText,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("assistant_change_preview_${match.item.task.id}")
                    )
                }
            }

            if (canEdit || canDelete) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (proposed != null && canEdit) {
                        Button(
                            onClick = onApplyParsedChange,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.amberAccent,
                                contentColor = colors.onAmberButton
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("assistant_change_apply_${match.item.task.id}")
                        ) {
                            Text(
                                text = if (isSurvival) "Aplicar (1 vez)" else "Aplicar cambio",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }

                    if (canEdit) {
                        TextButton(
                            onClick = onPickDateOnly,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("assistant_change_day_${match.item.task.id}")
                        ) {
                            Text(
                                text = if (isSurvival) "Día (1)" else "Cambiar día",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.amberText
                            )
                        }

                        TextButton(
                            onClick = onPickTimeOnly,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("assistant_change_time_${match.item.task.id}")
                        ) {
                            Text(
                                text = if (isSurvival) "Hora (1)" else "Cambiar hora",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.amberText
                            )
                        }
                    }

                    if (canDelete) {
                        TextButton(
                            onClick = onDeleteTask,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("assistant_change_delete_${match.item.task.id}")
                        ) {
                            Text(
                                text = "Quitar",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.overdueRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssistantRescheduleDateDialog(
    initialDate: AgendaDate,
    onConfirmDate: (AgendaDate) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MementoColors
    val initialUtcMillis = remember(initialDate) {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.YEAR, initialDate.year)
            set(Calendar.MONTH, initialDate.month - 1)
            set(Calendar.DAY_OF_MONTH, initialDate.day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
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
        onDismissRequest = onDismiss,
        colors = pickerColors,
        shape = RoundedCornerShape(24.dp),
        confirmButton = {
            Button(
                onClick = {
                    val picked = datePickerState.selectedDateMillis?.let { utcMillis ->
                        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = utcMillis
                        }
                        AgendaDate(
                            year = cal.get(Calendar.YEAR),
                            month = cal.get(Calendar.MONTH) + 1,
                            day = cal.get(Calendar.DAY_OF_MONTH)
                        )
                    } ?: initialDate
                    onConfirmDate(picked)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BubbleRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("assistant_reschedule_date_confirm_btn")
            ) {
                Text("Confirmar", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, colors.dialogCancelBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("assistant_reschedule_date_cancel_btn")
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    ) {
        DatePicker(state = datePickerState, colors = pickerColors)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssistantRescheduleTimeDialog(
    initialTime: AgendaTime,
    onConfirmTime: (AgendaTime) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MementoColors
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.datePickerSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Nueva hora (Lima)", color = colors.inkPrimary) },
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
                onClick = { onConfirmTime(AgendaTime(timePickerState.hour, timePickerState.minute)) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BubbleRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("assistant_reschedule_time_confirm_btn")
            ) {
                Text("Confirmar", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, colors.dialogCancelBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("assistant_reschedule_time_cancel_btn")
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

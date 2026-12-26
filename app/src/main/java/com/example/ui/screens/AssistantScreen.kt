package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.assistant.AssistantSuggestion
import com.example.assistant.MementoAssistant
import com.example.data.model.ChecklistMode
import com.example.data.model.ChecklistTaskEntity
import com.example.ui.components.WheelTimePicker
import com.example.ui.state.AgendaUiState
import com.example.ui.theme.MementoColors
import com.example.util.AgendaDate
import com.example.util.AgendaTime
import com.example.util.DateTimeUtils
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

@Composable
fun AssistantScreen(
    uiState: AgendaUiState,
    onRefreshNow: () -> Unit,
    onToggleTask: (ChecklistTaskEntity) -> Unit,
    onRescheduleTask: (ChecklistTaskEntity, Long) -> String?,
    onDeleteTask: (ChecklistTaskEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    val plan = uiState.assistantPlan
    var whatNowAnswer by remember { mutableStateOf<String?>(null) }
    var reschedulingTask by remember { mutableStateOf<ChecklistTaskEntity?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("assistant_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Minimal editorial header matching Memento
            item(key = "assistant_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.assistant_overline),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.8.sp
                            ),
                            color = colors.redBright
                        )
                        Text(
                            text = stringResource(R.string.assistant_title),
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.inkPrimary,
                            modifier = Modifier.testTag("assistant_header_title")
                        )
                        Text(
                            text = stringResource(R.string.assistant_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted,
                            modifier = Modifier.testTag("assistant_header_subtitle")
                        )
                    }
                    IconButton(
                        onClick = {
                            onRefreshNow()
                            if (whatNowAnswer != null) {
                                whatNowAnswer = MementoAssistant.queHagoAhora(
                                    uiState.checklistTasks,
                                    System.currentTimeMillis()
                                )
                            }
                        },
                        modifier = Modifier.testTag("assistant_refresh_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(colors.cardGlass),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Recalcular plan",
                                tint = colors.inkPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Summary card + "¿Qué hago ahora?" action
            item(key = "assistant_summary") {
                val overdueCount = (listOfNotNull(plan.primera) + plan.despues).count { it.vencida }
                val activeCount = (if (plan.primera != null) 1 else 0) + plan.despues.size

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.cardGlass,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assistant_summary_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = plan.resumen,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = colors.inkPrimary,
                            modifier = Modifier.testTag("assistant_summary_text")
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AssistantStatPill(
                                label = "$activeCount pendientes",
                                bg = colors.grayTint,
                                fg = colors.inkPrimary
                            )
                            if (overdueCount > 0) {
                                AssistantStatPill(
                                    label = "$overdueCount vencidas",
                                    bg = colors.amberTint,
                                    fg = colors.amberWarmText
                                )
                            }
                            if (plan.perdidas.isNotEmpty()) {
                                AssistantStatPill(
                                    label = "${plan.perdidas.size} perdidas",
                                    bg = colors.redTint,
                                    fg = colors.overdueRed
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onRefreshNow()
                                whatNowAnswer = MementoAssistant.queHagoAhora(
                                    uiState.checklistTasks,
                                    System.currentTimeMillis()
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.redPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("assistant_what_now_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "¿Qué hago ahora?",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        AnimatedVisibility(
                            visible = whatNowAnswer != null,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            whatNowAnswer?.let { answer ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.redTint,
                                    border = BorderStroke(1.dp, colors.redBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("assistant_what_now_answer")
                                ) {
                                    Text(
                                        text = answer,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = colors.inkPrimary,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Empty state when all caught up
            if (plan.primera == null && plan.perdidas.isEmpty() && plan.sinFecha.isEmpty()) {
                item(key = "assistant_empty") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.cardSoft,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("assistant_empty_state")
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = colors.doneEmerald,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Todo al día",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary
                            )
                            Text(
                                text = "No tienes tareas pendientes. ¡Buen trabajo!",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                    }
                }
            }

            // Hero card: HAZ ESTO PRIMERO
            plan.primera?.let { first ->
                item(key = "assistant_first_${first.tarea.id}") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "HAZ ESTO PRIMERO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp
                            ),
                            color = colors.redBright,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                        AssistantSuggestionCard(
                            rank = 1,
                            suggestion = first,
                            isFirst = true,
                            onComplete = {
                                whatNowAnswer = null
                                onToggleTask(first.tarea)
                            },
                            onReschedule = { reschedulingTask = first.tarea },
                            onDelete = {
                                whatNowAnswer = null
                                onDeleteTask(first.tarea)
                            },
                            modifier = Modifier.testTag("assistant_first_card")
                        )
                    }
                }
            }

            // Remaining prioritized tasks: DESPUÉS
            if (plan.despues.isNotEmpty()) {
                item(key = "assistant_next_header") {
                    Text(
                        text = "DESPUÉS (${plan.despues.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        ),
                        color = colors.muted,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }

                itemsIndexed(
                    items = plan.despues,
                    key = { _, s -> "assistant_after_${s.tarea.id}" }
                ) { idx, suggestion ->
                    AssistantSuggestionCard(
                        rank = idx + 2,
                        suggestion = suggestion,
                        isFirst = false,
                        onComplete = {
                            whatNowAnswer = null
                            onToggleTask(suggestion.tarea)
                        },
                        onReschedule = { reschedulingTask = suggestion.tarea },
                        onDelete = {
                            whatNowAnswer = null
                            onDeleteTask(suggestion.tarea)
                        }
                    )
                }
            }

            // Lost Hardcore tasks: locked, cannot reschedule or delete
            if (plan.perdidas.isNotEmpty()) {
                item(key = "assistant_lost_header") {
                    Text(
                        text = "PERDIDAS · HARDCORE (${plan.perdidas.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        ),
                        color = colors.overdueRed,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }

                itemsIndexed(
                    items = plan.perdidas,
                    key = { _, t -> "assistant_lost_${t.id}" }
                ) { _, task ->
                    AssistantLostTaskCard(task = task)
                }
            }

            // Tasks without due date (fallback so nothing is hidden)
            if (plan.sinFecha.isNotEmpty()) {
                item(key = "assistant_undated_header") {
                    Text(
                        text = "SIN FECHA (${plan.sinFecha.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        ),
                        color = colors.muted,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }

                itemsIndexed(
                    items = plan.sinFecha,
                    key = { _, t -> "assistant_undated_${t.id}" }
                ) { _, task ->
                    AssistantUndatedTaskCard(
                        task = task,
                        onComplete = { onToggleTask(task) },
                        onDelete = { onDeleteTask(task) }
                    )
                }
            }
        }
    }

    reschedulingTask?.let { task ->
        AssistantRescheduleDialog(
            task = task,
            onDismiss = { reschedulingTask = null },
            onConfirm = { newDueMillis ->
                val error = onRescheduleTask(task, newDueMillis)
                if (error == null) {
                    whatNowAnswer = null
                    reschedulingTask = null
                }
                error
            }
        )
    }
}

@Composable
private fun AssistantStatPill(
    label: String,
    bg: Color,
    fg: Color
) {
    Surface(
        shape = CircleShape,
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun AssistantSuggestionCard(
    rank: Int,
    suggestion: AssistantSuggestion,
    isFirst: Boolean,
    onComplete: () -> Unit,
    onReschedule: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    val task = suggestion.tarea
    val modeColors = checklistModeColors(task.mode)
    val dueMillis = task.dueAtMillis
    val formattedDue = remember(dueMillis) {
        dueMillis?.let { MementoAssistant.formatoLima(it) } ?: "Sin fecha"
    }
    val deltaLabel = remember(suggestion.minutos, suggestion.vencida) {
        val text = MementoAssistant.tiempoTexto(abs(suggestion.minutos))
        if (suggestion.vencida) "Venció hace $text" else "Vence en $text"
    }
    val borderColor = if (isFirst) modeColors.accent.copy(alpha = 0.7f) else colors.cardBorder
    val containerColor = if (colors.isDark) colors.cardGlass else colors.surface

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(if (isFirst) 1.4.dp else 1.dp, borderColor),
        shadowElevation = if (colors.isDark) 0.dp else if (isFirst) 3.dp else 1.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("assistant_suggestion_card_${task.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isFirst) modeColors.accent else modeColors.tint
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isFirst) Color.White else modeColors.accent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = modeColors.tint
                ) {
                    Text(
                        text = task.mode.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = modeColors.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = deltaLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (suggestion.vencida) colors.overdueRed else colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = task.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (isFirst) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = if (isFirst) 17.sp else 15.sp
                ),
                color = colors.inkPrimary,
                modifier = Modifier.testTag(if (isFirst) "assistant_first_title" else "assistant_title_${task.id}")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = colors.muted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = formattedDue,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }

            Text(
                text = suggestion.motivo,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkPrimary.copy(alpha = 0.85f)
            )

            HorizontalDivider(color = colors.divider.copy(alpha = 0.35f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onComplete,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.doneEmerald.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("assistant_complete_${task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = colors.doneEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "Hecha",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.doneEmerald
                    )
                }

                if (suggestion.acciones.reprogramar && suggestion.acciones.etiquetaReprogramar != null) {
                    OutlinedButton(
                        onClick = onReschedule,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, modeColors.accent.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("assistant_reschedule_${task.id}")
                    ) {
                        Text(
                            text = suggestion.acciones.etiquetaReprogramar,
                            style = MaterialTheme.typography.labelMedium,
                            color = modeColors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (suggestion.acciones.quitar) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("assistant_delete_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Quitar tarea",
                            tint = colors.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantLostTaskCard(task: ChecklistTaskEntity) {
    val colors = MementoColors
    val dueText = remember(task.dueAtMillis) {
        task.dueAtMillis?.let { MementoAssistant.formatoLima(it) } ?: "Sin fecha"
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.redTint,
        border = BorderStroke(1.dp, colors.redBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("assistant_lost_card_${task.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.overdueRed.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "Bloqueada",
                    tint = colors.overdueRed,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary
                )
                Text(
                    text = "Hardcore vencida ($dueText) · bloqueada",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.overdueRed
                )
            }
        }
    }
}

@Composable
private fun AssistantUndatedTaskCard(
    task: ChecklistTaskEntity,
    onComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MementoColors
    val acciones = MementoAssistant.accionesPermitidas(task)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardGlass,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary
                )
                Text(
                    text = "${task.mode.label} · Sin fecha asignada",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }
            TextButton(onClick = onComplete) {
                Text("Hecha", color = colors.doneEmerald)
            }
            if (acciones.quitar) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Quitar tarea",
                        tint = colors.muted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssistantRescheduleDialog(
    task: ChecklistTaskEntity,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> String?
) {
    val colors = MementoColors
    val initialMillis = remember(task.dueAtMillis) {
        val base = task.dueAtMillis ?: (System.currentTimeMillis() + 3_600_000L)
        if (base <= System.currentTimeMillis()) System.currentTimeMillis() + 3_600_000L else base
    }
    var selectedDate by remember { mutableStateOf(AgendaDate.fromMillis(initialMillis)) }
    var selectedTime by remember { mutableStateOf(AgendaTime.fromMillis(initialMillis)) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.datePickerSurface,
        titleContentColor = colors.inkPrimary,
        textContentColor = colors.inkPrimary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (task.mode == ChecklistMode.SURVIVAL) "Reprogramar (1 vez)" else "Reprogramar",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.inkPrimary
                )
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("assistant_reschedule_date_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = colors.redBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = DateTimeUtils.dayHeadline(selectedDate),
                        color = colors.inkPrimary
                    )
                }

                WheelTimePicker(
                    initialTime = selectedTime,
                    onTimeChanged = {
                        selectedTime = it
                        errorMessage = null
                    }
                )

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.overdueRed,
                        modifier = Modifier.testTag("assistant_reschedule_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val newMillis = selectedDate.toMillis(selectedTime.hour, selectedTime.minute)
                    errorMessage = onConfirm(newMillis)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.redPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("assistant_reschedule_confirm_btn")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("assistant_reschedule_cancel_btn")
            ) {
                Text(stringResource(R.string.action_cancel), color = colors.muted)
            }
        }
    )

    if (showDatePicker) {
        val initialUtcMillis = remember(selectedDate) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                set(selectedDate.year, selectedDate.month - 1, selectedDate.day, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = colors.datePickerSurface),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utc ->
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utc
                            }
                            selectedDate = AgendaDate(
                                year = cal.get(Calendar.YEAR),
                                month = cal.get(Calendar.MONTH) + 1,
                                day = cal.get(Calendar.DAY_OF_MONTH)
                            )
                            errorMessage = null
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Confirmar", color = colors.redBright)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = colors.muted)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

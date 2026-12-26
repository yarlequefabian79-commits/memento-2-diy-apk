package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ChecklistMode
import com.example.data.model.ChecklistTaskEntity
import com.example.ui.state.AgendaUiState
import com.example.ui.theme.BubbleRed
import com.example.ui.theme.MementoColors
import com.example.ui.theme.ModeCreativeBlue
import com.example.ui.theme.ModeHardcoreRed
import com.example.ui.theme.ModeSurvivalGreen
import com.example.util.AgendaDate
import com.example.util.DateTimeUtils

@Composable
fun CalendarScreen(
    uiState: AgendaUiState,
    onSelectDate: (AgendaDate) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onAddTaskForSelectedDate: () -> Unit,
    onEditChecklistTask: (ChecklistTaskEntity) -> Unit,
    onToggleChecklistTask: (ChecklistTaskEntity) -> Unit,
    onDeleteChecklistTask: (ChecklistTaskEntity) -> Unit = {},
    onRequestNotificationPermission: () -> Unit,
    onRegisterCalendarTarget: (Rect) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    val today = remember(uiState.nowMillis) { AgendaDate.fromMillis(uiState.nowMillis) }
    val monthCells = remember(uiState.displayedYear, uiState.displayedMonth) {
        DateTimeUtils.buildMonthGrid(uiState.displayedYear, uiState.displayedMonth)
    }

    // Calendar displays pending Checklist tasks for dots/overview
    val pendingTasks = remember(uiState.checklistTasks, uiState.nowMillis) {
        uiState.checklistTasks
            .filter { task ->
                val isOverdue = task.dueAtMillis != null && task.dueAtMillis <= uiState.nowMillis
                !task.isCompleted && !isOverdue
            }
            .sortedBy { it.dueAtMillis ?: Long.MAX_VALUE }
    }
    val pendingTasksByDate = remember(pendingTasks) {
        pendingTasks
            .filter { it.dueAtMillis != null }
            .groupBy { AgendaDate.fromMillis(it.dueAtMillis!!) }
    }

    // Selected day shows pending first and completed moved to the bottom (strikethrough + crimson check)
    val selectedDayTasks = remember(uiState.checklistTasks, uiState.selectedDate) {
        uiState.checklistTasks
            .filter { task ->
                task.dueAtMillis != null && AgendaDate.fromMillis(task.dueAtMillis) == uiState.selectedDate
            }
            .sortedWith(
                compareBy<ChecklistTaskEntity> { it.isCompleted }
                    .thenBy { it.dueAtMillis ?: Long.MAX_VALUE }
            )
    }

    val pendingTodayCount = remember(pendingTasksByDate, today) {
        pendingTasksByDate[today].orEmpty().size
    }

    val pendingCountByMode = remember(pendingTasks) {
        pendingTasks.groupingBy { it.mode }.eachCount()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("calendar_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Editorial Greeting Header
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CALENDARIO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 2.sp
                            ),
                            color = colors.muted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = DateTimeUtils.greetingForCurrentHour(),
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.inkPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (pendingTodayCount == 0) {
                                "Tu día está despejado por ahora"
                            } else {
                                "$pendingTodayCount misiones para hoy"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.amberTint,
                        border = BorderStroke(1.dp, colors.amberBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onJumpToToday)
                            .testTag("jump_today_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_today).uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.2.sp
                            ),
                            color = colors.amberText,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Permission Banner (only if notifications are disabled)
            if (!uiState.hasNotificationPermission) {
                item(key = "notif_perm_banner") {
                    PermissionBannerCard(
                        icon = Icons.Filled.NotificationsOff,
                        title = stringResource(R.string.perm_notifications_title),
                        description = stringResource(R.string.perm_notifications_desc),
                        ctaLabel = stringResource(R.string.perm_notifications_cta),
                        onClick = onRequestNotificationPermission,
                        testTag = "enable_notifications_btn"
                    )
                }
            }

            // Monthly Calendar Card
            item(key = "calendar_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.cardGlass,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    shadowElevation = if (colors.isDark) 0.dp else 4.dp,
                    modifier = Modifier.onGloballyPositioned { coords ->
                        onRegisterCalendarTarget(coords.boundsInRoot())
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        // Month Navigation Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Tu calendario",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.muted
                                )
                                Crossfade(
                                    targetState = uiState.displayedYear to uiState.displayedMonth,
                                    animationSpec = tween(durationMillis = 300),
                                    label = "calendar_month_title"
                                ) { (year, month) ->
                                    Text(
                                        text = DateTimeUtils.monthTitle(year, month),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = colors.inkPrimary
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CalendarNavButton(
                                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Mes anterior",
                                    onClick = { onShiftMonth(-1) },
                                    testTag = "prev_month_btn"
                                )
                                CalendarNavButton(
                                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Mes siguiente",
                                    onClick = { onShiftMonth(1) },
                                    testTag = "next_month_btn"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Weekday Header
                        Row(modifier = Modifier.fillMaxWidth()) {
                            DateTimeUtils.weekHeaderLabels.forEach { dayLabel ->
                                Text(
                                    text = dayLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.muted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Weeks Grid
                        val rows = monthCells.chunked(7)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            rows.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    week.forEach { cellDate ->
                                        if (cellDate == null) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                            )
                                        } else {
                                            val dayPendingTasks = pendingTasksByDate[cellDate].orEmpty()
                                            val isSelected = cellDate == uiState.selectedDate
                                            val isToday = cellDate == today
                                            CalendarDayCell(
                                                date = cellDate,
                                                isSelected = isSelected,
                                                isToday = isToday,
                                                dayPendingTasks = dayPendingTasks,
                                                onClick = { onSelectDate(cellDate) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Color Legend: Today (White), Creativo (Blue), Supervivencia (Green), Hardcore (Red)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CalendarLegendDot(color = colors.todayRing, label = "Hoy")
                            CalendarLegendDot(
                                color = ModeCreativeBlue,
                                label = "Creativo",
                                count = pendingCountByMode[ChecklistMode.CREATIVE] ?: 0
                            )
                            CalendarLegendDot(
                                color = ModeSurvivalGreen,
                                label = "Supervivencia",
                                count = pendingCountByMode[ChecklistMode.SURVIVAL] ?: 0
                            )
                            CalendarLegendDot(
                                color = ModeHardcoreRed,
                                label = "Hardcore",
                                count = pendingCountByMode[ChecklistMode.HARDCORE] ?: 0
                            )
                        }
                    }
                }
            }

            // Selected Day Header
            item(key = "selected_day_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "DÍA SELECCIONADO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.6.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = colors.muted
                        )
                        Crossfade(
                            targetState = uiState.selectedDate,
                            animationSpec = tween(durationMillis = 250),
                            label = "calendar_selected_day"
                        ) { date ->
                            val prefix = if (date == today) "Hoy · " else ""
                            Text(
                                text = "$prefix${DateTimeUtils.dayHeadline(date)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.inkPrimary
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (colors.isDark) Color.White.copy(alpha = 0.05f) else colors.cardGlass,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onAddTaskForSelectedDate)
                            .testTag("day_add_event_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = colors.inkPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Agregar",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.inkPrimary
                            )
                        }
                    }
                }
            }

            if (selectedDayTasks.isNotEmpty()) {
                items(
                    items = selectedDayTasks,
                    key = { "cal_day_task_${it.id}" }
                ) { task ->
                    CalendarSelectedDayTaskCard(
                        task = task,
                        onToggle = { onToggleChecklistTask(task) },
                        onEdit = { onEditChecklistTask(task) },
                        onDelete = { onDeleteChecklistTask(task) },
                        modifier = Modifier.animateItem()
                    )
                }
            } else {
                item(key = "empty_day_state") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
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
                                    imageVector = Icons.Outlined.EventAvailable,
                                    contentDescription = null,
                                    tint = colors.amberText,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = "Día libre",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.inkPrimary
                            )
                            Text(
                                text = "No hay tareas por realizar este día. Agrega una y verás su círculo de color en el calendario.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = onAddTaskForSelectedDate,
                                border = BorderStroke(1.dp, colors.amberBorder),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("empty_state_add_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = colors.amberText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Agregar tarea",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.amberText
                                )
                            }
                        }
                    }
                }
            }

            // Full overview of all pending checklist tasks ("Por realizar") colored by mode
            if (pendingTasks.isNotEmpty()) {
                item(key = "calendar_all_pending_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Por realizar",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.inkPrimary
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.amberTint)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${pendingTasks.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.amberText
                            )
                        }
                    }
                }
                items(
                    items = pendingTasks,
                    key = { "cal_pending_all_${it.id}" }
                ) { task ->
                    CalendarPendingTaskCard(
                        task = task,
                        onToggle = { onToggleChecklistTask(task) },
                        onClick = { onEditChecklistTask(task) },
                        modifier = Modifier.animateItem()
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(104.dp))
            }
        }
    }
}

@Composable
private fun CalendarNavButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = MementoColors
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = contentDescription, onClick = onClick)
            .testTag(testTag),
        shape = CircleShape,
        color = colors.cardSoft,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = colors.inkPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String, count: Int? = null) {
    val colors = MementoColors
    Surface(
        shape = CircleShape,
        color = colors.cardSoft,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(
                start = 10.dp,
                end = if (count != null) 5.dp else 12.dp,
                top = 5.dp,
                bottom = 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .border(width = 2.dp, color = color, shape = CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.muted
            )
            if (count != null) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (count > 0) color else colors.divider)
                        .padding(horizontal = 7.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (count > 0) Color.White else colors.muted
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarSelectedDayTaskCard(
    task: ChecklistTaskEntity,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    val modeColors = checklistModeColors(task.mode)
    val shortDue = remember(task.dueAtMillis) {
        task.dueAtMillis?.let { DateTimeUtils.formatTaskDueLima(it) } ?: "Sin fecha"
    }
    val canEdit = task.mode != ChecklistMode.HARDCORE &&
        !(task.mode == ChecklistMode.SURVIVAL && task.rescheduleCount >= 1)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("calendar_day_task_${task.id}"),
        shape = RoundedCornerShape(20.dp),
        color = if (task.isCompleted) colors.cardSoft else colors.cardGlass,
        border = BorderStroke(1.dp, colors.cardBorder),
        shadowElevation = if (colors.isDark || task.isCompleted) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(
                        onClickLabel = if (task.isCompleted) "Marcar como pendiente" else "Marcar ${task.title}",
                        onClick = onToggle
                    )
                    .testTag("calendar_toggle_task_${task.id}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (task.isCompleted) BubbleRed else Color.Transparent)
                        .border(
                            width = 1.6.dp,
                            color = if (task.isCompleted) BubbleRed else colors.cardBorder,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (task.isCompleted) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Completada",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (task.isCompleted) {
                            androidx.compose.ui.text.style.TextDecoration.LineThrough
                        } else {
                            androidx.compose.ui.text.style.TextDecoration.None
                        }
                    ),
                    color = if (task.isCompleted) colors.completed else colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(modeColors.accent)
                    )
                    Text(
                        text = "${task.mode.label} · $shortDue",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (canEdit && !task.isCompleted) {
                androidx.compose.material3.IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("calendar_edit_task_${task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Editar ${task.title}",
                        tint = colors.muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                androidx.compose.material3.IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("calendar_delete_task_${task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Eliminar ${task.title}",
                        tint = colors.muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarPendingTaskCard(
    task: ChecklistTaskEntity,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    val modeColors = checklistModeColors(task.mode)
    val dueText = remember(task.dueAtMillis) {
        task.dueAtMillis?.let { DateTimeUtils.formatTaskDueLima(it) } ?: "Sin fecha asignada"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClickLabel = "Editar ${task.title}", onClick = onClick)
            .testTag("calendar_pending_task_${task.id}"),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardGlass,
        border = BorderStroke(1.dp, colors.cardBorder),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(modeColors.tint),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .border(width = 2.5.dp, color = modeColors.accent, shape = CircleShape)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
                        text = dueText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = modeColors.tint,
                border = BorderStroke(1.dp, modeColors.border),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClickLabel = "Marcar ${task.title}", onClick = onToggle)
            ) {
                Text(
                    text = task.mode.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = modeColors.accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: AgendaDate,
    isSelected: Boolean,
    isToday: Boolean,
    dayPendingTasks: List<ChecklistTaskEntity>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Activity ring colors: Creativo = Blue, Supervivencia = Green, Hardcore = Red
    val ringColors = remember(dayPendingTasks) {
        dayPendingTasks.map { task ->
            when (task.mode) {
                ChecklistMode.CREATIVE -> ModeCreativeBlue
                ChecklistMode.SURVIVAL -> ModeSurvivalGreen
                ChecklistMode.HARDCORE -> ModeHardcoreRed
            }
        }.distinct().take(4)
    }

    val colors = MementoColors
    val innerFillColor by animateColorAsState(
        targetValue = when {
            isToday && isSelected -> colors.todayFillSelected
            isToday -> colors.todayFill
            isSelected -> colors.amberTint
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 250),
        label = "calendar_day_fill"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isToday -> if (colors.isDark) Color(0xFF111014) else Color.White
            isSelected -> colors.inkPrimary
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(durationMillis = 250),
        label = "calendar_day_text"
    )

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(if (isToday) Color.Transparent else innerFillColor)
            .clickable(onClick = onClick)
            .testTag("calendar_day_${date.year}_${date.month}_${date.day}"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 2.2.dp.toPx()
            val inset = strokePx / 2f + 1.dp.toPx()
            val outerSize = Size(
                width = (size.width - inset * 2f).coerceAtLeast(0f),
                height = (size.height - inset * 2f).coerceAtLeast(0f)
            )
            val topLeft = Offset(inset, inset)

            // Colored circular ring(s) around the day number for marked activities
            if (ringColors.size == 1) {
                drawArc(
                    color = ringColors.first(),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = outerSize,
                    style = Stroke(width = strokePx)
                )
            } else if (ringColors.size > 1) {
                val gapDegrees = 14f
                val step = 360f / ringColors.size
                val sweep = (step - gapDegrees).coerceAtLeast(8f)
                ringColors.forEachIndexed { idx, color ->
                    drawArc(
                        color = color,
                        startAngle = -90f + idx * step + gapDegrees / 2f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = outerSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }

            // Solid white filled circle (dark mode) / solid crimson circle (light mode) for today
            if (isToday) {
                val todayInset = if (ringColors.isNotEmpty()) {
                    inset + strokePx + 2.5.dp.toPx()
                } else {
                    inset + 1.dp.toPx()
                }
                val todayRadius = ((size.minDimension / 2f) - todayInset).coerceAtLeast(0f)
                drawCircle(
                    color = colors.todayRing,
                    radius = todayRadius,
                    center = Offset(size.width / 2f, size.height / 2f)
                )
            } else if (isSelected && ringColors.isEmpty()) {
                drawCircle(
                    color = colors.cardBorder,
                    radius = ((size.minDimension / 2f) - inset).coerceAtLeast(0f),
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
        }

        Text(
            text = date.day.toString(),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isSelected || isToday || ringColors.isNotEmpty()) {
                    FontWeight.Bold
                } else {
                    FontWeight.Medium
                }
            ),
            color = textColor
        )
    }
}

@Composable
private fun PermissionBannerCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    ctaLabel: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = MementoColors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.amberTint,
        border = BorderStroke(1.dp, colors.amberBorder)
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.amberText,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }
            TextButton(
                onClick = onClick,
                modifier = Modifier.testTag(testTag)
            ) {
                Text(ctaLabel, color = colors.redBright)
            }
        }
    }
}

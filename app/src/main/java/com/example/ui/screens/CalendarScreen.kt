package com.example.ui.screens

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
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.R
import com.example.data.model.ChecklistMode
import com.example.data.model.ChecklistTaskEntity
import com.example.ui.state.AgendaUiState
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
    onRequestNotificationPermission: () -> Unit,
    onRegisterCalendarTarget: (Rect) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    val today = remember(uiState.nowMillis) { AgendaDate.fromMillis(uiState.nowMillis) }
    val monthCells = remember(uiState.displayedYear, uiState.displayedMonth) {
        DateTimeUtils.buildMonthGrid(uiState.displayedYear, uiState.displayedMonth)
    }

    // Calendar displays ONLY pending Checklist tasks (alarms belong strictly to Clock/Reloj)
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

    val selectedDayPendingTasks = remember(pendingTasksByDate, uiState.selectedDate) {
        pendingTasksByDate[uiState.selectedDate].orEmpty().sortedBy { it.dueAtMillis ?: Long.MAX_VALUE }
    }

    val pendingTodayCount = remember(pendingTasksByDate, today) {
        pendingTasksByDate[today].orEmpty().size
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
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_pitagoras_logo),
                                contentDescription = "Logo de Memento",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                            )
                            Text(
                                text = "MEMENTO",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val greetingText = if (uiState.userName.isNotBlank()) {
                            "${DateTimeUtils.greetingForCurrentHour()}, ${uiState.userName}"
                        } else {
                            DateTimeUtils.greetingForCurrentHour()
                        }
                        Text(
                            text = greetingText,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (pendingTodayCount == 0) {
                                "Tu día está despejado por ahora"
                            } else {
                                "$pendingTodayCount actividad(es) por realizar hoy"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledTonalButton(
                        onClick = onJumpToToday,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("jump_today_button")
                    ) {
                        Text(stringResource(R.string.action_today))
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
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.onGloballyPositioned { coords ->
                        onRegisterCalendarTarget(coords.boundsInRoot())
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        // Month Navigation Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = DateTimeUtils.monthTitle(
                                    uiState.displayedYear,
                                    uiState.displayedMonth
                                ),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onShiftMonth(-1) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("prev_month_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Mes anterior"
                                    )
                                }
                                IconButton(
                                    onClick = { onShiftMonth(1) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("next_month_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Mes siguiente"
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Weekday Header
                        Row(modifier = Modifier.fillMaxWidth()) {
                            DateTimeUtils.weekHeaderLabels.forEach { dayLabel ->
                                Text(
                                    text = dayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

                        Spacer(modifier = Modifier.height(12.dp))

                        // Color Legend: Today (White), Creativo (Blue), Supervivencia (Green), Hardcore (Red)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CalendarLegendDot(color = colors.todayRing, label = "Hoy")
                            CalendarLegendDot(color = ModeCreativeBlue, label = "Creativo")
                            CalendarLegendDot(color = ModeSurvivalGreen, label = "Supervivencia")
                            CalendarLegendDot(color = ModeHardcoreRed, label = "Hardcore")
                        }
                    }
                }
            }

            // Selected Day Header
            item(key = "selected_day_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = DateTimeUtils.dayHeadline(uiState.selectedDate),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = onAddTaskForSelectedDate,
                        modifier = Modifier.testTag("day_add_event_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Agregar")
                    }
                }
            }

            if (selectedDayPendingTasks.isNotEmpty()) {
                items(
                    items = selectedDayPendingTasks,
                    key = { "cal_day_task_${it.id}" }
                ) { task ->
                    CalendarPendingTaskCard(
                        task = task,
                        onToggle = { onToggleChecklistTask(task) },
                        onClick = { onEditChecklistTask(task) }
                    )
                }
            } else {
                item(key = "empty_day_state") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EventAvailable,
                                    contentDescription = "Día sin tareas pendientes",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Text(
                                text = "Sin tareas por realizar este día",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Agrega una actividad del Check list para ver su círculo de color en el calendario.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onAddTaskForSelectedDate,
                                modifier = Modifier.testTag("empty_state_add_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Agregar tarea")
                            }
                        }
                    }
                }
            }

            // Full overview of all pending checklist tasks ("Por realizar") colored by mode
            if (pendingTasks.isNotEmpty()) {
                item(key = "calendar_all_pending_header") {
                    Text(
                        text = "Por realizar (${pendingTasks.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary
                    )
                }
                items(
                    items = pendingTasks,
                    key = { "cal_pending_all_${it.id}" }
                ) { task ->
                    CalendarPendingTaskCard(
                        task = task,
                        onToggle = { onToggleChecklistTask(task) },
                        onClick = { onEditChecklistTask(task) }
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
private fun CalendarLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .border(width = 2.dp, color = color, shape = CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MementoColors.muted
        )
    }
}

@Composable
private fun CalendarPendingTaskCard(
    task: ChecklistTaskEntity,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    val colors = MementoColors
    val modeColors = checklistModeColors(task.mode)
    val dueText = remember(task.dueAtMillis) {
        task.dueAtMillis?.let { DateTimeUtils.formatTaskDueLima(it) } ?: "Sin fecha asignada"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("calendar_pending_task_${task.id}"),
        shape = RoundedCornerShape(14.dp),
        color = colors.cardGlass,
        border = BorderStroke(1.dp, modeColors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(modeColors.tint.copy(alpha = 0.14f))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(modeColors.accent)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = dueText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = modeColors.tint,
                border = BorderStroke(1.dp, modeColors.border),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggle)
            ) {
                Text(
                    text = task.mode.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = modeColors.accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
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
    val innerFillColor = when {
        isToday && isSelected -> colors.todayFillSelected
        isToday -> colors.todayFill
        isSelected -> colors.redTint
        else -> Color.Transparent
    }
    val textColor = when {
        isToday -> colors.todayRing
        isSelected -> colors.inkPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(innerFillColor)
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

            // Today circular ring (white on dark mode, charcoal on light mode)
            if (isToday) {
                val todayInset = if (ringColors.isNotEmpty()) {
                    inset + strokePx + 2.dp.toPx()
                } else {
                    inset
                }
                val todayRadius = ((size.minDimension / 2f) - todayInset).coerceAtLeast(0f)
                drawCircle(
                    color = colors.todayRing,
                    radius = todayRadius,
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(width = 2.dp.toPx())
                )
            } else if (isSelected && ringColors.isEmpty()) {
                // Subtle selection ring when the selected day has no activity ring
                drawCircle(
                    color = colors.divider,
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
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
            FilledTonalButton(
                onClick = onClick,
                modifier = Modifier.testTag(testTag)
            ) {
                Text(ctaLabel)
            }
        }
    }
}

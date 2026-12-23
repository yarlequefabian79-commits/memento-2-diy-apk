package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ChecklistMode
import com.example.data.model.RepeatRule
import com.example.ui.theme.BubbleRed
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MementoColors
import com.example.ui.theme.ModeCreativeBlue
import com.example.ui.theme.ModeHardcoreRed
import com.example.ui.theme.ModeSurvivalGreen
import com.example.util.AgendaDate
import com.example.util.AgendaTime
import com.example.util.DateTimeUtils
import java.util.Calendar
import java.util.TimeZone

enum class GuidedScheduleMode(
    val label: String,
    val description: String,
    val icon: ImageVector,
    val repeatRule: RepeatRule
) {
    EXACT(
        label = "Fecha y hora exactas",
        description = "Elige el día y la hora precisos en los que debe cumplirse.",
        icon = Icons.Filled.Schedule,
        repeatRule = RepeatRule.NONE
    ),
    DAILY(
        label = "Tarea diaria",
        description = "Se repite todos los días a la hora que elijas.",
        icon = Icons.Filled.Repeat,
        repeatRule = RepeatRule.DAILY
    ),
    WEEKLY(
        label = "Tarea semanal",
        description = "Elige uno o varios días de la semana y la hora.",
        icon = Icons.Filled.DateRange,
        repeatRule = RepeatRule.WEEKLY
    ),
    MONTHLY(
        label = "Tarea mensual",
        description = "Se repite cada mes en el día que indiques.",
        icon = Icons.Filled.CalendarMonth,
        repeatRule = RepeatRule.MONTHLY
    ),
    ONCE(
        label = "Recordatorio único",
        description = "Un solo aviso puntual con vista previa exacta.",
        icon = Icons.Filled.NotificationsActive,
        repeatRule = RepeatRule.NONE
    ),
    NO_DATE(
        label = "Tarea sin fecha",
        description = "Queda pendiente para programarla más adelante.",
        icon = Icons.Filled.EventBusy,
        repeatRule = RepeatRule.NONE
    )
}

data class GuidedTaskDraft(
    val title: String,
    val description: String,
    val disciplineMode: ChecklistMode,
    val scheduleMode: GuidedScheduleMode,
    val dueAtMillis: Long?,
    val scheduleSummary: String,
    val createReminderAlarm: Boolean
)

private val WEEKDAY_OPTIONS = listOf(
    Calendar.MONDAY to "Lun",
    Calendar.TUESDAY to "Mar",
    Calendar.WEDNESDAY to "Mié",
    Calendar.THURSDAY to "Jue",
    Calendar.FRIDAY to "Vie",
    Calendar.SATURDAY to "Sáb",
    Calendar.SUNDAY to "Dom"
)

private fun checklistModeAccent(mode: ChecklistMode): Color = when (mode) {
    ChecklistMode.CREATIVE -> ModeCreativeBlue
    ChecklistMode.SURVIVAL -> ModeSurvivalGreen
    ChecklistMode.HARDCORE -> ModeHardcoreRed
}

/**
 * Computes the next valid execution timestamp in America/Lima for the chosen schedule mode.
 */
fun computeNextExecutionMillis(
    mode: GuidedScheduleMode,
    selectedDate: AgendaDate,
    selectedTime: AgendaTime,
    selectedWeekdays: Set<Int>,
    dayOfMonth: Int,
    startDate: AgendaDate?,
    nowMillis: Long = System.currentTimeMillis()
): Long? {
    val limaTz = TimeZone.getTimeZone("America/Lima")
    fun toMillis(d: AgendaDate, t: AgendaTime): Long = Calendar.getInstance(limaTz).apply {
        set(d.year, d.month - 1, d.day, t.hour, t.minute, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    return when (mode) {
        GuidedScheduleMode.NO_DATE -> null
        GuidedScheduleMode.EXACT, GuidedScheduleMode.ONCE -> toMillis(selectedDate, selectedTime)
        GuidedScheduleMode.DAILY -> {
            val baseDate = startDate ?: AgendaDate.fromMillis(nowMillis)
            var candidate = toMillis(baseDate, selectedTime)
            if (candidate <= nowMillis && startDate == null) {
                candidate = Calendar.getInstance(limaTz).apply {
                    timeInMillis = candidate
                    add(Calendar.DAY_OF_YEAR, 1)
                }.timeInMillis
            }
            candidate
        }
        GuidedScheduleMode.WEEKLY -> {
            val days = selectedWeekdays.ifEmpty { setOf(Calendar.MONDAY) }
            val start = startDate ?: AgendaDate.fromMillis(nowMillis)
            val cal = Calendar.getInstance(limaTz).apply {
                set(start.year, start.month - 1, start.day, selectedTime.hour, selectedTime.minute, 0)
                set(Calendar.MILLISECOND, 0)
            }
            for (offset in 0..14) {
                val dow = cal.get(Calendar.DAY_OF_WEEK)
                if (dow in days && (startDate != null || cal.timeInMillis > nowMillis)) {
                    return cal.timeInMillis
                }
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            cal.timeInMillis
        }
        GuidedScheduleMode.MONTHLY -> {
            val safeDay = dayOfMonth.coerceIn(1, 31)
            val base = startDate ?: AgendaDate.fromMillis(nowMillis)
            val cal = Calendar.getInstance(limaTz).apply {
                set(base.year, base.month - 1, 1, selectedTime.hour, selectedTime.minute, 0)
                set(Calendar.MILLISECOND, 0)
                set(Calendar.DAY_OF_MONTH, minOf(safeDay, getActualMaximum(Calendar.DAY_OF_MONTH)))
            }
            if (startDate == null && cal.timeInMillis <= nowMillis) {
                cal.add(Calendar.MONTH, 1)
                cal.set(Calendar.DAY_OF_MONTH, minOf(safeDay, cal.getActualMaximum(Calendar.DAY_OF_MONTH)))
            }
            cal.timeInMillis
        }
    }
}

private fun formatScheduleSummary(
    mode: GuidedScheduleMode,
    time: AgendaTime,
    date: AgendaDate,
    weekdays: Set<Int>,
    dayOfMonth: Int,
    endDate: AgendaDate?
): String {
    val endSuffix = endDate?.let { " · hasta ${DateTimeUtils.formatDateDdMmYyyy(it)}" }.orEmpty()
    return when (mode) {
        GuidedScheduleMode.EXACT -> "Exacta · ${DateTimeUtils.formatDateDdMmYyyy(date)} ${time.format12h()}"
        GuidedScheduleMode.ONCE -> "Única · ${DateTimeUtils.formatDateDdMmYyyy(date)} ${time.format12h()}"
        GuidedScheduleMode.DAILY -> "Diaria · todos los días ${time.format12h()}"
        GuidedScheduleMode.WEEKLY -> {
            val names = WEEKDAY_OPTIONS.filter { it.first in weekdays }.joinToString(", ") { it.second }
            "Semanal (${names.ifBlank { "Lun" }}) · ${time.format12h()}$endSuffix"
        }
        GuidedScheduleMode.MONTHLY -> "Mensual (día $dayOfMonth) · ${time.format12h()}$endSuffix"
        GuidedScheduleMode.NO_DATE -> "Sin fecha · pendiente por programar"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GuidedTaskWizardSheet(
    nowMillis: Long,
    onSave: (GuidedTaskDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MementoColors
    val reducedMotion = LocalReducedMotion.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var step by remember { mutableIntStateOf(0) } // 0..3
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var disciplineMode by remember { mutableStateOf(ChecklistMode.CREATIVE) }
    var scheduleMode by remember { mutableStateOf(GuidedScheduleMode.EXACT) }

    val defaultDate = remember(nowMillis) { AgendaDate.fromMillis(nowMillis + 3_600_000L) }
    val defaultTime = remember(nowMillis) { AgendaTime.fromMillis(nowMillis + 3_600_000L) }
    var pickedDate by remember { mutableStateOf(defaultDate) }
    var pickedTime by remember { mutableStateOf(defaultTime) }
    var selectedWeekdays by remember { mutableStateOf(setOf(Calendar.MONDAY, Calendar.WEDNESDAY, Calendar.FRIDAY)) }
    var dayOfMonth by remember { mutableIntStateOf(defaultDate.day.coerceIn(1, 31)) }
    var startDate by remember { mutableStateOf<AgendaDate?>(null) }
    var endDate by remember { mutableStateOf<AgendaDate?>(null) }
    var createAlarm by remember { mutableStateOf(true) }
    var confirmPastDate by remember { mutableStateOf(false) }

    var showTitleError by remember { mutableStateOf(false) }
    var activeDatePickerTarget by remember { mutableStateOf<String?>(null) } // "main", "start", "end"
    var showTimePicker by remember { mutableStateOf(false) }

    val nextMillis = remember(scheduleMode, pickedDate, pickedTime, selectedWeekdays, dayOfMonth, startDate, nowMillis) {
        computeNextExecutionMillis(scheduleMode, pickedDate, pickedTime, selectedWeekdays, dayOfMonth, startDate, nowMillis)
    }
    val isPastExecution = nextMillis != null && nextMillis < nowMillis &&
        (scheduleMode == GuidedScheduleMode.EXACT || scheduleMode == GuidedScheduleMode.ONCE)
    val summaryText = remember(scheduleMode, pickedTime, pickedDate, selectedWeekdays, dayOfMonth, endDate) {
        formatScheduleSummary(scheduleMode, pickedTime, pickedDate, selectedWeekdays, dayOfMonth, endDate)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("guided_task_wizard_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + progress bar
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = colors.redBright, modifier = Modifier.size(20.dp))
                Text(
                    text = "Asistente guiado · Paso ${step + 1} de 4",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.redBright
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.divider)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((step + 1) / 4f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.redPrimary)
                )
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        val forward = targetState >= initialState
                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(220)) { if (forward) it / 8 else -it / 8 }) togetherWith
                            (fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { if (forward) -it / 8 else it / 8 })
                    }
                },
                label = "guided_wizard_step"
            ) { currentStep ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (currentStep) {
                        0 -> {
                            Text("¿Qué tarea quieres crear?", style = MaterialTheme.typography.headlineSmall, color = colors.inkPrimary)
                            OutlinedTextField(
                                value = title,
                                onValueChange = {
                                    title = it
                                    if (showTitleError && it.isNotBlank()) showTitleError = false
                                },
                                label = { Text("Nombre de la tarea") },
                                placeholder = { Text("Ej. Repasar clase o ir al gimnasio") },
                                singleLine = true,
                                isError = showTitleError,
                                supportingText = if (showTitleError) {
                                    { Text("Escribe un nombre para continuar.", color = colors.redBright) }
                                } else null,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.redPrimary,
                                    unfocusedBorderColor = colors.divider,
                                    focusedTextColor = colors.inkPrimary,
                                    unfocusedTextColor = colors.inkPrimary
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("wizard_title_input")
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("Descripción (opcional)") },
                                placeholder = { Text("Detalles o recordatorio adicional") },
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.redPrimary,
                                    unfocusedBorderColor = colors.divider,
                                    focusedTextColor = colors.inkPrimary,
                                    unfocusedTextColor = colors.inkPrimary
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("wizard_desc_input")
                            )
                            Text("Nivel de disciplina en Memento", style = MaterialTheme.typography.labelLarge, color = colors.inkPrimary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ChecklistMode.entries.forEach { mode ->
                                    val selected = disciplineMode == mode
                                    val accent = checklistModeAccent(mode)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) accent.copy(alpha = 0.22f) else colors.grayTint,
                                        border = BorderStroke(1.dp, if (selected) accent else colors.divider),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { disciplineMode = mode }
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selected) accent else colors.muted,
                                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
                                        )
                                    }
                                }
                            }
                            Text(disciplineMode.description, style = MaterialTheme.typography.bodySmall, color = colors.muted)
                        }

                        1 -> {
                            Text("¿Qué modo de tarea deseas usar?", style = MaterialTheme.typography.headlineSmall, color = colors.inkPrimary)
                            Text("«${title.trim()}» · Puedes cambiar el modo sin perder tu texto.", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            GuidedScheduleMode.entries.forEach { mode ->
                                val selected = scheduleMode == mode
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) colors.redTint else colors.grayTint,
                                    border = BorderStroke(1.dp, if (selected) colors.redBorder else colors.divider),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            scheduleMode = mode
                                            confirmPastDate = false
                                        }
                                        .testTag("wizard_mode_${mode.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(mode.icon, contentDescription = null, tint = if (selected) colors.redBright else colors.muted, modifier = Modifier.size(20.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(mode.label, style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                                            Text(mode.description, style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                        }
                                        if (selected) {
                                            Icon(Icons.Filled.Check, contentDescription = "Seleccionado", tint = colors.redBright, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            Text(scheduleMode.label, style = MaterialTheme.typography.headlineSmall, color = colors.inkPrimary)
                            when (scheduleMode) {
                                GuidedScheduleMode.NO_DATE -> {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.grayTint,
                                        border = BorderStroke(1.dp, colors.divider),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "No se mostrarán selectores de fecha ni hora. Tu tarea se guardará como pendiente para programarla después.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.inkPrimary,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                                GuidedScheduleMode.EXACT, GuidedScheduleMode.ONCE -> {
                                    DateTimePickerRow(
                                        dateLabel = DateTimeUtils.formatDateDdMmYyyy(pickedDate),
                                        timeLabel = pickedTime.format12h(),
                                        onPickDate = { activeDatePickerTarget = "main" },
                                        onPickTime = { showTimePicker = true }
                                    )
                                }
                                GuidedScheduleMode.DAILY -> {
                                    TimePickerTile(label = "Hora diaria (Lima)", value = pickedTime.format12h()) { showTimePicker = true }
                                    Text("Se repetirá todos los días a las ${pickedTime.format12h()}.", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                }
                                GuidedScheduleMode.WEEKLY -> {
                                    Text("Días de la semana", style = MaterialTheme.typography.labelLarge, color = colors.inkPrimary)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        WEEKDAY_OPTIONS.forEach { (dow, label) ->
                                            val chosen = dow in selectedWeekdays
                                            FilterChip(
                                                selected = chosen,
                                                onClick = {
                                                    selectedWeekdays = if (chosen && selectedWeekdays.size > 1) {
                                                        selectedWeekdays - dow
                                                    } else {
                                                        selectedWeekdays + dow
                                                    }
                                                },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                    TimePickerTile(label = "Hora semanal (Lima)", value = pickedTime.format12h()) { showTimePicker = true }
                                    OptionalDateRangeRow(startDate, endDate, { activeDatePickerTarget = "start" }, { activeDatePickerTarget = "end" })
                                }
                                GuidedScheduleMode.MONTHLY -> {
                                    Text("Día del mes: $dayOfMonth", style = MaterialTheme.typography.labelLarge, color = colors.inkPrimary)
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        (1..31).forEach { day ->
                                            FilterChip(selected = dayOfMonth == day, onClick = { dayOfMonth = day }, label = { Text("$day") })
                                        }
                                    }
                                    TimePickerTile(label = "Hora mensual (Lima)", value = pickedTime.format12h()) { showTimePicker = true }
                                    OptionalDateRangeRow(startDate, endDate, { activeDatePickerTarget = "start" }, { activeDatePickerTarget = "end" })
                                }
                            }

                            if (nextMillis != null) {
                                Surface(shape = RoundedCornerShape(12.dp), color = colors.amberTint, border = BorderStroke(1.dp, colors.amberBorder), modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Próxima ejecución: ${DateTimeUtils.formatTaskDueLima(nextMillis)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = colors.inkPrimary,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            if (isPastExecution) {
                                Surface(shape = RoundedCornerShape(12.dp), color = colors.redTint, border = BorderStroke(1.dp, colors.redBorder), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = confirmPastDate,
                                            onCheckedChange = { confirmPastDate = it },
                                            colors = CheckboxDefaults.colors(checkedColor = colors.redPrimary)
                                        )
                                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = colors.redBright, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "La fecha elegida ya pasó. Confirmo que deseo guardarla así.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkPrimary
                                        )
                                    }
                                }
                            }
                        }

                        3 -> {
                            Text("Vista previa antes de guardar", style = MaterialTheme.typography.headlineSmall, color = colors.inkPrimary)
                            Surface(shape = RoundedCornerShape(16.dp), color = colors.cardGlass, border = BorderStroke(1.dp, colors.redBorder), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(title.trim(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.inkPrimary)
                                    if (description.isNotBlank()) {
                                        Text(description.trim(), style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                    }
                                    Text("Modo Memento: ${disciplineMode.label}", style = MaterialTheme.typography.bodySmall, color = checklistModeAccent(disciplineMode))
                                    Text(summaryText, style = MaterialTheme.typography.bodySmall, color = colors.inkPrimary)
                                    if (nextMillis != null) {
                                        Text(
                                            text = "Próxima fecha: ${DateTimeUtils.formatTaskDueLima(nextMillis)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.amberText
                                        )
                                    }
                                }
                            }
                            if (scheduleMode != GuidedScheduleMode.NO_DATE) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Filled.AccessAlarm, contentDescription = null, tint = colors.redBright, modifier = Modifier.size(18.dp))
                                        Text("Programar aviso/alarma automática", style = MaterialTheme.typography.bodyMedium, color = colors.inkPrimary)
                                    }
                                    Switch(
                                        checked = createAlarm,
                                        onCheckedChange = { createAlarm = it },
                                        colors = SwitchDefaults.colors(checkedTrackColor = colors.redPrimary)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action Buttons (Cancelar, Atrás, Continuar / Guardar tarea)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { if (step == 0) onDismiss() else step -= 1 },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("wizard_back_cancel_btn")
                ) {
                    Text(if (step == 0) "Cancelar" else "Atrás", color = colors.muted)
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        when (step) {
                            0 -> if (title.trim().isEmpty()) showTitleError = true else step = 1
                            1 -> step = 2
                            2 -> if (!isPastExecution || confirmPastDate) step = 3
                            3 -> onSave(
                                GuidedTaskDraft(
                                    title = title.trim(),
                                    description = description.trim(),
                                    disciplineMode = disciplineMode,
                                    scheduleMode = scheduleMode,
                                    dueAtMillis = nextMillis,
                                    scheduleSummary = summaryText,
                                    createReminderAlarm = createAlarm && scheduleMode != GuidedScheduleMode.NO_DATE
                                )
                            )
                        }
                    },
                    enabled = step != 2 || !isPastExecution || confirmPastDate,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.redPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("wizard_primary_btn")
                ) {
                    Text(if (step == 3) "Guardar tarea" else "Continuar")
                }
            }
        }
    }

    activeDatePickerTarget?.let { target ->
        val seed = when (target) {
            "start" -> startDate ?: defaultDate
            "end" -> endDate ?: defaultDate
            else -> pickedDate
        }
        val initialUtcMillis = remember(seed) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                set(seed.year, seed.month - 1, seed.day, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { activeDatePickerTarget = null },
            colors = DatePickerDefaults.colors(containerColor = colors.datePickerSurface),
            confirmButton = {
                Button(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utc ->
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utc }
                            val chosen = AgendaDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
                            when (target) {
                                "start" -> startDate = chosen
                                "end" -> endDate = chosen
                                else -> { pickedDate = chosen; confirmPastDate = false }
                            }
                        }
                        activeDatePickerTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BubbleRed, contentColor = Color.White)
                ) { Text("Confirmar") }
            },
            dismissButton = {
                OutlinedButton(onClick = { activeDatePickerTarget = null }) { Text("Cancelar", color = colors.inkPrimary) }
            }
        ) {
            DatePicker(state = datePickerState, colors = DatePickerDefaults.colors(containerColor = colors.datePickerSurface))
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(initialHour = pickedTime.hour, initialMinute = pickedTime.minute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = colors.datePickerSurface,
            title = { Text("Selecciona la hora", color = colors.inkPrimary) },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(
                        state = timePickerState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = colors.timePickerDialBg,
                            selectorColor = BubbleRed,
                            periodSelectorSelectedContainerColor = BubbleRed,
                            periodSelectorSelectedContentColor = Color.White
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pickedTime = AgendaTime(timePickerState.hour, timePickerState.minute)
                        confirmPastDate = false
                        showTimePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BubbleRed, contentColor = Color.White)
                ) { Text("Confirmar") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showTimePicker = false }) { Text("Cancelar", color = colors.inkPrimary) }
            }
        )
    }
}

@Composable
private fun DateTimePickerRow(dateLabel: String, timeLabel: String, onPickDate: () -> Unit, onPickTime: () -> Unit) {
    val colors = MementoColors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.grayTint,
            border = BorderStroke(1.dp, colors.divider),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().clip(RoundedCornerShape(12.dp)).clickable(onClick = onPickDate)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Fecha", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                Text(dateLabel, style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.grayTint,
            border = BorderStroke(1.dp, colors.divider),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().clip(RoundedCornerShape(12.dp)).clickable(onClick = onPickTime)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Hora (Lima)", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                Text(timeLabel, style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
            }
        }
    }
}

@Composable
private fun TimePickerTile(label: String, value: String, onClick: () -> Unit) {
    val colors = MementoColors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.grayTint,
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.muted)
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
        }
    }
}

@Composable
private fun OptionalDateRangeRow(startDate: AgendaDate?, endDate: AgendaDate?, onPickStart: () -> Unit, onPickEnd: () -> Unit) {
    val colors = MementoColors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onPickStart, modifier = Modifier.weight(1f)) {
            Text(startDate?.let { "Inicio: ${DateTimeUtils.formatDateDdMmYyyy(it)}" } ?: "Inicio (opcional)", color = colors.inkPrimary, maxLines = 1)
        }
        OutlinedButton(onClick = onPickEnd, modifier = Modifier.weight(1f)) {
            Text(endDate?.let { "Fin: ${DateTimeUtils.formatDateDdMmYyyy(it)}" } ?: "Fin (opcional)", color = colors.inkPrimary, maxLines = 1)
        }
    }
}

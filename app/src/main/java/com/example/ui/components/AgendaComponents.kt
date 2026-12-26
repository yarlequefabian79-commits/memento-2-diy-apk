package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.alarm.MementoSoundPlayer
import com.example.data.model.AgendaCategory
import com.example.data.model.AgendaItemEntity
import com.example.data.model.AlertMode
import com.example.data.model.RepeatRule
import com.example.ui.state.EventEditorState
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BubbleRed
import com.example.ui.theme.DoneEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MementoColors
import com.example.ui.theme.RedBright
import com.example.ui.theme.RedDeep
import com.example.ui.theme.RedPrimary
import com.example.util.AgendaDate
import com.example.util.AgendaTime
import com.example.util.DateTimeUtils
import java.util.Calendar
import java.util.TimeZone

data class AlarmSoundOption(
    val title: String,
    val uriString: String
)

fun categoryAccentColor(category: AgendaCategory): Color = when (category) {
    AgendaCategory.PERSONAL -> RedPrimary
    AgendaCategory.TRABAJO -> RedBright
    AgendaCategory.SALUD -> DoneEmerald
    AgendaCategory.ESTUDIO -> AmberAccent
    AgendaCategory.URGENTE -> RedDeep
}

@Composable
fun AgendaItemCard(
    item: AgendaItemEntity,
    showDateBadge: Boolean,
    showAlarmSwitch: Boolean,
    showCompletionCheck: Boolean = !showAlarmSwitch,
    onToggleComplete: () -> Unit,
    onToggleAlarmActive: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    val accent = categoryAccentColor(item.category)
    val containerColor = if (item.isCompleted) {
        colors.cardSoft
    } else {
        colors.cardGlass
    }
    val formattedTime = remember(item.triggerAtMillis) {
        DateTimeUtils.formatTime(item.triggerAtMillis)
    }
    val formattedDate = remember(item.triggerAtMillis, showDateBadge) {
        if (showDateBadge) {
            DateTimeUtils.formatDateDdMmYyyy(AgendaDate.fromMillis(item.triggerAtMillis))
        } else {
            ""
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("agenda_item_card_${item.id}"),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        tonalElevation = if (item.isCompleted) 0.dp else 1.dp,
        shadowElevation = if (colors.isDark || item.isCompleted) 0.dp else 2.dp,
        border = BorderStroke(
            width = 1.dp,
            color = colors.cardBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (item.isCompleted) MaterialTheme.colorScheme.outline else accent)
            )

            Spacer(modifier = Modifier.width(12.dp))

            if (showCompletionCheck) {
                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("complete_toggle_${item.id}")
                ) {
                    Icon(
                        imageVector = if (item.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                        contentDescription = if (item.isCompleted) "Marcar como pendiente" else "Marcar como completado",
                        tint = if (item.isCompleted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (item.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )

                    if (showDateBadge) {
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        color = if (item.alertMode == AlertMode.ALARM) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (item.alertMode == AlertMode.ALARM) {
                                    Icons.Filled.AccessAlarm
                                } else {
                                    Icons.Filled.NotificationsActive
                                },
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = if (item.alertMode == AlertMode.ALARM) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = item.alertMode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.alertMode == AlertMode.ALARM) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (item.isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.notes.isNotBlank() ||
                    item.repeatRule != RepeatRule.NONE ||
                    item.leadMinutes > 0 ||
                    (item.alertMode == AlertMode.ALARM && item.soundTitle.isNotBlank())
                ) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val metaParts = buildList {
                        if (item.alertMode == AlertMode.ALARM && item.soundTitle.isNotBlank()) {
                            add("Sonido: ${item.soundTitle}")
                        }
                        if (item.notes.isNotBlank()) add(item.notes)
                        if (item.repeatRule != RepeatRule.NONE) add(item.repeatRule.label)
                        if (item.leadMinutes > 0) add("${item.leadMinutes} min antes")
                    }
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (showAlarmSwitch && !item.isCompleted) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Switch(
                        checked = item.isAlarmActive,
                        onCheckedChange = { onToggleAlarmActive() },
                        modifier = Modifier.testTag("alarm_toggle_${item.id}")
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_item_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_item_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventEditorBottomSheet(
    state: EventEditorState,
    onUpdate: ((EventEditorState) -> EventEditorState) -> Unit,
    onSave: () -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showSoundPicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        state.editingItemId > 0L && state.alertMode == AlertMode.ALARM -> "Editar alarma"
                        state.editingItemId > 0L -> "Editar compromiso"
                        state.alertMode == AlertMode.ALARM -> "Nueva alarma"
                        else -> "Nuevo recordatorio"
                    },
                    style = MaterialTheme.typography.headlineSmall
                )
                if (state.editingItemId > 0L) {
                    IconButton(
                        onClick = { onDelete(state.editingItemId) },
                        modifier = Modifier.testTag("sheet_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.title,
                onValueChange = { value -> onUpdate { it.copy(title = value) } },
                label = {
                    Text(
                        if (state.alertMode == AlertMode.ALARM) "NOMBRE DE LA ALARMA"
                        else "¿Qué quieres recordar?"
                    )
                },
                placeholder = {
                    Text(
                        if (state.alertMode == AlertMode.ALARM) "Entrenar, estudiar, salir..."
                        else "Ej. Cita médica, pagar renta, reunión"
                    )
                },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_title_input")
            )

            OutlinedTextField(
                value = state.notes,
                onValueChange = { value -> onUpdate { it.copy(notes = value) } },
                label = { Text("Notas (opcional)") },
                placeholder = { Text("Detalles, dirección o enlace") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_notes_input")
            )

            // Date & Time Pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showDatePicker = true }
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline,
                            MaterialTheme.shapes.small
                        )
                        .testTag("pick_date_button"),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = "Elegir fecha",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Fecha",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = DateTimeUtils.formatDateDdMmYyyy(state.date),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showTimePicker = true }
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline,
                            MaterialTheme.shapes.small
                        )
                        .testTag("pick_time_button"),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = "Elegir hora",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Hora (Lima)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = state.time.format12h(),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                )
                            )
                        }
                    }
                }
            }

            // Alert Mode Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Tipo de aviso",
                    style = MaterialTheme.typography.labelLarge
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AlertMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = state.alertMode == mode,
                            onClick = { onUpdate { it.copy(alertMode = mode) } },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = AlertMode.entries.size
                            ),
                            icon = {
                                Icon(
                                    imageVector = if (mode == AlertMode.ALARM) {
                                        Icons.Filled.AccessAlarm
                                    } else {
                                        Icons.Filled.NotificationsActive
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("alert_mode_${mode.name.lowercase()}")
                        ) {
                            Text(mode.label)
                        }
                    }
                }
            }

            if (state.alertMode == AlertMode.ALARM) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Sonido de alarma",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { showSoundPicker = true }
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline,
                                MaterialTheme.shapes.small
                            )
                            .testTag("pick_alarm_sound_button"),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = "Elegir sonido de alarma",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.soundTitle.ifBlank { "Pulso Memento" },
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Toca para cambiar el tono",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Lead time
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Anticipación",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val options = listOf(0 to "A la hora", 10 to "10 min antes", 30 to "30 min antes", 60 to "1 h antes")
                    options.forEach { (mins, label) ->
                        FilterChip(
                            selected = state.leadMinutes == mins,
                            onClick = { onUpdate { it.copy(leadMinutes = mins) } },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Repeat Rule Card with 7 circular day chips (D L M X J V S)
            run {
                val colors = MementoColors
                val dayLabels = remember { listOf("D", "L", "M", "X", "J", "V", "S") }
                var selectedDays by remember(state.repeatRule) {
                    mutableStateOf(
                        when (state.repeatRule) {
                            RepeatRule.DAILY -> setOf(0, 1, 2, 3, 4, 5, 6)
                            RepeatRule.WEEKLY -> setOf(1, 2, 3, 4, 5)
                            RepeatRule.NONE, RepeatRule.MONTHLY -> emptySet()
                        }
                    )
                }
                val repeatSummary = when {
                    selectedDays.size == 7 -> "Todos los días"
                    selectedDays.isEmpty() -> state.repeatRule.label
                    selectedDays == setOf(1, 2, 3, 4, 5) -> "Lun a Vie"
                    selectedDays == setOf(0, 6) -> "Fines de semana"
                    else -> selectedDays.sorted().joinToString(" · ") { dayLabels[it] }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardSoft,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Repeat,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = colors.muted
                                )
                                Text(
                                    text = "Repetir",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.inkPrimary
                                )
                            }
                            Text(
                                text = repeatSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            dayLabels.forEachIndexed { idx, letter ->
                                val active = idx in selectedDays
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            val next = if (active) selectedDays - idx else selectedDays + idx
                                            selectedDays = next
                                            val mapped = when {
                                                next.size == 7 -> RepeatRule.DAILY
                                                next.isNotEmpty() -> RepeatRule.WEEKLY
                                                else -> RepeatRule.NONE
                                            }
                                            onUpdate { it.copy(repeatRule = mapped) }
                                        }
                                        .testTag("repeat_day_chip_$idx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (active) BubbleRed else colors.cardGlass,
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) BubbleRed else colors.cardBorder
                                        ),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = letter,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = if (active) Color.White else colors.muted
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            RepeatRule.entries.forEach { rule ->
                                FilterChip(
                                    selected = state.repeatRule == rule,
                                    onClick = { onUpdate { it.copy(repeatRule = rule) } },
                                    label = { Text(rule.label) }
                                )
                            }
                        }
                    }
                }
            }

            // Category
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Categoría",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AgendaCategory.entries.forEach { cat ->
                        val accent = categoryAccentColor(cat)
                        FilterChip(
                            selected = state.category == cat,
                            onClick = { onUpdate { it.copy(category = cat) } },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                            },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors()
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("event_editor_cancel_btn")
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .weight(1.5f)
                        .testTag("save_event_button")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }

    if (showDatePicker) {
        val colors = MementoColors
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
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Confirmar", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDatePicker = false },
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
        ) {
            DatePicker(state = datePickerState, colors = pickerColors)
        }
    }

    if (showTimePicker) {
        val colors = MementoColors
        var tempTime by remember(state.time) { mutableStateOf(state.time) }
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = colors.datePickerSurface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Selecciona la hora", color = colors.inkPrimary) },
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

    if (showSoundPicker) {
        AlarmSoundPickerDialog(
            title = "Elige el sonido de la alarma",
            subtitle = "Escucha una vista previa antes de guardarlo.",
            initialSoundUri = state.soundUri,
            onConfirm = { uri, label ->
                onUpdate { it.copy(soundUri = uri, soundTitle = label) }
                showSoundPicker = false
            },
            onDismiss = { showSoundPicker = false }
        )
    }
}

@Composable
fun AlarmSoundPickerDialog(
    title: String,
    subtitle: String,
    initialSoundUri: String,
    onConfirm: (uri: String, title: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val options = remember(context) { loadAlarmSoundOptions(context) }
    var selectedOption by remember(options, initialSoundUri) {
        mutableStateOf(
            options.firstOrNull { it.uriString == initialSoundUri }
                ?: options.first()
        )
    }
    var playbackWarning by remember { mutableStateOf<String?>(null) }
    var nowPlayingTitle by remember { mutableStateOf<String?>(null) }

    val stopPreview = remember {
        {
            MementoSoundPlayer.stop()
            nowPlayingTitle = null
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopPreview() }
    }

    val colors = MementoColors
    AlertDialog(
        onDismissRequest = {
            stopPreview()
            onDismiss()
        },
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = colors.redBright,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.inkPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(
                        items = options,
                        key = { "${it.uriString}_${it.title}" }
                    ) { option ->
                        val isSelected = selectedOption.uriString == option.uriString &&
                            selectedOption.title == option.title
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedOption = option
                                    val result = MementoSoundPlayer.playAlarm(
                                        context = context,
                                        soundUriString = option.uriString,
                                        looping = false,
                                        maxDurationMs = 8_000L,
                                        isPreview = true
                                    )
                                    nowPlayingTitle = if (result.started) option.title else null
                                    playbackWarning = result.warningMessage
                                }
                                .testTag("alarm_sound_option_${option.title.lowercase().replace(' ', '_')}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) colors.redTint else colors.grayTint,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) colors.redBorder else colors.divider
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Escuchar ${option.title}",
                                    tint = if (nowPlayingTitle == option.title) colors.amberAccent
                                        else if (isSelected) colors.redBright else colors.muted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = option.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) colors.inkPrimary else colors.muted,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Seleccionado",
                                        tint = colors.redBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                if (nowPlayingTitle != null && playbackWarning == null) {
                    Surface(
                        color = colors.redTint,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.redBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alarm_sound_playing_banner")
                    ) {
                        Text(
                            text = "Reproduciendo: $nowPlayingTitle",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
                playbackWarning?.let { warning ->
                    Surface(
                        color = colors.amberTint,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.amberBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alarm_sound_warning_banner")
                    ) {
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    stopPreview()
                    onConfirm(selectedOption.uriString, selectedOption.title)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RedPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("alarm_sound_confirm_btn")
            ) {
                Text("Usar sonido")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    stopPreview()
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

private fun loadAlarmSoundOptions(context: android.content.Context): List<AlarmSoundOption> {
    val pkg = context.packageName
    return listOf(
        "Pulso Memento" to R.raw.alarm_pulso_memento,
        "Amanecer Cristal" to R.raw.alarm_amanecer_cristal,
        "Alerta Radar" to R.raw.alarm_alerta_radar,
        "Campana Zen" to R.raw.alarm_campana_zen
    ).map { (title, resId) ->
        AlarmSoundOption(
            title = title,
            uriString = "android.resource://$pkg/$resId"
        )
    }
}

@Composable
fun FocusedAlarmAlertDialog(
    item: AgendaItemEntity,
    onSnooze: () -> Unit,
    onComplete: () -> Unit,
    onDismiss: () -> Unit,
    isPreview: Boolean = false
) {
    val context = LocalContext.current
    val isAlarm = item.alertMode == AlertMode.ALARM
    val dialogBlack = Color(0xFF0D0D10)
    val accentRed = Color(0xFFEF233C)
    val lightRedText = Color(0xFFFF4D5E)
    var audioWarning by remember { mutableStateOf<String?>(null) }

    DisposableEffect(item.id, item.alertMode, item.soundUri, isPreview) {
        val result = if (isAlarm) {
            MementoSoundPlayer.playAlarm(
                context = context,
                soundUriString = item.soundUri,
                looping = true,
                maxDurationMs = 60_000L,
                isPreview = isPreview
            )
        } else {
            MementoSoundPlayer.playNotification(context)
        }
        audioWarning = result.warningMessage
        onDispose { MementoSoundPlayer.stop() }
    }

    AlertDialog(
        onDismissRequest = {
            MementoSoundPlayer.stop()
            onDismiss()
        },
        containerColor = dialogBlack,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.border(
            width = 1.5.dp,
            color = accentRed,
            shape = RoundedCornerShape(22.dp)
        ),
        icon = {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(accentRed.copy(alpha = 0.18f))
                    .border(1.2.dp, accentRed.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isAlarm) {
                        Icons.Filled.AccessAlarm
                    } else {
                        Icons.Filled.NotificationsActive
                    },
                    contentDescription = null,
                    tint = accentRed,
                    modifier = Modifier.size(30.dp)
                )
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (isAlarm) "MEMENTO · ALARMA" else "MEMENTO · RECORDATORIO",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    ),
                    color = lightRedText
                )
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = accentRed.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accentRed.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = DateTimeUtils.formatDateTime(item.triggerAtMillis),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = lightRedText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                if (item.notes.isNotBlank()) {
                    Text(
                        text = item.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD0D0DA),
                        textAlign = TextAlign.Center
                    )
                }
                audioWarning?.let { warning ->
                    Surface(
                        color = Color(0x33F59E0B),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0x99F59E0B))
                    ) {
                        Text(
                            text = warning,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFDE68A),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    MementoSoundPlayer.stop()
                    onComplete()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("focused_alarm_confirm_btn")
            ) {
                Text(
                    text = if (isAlarm) {
                        stringResource(R.string.action_dismiss_alarm)
                    } else {
                        stringResource(R.string.action_complete)
                    },
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    MementoSoundPlayer.stop()
                    onSnooze()
                },
                border = BorderStroke(1.dp, Color(0xFF52525B)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_snooze_10),
                    color = Color.White
                )
            }
        }
    )
}

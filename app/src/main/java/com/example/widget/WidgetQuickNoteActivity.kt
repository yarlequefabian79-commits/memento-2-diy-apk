package com.example.widget

import android.app.TimePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.AlarmScheduler
import com.example.data.local.AuraDatabase
import com.example.data.model.ChecklistMode
import com.example.data.model.ChecklistTaskEntity
import com.example.ui.theme.AuraAgendaTheme
import com.example.ui.theme.ModeCreativeBlue
import com.example.ui.theme.ModeHardcoreRed
import com.example.ui.theme.ModeSurvivalGreen
import com.example.ui.theme.MutedGray
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.ThemeMode
import com.example.util.AgendaDate
import com.example.util.AgendaTime
import com.example.util.DateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Lightweight translucent dialog launched directly from the home-screen widget so users can
 * add/manage multiple notes or quickly create a task without launching the main Memento app.
 */
class WidgetQuickNoteActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val mode = intent.getStringExtra(EXTRA_DIALOG_MODE) ?: MODE_NOTES
        val entityId = intent.getLongExtra(EXTRA_ENTITY_ID, -1L)
        val isAgendaItem = intent.getBooleanExtra(EXTRA_IS_AGENDA_ITEM, false)
        val dateMillis = intent.getLongExtra(
            EXTRA_TARGET_DATE_MILLIS,
            AgendaDate.today().toMillis(9, 0)
        )
        val targetDate = AgendaDate.fromMillis(dateMillis)

        setContent {
            AuraAgendaTheme(themeMode = ThemeMode.DARK) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { finish() }
                        .padding(horizontal = 20.dp, vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {},
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xF51A0D12),
                        border = BorderStroke(1.dp, Color(0x40FFFFFF))
                    ) {
                        if (mode == MODE_NEW_TASK || entityId <= 0L) {
                            WidgetQuickNewTaskContent(
                                targetDate = targetDate,
                                onDismiss = { finish() },
                                onSaved = {
                                    MementoCalendarWidgetProvider.refreshAll(applicationContext)
                                    finish()
                                }
                            )
                        } else {
                            WidgetQuickNotesContent(
                                entityId = entityId,
                                isAgendaItem = isAgendaItem,
                                onDismiss = { finish() },
                                onSaved = {
                                    MementoCalendarWidgetProvider.refreshAll(applicationContext)
                                    finish()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_DIALOG_MODE = "com.example.widget.EXTRA_DIALOG_MODE"
        const val EXTRA_ENTITY_ID = "com.example.widget.EXTRA_ENTITY_ID"
        const val EXTRA_IS_AGENDA_ITEM = "com.example.widget.EXTRA_IS_AGENDA_ITEM"
        const val EXTRA_TARGET_DATE_MILLIS = "com.example.widget.EXTRA_TARGET_DATE_MILLIS"

        const val MODE_NOTES = "notes"
        const val MODE_NEW_TASK = "new_task"

        internal fun splitNotes(raw: String): List<String> =
            raw.lines()
                .map { it.trim().removePrefix("•").trim() }
                .filter { it.isNotEmpty() }

        internal fun joinNotes(notes: List<String>): String =
            notes.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(separator = "\n")
    }
}

@Composable
private fun WidgetQuickNotesContent(
    entityId: Long,
    isAgendaItem: Boolean,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var accentColor by remember { mutableStateOf(RedPrimary) }
    var draftNote by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    val notes = remember { mutableStateListOf<String>() }

    LaunchedEffect(entityId, isAgendaItem) {
        val db = AuraDatabase.getInstance(context.applicationContext)
        withContext(Dispatchers.IO) {
            if (isAgendaItem) {
                val item = db.agendaDao().getItemById(entityId)
                if (item != null) {
                    val dateLabel = DateTimeUtils.formatDateTime(item.triggerAtMillis)
                    val parsed = WidgetQuickNoteActivity.splitNotes(item.notes)
                    withContext(Dispatchers.Main) {
                        title = item.title.ifBlank { "Aviso" }
                        subtitle = "Aviso · $dateLabel"
                        accentColor = Color(0xFFF59E0B)
                        notes.clear()
                        notes.addAll(parsed)
                        loaded = true
                    }
                }
            } else {
                val task = db.checklistDao().getTaskById(entityId)
                if (task != null) {
                    val dateLabel = task.dueAtMillis?.let { DateTimeUtils.formatDateTime(it) } ?: "Sin fecha"
                    val parsed = WidgetQuickNoteActivity.splitNotes(task.note)
                    withContext(Dispatchers.Main) {
                        title = task.title.ifBlank { "Tarea" }
                        subtitle = "${task.mode.label} · $dateLabel"
                        accentColor = modeAccentColor(task.mode)
                        notes.clear()
                        notes.addAll(parsed)
                        loaded = true
                    }
                }
            }
        }
    }

    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scroll)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(accentColor, RoundedCornerShape(5.dp))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (loaded) title else "Cargando notas...",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedGray
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("widget_note_close_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Cerrar",
                    tint = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Notas (${notes.size})",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = accentColor
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (notes.isEmpty()) {
            Text(
                text = "Aún no tienes notas. Agrega todas las que necesites abajo.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedGray,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        } else {
            Column(
                modifier = Modifier.heightIn(max = 200.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                notes.forEachIndexed { index, noteText ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x26FFFFFF),
                        border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "• $noteText",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { notes.removeAt(index) },
                                modifier = Modifier.testTag("widget_note_delete_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Eliminar nota",
                                    tint = MutedGray,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draftNote,
                onValueChange = { draftNote = it },
                placeholder = { Text("Escribe una nota...", color = MutedGray) },
                singleLine = false,
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = Color(0x40FFFFFF),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = accentColor
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("widget_note_input")
            )
            OutlinedButton(
                onClick = {
                    val clean = draftNote.trim()
                    if (clean.isNotEmpty()) {
                        notes.add(clean)
                        draftNote = ""
                    }
                },
                border = BorderStroke(1.dp, accentColor),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("widget_note_add_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Agregar nota",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = MutedGray)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    val pending = draftNote.trim()
                    if (pending.isNotEmpty()) {
                        notes.add(pending)
                        draftNote = ""
                    }
                    val joined = WidgetQuickNoteActivity.joinNotes(notes)
                    scope.launch(Dispatchers.IO) {
                        val db = AuraDatabase.getInstance(context.applicationContext)
                        if (isAgendaItem) {
                            val current = db.agendaDao().getItemById(entityId)
                            if (current != null) {
                                db.agendaDao().updateItem(current.copy(notes = joined))
                            }
                        } else {
                            val current = db.checklistDao().getTaskById(entityId)
                            if (current != null) {
                                db.checklistDao().updateTask(current.copy(note = joined))
                            }
                        }
                        withContext(Dispatchers.Main) { onSaved() }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("widget_note_save_btn")
            ) {
                Text("Guardar", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WidgetQuickNewTaskContent(
    targetDate: AgendaDate,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(ChecklistMode.CREATIVE) }
    var selectedTime by remember { mutableStateOf(AgendaTime(9, 0)) }
    var draftNote by remember { mutableStateOf("") }
    val notes = remember { mutableStateListOf<String>() }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val accentColor = modeAccentColor(selectedMode)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Nueva tarea rápida",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = DateTimeUtils.formatShortDate(targetDate),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Cerrar",
                    tint = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = title,
            onValueChange = {
                title = it
                errorMsg = null
            },
            label = { Text("Título de la tarea") },
            singleLine = true,
            isError = errorMsg != null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentColor,
                unfocusedBorderColor = Color(0x40FFFFFF),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedLabelColor = accentColor,
                unfocusedLabelColor = MutedGray,
                cursorColor = accentColor
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("widget_quick_title_input")
        )
        if (errorMsg != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorMsg ?: "",
                color = Color(0xFFFF7A8A),
                fontSize = 11.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChecklistMode.entries.forEach { mode ->
                val modeColor = modeAccentColor(mode)
                val active = selectedMode == mode
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) modeColor else Color(0x22FFFFFF),
                    border = BorderStroke(1.dp, if (active) Color.White else modeColor.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { selectedMode = mode }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = mode.label,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = {
                TimePickerDialog(
                    context,
                    { _, h, m -> selectedTime = AgendaTime(h, m) },
                    selectedTime.hour,
                    selectedTime.minute,
                    false
                ).show()
            },
            border = BorderStroke(1.dp, Color(0x45FFFFFF)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = "Elegir hora",
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Hora: ${selectedTime.format12h()}", color = Color.White)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Notas (${notes.size})",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = accentColor
        )
        Spacer(modifier = Modifier.height(6.dp))

        notes.forEachIndexed { idx, line ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "• $line",
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { notes.removeAt(idx) }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Eliminar nota",
                        tint = MutedGray,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draftNote,
                onValueChange = { draftNote = it },
                placeholder = { Text("Agregar nota...", color = MutedGray) },
                singleLine = false,
                maxLines = 2,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = Color(0x40FFFFFF),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = accentColor
                ),
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    val clean = draftNote.trim()
                    if (clean.isNotEmpty()) {
                        notes.add(clean)
                        draftNote = ""
                    }
                },
                border = BorderStroke(1.dp, accentColor),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Agregar nota",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = MutedGray)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) {
                        errorMsg = "Escribe un título"
                        return@Button
                    }
                    val pending = draftNote.trim()
                    if (pending.isNotEmpty()) {
                        notes.add(pending)
                        draftNote = ""
                    }
                    val joinedNotes = WidgetQuickNoteActivity.joinNotes(notes)
                    val dueMillis = targetDate.toMillis(selectedTime.hour, selectedTime.minute)
                    scope.launch(Dispatchers.IO) {
                        val db = AuraDatabase.getInstance(context.applicationContext)
                        val entity = ChecklistTaskEntity(
                            title = cleanTitle,
                            note = joinedNotes,
                            mode = selectedMode,
                            dueAtMillis = dueMillis
                        )
                        val newId = db.checklistDao().insertTask(entity)
                        AlarmScheduler(context.applicationContext).scheduleChecklistTask(
                            entity.copy(id = newId),
                            triggerImmediateIfUnder4Hours = true
                        )
                        withContext(Dispatchers.Main) { onSaved() }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("widget_quick_save_btn")
            ) {
                Text("Guardar", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun modeAccentColor(mode: ChecklistMode): Color = when (mode) {
    ChecklistMode.CREATIVE -> ModeCreativeBlue
    ChecklistMode.SURVIVAL -> ModeSurvivalGreen
    ChecklistMode.HARDCORE -> ModeHardcoreRed
}

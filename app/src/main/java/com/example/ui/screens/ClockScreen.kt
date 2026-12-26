package com.example.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AgendaItemEntity
import com.example.data.model.AlertMode
import com.example.ui.components.AgendaItemCard
import com.example.ui.state.AgendaUiState
import com.example.ui.theme.BubbleRed
import com.example.ui.theme.MementoColors
import com.example.ui.theme.RedBorderTranslucent
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.RedTintTranslucent
import com.example.util.DateTimeUtils
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private enum class ClockToolTab(val label: String) {
    ALARMS("Alarmas"),
    TIMER("Temporizador"),
    STOPWATCH("Cronómetro")
}

@Composable
fun ClockScreen(
    uiState: AgendaUiState,
    onCreateAlarm: () -> Unit,
    onEditItem: (AgendaItemEntity) -> Unit,
    onToggleComplete: (AgendaItemEntity) -> Unit,
    onToggleAlarmActive: (AgendaItemEntity) -> Unit,
    onDeleteItem: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    var liveNowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedTool by rememberSaveable { mutableStateOf(ClockToolTab.ALARMS) }

    // Timer state
    var timerDurationSec by rememberSaveable { mutableIntStateOf(25 * 60) }
    var timerRemainingMillis by rememberSaveable { mutableLongStateOf(25 * 60 * 1000L) }
    var timerRunning by rememberSaveable { mutableStateOf(false) }
    var timerEndElapsed by rememberSaveable { mutableLongStateOf(0L) }
    var timerFinished by rememberSaveable { mutableStateOf(false) }

    // Stopwatch state
    var stopwatchRunning by rememberSaveable { mutableStateOf(false) }
    var stopwatchAccumulatedMillis by rememberSaveable { mutableLongStateOf(0L) }
    var stopwatchStartElapsed by rememberSaveable { mutableLongStateOf(0L) }
    var stopwatchDisplayMillis by rememberSaveable { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<Long>() }

    // Live 1-second Peru Lima clock ticker
    LaunchedEffect(Unit) {
        while (isActive) {
            liveNowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // High-accuracy timer/stopwatch ticker
    LaunchedEffect(timerRunning, stopwatchRunning) {
        while (isActive && (timerRunning || stopwatchRunning)) {
            val elapsedNow = SystemClock.elapsedRealtime()
            if (timerRunning) {
                val left = (timerEndElapsed - elapsedNow).coerceAtLeast(0L)
                timerRemainingMillis = left
                if (left == 0L) {
                    timerRunning = false
                    timerFinished = true
                }
            }
            if (stopwatchRunning) {
                stopwatchDisplayMillis = stopwatchAccumulatedMillis + (elapsedNow - stopwatchStartElapsed)
            }
            delay(50L)
        }
    }

    val (clockDigits, period, fullDate) = remember(liveNowMillis) {
        DateTimeUtils.limaClockReadout(liveNowMillis)
    }
    val limaCal = remember(liveNowMillis) { DateTimeUtils.limaCalendar(liveNowMillis) }
    val alarmsList = remember(uiState.allItems) {
        uiState.allItems
            .filter { !it.isCompleted && it.alertMode == AlertMode.ALARM }
            .sortedBy { it.triggerAtMillis }
    }

    val shortDayMonthBadge = remember(limaCal) {
        val monthShort = java.text.SimpleDateFormat("MMM", Locale.forLanguageTag("es-PE"))
            .apply { timeZone = java.util.TimeZone.getTimeZone("America/Lima") }
            .format(limaCal.time)
            .replace(".", "")
            .uppercase()
        "${limaCal.get(Calendar.DAY_OF_MONTH)} $monthShort"
    }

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
                .testTag("clock_list"),
            contentPadding = PaddingValues(top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Editorial Serif Greeting Header + Amber Date Badge
            item(key = "clock_editorial_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DateTimeUtils.greetingForCurrentHour().uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 2.sp
                            ),
                            color = colors.muted
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = uiState.userName.ifBlank { "Memento" },
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.inkPrimary
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.amberTint,
                        border = BorderStroke(1.dp, colors.amberBorder)
                    ) {
                        Text(
                            text = shortDayMonthBadge,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp
                            ),
                            color = colors.amberText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            // Main Clock Face Card (Analog + Digital Peru Time)
            item(key = "clock_face_card") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clock_face_card"),
                    shape = RoundedCornerShape(26.dp),
                    color = colors.cardGlass,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    shadowElevation = if (colors.isDark) 0.dp else 4.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.amberTint,
                            border = BorderStroke(1.dp, colors.amberBorder)
                        ) {
                            Text(
                                text = "HORA OFICIAL · LIMA, PERÚ (UTC-5)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.3.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.amberText,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        // Futuristic Minimalist Analog Dial
                        AnalogClockDial(
                            hour24 = limaCal.get(Calendar.HOUR_OF_DAY),
                            minute = limaCal.get(Calendar.MINUTE),
                            second = limaCal.get(Calendar.SECOND),
                            modifier = Modifier.size(164.dp)
                        )

                        // Large Digital Readout
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = clockDigits,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                                    fontSize = 46.sp,
                                    fontWeight = FontWeight.Light,
                                    letterSpacing = 2.sp
                                ),
                                color = colors.inkPrimary,
                                modifier = Modifier.testTag("clock_digital_time")
                            )
                            Text(
                                text = period,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.amberText,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }

                        Text(
                            text = fullDate.replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Unified Segmented Pill Tool Switcher: Alarmas / Temporizador / Cronómetro
            item(key = "clock_tool_tabs") {
                Surface(
                    shape = CircleShape,
                    color = colors.cardGlass,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ClockToolTab.entries.forEach { tab ->
                            val selected = selectedTool == tab
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { selectedTool = tab }
                                    .testTag("clock_tool_${tab.name.lowercase()}"),
                                shape = CircleShape,
                                color = if (selected) {
                                    if (colors.isDark) Color.White.copy(alpha = 0.12f) else colors.cardSoft
                                } else {
                                    Color.Transparent
                                },
                                border = if (selected) BorderStroke(1.dp, colors.cardBorder) else null
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (selected) colors.inkPrimary else colors.muted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (selectedTool) {
                ClockToolTab.ALARMS -> {
                    item(key = "clock_alarms_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Alarmas activas (${alarmsList.count { it.isAlarmActive }})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.inkPrimary
                            )
                            Button(
                                onClick = onCreateAlarm,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BubbleRed,
                                    contentColor = Color.White
                                ),
                                shape = CircleShape,
                                modifier = Modifier.testTag("clock_new_alarm_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Nueva alarma")
                            }
                        }
                    }

                    if (alarmsList.isEmpty()) {
                        item(key = "clock_alarms_empty") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = colors.cardGlass,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                shadowElevation = if (colors.isDark) 0.dp else 3.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(colors.redTint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AccessAlarm,
                                            contentDescription = null,
                                            tint = BubbleRed,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Text(
                                        text = "Sin alarmas programadas",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.inkPrimary
                                    )
                                    Text(
                                        text = "Crea una alarma puntual con hora de Perú para no perder ninguna misión.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.muted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = alarmsList,
                            key = { "clock_alarm_${it.id}" }
                        ) { item ->
                            AgendaItemCard(
                                item = item,
                                showDateBadge = true,
                                showAlarmSwitch = true,
                                showCompletionCheck = false,
                                onToggleComplete = { onToggleComplete(item) },
                                onToggleAlarmActive = { onToggleAlarmActive(item) },
                                onClick = { onEditItem(item) },
                                onDelete = { onDeleteItem(item.id) }
                            )
                        }
                    }
                }

                ClockToolTab.TIMER -> {
                    item(key = "clock_timer_panel") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = colors.cardGlass,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            shadowElevation = if (colors.isDark) 0.dp else 4.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = formatDurationMmSs(timerRemainingMillis),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 44.sp,
                                        fontWeight = FontWeight.Light,
                                        letterSpacing = 2.sp
                                    ),
                                    color = if (timerFinished) colors.redBright else colors.inkPrimary,
                                    modifier = Modifier.testTag("timer_display")
                                )

                                if (timerFinished) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.redTint,
                                        border = BorderStroke(1.dp, colors.redBorder)
                                    ) {
                                        Text(
                                            text = "¡Tiempo completado!",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.redBright,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(1, 5, 15, 25, 45).forEach { mins ->
                                        val selected = !timerRunning && timerDurationSec == mins * 60
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable(enabled = !timerRunning) {
                                                    timerDurationSec = mins * 60
                                                    timerRemainingMillis = mins * 60 * 1000L
                                                    timerFinished = false
                                                },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) colors.amberTint else colors.grayTint,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) colors.amberAccent else colors.divider
                                            )
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${mins}m",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (selected) colors.amberText else colors.muted
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            timerRunning = false
                                            timerFinished = false
                                            timerRemainingMillis = timerDurationSec * 1000L
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = "Reiniciar temporizador",
                                            tint = colors.muted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Reiniciar", color = colors.muted)
                                    }
                                    Button(
                                        onClick = {
                                            if (timerRunning) {
                                                timerRunning = false
                                            } else {
                                                if (timerRemainingMillis <= 0L) {
                                                    timerRemainingMillis = timerDurationSec * 1000L
                                                }
                                                timerFinished = false
                                                timerEndElapsed = SystemClock.elapsedRealtime() + timerRemainingMillis
                                                timerRunning = true
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = RedPrimary,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1.4f)
                                            .testTag("timer_toggle_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (timerRunning) "Pausar" else "Iniciar")
                                    }
                                }
                            }
                        }
                    }
                }

                ClockToolTab.STOPWATCH -> {
                    item(key = "clock_stopwatch_panel") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = colors.cardGlass,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            shadowElevation = if (colors.isDark) 0.dp else 4.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = formatStopwatchMillis(stopwatchDisplayMillis),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 40.sp,
                                        fontWeight = FontWeight.Light,
                                        letterSpacing = 2.sp
                                    ),
                                    color = colors.inkPrimary,
                                    modifier = Modifier.testTag("stopwatch_display")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (stopwatchRunning) {
                                                laps.add(0, stopwatchDisplayMillis)
                                            } else {
                                                stopwatchAccumulatedMillis = 0L
                                                stopwatchDisplayMillis = 0L
                                                laps.clear()
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (stopwatchRunning) Icons.Filled.Flag else Icons.Filled.Refresh,
                                            contentDescription = null,
                                            tint = colors.muted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (stopwatchRunning) "Vuelta" else "Reiniciar", color = colors.muted)
                                    }

                                    Button(
                                        onClick = {
                                            val nowElapsed = SystemClock.elapsedRealtime()
                                            if (stopwatchRunning) {
                                                stopwatchAccumulatedMillis += (nowElapsed - stopwatchStartElapsed)
                                                stopwatchDisplayMillis = stopwatchAccumulatedMillis
                                                stopwatchRunning = false
                                            } else {
                                                stopwatchStartElapsed = nowElapsed
                                                stopwatchRunning = true
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.redPrimary,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1.4f)
                                            .testTag("stopwatch_toggle_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (stopwatchRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (stopwatchRunning) "Pausar" else "Iniciar")
                                    }
                                }

                                if (laps.isNotEmpty()) {
                                    HorizontalDivider(thickness = 1.dp, color = colors.divider)
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        laps.take(5).forEachIndexed { idx, lapMillis ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Vuelta ${laps.size - idx}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.muted
                                                )
                                                Text(
                                                    text = formatStopwatchMillis(lapMillis),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.amberText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalogClockDial(
    hour24: Int,
    minute: Int,
    second: Int,
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Outer ring + subtle crimson inner ring
        drawCircle(
            color = colors.dialOuterRing,
            radius = radius - 2.dp.toPx(),
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(
            color = colors.dialInnerRing,
            radius = radius - 10.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )

        // 12 hour tick marks
        for (i in 0 until 12) {
            val angleRad = Math.toRadians((i * 30 - 90).toDouble())
            val outer = radius - 12.dp.toPx()
            val inner = if (i % 3 == 0) radius - 22.dp.toPx() else radius - 17.dp.toPx()
            drawLine(
                color = if (i % 3 == 0) colors.amberAccent else colors.dialMinorTick,
                start = Offset(
                    x = center.x + (cos(angleRad) * inner).toFloat(),
                    y = center.y + (sin(angleRad) * inner).toFloat()
                ),
                end = Offset(
                    x = center.x + (cos(angleRad) * outer).toFloat(),
                    y = center.y + (sin(angleRad) * outer).toFloat()
                ),
                strokeWidth = if (i % 3 == 0) 2.2.dp.toPx() else 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        val hourAngle = Math.toRadians((((hour24 % 12) + minute / 60f) * 30f - 90f).toDouble())
        val minuteAngle = Math.toRadians(((minute + second / 60f) * 6f - 90f).toDouble())
        val secondAngle = Math.toRadians((second * 6f - 90f).toDouble())

        // Hour hand
        drawLine(
            color = colors.inkPrimary,
            start = center,
            end = Offset(
                x = center.x + (cos(hourAngle) * (radius * 0.45f)).toFloat(),
                y = center.y + (sin(hourAngle) * (radius * 0.45f)).toFloat()
            ),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Minute hand
        drawLine(
            color = colors.dialMinuteHand,
            start = center,
            end = Offset(
                x = center.x + (cos(minuteAngle) * (radius * 0.66f)).toFloat(),
                y = center.y + (sin(minuteAngle) * (radius * 0.66f)).toFloat()
            ),
            strokeWidth = 2.8.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Second hand (crimson red)
        drawLine(
            color = colors.redPrimary,
            start = center,
            end = Offset(
                x = center.x + (cos(secondAngle) * (radius * 0.74f)).toFloat(),
                y = center.y + (sin(secondAngle) * (radius * 0.74f)).toFloat()
            ),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )

        drawCircle(
            color = colors.amberAccent,
            radius = 4.dp.toPx(),
            center = center
        )
    }
}

private fun formatDurationMmSs(millis: Long): String {
    val totalSec = ((millis + 999L) / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

private fun formatStopwatchMillis(millis: Long): String {
    val totalCentis = (millis / 10L).coerceAtLeast(0L)
    val centis = totalCentis % 100L
    val totalSec = totalCentis / 100L
    val secs = totalSec % 60L
    val mins = (totalSec / 60L) % 60L
    val hours = totalSec / 3600L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d.%02d", hours, mins, secs, centis)
    } else {
        String.format(Locale.US, "%02d:%02d.%02d", mins, secs, centis)
    }
}

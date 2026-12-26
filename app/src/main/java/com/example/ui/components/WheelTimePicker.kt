package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MementoColors
import com.example.util.AgendaTime
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

private val WheelRowHeight = 48.dp
private const val HOUR_LOOP_COUNT = 12 * 100
private const val MINUTE_LOOP_COUNT = 60 * 60

/**
 * Clean 3-row vertical snapping wheel time picker inspired by modern alarm drum pickers.
 * Shows the previous value softly above, the bold active value centered, and the next value below,
 * with smooth top/bottom fades, circular Hour/Minute drums, and an AM/PM wheel matching Memento's
 * 12-hour America/Lima format.
 */
@Composable
fun WheelTimePicker(
    initialTime: AgendaTime,
    onTimeChanged: (AgendaTime) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    val reducedMotion = LocalReducedMotion.current
    val scope = rememberCoroutineScope()

    val initialIsPm = initialTime.hour >= 12
    val initialHour12 = when (val h = initialTime.hour % 12) {
        0 -> 12
        else -> h
    }
    val initialHourIndex = remember(initialTime.hour) {
        val centerBase = (HOUR_LOOP_COUNT / 2) - ((HOUR_LOOP_COUNT / 2) % 12)
        centerBase + (initialHour12 - 1)
    }
    val initialMinuteIndex = remember(initialTime.minute) {
        val centerBase = (MINUTE_LOOP_COUNT / 2) - ((MINUTE_LOOP_COUNT / 2) % 60)
        centerBase + initialTime.minute.coerceIn(0, 59)
    }
    val initialPeriodIndex = if (initialIsPm) 1 else 0

    val hourState = rememberLazyListState(initialFirstVisibleItemIndex = initialHourIndex)
    val minuteState = rememberLazyListState(initialFirstVisibleItemIndex = initialMinuteIndex)
    val periodState = rememberLazyListState(initialFirstVisibleItemIndex = initialPeriodIndex)

    val hourSnap = rememberSnapFlingBehavior(lazyListState = hourState)
    val minuteSnap = rememberSnapFlingBehavior(lazyListState = minuteState)
    val periodSnap = rememberSnapFlingBehavior(lazyListState = periodState)

    val selectedHourIndex by remember {
        derivedStateOf {
            val layoutInfo = hourState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo
                .minByOrNull { abs((it.offset + it.size / 2) - viewportCenter) }
                ?.index ?: hourState.firstVisibleItemIndex
        }
    }
    val selectedMinuteIndex by remember {
        derivedStateOf {
            val layoutInfo = minuteState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo
                .minByOrNull { abs((it.offset + it.size / 2) - viewportCenter) }
                ?.index ?: minuteState.firstVisibleItemIndex
        }
    }
    val selectedPeriodIndex by remember {
        derivedStateOf {
            val layoutInfo = periodState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo
                .minByOrNull { abs((it.offset + it.size / 2) - viewportCenter) }
                ?.index ?: periodState.firstVisibleItemIndex
        }
    }

    val currentTime by remember {
        derivedStateOf {
            val hour12 = (selectedHourIndex % 12) + 1
            val minute = selectedMinuteIndex % 60
            val isPm = selectedPeriodIndex == 1
            val hour24 = when {
                !isPm && hour12 == 12 -> 0
                isPm && hour12 != 12 -> hour12 + 12
                else -> hour12
            }
            AgendaTime(hour = hour24, minute = minute)
        }
    }

    LaunchedEffect(currentTime) {
        onTimeChanged(currentTime)
    }

    val cardColor = colors.cardSoft
    val centerBandColor = if (colors.isDark) {
        colors.redPrimary.copy(alpha = 0.14f)
    } else {
        colors.inkPrimary.copy(alpha = 0.06f)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardColor,
        border = BorderStroke(1.dp, colors.cardBorder),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("wheel_time_picker")
            .semantics { contentDescription = "Selector de hora ${currentTime.format12h()}" }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(WheelRowHeight * 3)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            // Subtle center highlight band behind the selected row
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WheelRowHeight)
                    .background(centerBandColor, RoundedCornerShape(14.dp))
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Hours drum (01..12)
                WheelColumn(
                    itemCount = HOUR_LOOP_COUNT,
                    state = hourState,
                    flingBehavior = hourSnap,
                    selectedIndex = selectedHourIndex,
                    labelForIndex = { idx ->
                        val h = (idx % 12) + 1
                        String.format(Locale.US, "%02d", h)
                    },
                    itemTestTagPrefix = "wheel_hour_item_",
                    onItemTap = { idx ->
                        scope.launch {
                            if (reducedMotion) hourState.scrollToItem(idx) else hourState.animateScrollToItem(idx)
                        }
                    },
                    modifier = Modifier
                        .width(72.dp)
                        .testTag("wheel_hour_column")
                )

                Text(
                    text = ":",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp
                    ),
                    color = colors.inkPrimary.copy(alpha = 0.35f),
                    modifier = Modifier.padding(horizontal = 2.dp)
                )

                // Minutes drum (00..59)
                WheelColumn(
                    itemCount = MINUTE_LOOP_COUNT,
                    state = minuteState,
                    flingBehavior = minuteSnap,
                    selectedIndex = selectedMinuteIndex,
                    labelForIndex = { idx ->
                        val m = idx % 60
                        String.format(Locale.US, "%02d", m)
                    },
                    itemTestTagPrefix = "wheel_minute_item_",
                    onItemTap = { idx ->
                        scope.launch {
                            if (reducedMotion) minuteState.scrollToItem(idx) else minuteState.animateScrollToItem(idx)
                        }
                    },
                    modifier = Modifier
                        .width(72.dp)
                        .testTag("wheel_minute_column")
                )

                // Period wheel (a. m. / p. m.)
                val periodLabels = remember { listOf("a. m.", "p. m.") }
                WheelColumn(
                    itemCount = periodLabels.size,
                    state = periodState,
                    flingBehavior = periodSnap,
                    selectedIndex = selectedPeriodIndex,
                    labelForIndex = { idx -> periodLabels[idx.coerceIn(0, 1)] },
                    itemTestTagPrefix = "wheel_period_item_",
                    isPeriodColumn = true,
                    onItemTap = { idx ->
                        scope.launch {
                            if (reducedMotion) periodState.scrollToItem(idx) else periodState.animateScrollToItem(idx)
                        }
                    },
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .width(72.dp)
                        .testTag("wheel_period_column")
                )
            }

            // Soft top & bottom fade masks so adjacent rows melt cleanly like a physical wheel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WheelRowHeight * 0.72f)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(cardColor, cardColor.copy(alpha = 0f))
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WheelRowHeight * 0.72f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(cardColor.copy(alpha = 0f), cardColor)
                        )
                    )
            )
        }
    }
}

@Composable
private fun WheelColumn(
    itemCount: Int,
    state: androidx.compose.foundation.lazy.LazyListState,
    flingBehavior: androidx.compose.foundation.gestures.FlingBehavior,
    selectedIndex: Int,
    labelForIndex: (Int) -> String,
    itemTestTagPrefix: String,
    onItemTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isPeriodColumn: Boolean = false
) {
    val colors = MementoColors

    LazyColumn(
        state = state,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = WheelRowHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.height(WheelRowHeight * 3)
    ) {
        items(count = itemCount, key = { it }) { index ->
            val distance = abs(index - selectedIndex)
            val isSelected = distance == 0
            val textAlpha = when {
                isSelected -> 1f
                distance == 1 -> 0.42f
                else -> 0.18f
            }
            val textScale = if (isSelected) 1f else 0.84f
            val label = labelForIndex(index)

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WheelRowHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = "Elegir $label",
                        onClick = { onItemTap(index) }
                    )
                    .testTag("$itemTestTagPrefix$index")
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = when {
                            isPeriodColumn && isSelected -> 18.sp
                            isPeriodColumn -> 15.sp
                            isSelected -> 28.sp
                            else -> 21.sp
                        },
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        letterSpacing = if (isPeriodColumn) 0.2.sp else 0.6.sp
                    ),
                    color = if (isSelected) colors.inkPrimary else colors.muted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier
                        .alpha(textAlpha)
                        .scale(textScale)
                )
            }
        }
    }
}

package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Shader
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AuraDatabase
import com.example.data.model.AgendaItemEntity
import com.example.data.model.ChecklistMode
import com.example.data.model.ChecklistTaskEntity
import com.example.util.AgendaDate
import com.example.util.AgendaTime
import com.example.util.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

data class WidgetDayEvent(
    val entityId: Long,
    val isAgendaItem: Boolean,
    val title: String,
    val note: String,
    val modeLabel: String,
    val timeLabel: String,
    val hour24: Int,
    val minute: Int,
    val sortMillis: Long,
    val pillBackgroundRes: Int,
    val dotDrawableRes: Int,
    val cardBackgroundRes: Int,
    val isHighPriority: Boolean,
    val modeImportance: Int,
    val isCompleted: Boolean
)

class MementoCalendarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgetsNow(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_PREV_MONTH, ACTION_NEXT_MONTH -> {
                val appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
                val delta = if (intent.action == ACTION_PREV_MONTH) -1 else 1
                shiftStoredMonth(context, appWidgetId, delta)
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        updateWidgetsNow(context, appWidgetManager, intArrayOf(appWidgetId))
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_SELECT_DAY -> {
                val appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
                val year = intent.getIntExtra(EXTRA_SELECT_YEAR, -1)
                val month = intent.getIntExtra(EXTRA_SELECT_MONTH, -1)
                val day = intent.getIntExtra(EXTRA_SELECT_DAY, -1)
                if (year <= 0 || month !in 1..12 || day !in 1..31) return
                val picked = AgendaDate(year, month, day)
                if (picked < AgendaDate.today()) return
                setSelectedDate(context, appWidgetId, picked)
                setStoredMonthYear(context, appWidgetId, picked.year, picked.month)
                setSelectedTaskIndex(context, appWidgetId, 0)
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        updateWidgetsNow(context, appWidgetManager, intArrayOf(appWidgetId))
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_NEXT_TASK -> {
                val appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
                val nextIndex = getSelectedTaskIndex(context, appWidgetId) + 1
                setSelectedTaskIndex(context, appWidgetId, nextIndex)
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        updateWidgetsNow(context, appWidgetManager, intArrayOf(appWidgetId))
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_REFRESH,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val ids = appWidgetManager.getAppWidgetIds(
                    ComponentName(context, MementoCalendarWidgetProvider::class.java)
                )
                if (ids.isEmpty()) return
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        updateWidgetsNow(context, appWidgetManager, ids)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        appWidgetIds.forEach { id ->
            editor.remove(keyYear(id))
            editor.remove(keyMonth(id))
            editor.remove(keySelYear(id))
            editor.remove(keySelMonth(id))
            editor.remove(keySelDay(id))
            editor.remove(keyTaskIndex(id))
        }
        editor.apply()
    }

    companion object {
        const val ACTION_PREV_MONTH = "com.example.widget.ACTION_PREV_MONTH"
        const val ACTION_NEXT_MONTH = "com.example.widget.ACTION_NEXT_MONTH"
        const val ACTION_SELECT_DAY = "com.example.widget.ACTION_SELECT_DAY"
        const val ACTION_NEXT_TASK = "com.example.widget.ACTION_NEXT_TASK"
        const val ACTION_REFRESH = "com.example.widget.ACTION_REFRESH"

        const val EXTRA_SELECT_YEAR = "com.example.widget.EXTRA_SELECT_YEAR"
        const val EXTRA_SELECT_MONTH = "com.example.widget.EXTRA_SELECT_MONTH"
        const val EXTRA_SELECT_DAY = "com.example.widget.EXTRA_SELECT_DAY"

        const val EXTRA_OPEN_TAB_CALENDAR = "com.example.widget.EXTRA_OPEN_TAB_CALENDAR"
        const val EXTRA_SELECTED_DATE_MILLIS = "com.example.widget.EXTRA_SELECTED_DATE_MILLIS"
        const val EXTRA_OPEN_NEW_TASK = "com.example.widget.EXTRA_OPEN_NEW_TASK"

        private const val PREFS_NAME = "memento_widget_prefs"

        private val spanishMonthsCapitalized = listOf(
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
        )

        private val spanishWeekdaysShort = mapOf(
            Calendar.MONDAY to "LUN",
            Calendar.TUESDAY to "MAR",
            Calendar.WEDNESDAY to "MIÉ",
            Calendar.THURSDAY to "JUE",
            Calendar.FRIDAY to "VIE",
            Calendar.SATURDAY to "SÁB",
            Calendar.SUNDAY to "DOM"
        )

        private val rowContainerIds = intArrayOf(
            R.id.widget_week_row_0,
            R.id.widget_week_row_1,
            R.id.widget_week_row_2,
            R.id.widget_week_row_3,
            R.id.widget_week_row_4,
            R.id.widget_week_row_5
        )

        private fun keyYear(widgetId: Int) = "widget_year_$widgetId"
        private fun keyMonth(widgetId: Int) = "widget_month_$widgetId"
        private fun keySelYear(widgetId: Int) = "widget_sel_year_$widgetId"
        private fun keySelMonth(widgetId: Int) = "widget_sel_month_$widgetId"
        private fun keySelDay(widgetId: Int) = "widget_sel_day_$widgetId"
        private fun keyTaskIndex(widgetId: Int) = "widget_task_idx_$widgetId"

        fun getStoredMonthYear(context: Context, widgetId: Int): Pair<Int, Int> {
            val today = AgendaDate.today()
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val year = prefs.getInt(keyYear(widgetId), today.year)
            val month = prefs.getInt(keyMonth(widgetId), today.month).coerceIn(1, 12)
            return year to month
        }

        fun setStoredMonthYear(context: Context, widgetId: Int, year: Int, month: Int) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(keyYear(widgetId), year)
                .putInt(keyMonth(widgetId), month.coerceIn(1, 12))
                .apply()
        }

        fun getSelectedDate(context: Context, widgetId: Int): AgendaDate {
            val today = AgendaDate.today()
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val year = prefs.getInt(keySelYear(widgetId), -1)
            val month = prefs.getInt(keySelMonth(widgetId), -1)
            val day = prefs.getInt(keySelDay(widgetId), -1)
            return if (year > 0 && month in 1..12 && day in 1..31) {
                AgendaDate(year, month, day)
            } else {
                today
            }
        }

        fun setSelectedDate(context: Context, widgetId: Int, date: AgendaDate) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(keySelYear(widgetId), date.year)
                .putInt(keySelMonth(widgetId), date.month)
                .putInt(keySelDay(widgetId), date.day)
                .apply()
        }

        fun getSelectedTaskIndex(context: Context, widgetId: Int): Int {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(keyTaskIndex(widgetId), 0)
                .coerceAtLeast(0)
        }

        fun setSelectedTaskIndex(context: Context, widgetId: Int, index: Int) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(keyTaskIndex(widgetId), index.coerceAtLeast(0))
                .apply()
        }

        fun shiftStoredMonth(context: Context, widgetId: Int, delta: Int): Pair<Int, Int> {
            val (year, month) = getStoredMonthYear(context, widgetId)
            val shifted = AgendaDate(year, month, 1).plusMonths(delta)
            setStoredMonthYear(context, widgetId, shifted.year, shifted.month)
            return shifted.year to shifted.month
        }

        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, MementoCalendarWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                updateWidgetsNow(appContext, manager, ids)
            }
        }

        private suspend fun updateWidgetsNow(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val db = AuraDatabase.getInstance(context.applicationContext)
            val tasks = db.checklistDao().getAllTasksOnce()
            val items = db.agendaDao().getAllItemsOnce()
            val today = AgendaDate.today()
            appWidgetIds.forEach { widgetId ->
                val (year, month) = getStoredMonthYear(context, widgetId)
                val selectedDate = getSelectedDate(context, widgetId)
                val taskIndex = getSelectedTaskIndex(context, widgetId)
                val views = buildCalendarRemoteViews(
                    context = context,
                    appWidgetId = widgetId,
                    year = year,
                    month = month,
                    tasks = tasks,
                    items = items,
                    today = today,
                    selectedDate = selectedDate,
                    selectedTaskIndex = taskIndex
                )
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        fun buildCalendarRemoteViews(
            context: Context,
            appWidgetId: Int,
            year: Int,
            month: Int,
            tasks: List<ChecklistTaskEntity>,
            items: List<AgendaItemEntity>,
            today: AgendaDate = AgendaDate.today(),
            selectedDate: AgendaDate = today,
            selectedTaskIndex: Int = 0
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_memento_calendar)
            val monthName = spanishMonthsCapitalized[(month - 1).coerceIn(0, 11)]
            val headerTitle = if (year == today.year) monthName else "$monthName $year"
            views.setTextViewText(R.id.widget_month_title, headerTitle)

            // Circular Memento logo is the ONLY element that opens the main Memento app
            renderCircularMementoLogoBitmap(context)?.let { logoBitmap ->
                views.setImageViewBitmap(R.id.widget_memento_logo, logoBitmap)
            }
            views.setOnClickPendingIntent(
                R.id.widget_memento_logo,
                openAppPendingIntent(context, appWidgetId, requestCodeOffset = 0)
            )

            val effectiveSelectedDate = if (selectedDate < today) today else selectedDate

            // Month navigation stays inside the widget; + opens floating home-screen task creator
            views.setOnClickPendingIntent(
                R.id.widget_prev_month,
                monthNavPendingIntent(context, appWidgetId, ACTION_PREV_MONTH, requestCodeOffset = 1)
            )
            views.setOnClickPendingIntent(
                R.id.widget_next_month,
                monthNavPendingIntent(context, appWidgetId, ACTION_NEXT_MONTH, requestCodeOffset = 2)
            )
            views.setOnClickPendingIntent(
                R.id.widget_add_button,
                quickNewTaskPendingIntent(context, appWidgetId, effectiveSelectedDate, requestCodeOffset = 3)
            )

            // Group real Memento tasks and agenda items by Lima calendar date (most important first)
            val eventsByDate = groupEventsByDate(tasks, items)
            val selectedEvents = eventsByDate[effectiveSelectedDate].orEmpty()
            val pendingCount = selectedEvents.count { !it.isCompleted }
            val activeEvent = if (selectedEvents.isNotEmpty()) {
                selectedEvents[selectedTaskIndex % selectedEvents.size]
            } else {
                null
            }

            if (activeEvent != null) {
                // BOTH left cards dynamically match the selected task's mode color
                views.setInt(
                    R.id.widget_task_white_card,
                    "setBackgroundResource",
                    activeEvent.cardBackgroundRes
                )
                views.setInt(
                    R.id.widget_notes_brown_card,
                    "setBackgroundResource",
                    activeEvent.cardBackgroundRes
                )

                views.setTextViewText(R.id.widget_task_mode_label, activeEvent.modeLabel)
                views.setTextColor(R.id.widget_task_mode_label, Color.parseColor("#E6FFFFFF"))
                views.setTextViewText(R.id.widget_task_title_text, activeEvent.title)
                views.setTextColor(R.id.widget_task_title_text, Color.WHITE)
                views.setTextColor(R.id.widget_task_pager_text, Color.parseColor("#F2FFFFFF"))

                // Task card only cycles tasks inside the widget — never opens the full app
                if (selectedEvents.size > 1) {
                    val humanIdx = (selectedTaskIndex % selectedEvents.size) + 1
                    views.setViewVisibility(R.id.widget_task_pager_text, View.VISIBLE)
                    views.setTextViewText(
                        R.id.widget_task_pager_text,
                        "$humanIdx de ${selectedEvents.size} · Siguiente ›"
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_task_white_card,
                        nextTaskPendingIntent(context, appWidgetId, requestCodeOffset = 4)
                    )
                } else {
                    views.setViewVisibility(R.id.widget_task_pager_text, View.GONE)
                    views.setOnClickPendingIntent(R.id.widget_task_white_card, null)
                }

                // Show banner above Notes when there are 2+ pending tasks queued on the same day
                views.setViewVisibility(
                    R.id.widget_notes_queue_banner,
                    if (pendingCount >= 2) View.VISIBLE else View.GONE
                )

                // Notes card opens lightweight floating multi-note dialog right over the home screen
                val parsedNotes = WidgetQuickNoteActivity.splitNotes(activeEvent.note)
                val noteDisplay = when {
                    parsedNotes.isEmpty() -> "Sin notas"
                    parsedNotes.size == 1 -> parsedNotes.first()
                    else -> parsedNotes.joinToString("\n") { "• $it" }
                }
                views.setTextColor(R.id.widget_notes_label, Color.parseColor("#E6FFFFFF"))
                views.setTextViewText(R.id.widget_task_note_text, noteDisplay)
                views.setTextColor(R.id.widget_task_note_text, Color.WHITE)
                views.setTextViewText(
                    R.id.widget_notes_hint_text,
                    if (parsedNotes.isEmpty()) "+ Añadir notas" else "Toca para añadir más"
                )
                views.setTextColor(R.id.widget_notes_hint_text, Color.parseColor("#E6FFFFFF"))
                views.setOnClickPendingIntent(
                    R.id.widget_notes_brown_card,
                    quickNotesPendingIntent(
                        context = context,
                        appWidgetId = appWidgetId,
                        entityId = activeEvent.entityId,
                        isAgendaItem = activeEvent.isAgendaItem,
                        targetDate = effectiveSelectedDate,
                        requestCodeOffset = 5
                    )
                )
            } else {
                // Default empty-day look: white top card + Memento dark crimson bottom card
                views.setInt(
                    R.id.widget_task_white_card,
                    "setBackgroundResource",
                    R.drawable.widget_task_white_bg
                )
                views.setInt(
                    R.id.widget_notes_brown_card,
                    "setBackgroundResource",
                    R.drawable.widget_calendar_bg
                )
                views.setTextViewText(R.id.widget_task_mode_label, "TAREA")
                views.setTextColor(R.id.widget_task_mode_label, Color.parseColor("#FF9B6D67"))
                views.setTextViewText(R.id.widget_task_title_text, "Sin tarea")
                views.setTextColor(R.id.widget_task_title_text, Color.parseColor("#FF7B504B"))
                views.setViewVisibility(R.id.widget_task_pager_text, View.GONE)
                views.setOnClickPendingIntent(R.id.widget_task_white_card, null)

                views.setViewVisibility(R.id.widget_notes_queue_banner, View.GONE)
                views.setTextColor(R.id.widget_notes_label, Color.parseColor("#D9F5DDD8"))
                views.setTextViewText(R.id.widget_task_note_text, "Sin notas")
                views.setTextColor(R.id.widget_task_note_text, Color.WHITE)
                views.setTextViewText(R.id.widget_notes_hint_text, "+ Nueva tarea")
                views.setTextColor(R.id.widget_notes_hint_text, Color.parseColor("#CCFFB3BE"))
                views.setOnClickPendingIntent(
                    R.id.widget_notes_brown_card,
                    quickNewTaskPendingIntent(context, appWidgetId, effectiveSelectedDate, requestCodeOffset = 5)
                )
            }

            // Digital readout beside the live ticking AnalogClock displays the task time & date
            val nowTime = AgendaTime.fromMillis(System.currentTimeMillis())
            val readoutHour = activeEvent?.hour24 ?: nowTime.hour
            val readoutMinute = activeEvent?.minute ?: nowTime.minute

            val (bigTime, period) = splitTime12h(readoutHour, readoutMinute)
            views.setTextViewText(R.id.widget_task_time_text, bigTime)
            views.setTextViewText(R.id.widget_task_period_text, period)
            views.setTextViewText(R.id.widget_task_date_text, formatWidgetDate(effectiveSelectedDate))
            views.setTextViewText(
                R.id.widget_task_status_hint,
                if (activeEvent != null) {
                    if (activeEvent.isCompleted) "Tarea completada" else "Hora de la tarea"
                } else {
                    "Sin tarea este día"
                }
            )
            // Explicitly clear click handler so tapping clock/time never opens the app
            views.setOnClickPendingIntent(R.id.widget_clock_hero_row, null)

            // Clean minimalist monthly calendar grid — tapping selects the day right inside the widget
            val cells = buildFullMonthCells(year, month)
            val weekCount = (cells.size / 7).coerceIn(5, 6)

            for (row in 0 until 6) {
                val rowId = rowContainerIds[row]
                views.removeAllViews(rowId)
                if (row >= weekCount) {
                    views.setViewVisibility(rowId, View.GONE)
                    continue
                }
                views.setViewVisibility(rowId, View.VISIBLE)

                for (col in 0 until 7) {
                    val cellIndex = row * 7 + col
                    val date = cells[cellIndex]
                    val isCurrentMonth = date.month == month && date.year == year
                    val isToday = date == today
                    val isPast = date < today
                    val isSelected = date == effectiveSelectedDate

                    val cellView = RemoteViews(context.packageName, R.layout.widget_calendar_day_cell)
                    cellView.setTextViewText(R.id.widget_day_number, date.day.toString())

                    when {
                        isPast -> {
                            cellView.setInt(
                                R.id.widget_day_number,
                                "setBackgroundResource",
                                android.R.color.transparent
                            )
                            cellView.setTextColor(
                                R.id.widget_day_number,
                                Color.parseColor("#FF7A7377")
                            )
                        }
                        isSelected -> {
                            cellView.setInt(
                                R.id.widget_day_number,
                                "setBackgroundResource",
                                R.drawable.widget_selected_circle_bg
                            )
                            cellView.setTextColor(
                                R.id.widget_day_number,
                                Color.parseColor("#FF6E1122")
                            )
                        }
                        isToday -> {
                            cellView.setInt(
                                R.id.widget_day_number,
                                "setBackgroundResource",
                                R.drawable.widget_today_circle_bg
                            )
                            cellView.setTextColor(R.id.widget_day_number, Color.WHITE)
                        }
                        isCurrentMonth -> {
                            cellView.setInt(
                                R.id.widget_day_number,
                                "setBackgroundResource",
                                android.R.color.transparent
                            )
                            cellView.setTextColor(
                                R.id.widget_day_number,
                                Color.parseColor("#FFF8F4F5")
                            )
                        }
                        else -> {
                            cellView.setInt(
                                R.id.widget_day_number,
                                "setBackgroundResource",
                                android.R.color.transparent
                            )
                            cellView.setTextColor(
                                R.id.widget_day_number,
                                Color.parseColor("#73E8C8CD")
                            )
                        }
                    }

                    val dayEvents = eventsByDate[date].orEmpty()
                    if (dayEvents.isNotEmpty()) {
                        cellView.setViewVisibility(R.id.widget_day_dot, View.VISIBLE)
                        cellView.setImageViewResource(
                            R.id.widget_day_dot,
                            if (isPast) R.drawable.widget_dot_done else dayEvents.first().dotDrawableRes
                        )
                    } else {
                        cellView.setViewVisibility(R.id.widget_day_dot, View.GONE)
                    }

                    if (isPast) {
                        // Past days are grayed out and non-interactive since nothing can be done on them
                        cellView.setOnClickPendingIntent(R.id.widget_cell_root, null)
                    } else {
                        cellView.setOnClickPendingIntent(
                            R.id.widget_cell_root,
                            selectDayPendingIntent(context, appWidgetId, date, cellIndex)
                        )
                    }

                    views.addView(rowId, cellView)
                }
            }

            return views
        }

        private fun renderCircularMementoLogoBitmap(context: Context, sizePx: Int = 96): Bitmap? {
            val raw = BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher_art)
                ?: return null
            val scaled = Bitmap.createScaledBitmap(raw, sizePx, sizePx, true)
            val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
            val cx = sizePx / 2f
            val cy = sizePx / 2f
            val radius = (sizePx / 2f) - 2f
            canvas.drawCircle(cx, cy, radius, paint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.045f
                color = Color.parseColor("#AAFFFFFF")
            }
            canvas.drawCircle(cx, cy, radius, borderPaint)
            if (scaled !== raw) scaled.recycle()
            return output
        }

        internal fun splitTime12h(hour24: Int, minute: Int): Pair<String, String> {
            val isPm = hour24 >= 12
            val hour12 = when (val h = hour24 % 12) {
                0 -> 12
                else -> h
            }
            val timePart = String.format(Locale.US, "%d:%02d", hour12, minute)
            val periodPart = if (isPm) "p. m." else "a. m."
            return timePart to periodPart
        }

        internal fun formatWidgetDate(date: AgendaDate): String {
            val cal = date.toCalendar(9, 0)
            val weekday = spanishWeekdaysShort[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
            return "$weekday, ${DateTimeUtils.formatShortDate(date)}"
        }

        internal fun buildFullMonthCells(year: Int, month: Int): List<AgendaDate> {
            val firstOfMonth = AgendaDate(year, month, 1)
            val firstCal = firstOfMonth.toCalendar(9, 0)
            val daysInMonth = firstCal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val mondayOffset = when (firstCal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            val totalCells = if (mondayOffset + daysInMonth <= 35) 35 else 42
            val startDate = firstOfMonth.plusDays(-mondayOffset)
            return List(totalCells) { index -> startDate.plusDays(index) }
        }

        internal fun groupEventsByDate(
            tasks: List<ChecklistTaskEntity>,
            items: List<AgendaItemEntity>
        ): Map<AgendaDate, List<WidgetDayEvent>> {
            val map = mutableMapOf<AgendaDate, MutableList<WidgetDayEvent>>()
            tasks.forEach { task ->
                val due = task.dueAtMillis ?: return@forEach
                val date = AgendaDate.fromMillis(due)
                val time = AgendaTime.fromMillis(due)
                val bgRes = if (task.isCompleted) {
                    R.drawable.widget_event_pill_done
                } else {
                    when (task.mode) {
                        ChecklistMode.CREATIVE -> R.drawable.widget_event_pill_creative
                        ChecklistMode.SURVIVAL -> R.drawable.widget_event_pill_survival
                        ChecklistMode.HARDCORE -> R.drawable.widget_event_pill_hardcore
                    }
                }
                val dotRes = if (task.isCompleted) {
                    R.drawable.widget_dot_done
                } else {
                    when (task.mode) {
                        ChecklistMode.CREATIVE -> R.drawable.widget_dot_creative
                        ChecklistMode.SURVIVAL -> R.drawable.widget_dot_survival
                        ChecklistMode.HARDCORE -> R.drawable.widget_dot_hardcore
                    }
                }
                val cardBgRes = if (task.isCompleted) {
                    R.drawable.widget_task_bg_done
                } else {
                    when (task.mode) {
                        ChecklistMode.CREATIVE -> R.drawable.widget_task_bg_creative
                        ChecklistMode.SURVIVAL -> R.drawable.widget_task_bg_survival
                        ChecklistMode.HARDCORE -> R.drawable.widget_task_bg_hardcore
                    }
                }
                val modeImportance = when (task.mode) {
                    ChecklistMode.HARDCORE -> 0
                    ChecklistMode.SURVIVAL -> 1
                    ChecklistMode.CREATIVE -> 3
                }
                val modeText = if (task.isCompleted) "HECHA" else task.mode.label.uppercase(Locale.ROOT)
                map.getOrPut(date) { mutableListOf() }.add(
                    WidgetDayEvent(
                        entityId = task.id,
                        isAgendaItem = false,
                        title = task.title.trim().ifEmpty { "Tarea" },
                        note = task.note.trim(),
                        modeLabel = modeText,
                        timeLabel = time.format12h(),
                        hour24 = time.hour,
                        minute = time.minute,
                        sortMillis = due,
                        pillBackgroundRes = bgRes,
                        dotDrawableRes = dotRes,
                        cardBackgroundRes = cardBgRes,
                        isHighPriority = task.isHighPriority,
                        modeImportance = modeImportance,
                        isCompleted = task.isCompleted
                    )
                )
            }
            items.forEach { item ->
                val date = AgendaDate.fromMillis(item.triggerAtMillis)
                val time = AgendaTime.fromMillis(item.triggerAtMillis)
                val bgRes = if (item.isCompleted) {
                    R.drawable.widget_event_pill_done
                } else {
                    R.drawable.widget_event_pill_agenda
                }
                val dotRes = if (item.isCompleted) {
                    R.drawable.widget_dot_done
                } else {
                    R.drawable.widget_dot_agenda
                }
                val cardBgRes = if (item.isCompleted) {
                    R.drawable.widget_task_bg_done
                } else {
                    R.drawable.widget_task_bg_agenda
                }
                map.getOrPut(date) { mutableListOf() }.add(
                    WidgetDayEvent(
                        entityId = item.id,
                        isAgendaItem = true,
                        title = item.title.trim().ifEmpty { "Aviso" },
                        note = item.notes.trim(),
                        modeLabel = if (item.isCompleted) "HECHO" else "AVISO",
                        timeLabel = time.format12h(),
                        hour24 = time.hour,
                        minute = time.minute,
                        sortMillis = item.triggerAtMillis,
                        pillBackgroundRes = bgRes,
                        dotDrawableRes = dotRes,
                        cardBackgroundRes = cardBgRes,
                        isHighPriority = false,
                        modeImportance = 2,
                        isCompleted = item.isCompleted
                    )
                )
            }
            // Most important pending task always appears first:
            // pending > high priority > mode (Hardcore > Survival > Agenda > Creative) > earliest time
            return map.mapValues { (_, list) ->
                list.sortedWith(
                    compareBy<WidgetDayEvent> { if (it.isCompleted) 1 else 0 }
                        .thenBy { if (it.isHighPriority) 0 else 1 }
                        .thenBy { it.modeImportance }
                        .thenBy { it.sortMillis }
                )
            }
        }

        private fun openAppPendingIntent(
            context: Context,
            appWidgetId: Int,
            requestCodeOffset: Int
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            return PendingIntent.getActivity(
                context,
                appWidgetId * 100 + requestCodeOffset,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun monthNavPendingIntent(
            context: Context,
            appWidgetId: Int,
            action: String,
            requestCodeOffset: Int
        ): PendingIntent {
            val intent = Intent(context, MementoCalendarWidgetProvider::class.java).apply {
                this.action = action
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            return PendingIntent.getBroadcast(
                context,
                appWidgetId * 100 + requestCodeOffset,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun nextTaskPendingIntent(
            context: Context,
            appWidgetId: Int,
            requestCodeOffset: Int
        ): PendingIntent {
            val intent = Intent(context, MementoCalendarWidgetProvider::class.java).apply {
                action = ACTION_NEXT_TASK
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            return PendingIntent.getBroadcast(
                context,
                appWidgetId * 100 + requestCodeOffset,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun selectDayPendingIntent(
            context: Context,
            appWidgetId: Int,
            date: AgendaDate,
            cellIndex: Int
        ): PendingIntent {
            val intent = Intent(context, MementoCalendarWidgetProvider::class.java).apply {
                action = ACTION_SELECT_DAY
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(EXTRA_SELECT_YEAR, date.year)
                putExtra(EXTRA_SELECT_MONTH, date.month)
                putExtra(EXTRA_SELECT_DAY, date.day)
            }
            return PendingIntent.getBroadcast(
                context,
                appWidgetId * 100 + 10 + cellIndex,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun quickNotesPendingIntent(
            context: Context,
            appWidgetId: Int,
            entityId: Long,
            isAgendaItem: Boolean,
            targetDate: AgendaDate,
            requestCodeOffset: Int
        ): PendingIntent {
            val intent = Intent(context, WidgetQuickNoteActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(WidgetQuickNoteActivity.EXTRA_DIALOG_MODE, WidgetQuickNoteActivity.MODE_NOTES)
                putExtra(WidgetQuickNoteActivity.EXTRA_ENTITY_ID, entityId)
                putExtra(WidgetQuickNoteActivity.EXTRA_IS_AGENDA_ITEM, isAgendaItem)
                putExtra(WidgetQuickNoteActivity.EXTRA_TARGET_DATE_MILLIS, targetDate.toMillis(9, 0))
            }
            return PendingIntent.getActivity(
                context,
                appWidgetId * 100 + requestCodeOffset,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun quickNewTaskPendingIntent(
            context: Context,
            appWidgetId: Int,
            targetDate: AgendaDate,
            requestCodeOffset: Int
        ): PendingIntent {
            val intent = Intent(context, WidgetQuickNoteActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(WidgetQuickNoteActivity.EXTRA_DIALOG_MODE, WidgetQuickNoteActivity.MODE_NEW_TASK)
                putExtra(WidgetQuickNoteActivity.EXTRA_TARGET_DATE_MILLIS, targetDate.toMillis(9, 0))
            }
            return PendingIntent.getActivity(
                context,
                appWidgetId * 100 + requestCodeOffset,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}

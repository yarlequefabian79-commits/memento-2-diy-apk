package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.OrganizedTask
import com.example.ai.TaskOrganizer
import com.example.alarm.AlarmScheduler
import com.example.data.model.AgendaCategory
import com.example.data.model.AgendaItemEntity
import com.example.data.model.AlertMode
import com.example.data.model.ChecklistMode
import com.example.data.model.ChecklistTaskEntity
import com.example.data.model.RepeatRule
import com.example.data.repository.AgendaRepository
import com.example.ui.components.GuidedTaskDraft
import com.example.ui.theme.ThemeMode
import com.example.util.AgendaDate
import com.example.util.AgendaTime
import com.example.util.DateTimeUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class MainTab {
    CLOCK,
    CHECKLIST,
    CALENDAR,
    ASSISTANT
}

data class AssistantUiState(
    val summary: String = "",
    val firstReason: String = "",
    val lostHardcoreTasks: List<OrganizedTask> = emptyList(),
    val highlightFirstTrigger: Int = 0
)

enum class ChecklistSection(val label: String, val mode: ChecklistMode?) {
    ALL("Todas", null),
    CREATIVE("Creativo", ChecklistMode.CREATIVE),
    SURVIVAL("Supervivencia", ChecklistMode.SURVIVAL),
    HARDCORE("Hardcore", ChecklistMode.HARDCORE)
}

data class EventEditorState(
    val isOpen: Boolean = false,
    val editingItemId: Long = 0L,
    val title: String = "",
    val notes: String = "",
    val date: AgendaDate = AgendaDate.today(),
    val time: AgendaTime = AgendaTime(9, 0),
    val alertMode: AlertMode = AlertMode.NOTIFICATION,
    val leadMinutes: Int = 0,
    val repeatRule: RepeatRule = RepeatRule.NONE,
    val category: AgendaCategory = AgendaCategory.PERSONAL,
    val soundUri: String = "",
    val soundTitle: String = ""
)

data class TaskEditorState(
    val isOpen: Boolean = false,
    val editingTaskId: Long = 0L,
    val title: String = "",
    val observations: String = "",
    val mode: ChecklistMode = ChecklistMode.CREATIVE,
    val lockedModeForCreation: ChecklistMode? = null,
    val originalMode: ChecklistMode? = null,
    val originalTitle: String = "",
    val originalNote: String = "",
    val date: AgendaDate = AgendaDate.today(),
    val time: AgendaTime = AgendaTime(18, 0),
    val originalDueMillis: Long? = null,
    val wasOverdue: Boolean = false,
    val rescheduleCount: Int = 0,
    val createdAtMillis: Long = 0L
)

data class AgendaUiState(
    val selectedTab: MainTab = MainTab.CHECKLIST,
    val selectedDate: AgendaDate = AgendaDate.today(),
    val displayedYear: Int = AgendaDate.today().year,
    val displayedMonth: Int = AgendaDate.today().month,
    val checklistSection: ChecklistSection = ChecklistSection.ALL,
    val nowMillis: Long = System.currentTimeMillis(),
    val allItems: List<AgendaItemEntity> = emptyList(),
    val checklistTasks: List<ChecklistTaskEntity> = emptyList(),
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val editorState: EventEditorState = EventEditorState(),
    val taskEditorState: TaskEditorState = TaskEditorState(),
    val focusedAlertItem: AgendaItemEntity? = null,
    val snackbarMessage: String? = null,
    val userName: String = "",
    val hasCompletedOnboarding: Boolean = true,
    val hasSeenTutorial: Boolean = true,
    val isTutorialActive: Boolean = false,
    val tutorialStep: Int = 0,
    val hasChosenAlarmSoundOnce: Boolean = true,
    val defaultAlarmSoundUri: String = "",
    val defaultAlarmSoundTitle: String = "",
    val isFirstAlarmSoundPickerOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val previewFeedbackMessage: String? = null,
    val organizedTasks: List<OrganizedTask> = emptyList(),
    val assistantState: AssistantUiState = AssistantUiState(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

class AgendaViewModel(
    private val repository: AgendaRepository,
    private val alarmScheduler: AlarmScheduler,
    initialSection: ChecklistSection = ChecklistSection.ALL,
    initialUserName: String = "",
    initialHasCompletedOnboarding: Boolean = true,
    initialHasSeenTutorial: Boolean = true,
    initialHasChosenAlarmSoundOnce: Boolean = true,
    initialAlarmSoundUri: String = "",
    initialAlarmSoundTitle: String = "",
    initialThemeMode: ThemeMode = ThemeMode.SYSTEM,
    private val onPersistSection: (ChecklistSection) -> Unit = {},
    private val onPersistOnboarding: (String, Boolean) -> Unit = { _, _ -> },
    private val onPersistTutorialSeen: () -> Unit = {},
    private val onPersistTutorialReset: () -> Unit = {},
    private val onPersistAlarmSound: (String, String) -> Unit = { _, _ -> },
    private val onPersistThemeMode: (ThemeMode) -> Unit = {}
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(MainTab.CHECKLIST)
    private val _selectedDate = MutableStateFlow(AgendaDate.today())
    private val _displayedMonthYear = MutableStateFlow(
        AgendaDate.today().year to AgendaDate.today().month
    )
    private val _checklistSection = MutableStateFlow(initialSection)
    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val _hasNotificationPermission = MutableStateFlow(alarmScheduler.hasNotificationPermission())
    private val _canScheduleExactAlarms = MutableStateFlow(alarmScheduler.canScheduleExactAlarms())
    private val _editorState = MutableStateFlow(EventEditorState())
    private val _taskEditorState = MutableStateFlow(TaskEditorState())
    private val _focusedAlertItemId = MutableStateFlow<Long?>(null)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    private val _highlightFirstTrigger = MutableStateFlow(0)
    private val _prefsState = MutableStateFlow(
        UserPrefsState(
            userName = initialUserName,
            hasCompletedOnboarding = initialHasCompletedOnboarding,
            hasSeenTutorial = initialHasSeenTutorial,
            isTutorialActive = !initialHasSeenTutorial,
            tutorialStep = 0,
            hasChosenAlarmSoundOnce = initialHasChosenAlarmSoundOnce,
            defaultAlarmSoundUri = initialAlarmSoundUri,
            defaultAlarmSoundTitle = initialAlarmSoundTitle,
            isFirstAlarmSoundPickerOpen = false,
            themeMode = initialThemeMode
        )
    )

    init {
        // Recalculate assistant priorities automatically every time a minute rolls over.
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val msIntoMinute = now % 60_000L
                val delayMs = (60_000L - msIntoMinute).coerceIn(1_000L, 60_000L)
                delay(delayMs)
                _nowMillis.value = System.currentTimeMillis()
            }
        }
    }

    private val coreFlow = combine(
        _selectedTab,
        _selectedDate,
        _displayedMonthYear,
        repository.allItems
    ) { tab, date, monthYear, items ->
        CoreState(tab, date, monthYear.first, monthYear.second, items)
    }

    private val checklistFlow = combine(
        _checklistSection,
        _nowMillis,
        repository.checklistTasks
    ) { section, now, tasks ->
        ChecklistState(section, now, tasks)
    }

    private val metaFlow = combine(
        _hasNotificationPermission,
        _canScheduleExactAlarms,
        _editorState,
        _taskEditorState,
        _prefsState
    ) { notifPerm, exactPerm, editor, taskEditor, prefs ->
        MetaState(notifPerm, exactPerm, editor, taskEditor, prefs)
    }

    private val auxFlow = combine(
        _focusedAlertItemId,
        _snackbarMessage,
        _highlightFirstTrigger
    ) { focusedId, snackbar, highlightTrigger ->
        Triple(focusedId, snackbar, highlightTrigger)
    }

    val uiState: StateFlow<AgendaUiState> = combine(
        coreFlow,
        checklistFlow,
        metaFlow,
        auxFlow
    ) { core, checklist, meta, aux ->
        val (focusedId, snackbar, highlightTrigger) = aux
        val focusedItem = focusedId?.let { id -> core.items.firstOrNull { it.id == id } }
        val plan = TaskOrganizer.buildPlan(checklist.tasks, checklist.nowMillis)
        val resolvedAssistant = AssistantUiState(
            summary = plan.summary,
            firstReason = plan.firstReason,
            lostHardcoreTasks = plan.lostHardcoreTasks,
            highlightFirstTrigger = highlightTrigger
        )
        AgendaUiState(
            selectedTab = core.tab,
            selectedDate = core.date,
            displayedYear = core.year,
            displayedMonth = core.month,
            checklistSection = checklist.section,
            nowMillis = checklist.nowMillis,
            allItems = core.items,
            checklistTasks = checklist.tasks,
            hasNotificationPermission = meta.notifPerm,
            canScheduleExactAlarms = meta.exactPerm,
            editorState = meta.editor,
            taskEditorState = meta.taskEditor,
            focusedAlertItem = focusedItem,
            snackbarMessage = snackbar,
            userName = meta.prefs.userName,
            hasCompletedOnboarding = meta.prefs.hasCompletedOnboarding,
            hasSeenTutorial = meta.prefs.hasSeenTutorial,
            isTutorialActive = meta.prefs.isTutorialActive,
            tutorialStep = meta.prefs.tutorialStep,
            hasChosenAlarmSoundOnce = meta.prefs.hasChosenAlarmSoundOnce,
            defaultAlarmSoundUri = meta.prefs.defaultAlarmSoundUri,
            defaultAlarmSoundTitle = meta.prefs.defaultAlarmSoundTitle,
            isFirstAlarmSoundPickerOpen = meta.prefs.isFirstAlarmSoundPickerOpen,
            isSettingsOpen = meta.prefs.isSettingsOpen,
            previewFeedbackMessage = meta.prefs.previewFeedbackMessage,
            organizedTasks = plan.suggestedTasks,
            assistantState = resolvedAssistant,
            themeMode = meta.prefs.themeMode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AgendaUiState(
            checklistSection = initialSection,
            hasNotificationPermission = alarmScheduler.hasNotificationPermission(),
            canScheduleExactAlarms = alarmScheduler.canScheduleExactAlarms(),
            userName = initialUserName,
            hasCompletedOnboarding = initialHasCompletedOnboarding,
            hasSeenTutorial = initialHasSeenTutorial,
            isTutorialActive = !initialHasSeenTutorial,
            tutorialStep = 0,
            hasChosenAlarmSoundOnce = initialHasChosenAlarmSoundOnce,
            defaultAlarmSoundUri = initialAlarmSoundUri,
            defaultAlarmSoundTitle = initialAlarmSoundTitle,
            themeMode = initialThemeMode
        )
    )

    fun refreshPermissions() {
        _nowMillis.value = System.currentTimeMillis()
        _hasNotificationPermission.value = alarmScheduler.hasNotificationPermission()
        _canScheduleExactAlarms.value = alarmScheduler.canScheduleExactAlarms()
    }

    fun selectTab(tab: MainTab) {
        _nowMillis.value = System.currentTimeMillis()
        _selectedTab.value = tab
    }

    fun reorganizeAssistant() {
        _nowMillis.value = System.currentTimeMillis()
        _snackbarMessage.value = "Lista reorganizada"
    }

    fun highlightFirstAssistantTask() {
        _nowMillis.value = System.currentTimeMillis()
        if (uiState.value.organizedTasks.isEmpty()) {
            _snackbarMessage.value = "Todo al día. No tienes tareas pendientes."
            return
        }
        _highlightFirstTrigger.value = _highlightFirstTrigger.value + 1
    }

    fun rescheduleTaskFromAssistant(
        task: ChecklistTaskEntity,
        newDate: AgendaDate,
        newTime: AgendaTime
    ) {
        if (task.mode == ChecklistMode.HARDCORE) {
            _snackbarMessage.value = "Hardcore: 0 cambios permitidos. No puedes cambiar día ni hora."
            return
        }
        if (task.mode == ChecklistMode.SURVIVAL && task.rescheduleCount >= 1) {
            _snackbarMessage.value = "Supervivencia: ya usaste tu único cambio permitido (0 de 1 restantes)."
            return
        }
        val newDueMillis = newDate.toMillis(newTime.hour, newTime.minute)
        if (task.dueAtMillis != null && task.dueAtMillis == newDueMillis) {
            _snackbarMessage.value = "Elige una fecha u hora distinta."
            return
        }
        val nextRescheduleCount = if (task.mode == ChecklistMode.SURVIVAL) {
            task.rescheduleCount + 1
        } else {
            task.rescheduleCount
        }
        val updated = task.copy(
            dueAtMillis = newDueMillis,
            rescheduleCount = nextRescheduleCount
        )
        viewModelScope.launch {
            repository.saveChecklistTask(updated)
            _nowMillis.value = System.currentTimeMillis()
            _snackbarMessage.value = if (task.mode == ChecklistMode.SURVIVAL) {
                "Supervivencia: reprogramada (te quedan 0 cambios)."
            } else {
                "Reprogramada: ${DateTimeUtils.formatTaskDueLima(newDueMillis)}"
            }
        }
    }

    fun selectDate(date: AgendaDate) {
        _selectedDate.value = date
        _displayedMonthYear.value = date.year to date.month
    }

    fun jumpToToday() {
        val today = AgendaDate.today()
        _selectedDate.value = today
        _displayedMonthYear.value = today.year to today.month
    }

    fun shiftMonth(delta: Int) {
        val (year, month) = _displayedMonthYear.value
        val shifted = AgendaDate(year, month, 1).plusMonths(delta)
        _displayedMonthYear.value = shifted.year to shifted.month
    }

    fun selectChecklistSection(section: ChecklistSection) {
        _checklistSection.value = section
        onPersistSection(section)
    }

    fun openNewTaskEditor(
        defaultMode: ChecklistMode? = _checklistSection.value.mode,
        initialDate: AgendaDate? = null
    ) {
        val defaultDueMillis = System.currentTimeMillis() + 24L * 3_600_000L
        _taskEditorState.value = TaskEditorState(
            isOpen = true,
            editingTaskId = 0L,
            title = "",
            observations = "",
            mode = defaultMode ?: ChecklistMode.CREATIVE,
            lockedModeForCreation = defaultMode,
            date = initialDate ?: AgendaDate.fromMillis(defaultDueMillis),
            time = if (initialDate != null) AgendaTime(18, 0) else AgendaTime.fromMillis(defaultDueMillis)
        )
    }

    fun openEditTaskEditor(task: ChecklistTaskEntity) {
        val now = System.currentTimeMillis()
        val isOverdue = !task.isCompleted && task.dueAtMillis != null && task.dueAtMillis <= now
        val mode = task.mode

        if (mode == ChecklistMode.HARDCORE) {
            _snackbarMessage.value = when {
                isOverdue -> "Hardcore: 0 cambios permitidos. Esta tarea venció y está bloqueada."
                task.isCompleted -> "Hardcore: 0 cambios permitidos. Esta tarea ya se completó y está bloqueada."
                else -> "Hardcore: 0 cambios permitidos. No puedes modificarla, solo marcarla como realizada."
            }
            return
        }
        if (mode == ChecklistMode.SURVIVAL && task.rescheduleCount >= 1) {
            _snackbarMessage.value = "Supervivencia: ya usaste tu único cambio permitido (0 de 1 restantes)."
            return
        }
        if (mode == ChecklistMode.SURVIVAL) {
            _snackbarMessage.value = "Supervivencia: te queda 1 cambio disponible."
        }

        val dueMillis = task.dueAtMillis ?: (now + 24L * 3_600_000L)
        _taskEditorState.value = TaskEditorState(
            isOpen = true,
            editingTaskId = task.id,
            title = task.title,
            observations = task.note,
            mode = task.mode,
            originalMode = task.mode,
            originalTitle = task.title,
            originalNote = task.note,
            date = AgendaDate.fromMillis(dueMillis),
            time = AgendaTime.fromMillis(dueMillis),
            originalDueMillis = task.dueAtMillis,
            wasOverdue = isOverdue,
            rescheduleCount = task.rescheduleCount,
            createdAtMillis = task.createdAtMillis
        )
    }

    fun updateTaskEditor(transform: (TaskEditorState) -> TaskEditorState) {
        _taskEditorState.value = transform(_taskEditorState.value)
    }

    fun closeTaskEditor() {
        _taskEditorState.value = TaskEditorState(isOpen = false)
    }

    fun saveTaskFromEditor() {
        val state = _taskEditorState.value
        val trimmedTitle = state.title.trim()
        if (trimmedTitle.isEmpty()) {
            _snackbarMessage.value = "Escribe el nombre de la tarea."
            return
        }

        val trimmedNote = state.observations.trim()
        val dueMillis = state.date.toMillis(state.time.hour, state.time.minute)
        val dateOrTimeChanged = state.originalDueMillis != null && state.originalDueMillis != dueMillis
        val isEditing = state.editingTaskId > 0L
        val effectiveMode = when {
            isEditing && (state.originalMode == ChecklistMode.SURVIVAL || state.originalMode == ChecklistMode.HARDCORE) ->
                state.originalMode
            !isEditing && state.lockedModeForCreation != null ->
                state.lockedModeForCreation
            else -> state.mode
        }

        var changedExistingSurvival = false
        if (isEditing) {
            if (effectiveMode == ChecklistMode.HARDCORE) {
                _snackbarMessage.value = "Hardcore: 0 cambios permitidos. No puedes editar esta tarea."
                return
            }
            if (effectiveMode == ChecklistMode.SURVIVAL) {
                if (state.mode != ChecklistMode.SURVIVAL) {
                    _snackbarMessage.value = "Supervivencia: no puedes cambiar el modo de esta tarea."
                    return
                }
                changedExistingSurvival = dateOrTimeChanged ||
                    trimmedTitle != state.originalTitle.trim() ||
                    trimmedNote != state.originalNote.trim()
                if (changedExistingSurvival && state.rescheduleCount >= 1) {
                    _snackbarMessage.value = "Supervivencia: ya usaste tu único cambio permitido (0 de 1 restantes)."
                    return
                }
            }
        }

        val nextRescheduleCount = if (isEditing && effectiveMode == ChecklistMode.SURVIVAL && changedExistingSurvival) {
            state.rescheduleCount + 1
        } else if (isEditing && state.wasOverdue && dateOrTimeChanged) {
            state.rescheduleCount + 1
        } else {
            state.rescheduleCount
        }

        val entity = ChecklistTaskEntity(
            id = state.editingTaskId,
            title = trimmedTitle,
            note = trimmedNote,
            isCompleted = false,
            mode = effectiveMode,
            dueAtMillis = dueMillis,
            rescheduleCount = nextRescheduleCount,
            createdAtMillis = if (state.createdAtMillis > 0L) state.createdAtMillis else System.currentTimeMillis()
        )

        viewModelScope.launch {
            repository.saveChecklistTask(entity)
            _nowMillis.value = System.currentTimeMillis()
            _taskEditorState.value = TaskEditorState(isOpen = false)
            _snackbarMessage.value = when {
                isEditing && effectiveMode == ChecklistMode.SURVIVAL && changedExistingSurvival ->
                    "Supervivencia: cambio guardado (te quedan 0 cambios)."
                isEditing -> "Tarea actualizada"
                entity.mode == ChecklistMode.HARDCORE ->
                    "Tarea guardada (Hardcore: 0 cambios permitidos)"
                entity.mode == ChecklistMode.SURVIVAL ->
                    "Tarea guardada (Supervivencia: 1 cambio permitido)"
                else -> "Tarea guardada (Creativo: cambios ilimitados)"
            }
        }
    }

    fun toggleChecklistTask(task: ChecklistTaskEntity) {
        if (task.mode == ChecklistMode.HARDCORE && task.isCompleted) {
            _snackbarMessage.value = "Hardcore: 0 cambios permitidos. Las tareas realizadas no se pueden desmarcar."
            return
        }
        viewModelScope.launch {
            repository.toggleChecklistTask(task)
            _nowMillis.value = System.currentTimeMillis()
        }
    }

    fun deleteChecklistTask(task: ChecklistTaskEntity) {
        if (task.mode == ChecklistMode.HARDCORE) {
            _snackbarMessage.value = "Hardcore: 0 cambios permitidos. No se puede eliminar ni modificar."
            return
        }
        if (task.mode == ChecklistMode.SURVIVAL && task.rescheduleCount >= 1) {
            _snackbarMessage.value = "Supervivencia: ya usaste tu único cambio permitido (0 de 1 restantes). No se puede eliminar."
            return
        }
        viewModelScope.launch {
            repository.deleteChecklistTask(task.id)
            _nowMillis.value = System.currentTimeMillis()
            _snackbarMessage.value = "Tarea eliminada"
        }
    }

    fun clearCompletedChecklistTasks(section: ChecklistSection = _checklistSection.value) {
        val sectionTasks = if (section.mode == null) {
            uiState.value.checklistTasks
        } else {
            uiState.value.checklistTasks.filter { it.mode == section.mode }
        }
        val completedCount = sectionTasks.count { it.isCompleted }
        if (completedCount == 0) {
            _snackbarMessage.value = "No hay tareas realizadas por vaciar en ${section.label}."
            return
        }
        viewModelScope.launch {
            repository.clearCompletedChecklistTasks(section.mode)
            _nowMillis.value = System.currentTimeMillis()
            _snackbarMessage.value = if (section.mode == null) {
                "Check list vaciado"
            } else {
                "Check list ${section.label} vaciado"
            }
        }
    }

    fun openSettings() {
        refreshPermissions()
        _snackbarMessage.value = null
        _prefsState.value = _prefsState.value.copy(
            isSettingsOpen = true,
            previewFeedbackMessage = null
        )
    }

    fun closeSettings() {
        _prefsState.value = _prefsState.value.copy(
            isSettingsOpen = false,
            previewFeedbackMessage = null
        )
    }

    fun updateUserName(newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) {
            _snackbarMessage.value = "Escribe un nombre válido."
            return
        }
        _prefsState.value = _prefsState.value.copy(
            userName = cleanName,
            hasCompletedOnboarding = true
        )
        onPersistOnboarding(cleanName, true)
        _snackbarMessage.value = "Nombre actualizado a $cleanName"
    }

    fun updateDefaultAlarmSound(uri: String, title: String) {
        _prefsState.value = _prefsState.value.copy(
            hasChosenAlarmSoundOnce = true,
            defaultAlarmSoundUri = uri,
            defaultAlarmSoundTitle = title
        )
        onPersistAlarmSound(uri, title)
        _snackbarMessage.value = "Sonido de alarma guardado: $title"
    }

    fun setThemeMode(mode: ThemeMode) {
        _prefsState.value = _prefsState.value.copy(themeMode = mode)
        onPersistThemeMode(mode)
    }

    fun toggleThemeMode(currentlyDark: Boolean) {
        val next = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(next)
    }

    fun createGuidedTask(draft: GuidedTaskDraft) {
        viewModelScope.launch {
            val combinedNote = listOf(draft.description, draft.scheduleSummary)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            repository.addChecklistTask(
                title = draft.title,
                note = combinedNote,
                isHighPriority = draft.disciplineMode == ChecklistMode.HARDCORE,
                mode = draft.disciplineMode,
                dueAtMillis = draft.dueAtMillis
            )
            if (draft.createReminderAlarm && draft.dueAtMillis != null) {
                val prefs = _prefsState.value
                val item = AgendaItemEntity(
                    title = draft.title,
                    notes = combinedNote,
                    triggerAtMillis = draft.dueAtMillis,
                    alertMode = AlertMode.ALARM,
                    repeatRule = draft.scheduleMode.repeatRule,
                    category = AgendaCategory.PERSONAL,
                    isAlarmActive = true,
                    soundUri = prefs.defaultAlarmSoundUri,
                    soundTitle = prefs.defaultAlarmSoundTitle
                )
                repository.saveItem(item)
            }
            _nowMillis.value = System.currentTimeMillis()
            _snackbarMessage.value = if (draft.createReminderAlarm && draft.dueAtMillis != null) {
                "Tarea «${draft.title}» creada con aviso programado."
            } else {
                "Tarea «${draft.title}» añadida a tu Check list."
            }
        }
    }

    fun sendPreviewTaskNotification() {
        refreshPermissions()
        val soundResult = alarmScheduler.playPreviewNotificationSound()
        if (!alarmScheduler.hasNotificationPermission()) {
            val msg = soundResult.warningMessage
                ?: "Tono probado. Activa las notificaciones para Memento en Ajustes del teléfono."
            _prefsState.value = _prefsState.value.copy(previewFeedbackMessage = msg)
            _snackbarMessage.value = msg
            return
        }
        val sampleDueMillis = System.currentTimeMillis() + 3L * 3_600_000L
        val posted = alarmScheduler.showTaskSpoilerNotification(
            taskId = 999_001L,
            taskTitle = "Revisar apuntes de clase",
            dueAtMillis = sampleDueMillis,
            notifIdOffset = 0
        )
        val msg = when {
            !posted -> "No se pudo mostrar la notificación. Revisa los permisos de Memento en Ajustes del teléfono."
            soundResult.warningMessage != null -> "Notificación enviada. ${soundResult.warningMessage}"
            else -> "Notificación de prueba enviada. Desliza la barra superior para verla."
        }
        _prefsState.value = _prefsState.value.copy(previewFeedbackMessage = msg)
        _snackbarMessage.value = msg
    }

    fun sendPreviewAlarmNotification() {
        refreshPermissions()
        val soundResult = alarmScheduler.playPreviewAlarmSound(_prefsState.value.defaultAlarmSoundUri)
        if (!alarmScheduler.hasNotificationPermission()) {
            val msg = soundResult.warningMessage
                ?: "Alarma probada. Activa las notificaciones para Memento en Ajustes del teléfono."
            _prefsState.value = _prefsState.value.copy(previewFeedbackMessage = msg)
            _snackbarMessage.value = msg
            return
        }
        val posted = alarmScheduler.showPreviewAlarmNotification(
            title = "Despertar y repasar",
            notes = "Vista previa de tu alarma en Memento",
            soundUriString = _prefsState.value.defaultAlarmSoundUri
        )
        val msg = when {
            !posted -> "No se pudo mostrar la alarma. Revisa los permisos de Memento en Ajustes del teléfono."
            soundResult.warningMessage != null -> "Alarma de prueba enviada. ${soundResult.warningMessage}"
            else -> "Alarma de prueba enviada. Desliza la barra superior para verla."
        }
        _prefsState.value = _prefsState.value.copy(previewFeedbackMessage = msg)
        _snackbarMessage.value = msg
    }

    fun startTutorial() {
        _selectedTab.value = MainTab.CHECKLIST
        _prefsState.value = _prefsState.value.copy(
            isSettingsOpen = false,
            isTutorialActive = true,
            tutorialStep = 0
        )
    }

    fun advanceTutorial() {
        val next = _prefsState.value.tutorialStep + 1
        if (next >= 6) {
            finishTutorial()
        } else {
            _selectedTab.value = if (next == 5) MainTab.CALENDAR else MainTab.CHECKLIST
            _prefsState.value = _prefsState.value.copy(tutorialStep = next)
        }
    }

    fun skipTutorial() {
        finishTutorial()
    }

    private fun finishTutorial() {
        _prefsState.value = _prefsState.value.copy(
            hasSeenTutorial = true,
            isTutorialActive = false,
            tutorialStep = 0
        )
        _selectedTab.value = MainTab.CHECKLIST
        onPersistTutorialSeen()
    }

    fun reopenOnboardingGuide() {
        startTutorial()
    }

    fun logoutSession() {
        _prefsState.value = _prefsState.value.copy(
            userName = "",
            hasCompletedOnboarding = false,
            hasSeenTutorial = false,
            isTutorialActive = false,
            tutorialStep = 0,
            isSettingsOpen = false,
            previewFeedbackMessage = null
        )
        onPersistOnboarding("", false)
        onPersistTutorialReset()
        _selectedTab.value = MainTab.CHECKLIST
    }

    fun completeOnboarding(name: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val shouldStartTutorial = !_prefsState.value.hasSeenTutorial
        if (shouldStartTutorial) {
            _selectedTab.value = MainTab.CHECKLIST
        }
        _prefsState.value = _prefsState.value.copy(
            userName = cleanName,
            hasCompletedOnboarding = true,
            isTutorialActive = if (shouldStartTutorial) true else _prefsState.value.isTutorialActive,
            tutorialStep = if (shouldStartTutorial) 0 else _prefsState.value.tutorialStep
        )
        onPersistOnboarding(cleanName, true)
    }

    fun requestNewAlarm() {
        if (!_prefsState.value.hasChosenAlarmSoundOnce) {
            _prefsState.value = _prefsState.value.copy(isFirstAlarmSoundPickerOpen = true)
        } else {
            openNewEventEditor(defaultMode = AlertMode.ALARM)
        }
    }

    fun confirmFirstAlarmSound(uri: String, title: String) {
        _prefsState.value = _prefsState.value.copy(
            hasChosenAlarmSoundOnce = true,
            defaultAlarmSoundUri = uri,
            defaultAlarmSoundTitle = title,
            isFirstAlarmSoundPickerOpen = false
        )
        onPersistAlarmSound(uri, title)
        openNewEventEditor(defaultMode = AlertMode.ALARM)
    }

    fun dismissFirstAlarmSoundPicker() {
        _prefsState.value = _prefsState.value.copy(isFirstAlarmSoundPickerOpen = false)
    }

    fun openNewEventEditor(
        initialDate: AgendaDate = _selectedDate.value,
        defaultMode: AlertMode = AlertMode.NOTIFICATION
    ) {
        val nowTime = AgendaTime.fromMillis(System.currentTimeMillis() + 30 * 60_000L)
        val prefs = _prefsState.value
        _editorState.value = EventEditorState(
            isOpen = true,
            date = initialDate,
            time = nowTime,
            alertMode = defaultMode,
            soundUri = prefs.defaultAlarmSoundUri,
            soundTitle = prefs.defaultAlarmSoundTitle
        )
    }

    fun openEditEventEditor(item: AgendaItemEntity) {
        _editorState.value = EventEditorState(
            isOpen = true,
            editingItemId = item.id,
            title = item.title,
            notes = item.notes,
            date = AgendaDate.fromMillis(item.triggerAtMillis),
            time = AgendaTime.fromMillis(item.triggerAtMillis),
            alertMode = item.alertMode,
            leadMinutes = item.leadMinutes,
            repeatRule = item.repeatRule,
            category = item.category,
            soundUri = item.soundUri,
            soundTitle = item.soundTitle
        )
    }

    fun closeEditor() {
        _editorState.value = EventEditorState(isOpen = false)
    }

    fun updateEditor(transform: (EventEditorState) -> EventEditorState) {
        _editorState.value = transform(_editorState.value)
    }

    fun saveEditorEvent() {
        val state = _editorState.value
        val trimmedTitle = state.title.trim()
        if (trimmedTitle.isEmpty()) {
            _snackbarMessage.value = "Escribe un título para tu recordatorio."
            return
        }

        val triggerMillis = state.date.toMillis(state.time.hour, state.time.minute)
        val item = AgendaItemEntity(
            id = state.editingItemId,
            title = trimmedTitle,
            notes = state.notes.trim(),
            triggerAtMillis = triggerMillis,
            leadMinutes = state.leadMinutes,
            alertMode = state.alertMode,
            repeatRule = state.repeatRule,
            category = state.category,
            isCompleted = false,
            isAlarmActive = true,
            soundUri = state.soundUri,
            soundTitle = state.soundTitle
        )

        if (item.alertMode == AlertMode.ALARM && state.soundUri.isNotBlank()) {
            _prefsState.value = _prefsState.value.copy(
                hasChosenAlarmSoundOnce = true,
                defaultAlarmSoundUri = state.soundUri,
                defaultAlarmSoundTitle = state.soundTitle
            )
            onPersistAlarmSound(state.soundUri, state.soundTitle)
        }

        viewModelScope.launch {
            repository.saveItem(item)
            _selectedDate.value = state.date
            _displayedMonthYear.value = state.date.year to state.date.month
            _editorState.value = EventEditorState(isOpen = false)
            _snackbarMessage.value = if (item.alertMode == AlertMode.ALARM) {
                "Alarma guardada y programada"
            } else {
                "Recordatorio guardado y programado"
            }
        }
    }

    fun toggleComplete(item: AgendaItemEntity) {
        viewModelScope.launch {
            repository.toggleComplete(item)
        }
    }

    fun toggleAlarmActive(item: AgendaItemEntity) {
        viewModelScope.launch {
            repository.toggleAlarmActive(item)
        }
    }

    fun deleteItem(itemId: Long) {
        viewModelScope.launch {
            repository.deleteItem(itemId)
            if (_editorState.value.editingItemId == itemId) {
                _editorState.value = EventEditorState(isOpen = false)
            }
            if (_focusedAlertItemId.value == itemId) {
                _focusedAlertItemId.value = null
            }
            _snackbarMessage.value = "Eliminado de tu agenda"
        }
    }

    fun focusItemFromNotification(itemId: Long) {
        if (itemId > 0L) {
            _focusedAlertItemId.value = itemId
        }
    }

    fun dismissFocusedAlert() {
        alarmScheduler.stopActiveSound()
        _focusedAlertItemId.value = null
    }

    fun snoozeFocusedAlert(item: AgendaItemEntity) {
        alarmScheduler.stopActiveSound()
        alarmScheduler.scheduleSnooze(
            itemId = item.id,
            title = item.title,
            notes = item.notes,
            alertMode = item.alertMode,
            soundUri = item.soundUri,
            minutes = 10
        )
        _focusedAlertItemId.value = null
        _snackbarMessage.value = "Pospuesto 10 minutos"
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    private data class CoreState(
        val tab: MainTab,
        val date: AgendaDate,
        val year: Int,
        val month: Int,
        val items: List<AgendaItemEntity>
    )

    private data class ChecklistState(
        val section: ChecklistSection,
        val nowMillis: Long,
        val tasks: List<ChecklistTaskEntity>
    )

    private data class UserPrefsState(
        val userName: String,
        val hasCompletedOnboarding: Boolean,
        val hasSeenTutorial: Boolean = true,
        val isTutorialActive: Boolean = false,
        val tutorialStep: Int = 0,
        val hasChosenAlarmSoundOnce: Boolean,
        val defaultAlarmSoundUri: String,
        val defaultAlarmSoundTitle: String,
        val isFirstAlarmSoundPickerOpen: Boolean,
        val isSettingsOpen: Boolean = false,
        val previewFeedbackMessage: String? = null,
        val themeMode: ThemeMode = ThemeMode.SYSTEM
    )

    private data class MetaState(
        val notifPerm: Boolean,
        val exactPerm: Boolean,
        val editor: EventEditorState,
        val taskEditor: TaskEditorState,
        val prefs: UserPrefsState
    )
}

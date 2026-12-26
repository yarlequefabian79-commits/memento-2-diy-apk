package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.alarm.AlarmScheduler
import com.example.data.local.AuraDatabase
import com.example.data.repository.AgendaRepository
import com.example.ui.components.AlarmSoundPickerDialog
import com.example.ui.components.EventEditorBottomSheet
import com.example.ui.components.FilmGrainOverlay
import com.example.ui.components.FocusedAlarmAlertDialog
import com.example.ui.components.MementoOnboardingOverlay
import com.example.ui.components.MementoSplashOverlay
import com.example.ui.components.MementoSpotlightTutorial
import com.example.ui.components.TutorialTarget
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ChecklistScreen
import com.example.ui.screens.ClockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TaskEditorBottomSheet
import com.example.ui.state.AgendaViewModel
import com.example.ui.state.ChecklistSection
import com.example.ui.state.MainTab
import com.example.ui.theme.AuraAgendaTheme
import com.example.ui.theme.BottomBarDark
import com.example.ui.theme.BottomBarLight
import com.example.ui.theme.BubbleRed
import com.example.ui.theme.BubbleRedLight
import com.example.ui.theme.InkWhite
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MementoColors
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.ThemeMode
import com.example.util.AgendaDate
import com.example.widget.MementoCalendarWidgetProvider
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

class MainActivity : ComponentActivity() {

    private var activeViewModel: AgendaViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val prefs = getSharedPreferences("memento_prefs", Context.MODE_PRIVATE)
        val savedSectionName = prefs.getString("checklist_section", ChecklistSection.ALL.name)
        val initialSection = ChecklistSection.entries.firstOrNull { it.name == savedSectionName }
            ?: ChecklistSection.ALL
        val initialUserName = prefs.getString("user_name", "").orEmpty()
        val initialOnboardingDone = prefs.getBoolean("onboarding_completed", false) && initialUserName.isNotBlank()
        // If onboarding is not completed (new user, logout, or migration from old order),
        // always show the 6-step guide immediately after entering the name.
        val initialHasSeenTutorial = if (!initialOnboardingDone) {
            false
        } else {
            prefs.getBoolean("tutorial_seen_v2", false)
        }
        val initialSoundChosenOnce = prefs.getBoolean("alarm_sound_chosen_once", false)
        val defaultRawSoundUri = AlarmScheduler.defaultMementoAlarmUriString(applicationContext)
        val initialAlarmSoundUri = prefs.getString("alarm_sound_uri", "")
            ?.takeIf { it.isNotBlank() } ?: defaultRawSoundUri
        val initialAlarmSoundTitle = prefs.getString("alarm_sound_title", "")
            ?.takeIf { it.isNotBlank() } ?: "Pulso Memento"
        val savedThemeName = prefs.getString("theme_mode", ThemeMode.SYSTEM.name)
        val initialThemeMode = ThemeMode.entries.firstOrNull { it.name == savedThemeName }
            ?: ThemeMode.SYSTEM

        val db = AuraDatabase.getInstance(applicationContext)
        val scheduler = AlarmScheduler(applicationContext)
        scheduler.ensureNotificationChannels()
        val repository = AgendaRepository(
            agendaDao = db.agendaDao(),
            checklistDao = db.checklistDao(),
            alarmScheduler = scheduler
        )
        val initialFocusId = intent?.getLongExtra(AlarmScheduler.EXTRA_ITEM_ID, -1L) ?: -1L
        val initialOpenCalendar = intent?.getBooleanExtra(MementoCalendarWidgetProvider.EXTRA_OPEN_TAB_CALENDAR, false) == true
        val initialSelectedDateMillis = intent?.getLongExtra(MementoCalendarWidgetProvider.EXTRA_SELECTED_DATE_MILLIS, -1L) ?: -1L
        val initialOpenNewTask = intent?.getBooleanExtra(MementoCalendarWidgetProvider.EXTRA_OPEN_NEW_TASK, false) == true

        setContent {
            val agendaViewModel: AgendaViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        AgendaViewModel(
                            repository = repository,
                            alarmScheduler = scheduler,
                            initialSection = initialSection,
                            initialUserName = initialUserName,
                            initialHasCompletedOnboarding = initialOnboardingDone,
                            initialHasSeenTutorial = initialHasSeenTutorial,
                            initialHasChosenAlarmSoundOnce = initialSoundChosenOnce,
                            initialAlarmSoundUri = initialAlarmSoundUri,
                            initialAlarmSoundTitle = initialAlarmSoundTitle,
                            initialThemeMode = initialThemeMode,
                            onPersistSection = { section ->
                                prefs.edit().putString("checklist_section", section.name).apply()
                            },
                            onPersistOnboarding = { name, completed ->
                                prefs.edit()
                                    .putString("user_name", name)
                                    .putBoolean("onboarding_completed", completed)
                                    .apply()
                            },
                            onPersistTutorialSeen = {
                                prefs.edit()
                                    .putBoolean("tutorial_seen", true)
                                    .putBoolean("tutorial_seen_v2", true)
                                    .apply()
                            },
                            onPersistTutorialReset = {
                                prefs.edit()
                                    .putBoolean("tutorial_seen", false)
                                    .putBoolean("tutorial_seen_v2", false)
                                    .apply()
                            },
                            onPersistAlarmSound = { uri, title ->
                                prefs.edit()
                                    .putBoolean("alarm_sound_chosen_once", true)
                                    .putString("alarm_sound_uri", uri)
                                    .putString("alarm_sound_title", title)
                                    .apply()
                            },
                            onPersistThemeMode = { mode ->
                                prefs.edit().putString("theme_mode", mode.name).apply()
                            },
                            onWidgetDataChanged = {
                                MementoCalendarWidgetProvider.refreshAll(applicationContext)
                            }
                        )
                    }
                }
            )
            activeViewModel = agendaViewModel

            val uiState by agendaViewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val effectiveDark = when (uiState.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }

            SideEffect {
                val barStyle = if (effectiveDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            LaunchedEffect(initialFocusId, initialOpenCalendar, initialSelectedDateMillis, initialOpenNewTask) {
                if (initialFocusId > 0L) {
                    agendaViewModel.focusItemFromNotification(initialFocusId)
                }
                if (initialSelectedDateMillis > 0L) {
                    agendaViewModel.selectDate(AgendaDate.fromMillis(initialSelectedDateMillis))
                }
                if (initialOpenCalendar) {
                    agendaViewModel.selectTab(MainTab.CALENDAR)
                }
                if (initialOpenNewTask) {
                    val targetDate = if (initialSelectedDateMillis > 0L) {
                        AgendaDate.fromMillis(initialSelectedDateMillis)
                    } else {
                        AgendaDate.today()
                    }
                    agendaViewModel.selectTab(MainTab.CALENDAR)
                    agendaViewModel.openNewTaskEditor(defaultMode = null, initialDate = targetDate)
                }
            }

            AuraAgendaTheme(themeMode = uiState.themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AuraAgendaApp(viewModel = agendaViewModel)
                    FilmGrainOverlay(opacity = 0.20f)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val itemId = intent.getLongExtra(AlarmScheduler.EXTRA_ITEM_ID, -1L)
        if (itemId > 0L) {
            activeViewModel?.focusItemFromNotification(itemId)
        }
        val selectedDateMillis = intent.getLongExtra(MementoCalendarWidgetProvider.EXTRA_SELECTED_DATE_MILLIS, -1L)
        if (selectedDateMillis > 0L) {
            activeViewModel?.selectDate(AgendaDate.fromMillis(selectedDateMillis))
        }
        if (intent.getBooleanExtra(MementoCalendarWidgetProvider.EXTRA_OPEN_TAB_CALENDAR, false)) {
            activeViewModel?.selectTab(MainTab.CALENDAR)
        }
        if (intent.getBooleanExtra(MementoCalendarWidgetProvider.EXTRA_OPEN_NEW_TASK, false)) {
            val targetDate = if (selectedDateMillis > 0L) {
                AgendaDate.fromMillis(selectedDateMillis)
            } else {
                AgendaDate.today()
            }
            activeViewModel?.selectTab(MainTab.CALENDAR)
            activeViewModel?.openNewTaskEditor(defaultMode = null, initialDate = targetDate)
        }
    }
}

private val PRIMARY_NAV_TABS = listOf(
    MainTab.CLOCK,
    MainTab.CHECKLIST,
    MainTab.CALENDAR,
    MainTab.ASSISTANT
)

@Composable
private fun AuraAgendaApp(viewModel: AgendaViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    val tutorialTargets = remember { mutableStateMapOf<TutorialTarget, Rect>() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    // Request notification permission politely after splash, name onboarding & tutorial finish
    LaunchedEffect(showSplash, uiState.hasCompletedOnboarding, uiState.isTutorialActive) {
        if (!showSplash && uiState.hasCompletedOnboarding && !uiState.isTutorialActive &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !uiState.hasNotificationPermission
        ) {
            val prefs = context.getSharedPreferences("memento_prefs", Context.MODE_PRIVATE)
            val alreadyPrompted = prefs.getBoolean("notif_prompted_once", false)
            if (!alreadyPrompted) {
                prefs.edit().putBoolean("notif_prompted_once", true).apply()
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.selectedTab) {
        snackbarHostState.currentSnackbarData?.dismiss()
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    BackHandler(enabled = uiState.selectedTab != MainTab.CHECKLIST) {
        viewModel.selectTab(MainTab.CHECKLIST)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MementoColors.background)
    ) {
        val useNavRail = maxWidth >= 600.dp
        val isDarkCanvas = MementoColors.isDark

        // Ambient warm crimson-amber radial glow fading smoothly from top into obsidian
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDarkCanvas) {
                        listOf(
                            Color(0xFF4A181F).copy(alpha = 0.52f),
                            Color(0xFF281214).copy(alpha = 0.24f),
                            Color.Transparent
                        )
                    } else {
                        listOf(
                            Color(0xFFEF233C).copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    },
                    center = Offset(size.width * 0.72f, size.height * 0.06f),
                    radius = size.width * 0.92f
                ),
                center = Offset(size.width * 0.72f, size.height * 0.06f),
                radius = size.width * 0.92f
            )
            if (isDarkCanvas) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF3E2610).copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.16f, size.height * 0.12f),
                        radius = size.width * 0.65f
                    ),
                    center = Offset(size.width * 0.16f, size.height * 0.12f),
                    radius = size.width * 0.65f
                )
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Horizontal
            ),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState)
            },
            topBar = {
                val currentIsDark = MementoColors.isDark
                MementoTopBar(
                    isDark = currentIsDark,
                    onToggleTheme = { viewModel.toggleThemeMode(currentIsDark) },
                    onOpenSettings = viewModel::openSettings
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    MementoScoopedBottomBar(
                        selectedTab = uiState.selectedTab,
                        onSelectTab = viewModel::selectTab,
                        onRegisterBarBounds = { rect ->
                            tutorialTargets[TutorialTarget.NAV_TABS] = rect
                        }
                    )
                }
            },
            floatingActionButton = {
                val fabShape = RoundedCornerShape(18.dp)
                when (uiState.selectedTab) {
                    MainTab.CLOCK -> FloatingActionButton(
                        onClick = viewModel::requestNewAlarm,
                        shape = fabShape,
                        containerColor = BubbleRed,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("fab_new_alarm")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Nueva alarma",
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    MainTab.CHECKLIST -> FloatingActionButton(
                        onClick = { viewModel.openNewTaskEditor() },
                        shape = fabShape,
                        containerColor = BubbleRed,
                        contentColor = Color.White,
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                tutorialTargets[TutorialTarget.FAB_NEW_TASK] = coords.boundsInRoot()
                            }
                            .testTag("fab_new_task")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Nueva tarea",
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    MainTab.CALENDAR -> FloatingActionButton(
                        onClick = {
                            viewModel.openNewTaskEditor(defaultMode = null, initialDate = uiState.selectedDate)
                        },
                        shape = fabShape,
                        containerColor = BubbleRed,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("fab_new_event")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EditCalendar,
                            contentDescription = "Nueva tarea",
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    MainTab.ASSISTANT -> { /* Local planner screen stays uncluttered without FAB */ }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    MementoNavRail(
                        selectedTab = uiState.selectedTab,
                        onSelectTab = viewModel::selectTab,
                        onRegisterRailBounds = { rect ->
                            tutorialTargets[TutorialTarget.NAV_TABS] = rect
                        }
                    )
                }

                val reducedMotion = LocalReducedMotion.current
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    AnimatedContent(
                        targetState = uiState.selectedTab,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                    slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 28 }) togetherWith
                                    fadeOut(tween(150))
                            }
                        },
                        label = "tab_content_transition"
                    ) { activeTab ->
                        when (activeTab) {
                            MainTab.CLOCK -> ClockScreen(
                                uiState = uiState,
                                onCreateAlarm = viewModel::requestNewAlarm,
                                onEditItem = viewModel::openEditEventEditor,
                                onToggleComplete = viewModel::toggleComplete,
                                onToggleAlarmActive = viewModel::toggleAlarmActive,
                                onDeleteItem = viewModel::deleteItem,
                                modifier = Modifier.fillMaxSize()
                            )

                            MainTab.CHECKLIST -> ChecklistScreen(
                                uiState = uiState,
                                onSelectSection = viewModel::selectChecklistSection,
                                onOpenNewTask = { viewModel.openNewTaskEditor() },
                                onEditTask = viewModel::openEditTaskEditor,
                                onToggleTask = viewModel::toggleChecklistTask,
                                onDeleteTask = viewModel::deleteChecklistTask,
                                onClearCompleted = viewModel::clearCompletedChecklistTasks,
                                onRequestNotificationPermission = requestNotifications,
                                isTutorialCheckboxStep = uiState.isTutorialActive && uiState.tutorialStep == 3,
                                onRegisterTutorialTarget = { target, rect ->
                                    tutorialTargets[target] = rect
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            MainTab.CALENDAR -> CalendarScreen(
                                uiState = uiState,
                                onSelectDate = viewModel::selectDate,
                                onShiftMonth = viewModel::shiftMonth,
                                onJumpToToday = viewModel::jumpToToday,
                                onAddTaskForSelectedDate = {
                                    viewModel.openNewTaskEditor(defaultMode = null, initialDate = uiState.selectedDate)
                                },
                                onEditChecklistTask = viewModel::openEditTaskEditor,
                                onToggleChecklistTask = viewModel::toggleChecklistTask,
                                onDeleteChecklistTask = viewModel::deleteChecklistTask,
                                onRequestNotificationPermission = requestNotifications,
                                onRegisterCalendarTarget = { rect ->
                                    tutorialTargets[TutorialTarget.CALENDAR_GRID] = rect
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            MainTab.ASSISTANT -> AssistantScreen(
                                uiState = uiState,
                                onRefreshNow = viewModel::refreshAssistantNow,
                                onToggleTask = viewModel::toggleChecklistTask,
                                onRescheduleTask = viewModel::rescheduleTaskFromAssistant,
                                onDeleteTask = viewModel::deleteChecklistTask,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.taskEditorState.isOpen) {
        TaskEditorBottomSheet(
            state = uiState.taskEditorState,
            onUpdate = viewModel::updateTaskEditor,
            onSave = viewModel::saveTaskFromEditor,
            onDismiss = viewModel::closeTaskEditor
        )
    }

    if (uiState.editorState.isOpen) {
        EventEditorBottomSheet(
            state = uiState.editorState,
            onUpdate = viewModel::updateEditor,
            onSave = viewModel::saveEditorEvent,
            onDelete = viewModel::deleteItem,
            onDismiss = viewModel::closeEditor
        )
    }

    if (uiState.isFirstAlarmSoundPickerOpen) {
        AlarmSoundPickerDialog(
            title = "Elige el sonido de tu alarma",
            subtitle = "Como es tu primera alarma en Memento, escoge el tono con el que sonará.",
            initialSoundUri = uiState.defaultAlarmSoundUri,
            onConfirm = viewModel::confirmFirstAlarmSound,
            onDismiss = viewModel::dismissFirstAlarmSoundPicker
        )
    }

    uiState.focusedAlertItem?.let { alertItem ->
        FocusedAlarmAlertDialog(
            item = alertItem,
            onSnooze = { viewModel.snoozeFocusedAlert(alertItem) },
            onComplete = {
                viewModel.toggleComplete(alertItem)
                viewModel.dismissFocusedAlert()
            },
            onDismiss = viewModel::dismissFocusedAlert
        )
    }

    if (uiState.isSettingsOpen) {
        SettingsScreen(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            onClose = viewModel::closeSettings,
            onUpdateUserName = viewModel::updateUserName,
            onUpdateDefaultAlarmSound = viewModel::updateDefaultAlarmSound,
            onSendPreviewTaskNotification = viewModel::sendPreviewTaskNotification,
            onSendPreviewAlarmNotification = viewModel::sendPreviewAlarmNotification,
            onRequestNotificationPermission = requestNotifications,
            onChangeThemeMode = viewModel::setThemeMode,
            onReplayGuide = viewModel::reopenOnboardingGuide,
            onReplaySplash = {
                viewModel.closeSettings()
                showSplash = true
            },
            onLogout = viewModel::logoutSession
        )
    }

    if (!showSplash && !uiState.hasCompletedOnboarding) {
        MementoOnboardingOverlay(
            initialName = uiState.userName,
            onComplete = viewModel::completeOnboarding
        )
    }

    if (!showSplash && uiState.hasCompletedOnboarding && uiState.isTutorialActive) {
        MementoSpotlightTutorial(
            stepIndex = uiState.tutorialStep,
            targetBounds = tutorialTargets,
            onNext = viewModel::advanceTutorial,
            onSkip = viewModel::skipTutorial
        )
    }

    if (showSplash) {
        MementoSplashOverlay(
            onFinished = { showSplash = false }
        )
    }
}

@Composable
private fun MementoTopBar(
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = MementoColors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("memento_top_bar"),
        color = if (isDark) Color.Transparent else colors.topBar.copy(alpha = 0.96f),
        shadowElevation = if (isDark) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0A0608),
                    border = BorderStroke(1.dp, colors.divider.copy(alpha = 0.55f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_pitagoras_logo),
                        contentDescription = "Logo oficial de Memento",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("top_bar_logo")
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = stringResource(R.string.top_bar_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            letterSpacing = 3.8.sp
                        ),
                        color = colors.inkPrimary,
                        maxLines = 1,
                        modifier = Modifier.testTag("top_bar_title")
                    )
                    Text(
                        text = stringResource(R.string.top_bar_subtitle),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.6.sp
                        ),
                        color = colors.muted,
                        maxLines = 1,
                        modifier = Modifier.testTag("top_bar_subtitle")
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("top_bar_theme_toggle_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color.White.copy(alpha = 0.05f) else colors.cardSoft)
                                .border(1.dp, colors.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = if (isDark) "Cambiar a modo claro" else "Cambiar a modo oscuro",
                                tint = colors.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("top_bar_settings_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color.White.copy(alpha = 0.05f) else colors.cardSoft)
                                .border(1.dp, colors.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.action_settings),
                                tint = colors.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = if (isDark) Color.White.copy(alpha = 0.07f) else colors.cardBorder
            )
        }
    }
}

@Composable
private fun MementoScoopedBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onRegisterBarBounds: (Rect) -> Unit
) {
    val colors = MementoColors
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val tabCount = PRIMARY_NAV_TABS.size
    val activeIndex = PRIMARY_NAV_TABS.indexOf(selectedTab).coerceAtLeast(0)

    val animatedIndex by animateFloatAsState(
        targetValue = activeIndex.toFloat(),
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "scoop_active_index"
    )

    val barBgColor = if (colors.isDark) BottomBarDark else BottomBarLight
    val barBorderColor = if (colors.isDark) Color.White.copy(alpha = 0.10f) else colors.cardBorder
    val bubbleBgColor = if (colors.isDark) Color(0xFF2B1418) else Color(0xFFFFFFFF)
    val bubbleRingColor = if (colors.isDark) BubbleRed else BubbleRed
    val bubbleIconTint = if (colors.isDark) BubbleRedLight else BubbleRed

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .height(88.dp)
                .onGloballyPositioned { coords ->
                    onRegisterBarBounds(coords.boundsInRoot())
                }
                .testTag("memento_bottom_bar")
        ) {
            val totalWidthPx = with(density) { maxWidth.toPx() }
            val slotWidthPx = totalWidthPx / tabCount
            val barTopPx = with(density) { 24.dp.toPx() }
            val barHeightPx = with(density) { 64.dp.toPx() }
            val cornerPx = with(density) { 20.dp.toPx() }
            val scoopHalfWidthPx = with(density) { 42.dp.toPx() }
            val scoopDepthPx = with(density) { 30.dp.toPx() }
            val centerXPx = (animatedIndex + 0.5f) * slotWidthPx

            // Scooped rounded bar background matching reference silhouette in Memento colors
            Canvas(modifier = Modifier.fillMaxSize()) {
                val left = 0f
                val right = size.width
                val top = barTopPx
                val bottom = barTopPx + barHeightPx
                val scoopLeft = (centerXPx - scoopHalfWidthPx).coerceAtLeast(left + cornerPx * 0.45f)
                val scoopRight = (centerXPx + scoopHalfWidthPx).coerceAtMost(right - cornerPx * 0.45f)

                val path = Path().apply {
                    moveTo(left + cornerPx, top)
                    lineTo(scoopLeft, top)
                    cubicTo(
                        scoopLeft + scoopHalfWidthPx * 0.36f, top,
                        centerXPx - scoopHalfWidthPx * 0.58f, top + scoopDepthPx,
                        centerXPx, top + scoopDepthPx
                    )
                    cubicTo(
                        centerXPx + scoopHalfWidthPx * 0.58f, top + scoopDepthPx,
                        scoopRight - scoopHalfWidthPx * 0.36f, top,
                        scoopRight, top
                    )
                    lineTo(right - cornerPx, top)
                    quadraticTo(right, top, right, top + cornerPx)
                    lineTo(right, bottom - cornerPx)
                    quadraticTo(right, bottom, right - cornerPx, bottom)
                    lineTo(left + cornerPx, bottom)
                    quadraticTo(left, bottom, left, bottom - cornerPx)
                    lineTo(left, top + cornerPx)
                    quadraticTo(left, top, left + cornerPx, top)
                    close()
                }

                // Soft elevation shadow beneath scooped bar
                drawContext.canvas.save()
                drawContext.canvas.translate(0f, 3.dp.toPx())
                drawPath(
                    path = path,
                    color = Color.Black.copy(alpha = if (colors.isDark) 0.34f else 0.12f),
                    style = Fill
                )
                drawContext.canvas.restore()

                drawPath(path = path, color = barBgColor, style = Fill)
                drawPath(path = path, color = barBorderColor, style = Stroke(width = 1.dp.toPx()))
            }

            // Elevated circular active bubble hovering inside the curved scoop
            val bubbleSize = 54.dp
            val bubbleSizePx = with(density) { bubbleSize.toPx() }
            val activeIcon = when (selectedTab) {
                MainTab.CLOCK -> Icons.Filled.Schedule
                MainTab.CHECKLIST -> Icons.Filled.CheckBox
                MainTab.CALENDAR -> Icons.Filled.CalendarMonth
                MainTab.ASSISTANT -> Icons.Filled.AutoAwesome
            }
            val activeLabel = when (selectedTab) {
                MainTab.CLOCK -> stringResource(R.string.nav_clock)
                MainTab.CHECKLIST -> stringResource(R.string.nav_checklist)
                MainTab.CALENDAR -> stringResource(R.string.nav_calendar)
                MainTab.ASSISTANT -> stringResource(R.string.nav_assistant)
            }

            Surface(
                shape = CircleShape,
                color = bubbleBgColor,
                border = BorderStroke(3.dp, bubbleRingColor),
                shadowElevation = if (colors.isDark) 10.dp else 7.dp,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (centerXPx - bubbleSizePx / 2f).toInt(),
                            y = (barTopPx - bubbleSizePx * 0.52f).toInt()
                        )
                    }
                    .size(bubbleSize)
                    .testTag("nav_floating_bubble")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BubbleRed.copy(alpha = if (colors.isDark) 0.24f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = activeIcon,
                            contentDescription = activeLabel,
                            tint = bubbleIconTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Tab touch targets & labels inside the scooped bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PRIMARY_NAV_TABS.forEach { tab ->
                    val selected = selectedTab == tab
                    val label = when (tab) {
                        MainTab.CLOCK -> stringResource(R.string.nav_clock)
                        MainTab.CHECKLIST -> stringResource(R.string.nav_checklist)
                        MainTab.CALENDAR -> stringResource(R.string.nav_calendar)
                        MainTab.ASSISTANT -> stringResource(R.string.nav_assistant)
                    }
                    val inactiveIcon = when (tab) {
                        MainTab.CLOCK -> Icons.Outlined.Schedule
                        MainTab.CHECKLIST -> Icons.Outlined.CheckBox
                        MainTab.CALENDAR -> Icons.Outlined.CalendarMonth
                        MainTab.ASSISTANT -> Icons.Outlined.AutoAwesome
                    }
                    val labelColor by animateColorAsState(
                        targetValue = when {
                            selected && colors.isDark -> BubbleRedLight
                            selected -> colors.inkPrimary
                            else -> colors.muted
                        },
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        label = "scoop_label_${tab.name}"
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { onSelectTab(tab) }
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Column(
                            modifier = Modifier.padding(bottom = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (!selected) {
                                Icon(
                                    imageVector = inactiveIcon,
                                    contentDescription = label,
                                    tint = colors.muted,
                                    modifier = Modifier.size(21.dp)
                                )
                            } else {
                                Spacer(modifier = Modifier.height(21.dp))
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    letterSpacing = 0.1.sp
                                ),
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MementoNavRail(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onRegisterRailBounds: (Rect) -> Unit
) {
    val colors = MementoColors
    val railBg = if (colors.isDark) BottomBarDark else BottomBarLight
    val railContent = if (colors.isDark) InkWhite else colors.inkPrimary
    val unselectedTint = if (colors.isDark) Color.White.copy(alpha = 0.8f) else colors.muted
    val selectedTextTint = if (colors.isDark) BubbleRedLight else colors.redPrimary

    NavigationRail(
        containerColor = railBg,
        contentColor = railContent,
        modifier = Modifier
            .onGloballyPositioned { coords ->
                onRegisterRailBounds(coords.boundsInRoot())
            }
            .testTag("memento_nav_rail")
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        PRIMARY_NAV_TABS.forEach { tab ->
            val selected = selectedTab == tab
            val label = when (tab) {
                MainTab.CLOCK -> stringResource(R.string.nav_clock)
                MainTab.CHECKLIST -> stringResource(R.string.nav_checklist)
                MainTab.CALENDAR -> stringResource(R.string.nav_calendar)
                MainTab.ASSISTANT -> stringResource(R.string.nav_assistant)
            }
            val icon = when (tab) {
                MainTab.CLOCK -> if (selected) Icons.Filled.Schedule else Icons.Outlined.Schedule
                MainTab.CHECKLIST -> if (selected) Icons.Filled.CheckBox else Icons.Outlined.CheckBox
                MainTab.CALENDAR -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
                MainTab.ASSISTANT -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = label
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = selectedTextTint,
                    indicatorColor = BubbleRed,
                    unselectedIconColor = unselectedTint,
                    unselectedTextColor = unselectedTint
                ),
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
            )
        }
    }
}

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
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckBox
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
import androidx.compose.ui.geometry.Rect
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

            LaunchedEffect(initialFocusId) {
                if (initialFocusId > 0L) {
                    agendaViewModel.focusItemFromNotification(initialFocusId)
                }
            }

            AuraAgendaTheme(themeMode = uiState.themeMode) {
                AuraAgendaApp(viewModel = agendaViewModel)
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MementoColors.background,
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Horizontal
            ),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                when (uiState.selectedTab) {
                    MainTab.CLOCK -> FloatingActionButton(
                        onClick = viewModel::requestNewAlarm,
                        containerColor = RedPrimary,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("fab_new_alarm")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccessAlarm,
                            contentDescription = "Nueva alarma"
                        )
                    }

                    MainTab.CHECKLIST -> FloatingActionButton(
                        onClick = { viewModel.openNewTaskEditor() },
                        containerColor = RedPrimary,
                        contentColor = Color.White,
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                tutorialTargets[TutorialTarget.FAB_NEW_TASK] = coords.boundsInRoot()
                            }
                            .testTag("fab_new_task")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Nueva tarea"
                        )
                    }

                    MainTab.CALENDAR -> FloatingActionButton(
                        onClick = {
                            viewModel.openNewTaskEditor(defaultMode = null, initialDate = uiState.selectedDate)
                        },
                        containerColor = RedPrimary,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("fab_new_event")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Nueva tarea"
                        )
                    }

                    MainTab.ASSISTANT -> { /* No FAB on Assistant to keep chat input clear */ }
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
                                onRequestNotificationPermission = requestNotifications,
                                onRegisterCalendarTarget = { rect ->
                                    tutorialTargets[TutorialTarget.CALENDAR_GRID] = rect
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            MainTab.ASSISTANT -> AssistantScreen(
                                uiState = uiState,
                                onQuickFocusFirst = viewModel::highlightFirstAssistantTask,
                                onReorganize = viewModel::reorganizeAssistant,
                                onToggleTask = viewModel::toggleChecklistTask,
                                onRescheduleTask = viewModel::rescheduleTaskFromAssistant,
                                onDeleteTask = viewModel::deleteChecklistTask,
                                onCreateGuidedTask = viewModel::createGuidedTask,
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
        color = colors.topBar,
        shadowElevation = if (isDark) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF040404)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_pitagoras_logo),
                            contentDescription = "Logo oficial de Memento",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("top_bar_logo")
                        )
                    }
                }

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.top_bar_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 19.sp,
                            letterSpacing = 4.5.sp
                        ),
                        color = colors.topBarTitle,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("top_bar_title")
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.top_bar_subtitle),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.5.sp,
                            letterSpacing = 1.6.sp
                        ),
                        color = colors.redBright,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("top_bar_subtitle")
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("top_bar_theme_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = if (isDark) "Cambiar a modo claro" else "Cambiar a modo oscuro",
                            tint = colors.topBarTitle,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("top_bar_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.action_settings),
                            tint = colors.topBarTitle,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.5.dp,
                color = colors.redPrimary.copy(alpha = 0.78f)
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
    val activeIndex = PRIMARY_NAV_TABS.indexOf(selectedTab).takeIf { it >= 0 } ?: 1
    // Vertical lift animation: the red circle rises straight UP at the selected tab instead of sliding sideways
    val liftProgress = remember { Animatable(1f) }
    var previousIndex by remember { mutableStateOf(activeIndex) }

    LaunchedEffect(activeIndex) {
        if (activeIndex != previousIndex) {
            previousIndex = activeIndex
            liftProgress.snapTo(0f)
            liftProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val density = LocalDensity.current
    val navInsetBottomDp = with(density) {
        WindowInsets.navigationBars.getBottom(density).toDp()
    }

    val bubbleSize = 48.dp
    val bubbleProtrusion = 20.dp
    val barBodyHeight = 68.dp
    val scoopRadius = 31.dp
    val shoulderRadius = 6.dp
    val topCornerRadius = 18.dp
    val bubbleDropDistance = 24.dp
    val bubbleCenterOffsetFromBarTop = (bubbleSize / 2) - bubbleProtrusion // 4.dp

    val liftValue = liftProgress.value
    val clampedAlpha = (0.45f + 0.55f * liftValue.coerceIn(0f, 1f)).coerceIn(0f, 1f)
    val scoopScale = liftValue.coerceIn(0.15f, 1.05f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(bubbleProtrusion + barBodyHeight + navInsetBottomDp)
            .background(Color.Transparent)
            .onGloballyPositioned { coords ->
                onRegisterBarBounds(coords.boundsInRoot())
            }
            .testTag("memento_bottom_bar")
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val protrusionPx = with(density) { bubbleProtrusion.toPx() }
        val scoopRPx = with(density) { scoopRadius.toPx() } * (0.72f + 0.28f * scoopScale)
        val shoulderRPx = with(density) { shoulderRadius.toPx() }
        val cornerPx = with(density) { topCornerRadius.toPx() }
        val centerOffsetY = with(density) { bubbleCenterOffsetFromBarTop.toPx() }
        val bubbleSizePx = with(density) { bubbleSize.toPx() }
        val dropPx = with(density) { bubbleDropDistance.toPx() }

        val tabCount = PRIMARY_NAV_TABS.size
        val slotWidthPx = totalWidthPx / tabCount
        val activeCenterXPx = slotWidthPx * (activeIndex + 0.5f)
        val scoopCenterYPx = protrusionPx + centerOffsetY

        val barIsDark = MementoColors.isDark
        val barBgColor = if (barIsDark) BottomBarDark else BottomBarLight
        val barStrokeColor = if (barIsDark) Color.Transparent else Color(0x1F141418)

        // 1. Adaptive dark/light bar with rounded top corners, flat bottom edge, and curved scoop rising at active tab
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val topY = protrusionPx

            val dy = (topY + shoulderRPx) - scoopCenterYPx
            val distSq = (scoopRPx + shoulderRPx) * (scoopRPx + shoulderRPx) - dy * dy
            val dx = sqrt(distSq.coerceAtLeast(1f))

            val leftShoulderCx = (activeCenterXPx - dx).coerceAtLeast(cornerPx + 2f)
            val rightShoulderCx = (activeCenterXPx + dx).coerceAtMost(w - cornerPx - 2f)
            val shoulderCy = topY + shoulderRPx

            val txLeft = activeCenterXPx - (activeCenterXPx - leftShoulderCx) * scoopRPx / (scoopRPx + shoulderRPx)
            val tyLeft = scoopCenterYPx + (shoulderCy - scoopCenterYPx) * scoopRPx / (scoopRPx + shoulderRPx)
            val txRight = activeCenterXPx + (rightShoulderCx - activeCenterXPx) * scoopRPx / (scoopRPx + shoulderRPx)
            val tyRight = tyLeft

            fun angleDeg(fromX: Float, fromY: Float, toX: Float, toY: Float): Float =
                (atan2((toY - fromY).toDouble(), (toX - fromX).toDouble()) * 180.0 / PI).toFloat()

            val leftShoulderStartDeg = -90f
            val leftShoulderEndDeg = angleDeg(leftShoulderCx, shoulderCy, txLeft, tyLeft)
            var leftShoulderSweep = leftShoulderEndDeg - leftShoulderStartDeg
            if (leftShoulderSweep < 0f) leftShoulderSweep += 360f

            val scoopStartDeg = angleDeg(activeCenterXPx, scoopCenterYPx, txLeft, tyLeft)
            val scoopEndDeg = angleDeg(activeCenterXPx, scoopCenterYPx, txRight, tyRight)
            var scoopSweep = scoopEndDeg - scoopStartDeg
            if (scoopSweep > 0f) scoopSweep -= 360f

            val rightShoulderStartDeg = angleDeg(rightShoulderCx, shoulderCy, txRight, tyRight)
            val rightShoulderEndDeg = -90f
            var rightShoulderSweep = rightShoulderEndDeg - rightShoulderStartDeg
            if (rightShoulderSweep < 0f) rightShoulderSweep += 360f

            val barPath = Path().apply {
                moveTo(0f, topY + cornerPx)
                quadraticTo(0f, topY, cornerPx, topY)
                lineTo(leftShoulderCx, topY)
                arcTo(
                    rect = Rect(
                        left = leftShoulderCx - shoulderRPx,
                        top = shoulderCy - shoulderRPx,
                        right = leftShoulderCx + shoulderRPx,
                        bottom = shoulderCy + shoulderRPx
                    ),
                    startAngleDegrees = leftShoulderStartDeg,
                    sweepAngleDegrees = leftShoulderSweep,
                    forceMoveTo = false
                )
                arcTo(
                    rect = Rect(
                        left = activeCenterXPx - scoopRPx,
                        top = scoopCenterYPx - scoopRPx,
                        right = activeCenterXPx + scoopRPx,
                        bottom = scoopCenterYPx + scoopRPx
                    ),
                    startAngleDegrees = scoopStartDeg,
                    sweepAngleDegrees = scoopSweep,
                    forceMoveTo = false
                )
                arcTo(
                    rect = Rect(
                        left = rightShoulderCx - shoulderRPx,
                        top = shoulderCy - shoulderRPx,
                        right = rightShoulderCx + shoulderRPx,
                        bottom = shoulderCy + shoulderRPx
                    ),
                    startAngleDegrees = rightShoulderStartDeg,
                    sweepAngleDegrees = rightShoulderSweep,
                    forceMoveTo = false
                )
                lineTo(w - cornerPx, topY)
                quadraticTo(w, topY, w, topY + cornerPx)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }

            drawPath(path = barPath, color = barBgColor, style = Fill)
            if (!barIsDark) {
                drawPath(path = barPath, color = barStrokeColor, style = Stroke(width = 1.dp.toPx()))
            }
        }

        // 2. Floating red circle bubble (#E24B4A) lifting straight UP from the bar into the open scoop
        val activeTab = PRIMARY_NAV_TABS[activeIndex]
        val activeIcon = when (activeTab) {
            MainTab.CLOCK -> Icons.Filled.Schedule
            MainTab.CHECKLIST -> Icons.Filled.CheckBox
            MainTab.CALENDAR -> Icons.Filled.CalendarMonth
            MainTab.ASSISTANT -> Icons.Filled.AutoAwesome
        }
        val activeLabel = when (activeTab) {
            MainTab.CLOCK -> stringResource(R.string.nav_clock)
            MainTab.CHECKLIST -> stringResource(R.string.nav_checklist)
            MainTab.CALENDAR -> stringResource(R.string.nav_calendar)
            MainTab.ASSISTANT -> stringResource(R.string.nav_assistant)
        }
        val bubbleOffsetY = (dropPx * (1f - liftValue)).roundToInt()

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (activeCenterXPx - bubbleSizePx / 2f).roundToInt(),
                        y = bubbleOffsetY
                    )
                }
                .size(bubbleSize)
                .alpha(clampedAlpha)
                .background(color = BubbleRed, shape = CircleShape)
                .testTag("nav_floating_bubble"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = activeIcon,
                contentDescription = activeLabel,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        // 3. Four interactive tab slots & label row inside the dark bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = bubbleProtrusion, bottom = navInsetBottomDp)
                .height(barBodyHeight),
            verticalAlignment = Alignment.Bottom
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
                val colors = MementoColors
                val labelColor by animateColorAsState(
                    targetValue = when {
                        selected && colors.isDark -> BubbleRedLight
                        selected -> colors.redPrimary
                        colors.isDark -> Color.White
                        else -> colors.muted
                    },
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                    label = "nav_label_color"
                )
                val inactiveTint = if (colors.isDark) Color.White else colors.muted
                val interactionSource = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) { onSelectTab(tab) }
                        .padding(start = 2.dp, end = 2.dp, bottom = 10.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (!selected) {
                        Icon(
                            imageVector = inactiveIcon,
                            contentDescription = label,
                            tint = inactiveTint,
                            modifier = Modifier.size(23.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    } else {
                        Spacer(modifier = Modifier.height(27.dp))
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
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

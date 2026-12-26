package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.AlarmScheduler
import com.example.assistant.MementoAssistant
import com.example.assistant.RescheduleResult
import com.example.data.local.AuraDatabase
import com.example.data.model.AgendaItemEntity
import com.example.data.model.ChecklistMode
import com.example.data.model.ChecklistTaskEntity
import com.example.data.repository.AgendaRepository
import com.example.widget.MementoCalendarWidgetProvider
import com.example.ui.state.AgendaViewModel
import com.example.ui.state.ChecklistSection
import com.example.util.AgendaDate
import com.example.util.AgendaTime
import com.example.util.DateTimeUtils
import java.util.TimeZone
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `splash tutorial scooped bar date picker checklist vaciar calendar and settings work end to end`() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()

        // Wait for splash -> Name onboarding FIRST -> then 6-step spotlight tutorial
        composeTestRule.waitUntil(timeoutMillis = 8_000) {
            composeTestRule.onAllNodesWithTag("memento_onboarding_overlay").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(composeTestRule.onAllNodesWithTag("memento_spotlight_tutorial").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("onboarding_small_logo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_name_input").performTextInput("Fabian")
        composeTestRule.onNodeWithTag("onboarding_continue_btn").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag("memento_spotlight_tutorial").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("tutorial_skip_btn").assertIsDisplayed()
        composeTestRule.onNodeWithText("Aquí cambias entre tu Check list y el Calendario.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tutorial_next_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Toca aquí para crear una tarea con su fecha y hora.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tutorial_next_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Elige Creativo, Supervivencia o Hardcore. Cada modo cambia qué tan estricto es con tus tareas.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tutorial_next_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Toca la casilla para tachar la tarea cuando la termines.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tutorial_next_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Tus tareas se mueven solas entre Por realizar, Vencidas y Lo lograste.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tutorial_next_btn").performClick()
        composeTestRule.waitForIdle()

        // Step 6 switches to Calendario and changes button text to "Empezar"
        composeTestRule.onNodeWithText("Los puntos de colores muestran tus tareas por modo. El día de hoy está en el círculo blanco.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Empezar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tutorial_next_btn").performClick()
        composeTestRule.waitForIdle()

        assertTrue(
            appContext.getSharedPreferences("memento_prefs", Context.MODE_PRIVATE)
                .getBoolean("tutorial_seen_v2", false)
        )

        // Default tab is Check list; scooped bottom bar has floating bubble and 3 tabs (Reloj, Check list, Calendario)
        composeTestRule.onNodeWithTag("film_grain_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("memento_top_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("top_bar_settings_btn").assertIsDisplayed()
        composeTestRule.onNodeWithText("M E M E N T O").assertIsDisplayed()
        composeTestRule.onNodeWithText("Panel de misiones").assertIsDisplayed()
        composeTestRule.onNodeWithTag("memento_bottom_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_floating_bubble").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_clock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_checklist").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_calendar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_assistant").assertIsDisplayed()

        // Verify restored Reloj tab functions (clock face + alarm FAB + first-time sound picker)
        composeTestRule.onNodeWithTag("nav_tab_clock").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("clock_face_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fab_new_alarm").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Pulso Memento").assertIsDisplayed()
        composeTestRule.onNodeWithText("Amanecer Cristal").assertIsDisplayed()
        composeTestRule.onNodeWithText("Alerta Radar").assertIsDisplayed()
        composeTestRule.onNodeWithText("Campana Zen").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("Alarma del sistema").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("alarm_sound_system_picker_btn").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("alarm_sound_custom_audio_btn").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("alarm_sound_confirm_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("event_title_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("event_editor_cancel_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_checklist").performClick()
        composeTestRule.waitForIdle()

        // Checklist sections + Vaciar button
        composeTestRule.onNodeWithTag("checklist_counter_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("checklist_vaciar_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("checklist_section_all").assertIsDisplayed()
        composeTestRule.onNodeWithTag("checklist_section_creative").assertIsDisplayed()
        composeTestRule.onNodeWithTag("checklist_section_survival").assertIsDisplayed()
        composeTestRule.onNodeWithTag("checklist_section_hardcore").assertIsDisplayed()

        // Verify creating inside Hardcore section locks the mode chip
        composeTestRule.onNodeWithTag("checklist_section_hardcore").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fab_new_task").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("task_editor_mode_locked_hint").assertIsDisplayed()
        composeTestRule.onNodeWithTag("task_editor_mode_creative").performClick()
        composeTestRule.onNodeWithText("Hardcore: 0 cambios permitidos. Al guardarla no podrás editarla ni borrarla. Si vence, se pierde.").assertIsDisplayed()
        composeTestRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.waitForIdle()

        // Switch back to Todas: mode selector is unlocked and user can choose freely
        composeTestRule.onNodeWithTag("checklist_section_all").performClick()
        composeTestRule.waitForIdle()

        // Create task and verify opaque DatePicker Cancelar / Confirmar buttons
        composeTestRule.onNodeWithTag("fab_new_task").performClick()
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithTag("task_editor_mode_locked_hint").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("task_editor_title_input").performTextInput("Revisar cuaderno")
        composeTestRule.onNodeWithTag("task_editor_date_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("date_picker_cancel_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("date_picker_confirm_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("date_picker_confirm_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("task_editor_save_btn").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeTestRule.onAllNodesWithTag("task_editor_title_input").fetchSemanticsNodes().isEmpty() &&
                composeTestRule.onAllNodesWithText("No tienes tareas pendientes en Todas. Toca + para crear una.").fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNodeWithTag("checklist_list").performScrollToKey("task_1")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("checklist_row_task_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Revisar cuaderno", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("checklist_status_badge_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Por realizar", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("checklist_delete_task_1", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithTag("checklist_edit_in_assistant_hint").fetchSemanticsNodes().isEmpty())
        // Direct task editing works again inside Check list
        composeTestRule.onNodeWithTag("checklist_row_task_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("task_editor_title_input").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancelar").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeTestRule.onAllNodesWithTag("task_editor_title_input").fetchSemanticsNodes().isEmpty()
        }

        // Navigate to Asistente (local planner, no AI, no robot mascot): shows #1 task & "¿Qué hago ahora?"
        composeTestRule.onNodeWithTag("nav_tab_assistant").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assistant_header_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_what_now_btn").performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assistant_what_now_answer").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_list").performScrollToKey("assistant_first_1")
        composeTestRule.onNodeWithTag("assistant_first_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_reschedule_1", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_delete_1", useUnmergedTree = true).performScrollTo().assertIsDisplayed()

        // Navigate to Calendario: shows Checklist task cleanly
        composeTestRule.onNodeWithTag("nav_tab_calendar").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("jump_today_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("calendar_list").performScrollToKey("cal_pending_all_1")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calendar_pending_task_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Revisar cuaderno", useUnmergedTree = true).assertIsDisplayed()

        // System Back button returns from Calendario to default Check list screen
        composeTestRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("checklist_counter_text").assertIsDisplayed()

        // Mark task done -> hidden from pending list, then press Vaciar
        composeTestRule.onNodeWithTag("checklist_list").performScrollToKey("task_1")
        composeTestRule.onNodeWithTag("checklist_toggle_task_1").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeTestRule.onAllNodesWithTag("checklist_row_task_1").fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNodeWithTag("checklist_list").performScrollToKey("memento_top_card")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("1 de 1 realizadas", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("checklist_vaciar_btn").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeTestRule.onAllNodesWithText("0 de 0 realizadas", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Open Settings: confirm Dark/Light/System Apariencia selector works, check previews, FAQ, name, tutorial
        composeTestRule.onNodeWithTag("top_bar_settings_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_list").performScrollToKey("settings_theme_mode")
        composeTestRule.onNodeWithTag("settings_theme_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_theme_light").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_theme_dark").performClick()
        composeTestRule.waitForIdle()

        // Test Notification & Alarm visual previews + alarm dialog preview
        composeTestRule.onNodeWithTag("settings_list").performScrollToKey("settings_previews")
        composeTestRule.onNodeWithTag("settings_preview_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_task_notification_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_alarm_notification_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_preview_alarm_dialog_btn").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeTestRule.onAllNodesWithText("Despertar y repasar").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Despertar y repasar").assertIsDisplayed()
        composeTestRule.onNode(hasText("Detener alarma") and hasClickAction()).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_list").performScrollToKey("settings_help")
        composeTestRule.onNodeWithTag("settings_help_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_list").performScrollToKey("settings_profile")
        composeTestRule.onNodeWithTag("settings_name_input").performTextReplacement("Carlos")
        composeTestRule.onNodeWithTag("settings_save_name_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_list").performScrollToKey("settings_logout")
        composeTestRule.onNodeWithTag("settings_replay_guide_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Ver tutorial", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_replay_guide_btn").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeTestRule.onAllNodesWithTag("memento_spotlight_tutorial").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("tutorial_skip_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithTag("memento_spotlight_tutorial").fetchSemanticsNodes().isEmpty())

        // Logout opens name sign-in modal and resets tutorial so entering a name launches the guide again
        composeTestRule.onNodeWithTag("top_bar_settings_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_list").performScrollToKey("settings_logout")
        composeTestRule.onNodeWithTag("settings_logout_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_logout_confirm_btn").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeTestRule.onAllNodesWithTag("memento_onboarding_overlay").fetchSemanticsNodes().isNotEmpty()
        }
        assertFalse(
            appContext.getSharedPreferences("memento_prefs", Context.MODE_PRIVATE)
                .getBoolean("tutorial_seen_v2", true)
        )
        composeTestRule.onNodeWithTag("onboarding_name_input").performTextInput("Lucia")
        composeTestRule.onNodeWithTag("onboarding_continue_btn").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeTestRule.onAllNodesWithTag("memento_spotlight_tutorial").fetchSemanticsNodes().isNotEmpty()
        }

        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
        assertNotNull(launchIntent)
        assertEquals(MainActivity::class.java.name, launchIntent?.component?.className)
    }

    @Test
    fun `app name and channels initialize cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Memento", context.getString(R.string.app_name))
        AlarmScheduler(context).ensureNotificationChannels()
    }

    @Test
    fun `lima timezone 12h formatting and task statuses stay accurate regardless of device timezone`() {
        val previousTz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Europe/Madrid"))
            val millis = AgendaDate(2026, 12, 15).toMillis(hour = 16, minute = 30)
            assertEquals("15-12-2026 · 4:30 p. m.", DateTimeUtils.formatTaskDueLima(millis))
            assertEquals("9:05 a. m.", AgendaTime(9, 5).format12h())

            val onTime = DateTimeUtils.evaluateDueStatus(
                dueAtMillis = 10_000_000L + 5 * 3_600_000L,
                nowMillis = 10_000_000L,
                isCompleted = false
            )
            assertEquals(DateTimeUtils.DueUrgency.NORMAL, onTime.urgency)

            val urgent = DateTimeUtils.evaluateDueStatus(
                dueAtMillis = 10_000_000L + 2 * 3_600_000L,
                nowMillis = 10_000_000L,
                isCompleted = false
            )
            assertEquals(DateTimeUtils.DueUrgency.SOON, urgent.urgency)

            val overdue = DateTimeUtils.evaluateDueStatus(
                dueAtMillis = 10_000_000L - 60_000L,
                nowMillis = 10_000_000L,
                isCompleted = false
            )
            assertEquals(DateTimeUtils.DueUrgency.OVERDUE, overdue.urgency)

            val done = DateTimeUtils.evaluateDueStatus(
                dueAtMillis = 10_000_000L - 60_000L,
                nowMillis = 10_000_000L,
                isCompleted = true
            )
            assertEquals(DateTimeUtils.DueUrgency.DONE, done.urgency)
        } finally {
            TimeZone.setDefault(previousTz)
        }
    }

    @Test
    fun `task reminder plan schedules 2-day and 4-hour notifications per spec`() {
        val now = 1_700_000_000_000L

        val fourDaysPlan = AlarmScheduler.computeTaskReminderPlan(
            dueAtMillis = now + 4L * 24L * 3_600_000L,
            nowMillis = now
        )
        assertFalse(fourDaysPlan.fireImmediately)
        assertNotNull(fourDaysPlan.twoDayFireAtMillis)
        assertNotNull(fourDaysPlan.fourHourFireAtMillis)

        val oneDayPlan = AlarmScheduler.computeTaskReminderPlan(
            dueAtMillis = now + 24L * 3_600_000L,
            nowMillis = now
        )
        assertFalse(oneDayPlan.fireImmediately)
        assertNull(oneDayPlan.twoDayFireAtMillis)
        assertNotNull(oneDayPlan.fourHourFireAtMillis)

        val twoHourPlan = AlarmScheduler.computeTaskReminderPlan(
            dueAtMillis = now + 2L * 3_600_000L,
            nowMillis = now
        )
        assertTrue(twoHourPlan.fireImmediately)
        assertNull(twoHourPlan.twoDayFireAtMillis)
        assertNull(twoHourPlan.fourHourFireAtMillis)
    }

    @Test
    fun `checklist modes enforce creative survival and hardcore rules across 4 sections`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AuraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val scheduler = AlarmScheduler(context)
            val repo = AgendaRepository(
                agendaDao = db.agendaDao(),
                checklistDao = db.checklistDao(),
                alarmScheduler = scheduler
            )
            val vm = AgendaViewModel(repository = repo, alarmScheduler = scheduler)
            val collectJob = backgroundScope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) {
                vm.uiState.collect {}
            }

            val pastDue = System.currentTimeMillis() - 60_000L
            val hardcoreId = repo.addChecklistTask(
                title = "Entregar ensayo",
                dueAtMillis = pastDue,
                mode = ChecklistMode.HARDCORE
            )
            val creativeId = repo.addChecklistTask(
                title = "Boceto creativo",
                dueAtMillis = pastDue,
                mode = ChecklistMode.CREATIVE
            )
            val survivalId = repo.addChecklistTask(
                title = "Misión supervivencia",
                dueAtMillis = pastDue,
                mode = ChecklistMode.SURVIVAL
            )

            vm.selectChecklistSection(ChecklistSection.HARDCORE)
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value.checklistSection == ChecklistSection.HARDCORE
            }
            assertEquals(ChecklistSection.HARDCORE, vm.uiState.value.checklistSection)
            vm.selectChecklistSection(ChecklistSection.ALL)
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value.checklistSection == ChecklistSection.ALL
            }
            assertEquals(ChecklistSection.ALL, vm.uiState.value.checklistSection)

            val allTasks = db.checklistDao().observeAllTasks().first()
            val hardcoreTask = allTasks.first { it.id == hardcoreId }
            val creativeTask = allTasks.first { it.id == creativeId }
            val survivalTask = allTasks.first { it.id == survivalId }

            // Hardcore locks overdue edits and deletions
            vm.openEditTaskEditor(hardcoreTask)
            composeTestRule.waitForIdle()
            assertFalse(vm.uiState.value.taskEditorState.isOpen)
            vm.deleteChecklistTask(hardcoreTask)
            composeTestRule.waitForIdle()
            assertEquals(3, db.checklistDao().observeAllTasks().first().size)

            // Hardcore still allows checking overdue task and locks unmarking
            vm.toggleChecklistTask(hardcoreTask)
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                kotlinx.coroutines.runBlocking {
                    db.checklistDao().observeAllTasks().first().first { it.id == hardcoreId }.isCompleted
                }
            }
            val completedHardcore = db.checklistDao().observeAllTasks().first().first { it.id == hardcoreId }
            vm.toggleChecklistTask(completedHardcore)
            composeTestRule.waitForIdle()
            assertTrue(db.checklistDao().observeAllTasks().first().first { it.id == hardcoreId }.isCompleted)

            // Creative allows toggling back and forth freely even when overdue
            vm.toggleChecklistTask(creativeTask)
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                kotlinx.coroutines.runBlocking {
                    db.checklistDao().observeAllTasks().first().first { it.id == creativeId }.isCompleted
                }
            }
            val completedCreative = db.checklistDao().observeAllTasks().first().first { it.id == creativeId }
            vm.toggleChecklistTask(completedCreative)
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                kotlinx.coroutines.runBlocking {
                    !db.checklistDao().observeAllTasks().first().first { it.id == creativeId }.isCompleted
                }
            }

            // Survival allows 1 overdue reschedule, then blocks a second reschedule while overdue
            vm.openEditTaskEditor(survivalTask)
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value.taskEditorState.isOpen
            }
            val newDue = System.currentTimeMillis() - 10_000L
            vm.updateTaskEditor {
                it.copy(date = AgendaDate.fromMillis(newDue), time = AgendaTime.fromMillis(newDue))
            }
            vm.saveTaskFromEditor()
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                kotlinx.coroutines.runBlocking {
                    db.checklistDao().observeAllTasks().first().first { it.id == survivalId }.rescheduleCount == 1
                } && !vm.uiState.value.taskEditorState.isOpen
            }
            val onceRescheduled = db.checklistDao().observeAllTasks().first().first { it.id == survivalId }
            vm.openEditTaskEditor(onceRescheduled)
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            assertFalse(vm.uiState.value.taskEditorState.isOpen)
            collectJob.cancel()
        } finally {
            db.close()
        }
    }

    @Test
    fun `upcoming hardcore and survival enforce strict change limits and Spanish messages`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AuraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val scheduler = AlarmScheduler(context)
            val repo = AgendaRepository(
                agendaDao = db.agendaDao(),
                checklistDao = db.checklistDao(),
                alarmScheduler = scheduler
            )
            val vm = AgendaViewModel(repository = repo, alarmScheduler = scheduler)
            val collectJob = backgroundScope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) {
                vm.uiState.collect {}
            }

            val futureDue = System.currentTimeMillis() + 24L * 3_600_000L
            val hardcoreId = repo.addChecklistTask(
                title = "Parcial futuro",
                dueAtMillis = futureDue,
                mode = ChecklistMode.HARDCORE
            )
            val survivalId = repo.addChecklistTask(
                title = "Informe futuro",
                dueAtMillis = futureDue,
                mode = ChecklistMode.SURVIVAL
            )

            val allTasks = db.checklistDao().observeAllTasks().first()
            val upcomingHardcore = allTasks.first { it.id == hardcoreId }
            val upcomingSurvival = allTasks.first { it.id == survivalId }

            // Upcoming Hardcore cannot be edited or deleted, and surfaces 0 cambios message
            vm.openEditTaskEditor(upcomingHardcore)
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value.snackbarMessage.orEmpty().contains("0 cambios")
            }
            assertFalse(vm.uiState.value.taskEditorState.isOpen)

            vm.consumeSnackbar()
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value.snackbarMessage == null
            }
            vm.deleteChecklistTask(upcomingHardcore)
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value.snackbarMessage.orEmpty().contains("0 cambios")
            }
            assertEquals(2, db.checklistDao().observeAllTasks().first().size)

            // Upcoming Survival announces 1 cambio disponible and blocks mode downgrade
            vm.openEditTaskEditor(upcomingSurvival)
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value.taskEditorState.isOpen &&
                    vm.uiState.value.snackbarMessage.orEmpty().contains("1 cambio")
            }

            vm.updateTaskEditor { it.copy(mode = ChecklistMode.CREATIVE) }
            vm.saveTaskFromEditor()
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value.snackbarMessage.orEmpty().contains("no puedes cambiar el modo")
            }
            assertTrue(vm.uiState.value.taskEditorState.isOpen)

            // Valid 1st edit on upcoming Survival consumes the only allowed change
            vm.updateTaskEditor { it.copy(mode = ChecklistMode.SURVIVAL, title = "Informe actualizado") }
            vm.saveTaskFromEditor()
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                kotlinx.coroutines.runBlocking {
                    db.checklistDao().observeAllTasks().first().first { it.id == survivalId }.rescheduleCount == 1
                } && !vm.uiState.value.taskEditorState.isOpen &&
                    vm.uiState.value.snackbarMessage.orEmpty().contains("0 cambios")
            }

            // 2nd edit and deletion on exhausted Survival are both blocked
            val usedSurvival = db.checklistDao().observeAllTasks().first().first { it.id == survivalId }
            vm.openEditTaskEditor(usedSurvival)
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value.snackbarMessage.orEmpty().contains("0 de 1")
            }
            assertFalse(vm.uiState.value.taskEditorState.isOpen)

            vm.consumeSnackbar()
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value.snackbarMessage == null
            }
            vm.deleteChecklistTask(usedSurvival)
            composeTestRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                vm.uiState.value.snackbarMessage.orEmpty().contains("0 de 1")
            }
            assertEquals(2, db.checklistDao().observeAllTasks().first().size)

            collectJob.cancel()
        } finally {
            db.close()
        }
    }

    @Test
    fun `calendar widget builds full grid groups tasks by mode and shifts months`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val widgetId = 77

        // Month persistence and navigation across year boundary
        MementoCalendarWidgetProvider.setStoredMonthYear(context, widgetId, 2026, 12)
        assertEquals(2026 to 12, MementoCalendarWidgetProvider.getStoredMonthYear(context, widgetId))
        val next = MementoCalendarWidgetProvider.shiftStoredMonth(context, widgetId, 1)
        assertEquals(2027 to 1, next)
        val prev = MementoCalendarWidgetProvider.shiftStoredMonth(context, widgetId, -1)
        assertEquals(2026 to 12, prev)

        // December 2026 starts Tuesday -> 5 rows (35 cells): Nov 30 .. Jan 3
        val decCells = MementoCalendarWidgetProvider.buildFullMonthCells(2026, 12)
        assertEquals(35, decCells.size)
        assertEquals(AgendaDate(2026, 11, 30), decCells.first())
        assertEquals(AgendaDate(2027, 1, 3), decCells.last())

        val christmas = AgendaDate(2026, 12, 25)
        val tasks = listOf(
            ChecklistTaskEntity(
                id = 1,
                title = "Navidad",
                note = "Llevar el postre a casa de la abuela",
                isCompleted = false,
                mode = ChecklistMode.SURVIVAL,
                dueAtMillis = christmas.toMillis(9, 0)
            ),
            ChecklistTaskEntity(
                id = 2,
                title = "Proyecto",
                note = "Enviar avances al equipo",
                isCompleted = false,
                mode = ChecklistMode.CREATIVE,
                dueAtMillis = christmas.toMillis(14, 0)
            ),
            ChecklistTaskEntity(
                id = 3,
                title = "Hecha",
                note = "Completado ayer",
                isCompleted = true,
                mode = ChecklistMode.HARDCORE,
                dueAtMillis = christmas.toMillis(18, 0)
            )
        )
        val items = listOf(
            AgendaItemEntity(
                id = 10,
                title = "Despertar",
                notes = "Preparar café temprano",
                triggerAtMillis = AgendaDate(2026, 12, 24).toMillis(7, 0)
            )
        )

        // Selected date persistence
        MementoCalendarWidgetProvider.setSelectedDate(context, widgetId, AgendaDate(2026, 12, 24))
        assertEquals(AgendaDate(2026, 12, 24), MementoCalendarWidgetProvider.getSelectedDate(context, widgetId))

        val grouped = MementoCalendarWidgetProvider.groupEventsByDate(tasks, items)
        assertEquals(3, grouped[christmas]?.size)
        // Pending events come before completed events
        assertEquals(R.drawable.widget_event_pill_survival, grouped[christmas]?.get(0)?.pillBackgroundRes)
        assertEquals(R.drawable.widget_task_bg_survival, grouped[christmas]?.get(0)?.cardBackgroundRes)
        assertEquals("Llevar el postre a casa de la abuela", grouped[christmas]?.get(0)?.note)
        assertEquals(R.drawable.widget_event_pill_creative, grouped[christmas]?.get(1)?.pillBackgroundRes)
        assertEquals(R.drawable.widget_task_bg_creative, grouped[christmas]?.get(1)?.cardBackgroundRes)
        assertEquals(R.drawable.widget_event_pill_done, grouped[christmas]?.get(2)?.pillBackgroundRes)
        assertEquals(R.drawable.widget_task_bg_done, grouped[christmas]?.get(2)?.cardBackgroundRes)
        assertEquals(R.drawable.widget_event_pill_agenda, grouped[AgendaDate(2026, 12, 24)]?.get(0)?.pillBackgroundRes)
        assertEquals(R.drawable.widget_task_bg_agenda, grouped[AgendaDate(2026, 12, 24)]?.get(0)?.cardBackgroundRes)
        assertEquals("Preparar café temprano", grouped[AgendaDate(2026, 12, 24)]?.get(0)?.note)

        // Build and inflate RemoteViews for selected day with activities & notes
        val remoteViews = MementoCalendarWidgetProvider.buildCalendarRemoteViews(
            context = context,
            appWidgetId = widgetId,
            year = 2026,
            month = 12,
            tasks = tasks,
            items = items,
            today = christmas,
            selectedDate = christmas,
            selectedTaskIndex = 0
        )
        val parent = android.widget.FrameLayout(context)
        val inflated = remoteViews.apply(context, parent)
        val titleView = inflated.findViewById<android.widget.TextView>(R.id.widget_month_title)
        assertEquals("Diciembre", titleView.text.toString())
        val row0 = inflated.findViewById<android.widget.LinearLayout>(R.id.widget_week_row_0)
        assertEquals(7, row0.childCount)
        val row5 = inflated.findViewById<android.widget.LinearLayout>(R.id.widget_week_row_5)
        assertEquals(android.view.View.GONE, row5.visibility)

        // Memento logo & live ticking AnalogClock are present
        val logoView = inflated.findViewById<android.widget.ImageView>(R.id.widget_memento_logo)
        assertNotNull(logoView.drawable)
        val clockView = inflated.findViewById<android.view.View>(R.id.widget_analog_clock)
        assertTrue(clockView is android.widget.AnalogClock)
        assertEquals("America/Lima", (clockView as android.widget.AnalogClock).timeZone)

        // White card displays task title & mode, warm brown card displays task note
        assertEquals("SUPERVIVENCIA", inflated.findViewById<android.widget.TextView>(R.id.widget_task_mode_label).text.toString())
        assertEquals("Navidad", inflated.findViewById<android.widget.TextView>(R.id.widget_task_title_text).text.toString())
        assertEquals("Llevar el postre a casa de la abuela", inflated.findViewById<android.widget.TextView>(R.id.widget_task_note_text).text.toString())
        val pager = inflated.findViewById<android.widget.TextView>(R.id.widget_task_pager_text)
        assertEquals(android.view.View.VISIBLE, pager.visibility)
        assertEquals("1 de 3 · Siguiente ›", pager.text.toString())

        // Digital time and date beside analog clock reflect the active task
        assertEquals("9:00", inflated.findViewById<android.widget.TextView>(R.id.widget_task_time_text).text.toString())
        assertEquals("a. m.", inflated.findViewById<android.widget.TextView>(R.id.widget_task_period_text).text.toString())
        assertEquals("VIE, 25 dic", inflated.findViewById<android.widget.TextView>(R.id.widget_task_date_text).text.toString())
        assertEquals("Hora de la tarea", inflated.findViewById<android.widget.TextView>(R.id.widget_task_status_hint).text.toString())

        // Cycling to task index 1 updates white card, brown card, and time/date readout
        val secondTaskViews = MementoCalendarWidgetProvider.buildCalendarRemoteViews(
            context = context,
            appWidgetId = widgetId,
            year = 2026,
            month = 12,
            tasks = tasks,
            items = items,
            today = christmas,
            selectedDate = christmas,
            selectedTaskIndex = 1
        ).apply(context, android.widget.FrameLayout(context))
        assertEquals("Proyecto", secondTaskViews.findViewById<android.widget.TextView>(R.id.widget_task_title_text).text.toString())
        assertEquals("Enviar avances al equipo", secondTaskViews.findViewById<android.widget.TextView>(R.id.widget_task_note_text).text.toString())
        assertEquals("2:00", secondTaskViews.findViewById<android.widget.TextView>(R.id.widget_task_time_text).text.toString())
        assertEquals("p. m.", secondTaskViews.findViewById<android.widget.TextView>(R.id.widget_task_period_text).text.toString())
        assertEquals("2 de 3 · Siguiente ›", secondTaskViews.findViewById<android.widget.TextView>(R.id.widget_task_pager_text).text.toString())

        // Empty selected day resets cards cleanly
        val emptyDayViews = MementoCalendarWidgetProvider.buildCalendarRemoteViews(
            context = context,
            appWidgetId = widgetId,
            year = 2026,
            month = 12,
            tasks = tasks,
            items = items,
            today = christmas,
            selectedDate = AgendaDate(2026, 12, 26)
        ).apply(context, android.widget.FrameLayout(context))
        assertEquals("Sin tarea", emptyDayViews.findViewById<android.widget.TextView>(R.id.widget_task_title_text).text.toString())
        assertEquals("Sin notas", emptyDayViews.findViewById<android.widget.TextView>(R.id.widget_task_note_text).text.toString())
        assertEquals(android.view.View.GONE, emptyDayViews.findViewById<android.widget.TextView>(R.id.widget_task_pager_text).visibility)
        assertEquals("+ Nueva tarea", emptyDayViews.findViewById<android.widget.TextView>(R.id.widget_notes_hint_text).text.toString())
        assertEquals("SÁB, 26 dic", emptyDayViews.findViewById<android.widget.TextView>(R.id.widget_task_date_text).text.toString())
        assertEquals("Sin tarea este día", emptyDayViews.findViewById<android.widget.TextView>(R.id.widget_task_status_hint).text.toString())

        // Multiple notes are formatted as clean bullet lines inside the widget notes card
        val multiNoteTask = ChecklistTaskEntity(
            id = 9,
            title = "Viaje",
            note = "Llevar cargador\nConfirmar reserva\nComprar agua",
            isCompleted = false,
            mode = ChecklistMode.CREATIVE,
            dueAtMillis = AgendaDate(2026, 12, 27).toMillis(8, 30)
        )
        val multiNoteViews = MementoCalendarWidgetProvider.buildCalendarRemoteViews(
            context = context,
            appWidgetId = widgetId,
            year = 2026,
            month = 12,
            tasks = listOf(multiNoteTask),
            items = emptyList(),
            today = christmas,
            selectedDate = AgendaDate(2026, 12, 27)
        ).apply(context, android.widget.FrameLayout(context))
        assertEquals(
            "• Llevar cargador\n• Confirmar reserva\n• Comprar agua",
            multiNoteViews.findViewById<android.widget.TextView>(R.id.widget_task_note_text).text.toString()
        )
        assertEquals("Toca para añadir más", multiNoteViews.findViewById<android.widget.TextView>(R.id.widget_notes_hint_text).text.toString())
        assertFalse(multiNoteViews.findViewById<android.view.View>(R.id.widget_clock_hero_row).hasOnClickListeners())
        assertFalse(multiNoteViews.findViewById<android.view.View>(R.id.widget_task_white_card).hasOnClickListeners())

        // Queue banner is visible when 2+ pending tasks exist on the selected day (christmas has 2 pending: Navidad + Proyecto)
        val queueBanner = inflated.findViewById<android.widget.TextView>(R.id.widget_notes_queue_banner)
        assertEquals(android.view.View.VISIBLE, queueBanner.visibility)
        assertEquals("Al terminar saldrá la siguiente tarea", queueBanner.text.toString())

        // Past day cell (Nov 30 in row 0, col 0 before Dec 25) is gray and non-interactive
        val pastCell = row0.getChildAt(0)
        assertFalse(pastCell.hasOnClickListeners())
        assertEquals(
            android.graphics.Color.parseColor("#FF7A7377"),
            pastCell.findViewById<android.widget.TextView>(R.id.widget_day_number).currentTextColor
        )

        // Single pending task hides queue banner
        assertEquals(
            android.view.View.GONE,
            multiNoteViews.findViewById<android.view.View>(R.id.widget_notes_queue_banner).visibility
        )

        // Empty day hides queue banner
        assertEquals(
            android.view.View.GONE,
            emptyDayViews.findViewById<android.view.View>(R.id.widget_notes_queue_banner).visibility
        )

        // Importance sorting: later Hardcore task outranks earlier Creative and Survival tasks
        val dayWithModes = AgendaDate(2026, 12, 28)
        val sortedByImportance = MementoCalendarWidgetProvider.groupEventsByDate(
            tasks = listOf(
                ChecklistTaskEntity(id = 21, title = "Idea", mode = ChecklistMode.CREATIVE, dueAtMillis = dayWithModes.toMillis(8, 0)),
                ChecklistTaskEntity(id = 22, title = "Entrega", mode = ChecklistMode.SURVIVAL, dueAtMillis = dayWithModes.toMillis(9, 0)),
                ChecklistTaskEntity(id = 23, title = "Examen", mode = ChecklistMode.HARDCORE, dueAtMillis = dayWithModes.toMillis(23, 0))
            ),
            items = emptyList()
        )[dayWithModes].orEmpty()
        assertEquals(listOf("Examen", "Entrega", "Idea"), sortedByImportance.map { it.title })

        // WidgetQuickNoteActivity splits & joins multiple notes cleanly
        val parsed = com.example.widget.WidgetQuickNoteActivity.splitNotes("• Uno\n  Dos \n\nTres")
        assertEquals(listOf("Uno", "Dos", "Tres"), parsed)
        assertEquals("Uno\nDos\nTres", com.example.widget.WidgetQuickNoteActivity.joinNotes(parsed))

        // Task index persistence works cleanly
        MementoCalendarWidgetProvider.setSelectedTaskIndex(context, widgetId, 2)
        assertEquals(2, MementoCalendarWidgetProvider.getSelectedTaskIndex(context, widgetId))
    }

    @Test
    fun `memento assistant follows exact ordering Lima formatting mode rules and Spanish templates`() {
        val tsLima = MementoAssistant.aTimestampLima("2026-12-19", "15:46")
        assertEquals("19/12/2026, 3:46 p. m.", MementoAssistant.formatoLima(tsLima))

        assertEquals("45 min", MementoAssistant.tiempoTexto(45.0))
        assertEquals("23 h y 38 min", MementoAssistant.tiempoTexto(1418.0))
        assertEquals("7 días", MementoAssistant.tiempoTexto(10080.0))

        val now = tsLima
        val tasks = listOf(
            ChecklistTaskEntity(id = 1, title = "Hecha", mode = ChecklistMode.HARDCORE, dueAtMillis = now - 5 * 60_000L, isCompleted = true),
            ChecklistTaskEntity(id = 2, title = "HC Perdida", mode = ChecklistMode.HARDCORE, dueAtMillis = now - 10 * 60_000L),
            ChecklistTaskEntity(id = 3, title = "Vencida vieja", mode = ChecklistMode.CREATIVE, dueAtMillis = now - 50 * 60_000L),
            ChecklistTaskEntity(id = 4, title = "Vencida reciente", mode = ChecklistMode.SURVIVAL, dueAtMillis = now - 10 * 60_000L, rescheduleCount = 0),
            // Tie at puntaje = 60.0 (HC: 120/2, SV: 90/1.5, CR: 60/1)
            ChecklistTaskEntity(id = 5, title = "Empate CR", mode = ChecklistMode.CREATIVE, dueAtMillis = now + 60 * 60_000L),
            ChecklistTaskEntity(id = 6, title = "Empate SV", mode = ChecklistMode.SURVIVAL, dueAtMillis = now + 90 * 60_000L, rescheduleCount = 1),
            ChecklistTaskEntity(id = 7, title = "Empate HC", mode = ChecklistMode.HARDCORE, dueAtMillis = now + 120 * 60_000L)
        )

        val plan = MementoAssistant.planear(tasks, now)
        assertEquals(listOf("HC Perdida"), plan.perdidas.map { it.title })
        assertEquals("Vencida reciente", plan.primera?.tarea?.title)
        assertEquals(
            listOf("Vencida vieja", "Empate HC", "Empate SV", "Empate CR"),
            plan.despues.map { it.tarea.title }
        )

        // Exact action labels and permissions per mode
        val crAcc = MementoAssistant.accionesPermitidas(tasks[2])
        assertTrue(crAcc.reprogramar && crAcc.quitar && crAcc.etiquetaReprogramar == "Reprogramar")
        val svFreshAcc = MementoAssistant.accionesPermitidas(tasks[3])
        assertTrue(svFreshAcc.reprogramar && !svFreshAcc.quitar && svFreshAcc.etiquetaReprogramar == "Reprogramar (1 vez)")
        val svUsedAcc = MementoAssistant.accionesPermitidas(tasks[5])
        assertTrue(!svUsedAcc.reprogramar && !svUsedAcc.quitar && svUsedAcc.etiquetaReprogramar == null)
        val hcAcc = MementoAssistant.accionesPermitidas(tasks[6])
        assertTrue(!hcAcc.reprogramar && !hcAcc.quitar && hcAcc.etiquetaReprogramar == null)

        // Reprogramar validation rules
        val hcErr = MementoAssistant.reprogramar(tasks[6], now + 3_600_000L, now)
        assertEquals(RescheduleResult.Error("Las tareas Hardcore no se pueden reprogramar."), hcErr)
        val svErr = MementoAssistant.reprogramar(tasks[5], now + 3_600_000L, now)
        assertEquals(RescheduleResult.Error("Esta tarea ya se reprogramó una vez."), svErr)
        val pastErr = MementoAssistant.reprogramar(tasks[2], now - 1000L, now)
        assertEquals(RescheduleResult.Error("La nueva fecha y hora debe ser futura."), pastErr)
        val ok = MementoAssistant.reprogramar(tasks[3], now + 3_600_000L, now) as RescheduleResult.Ok
        assertEquals(1, ok.tarea.rescheduleCount)

        // Summary and "¿Qué hago ahora?" templates
        assertTrue(plan.resumen.contains("2 están vencidas: reprográmalas."))
        assertTrue(plan.resumen.contains("1 se perdió (Hardcore bloqueada)."))
        assertEquals("No tienes tareas pendientes. ¡Buen trabajo!", MementoAssistant.queHagoAhora(emptyList(), now))
        assertTrue(MementoAssistant.queHagoAhora(tasks, now).startsWith("Haz primero \"Vencida reciente\"."))
    }

    @Test
    fun `sound player resolves all bundled raw tones and v2 notification channels configure sounds`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkg = context.packageName

        assertEquals(
            R.raw.alarm_pulso_memento,
            com.example.alarm.MementoSoundPlayer.resolveRawResId(context, "android.resource://$pkg/${R.raw.alarm_pulso_memento}")
        )
        assertEquals(
            R.raw.alarm_amanecer_cristal,
            com.example.alarm.MementoSoundPlayer.resolveRawResId(context, "android.resource://$pkg/${R.raw.alarm_amanecer_cristal}")
        )
        assertEquals(
            R.raw.alarm_alerta_radar,
            com.example.alarm.MementoSoundPlayer.resolveRawResId(context, "android.resource://$pkg/${R.raw.alarm_alerta_radar}")
        )
        assertEquals(
            R.raw.alarm_campana_zen,
            com.example.alarm.MementoSoundPlayer.resolveRawResId(context, "android.resource://$pkg/${R.raw.alarm_campana_zen}")
        )

        val scheduler = AlarmScheduler(context)
        scheduler.ensureNotificationChannels()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val reminderChannel = manager.getNotificationChannel(AlarmScheduler.CHANNEL_REMINDERS)
        val alarmChannel = manager.getNotificationChannel(AlarmScheduler.CHANNEL_ALARMS)
        assertNotNull(reminderChannel)
        assertNotNull(alarmChannel)
        assertNotNull(reminderChannel.sound)
        assertNotNull(alarmChannel.sound)
    }

    @Test
    fun `preview task and alarm notifications actually post with monochrome small icon`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val app = context as android.app.Application
        org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val shadowNm = org.robolectric.Shadows.shadowOf(manager)
        manager.cancelAll()

        val scheduler = AlarmScheduler(context)
        val taskPosted = scheduler.showTaskSpoilerNotification(
            taskId = 999_001L,
            taskTitle = "Revisar apuntes de clase",
            dueAtMillis = System.currentTimeMillis() + 3L * 3_600_000L,
            notifIdOffset = 0
        )
        assertTrue(taskPosted)

        val alarmPosted = scheduler.showPreviewAlarmNotification(
            title = "Despertar y repasar",
            notes = "Vista previa de tu alarma en Memento",
            soundUriString = AlarmScheduler.defaultMementoAlarmUriString(context)
        )
        assertTrue(alarmPosted)

        val postedNotifications = shadowNm.allNotifications
        assertEquals(2, postedNotifications.size)
        assertTrue(postedNotifications.all { it.smallIcon.resId == R.drawable.ic_stat_memento })
    }
}

package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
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
import com.example.ai.TaskChangePermission
import com.example.ai.TaskNameChangeParser
import com.example.ai.TaskOrganizer
import com.example.alarm.AlarmScheduler
import com.example.data.local.AuraDatabase
import com.example.data.model.ChecklistMode
import com.example.data.model.ChecklistTaskEntity
import com.example.data.repository.AgendaRepository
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

        // Default tab is Check list; scooped bottom bar has all 4 tabs (Reloj, Check list, Calendario, Asistente)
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
        composeTestRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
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

        // Navigate to Asistente: shows ordered pending task under "HAZ ESTO PRIMERO" with local quick-action buttons (no chat input/AI refresh)
        composeTestRule.onNodeWithTag("nav_tab_assistant").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assistant_header_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_header_subtitle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_list").performScrollToKey("assistant_first_1")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assistant_first_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("HAZ ESTO PRIMERO", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_first_title", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_reschedule_1", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_delete_1", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_quick_focus_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_quick_reorganize_btn").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithTag("assistant_question_input").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("assistant_send_btn").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("assistant_refresh_btn").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("assistant_quick_focus_btn").performClick()
        composeTestRule.onNodeWithTag("assistant_quick_reorganize_btn").performClick()
        composeTestRule.waitForIdle()

        // Test 2-step change-by-name command card checks mode, asks day/hour, and previews new date/time in Lima
        composeTestRule.onNodeWithTag("assistant_list").performScrollToKey("assistant_change_by_name")
        composeTestRule.onNodeWithText("Paso 1 · Dime el nombre de la tarea", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_change_input").performTextInput("cuaderno mañana 5 pm")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assistant_change_step2_label", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_change_match_1", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_change_mode_msg_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("¿El día o la hora?", substring = true, useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_change_preview_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_change_apply_1", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("assistant_change_clear_btn").performClick()
        composeTestRule.waitForIdle()

        // Navigate to Calendario: shows Checklist task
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
    fun `task organizer applies mode weights separates lost hardcore and builds exact Spanish templates`() {
        val now = 1_750_000_000_000L
        val tasks = listOf(
            ChecklistTaskEntity(
                id = 1,
                title = "Completada",
                isCompleted = true,
                mode = ChecklistMode.HARDCORE,
                dueAtMillis = now - 5 * 60_000L
            ),
            ChecklistTaskEntity(
                id = 2,
                title = "Hardcore vencida",
                isCompleted = false,
                mode = ChecklistMode.HARDCORE,
                dueAtMillis = now - 15 * 60_000L
            ),
            ChecklistTaskEntity(
                id = 3,
                title = "Creativo vencida",
                isCompleted = false,
                mode = ChecklistMode.CREATIVE,
                dueAtMillis = now - 45 * 60_000L
            ),
            ChecklistTaskEntity(
                id = 4,
                title = "Supervivencia vencida",
                isCompleted = false,
                mode = ChecklistMode.SURVIVAL,
                dueAtMillis = now - 10 * 60_000L,
                rescheduleCount = 1
            ),
            // Weighted tie at 60.0: Hardcore (120/2.0), Supervivencia (90/1.5), Creativo (60/1.0)
            ChecklistTaskEntity(
                id = 5,
                title = "Empate Creativo",
                isCompleted = false,
                mode = ChecklistMode.CREATIVE,
                dueAtMillis = now + 60 * 60_000L
            ),
            ChecklistTaskEntity(
                id = 6,
                title = "Empate Supervivencia",
                isCompleted = false,
                mode = ChecklistMode.SURVIVAL,
                dueAtMillis = now + 90 * 60_000L
            ),
            ChecklistTaskEntity(
                id = 7,
                title = "Empate Hardcore",
                isCompleted = false,
                mode = ChecklistMode.HARDCORE,
                dueAtMillis = now + 120 * 60_000L
            ),
            // Hardcore 100 min / 2.0 = 50.0 beats all 60.0 ties
            ChecklistTaskEntity(
                id = 8,
                title = "Hardcore prioritaria",
                isCompleted = false,
                mode = ChecklistMode.HARDCORE,
                dueAtMillis = now + 100 * 60_000L
            )
        )

        val plan = TaskOrganizer.buildPlan(tasks, now)

        // Overdue Hardcore excluded from suggestions and placed in lostHardcoreTasks
        assertEquals(listOf("Hardcore vencida"), plan.lostHardcoreTasks.map { it.task.title })
        assertTrue(plan.lostHardcoreTasks.first().isLostHardcore)
        assertFalse(plan.lostHardcoreTasks.first().canReschedule)
        assertFalse(plan.lostHardcoreTasks.first().canDelete)

        // Order: overdue recoverable first (lowest negative weighted score), then upcoming weighted ascending with mode tie-break
        assertEquals(
            listOf(
                "Creativo vencida",
                "Supervivencia vencida",
                "Hardcore prioritaria",
                "Empate Hardcore",
                "Empate Supervivencia",
                "Empate Creativo"
            ),
            plan.suggestedTasks.map { it.task.title }
        )
        assertEquals(listOf(1, 2, 3, 4, 5, 6), plan.suggestedTasks.map { it.rank })
        assertTrue(plan.suggestedTasks.none { it.task.title == "Completada" })
        assertTrue(plan.suggestedTasks.none { it.task.title == "Hardcore vencida" })

        // Verify mode modification permissions
        val creative = plan.suggestedTasks.first { it.task.title == "Creativo vencida" }
        assertTrue(creative.canReschedule)
        assertTrue(creative.canDelete)

        val usedSurvival = plan.suggestedTasks.first { it.task.title == "Supervivencia vencida" }
        assertFalse(usedSurvival.canReschedule)
        assertFalse(usedSurvival.canDelete)

        val freshSurvival = plan.suggestedTasks.first { it.task.title == "Empate Supervivencia" }
        assertTrue(freshSurvival.canReschedule)
        assertFalse(freshSurvival.canDelete)

        val hardcore = plan.suggestedTasks.first { it.task.title == "Hardcore prioritaria" }
        assertFalse(hardcore.canReschedule)
        assertFalse(hardcore.canDelete)

        // Verify exact time formatting and template messages
        assertEquals("23 h y 38 min", TaskOrganizer.formatTimeSpan(23L * 60L + 38L))
        assertEquals("7 días", TaskOrganizer.formatTimeSpan(7L * 24L * 60L))
        assertEquals("45 min", TaskOrganizer.formatTimeSpan(45L))
        assertTrue(plan.summary.contains("2 están vencidas: reprográmalas."))

        val emptyPlan = TaskOrganizer.buildPlan(emptyList(), now)
        assertEquals("Todo al día. No tienes tareas pendientes.", emptyPlan.summary)

        val hcOnlyPlan = TaskOrganizer.buildPlan(
            listOf(
                ChecklistTaskEntity(
                    id = 10,
                    title = "Parcial",
                    isCompleted = false,
                    mode = ChecklistMode.HARDCORE,
                    dueAtMillis = now + 45 * 60_000L
                )
            ),
            now
        )
        assertEquals(
            "Tienes 1 tarea pendiente. La más urgente es 'Parcial', vence en 45 min.",
            hcOnlyPlan.summary
        )
        assertEquals(
            "Es Hardcore y vence en 45 min. Si vence, se bloquea.",
            hcOnlyPlan.firstReason
        )
    }

    @Test
    fun `task name change parser parses Spanish day and hour and respects mode permissions`() {
        val nowDate = AgendaDate(2026, 12, 18)
        val nowMillis = nowDate.toMillis(hour = 10, minute = 0)
        val tasks = listOf(
            ChecklistTaskEntity(
                id = 1,
                title = "Ensayo final",
                isCompleted = false,
                mode = ChecklistMode.CREATIVE,
                dueAtMillis = nowDate.toMillis(hour = 18, minute = 0)
            ),
            ChecklistTaskEntity(
                id = 2,
                title = "Práctica de física",
                isCompleted = false,
                mode = ChecklistMode.SURVIVAL,
                dueAtMillis = nowDate.toMillis(hour = 15, minute = 30),
                rescheduleCount = 0
            ),
            ChecklistTaskEntity(
                id = 3,
                title = "Laboratorio usado",
                isCompleted = false,
                mode = ChecklistMode.SURVIVAL,
                dueAtMillis = nowDate.toMillis(hour = 16, minute = 0),
                rescheduleCount = 1
            ),
            ChecklistTaskEntity(
                id = 4,
                title = "Examen Hardcore",
                isCompleted = false,
                mode = ChecklistMode.HARDCORE,
                dueAtMillis = nowDate.toMillis(hour = 20, minute = 0)
            ),
            ChecklistTaskEntity(
                id = 5,
                title = "Entrega perdida",
                isCompleted = false,
                mode = ChecklistMode.HARDCORE,
                dueAtMillis = nowDate.toMillis(hour = 8, minute = 0)
            )
        )
        val plan = TaskOrganizer.buildPlan(tasks, nowMillis)
        val allCandidates = plan.suggestedTasks + plan.lostHardcoreTasks

        // Creative: relative date + AM/PM hour
        val creativeEval = TaskNameChangeParser.evaluateCommand("cambiar ensayo mañana 5 pm", allCandidates, nowMillis)
        val creativeMatch = creativeEval.matches.first()
        assertEquals("Ensayo final", creativeMatch.item.task.title)
        assertEquals(TaskChangePermission.CREATIVE_ALLOWED, creativeMatch.permission)
        assertEquals(AgendaDate(2026, 12, 19), creativeMatch.proposedChange?.resolvedDate)
        assertEquals(AgendaTime(17, 0), creativeMatch.proposedChange?.resolvedTime)

        // Survival fresh: accent-insensitive name + numeric date + 24h time
        val survivalEval = TaskNameChangeParser.evaluateCommand("mover practica al 22/12 18:30", allCandidates, nowMillis)
        val survivalMatch = survivalEval.matches.first()
        assertEquals("Práctica de física", survivalMatch.item.task.title)
        assertEquals(TaskChangePermission.SURVIVAL_ONCE_ALLOWED, survivalMatch.permission)
        assertEquals(AgendaDate(2026, 12, 22), survivalMatch.proposedChange?.resolvedDate)
        assertEquals(AgendaTime(18, 30), survivalMatch.proposedChange?.resolvedTime)

        // Time-only change preserves original date
        val hourOnlyEval = TaskNameChangeParser.evaluateCommand("ensayo a las 9:30 am", allCandidates, nowMillis)
        assertEquals(AgendaDate(2026, 12, 18), hourOnlyEval.matches.first().proposedChange?.resolvedDate)
        assertEquals(AgendaTime(9, 30), hourOnlyEval.matches.first().proposedChange?.resolvedTime)

        // Day-only change preserves original time
        val dayOnlyEval = TaskNameChangeParser.evaluateCommand("ensayo pasado mañana", allCandidates, nowMillis)
        assertEquals(AgendaDate(2026, 12, 20), dayOnlyEval.matches.first().proposedChange?.resolvedDate)
        assertEquals(AgendaTime(18, 0), dayOnlyEval.matches.first().proposedChange?.resolvedTime)

        // Exhausted Survival, upcoming Hardcore, and lost Hardcore permissions surface "Upss, estás muerto"
        val usedMatch = TaskNameChangeParser.evaluateCommand("laboratorio", allCandidates, nowMillis).matches.first()
        assertEquals(TaskChangePermission.SURVIVAL_EXHAUSTED, usedMatch.permission)
        assertTrue(usedMatch.modeExplanation.contains("Upss, estás muerto"))

        val hcMatch = TaskNameChangeParser.evaluateCommand("examen", allCandidates, nowMillis).matches.first()
        assertEquals(TaskChangePermission.HARDCORE_LOCKED, hcMatch.permission)
        assertTrue(hcMatch.modeExplanation.contains("Upss, estás muerto"))

        val lostMatch = TaskNameChangeParser.evaluateCommand("entrega perdida", allCandidates, nowMillis).matches.first()
        assertEquals(TaskChangePermission.HARDCORE_LOST, lostMatch.permission)
        assertTrue(lostMatch.modeExplanation.contains("Upss, estás muerto"))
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

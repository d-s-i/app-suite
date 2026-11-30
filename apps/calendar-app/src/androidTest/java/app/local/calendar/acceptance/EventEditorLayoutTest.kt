package app.local.calendar.acceptance

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import android.util.TypedValue
import me.proton.core.presentation.R as ProtonResources
import java.time.LocalDate
import app.local.calendar.eventEditorDateLabel
import app.local.calendar.MainActivity
import app.suite.design.R as DesignResources
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import androidx.compose.ui.unit.sp
import org.junit.Rule
import org.junit.Test

/** Source-inspired form structure; behavior remains covered by EVENTS-001-F01. */
class EventEditorLayoutTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun top(tag: String) = ui.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top

    private fun rendered(tag: String): String {
        val layouts = mutableListOf<TextLayoutResult>()
        ui.onNodeWithTag(tag, useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return layouts.single().layoutInput.text.text
    }

    @Test fun startDateIsReadableAndDirectTouchOpensTheRealDatePicker() {
        ui.onNodeWithTag("create-event").performClick()
        val today = LocalDate.now()
        val locale = ui.activity.resources.configuration.locales[0]
        ui.onNodeWithTag("event-date", useUnmergedTree = true).assertTextEquals(eventEditorDateLabel(today.toString(), locale, today, true))
        assertTrue(rendered("event-date") == eventEditorDateLabel(today.toString(), locale, today, true))
        ui.onNodeWithTag("event-date", useUnmergedTree = true).performTouchInput { click() }
        ui.waitForIdle()
        var editorHasFocus = true
        ui.activityRule.scenario.onActivity { editorHasFocus = it.window.decorView.hasWindowFocus() }
        assertTrue("Tapping the date itself should focus the Android date-picker dialog", !editorHasFocus)
    }

    @Test fun startHourHasA24HourDialAndKeepsTheOneHourEnd() {
        ui.onNodeWithTag("create-event").performClick()
        ui.onNodeWithTag("event-all-day-switch").assertIsOff()
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).assertTextEquals("08:00")
        ui.onNodeWithTag("event-end-hour", useUnmergedTree = true).assertTextEquals("09:00")
        ui.onAllNodesWithText("Set time", useUnmergedTree = true).assertCountEquals(0)
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).performTouchInput { click() }
        ui.onNodeWithTag("event-time-dial").assertExists()
        (1..24).forEach { ui.onNodeWithTag("hour-dial-$it").assertHasClickAction() }
        ui.onNodeWithTag("hour-dial-15").performClick()
        ui.onNodeWithTag("hour-dial").assertDoesNotExist()
        ui.onNodeWithTag("minute-dial").assertExists()
        ui.onNodeWithTag("minute-dial-45").assertHasClickAction()
        ui.onNodeWithTag("minute-input").performTextReplacement("45")
        ui.onNodeWithTag("time-dial-confirm").performClick()
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).assertTextEquals("15:45")
        ui.onNodeWithTag("event-end-hour", useUnmergedTree = true).assertTextEquals("16:45")
    }

    @Test fun dial24MeansMidnightAndMinutesRemainEditable() {
        ui.onNodeWithTag("create-event").performClick()
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).performTouchInput { click() }
        ui.onNodeWithTag("hour-dial-24").performClick()
        ui.onNodeWithTag("minute-dial").assertExists()
        ui.onNodeWithTag("minute-dial-30").performClick()
        ui.onNodeWithTag("minute-input").performTextReplacement("30")
        ui.onNodeWithTag("time-dial-confirm").performClick()
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).assertTextEquals("00:30")
        ui.onNodeWithTag("event-end-hour", useUnmergedTree = true).assertTextEquals("01:30")
    }

    @Test fun lateHourRollsTheProposedEndToTheNextDay() {
        ui.onNodeWithTag("create-event").performClick()
        val date = LocalDate.now()
        val locale = ui.activity.resources.configuration.locales[0]
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).performTouchInput { click() }
        ui.onNodeWithTag("hour-dial-23").performClick()
        ui.onNodeWithTag("minute-quick-30").performClick()
        ui.onNodeWithTag("time-dial-confirm").performClick()
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).assertTextEquals("23:30")
        ui.onNodeWithTag("event-end-hour", useUnmergedTree = true).assertTextEquals("00:30")
        ui.onNodeWithTag("event-end-date", useUnmergedTree = true)
            .assertTextEquals(eventEditorDateLabel(date.plusDays(1).toString(), locale, date, true))
    }

    @Test fun calendarUsesProtonCoreResourcesForItsRenderedBackground() {
        val theme = ui.activity.theme
        assertTrue(theme.resolveAttribute(ProtonResources.attr.brand_norm, TypedValue(), true))
        val image = ui.onNodeWithTag("calendar-app").captureToImage().toPixelMap()
        val actual = image[image.width - 5, image.height - 40].toArgb()
        assertEquals(ui.activity.resources.getColor(ProtonResources.color.background_norm, theme), actual)
    }

    @Test fun createActionUsesA24dpProtonIconInA48dpTouchTarget() {
        val density = ui.activity.resources.displayMetrics.density
        val touch = ui.onNodeWithTag("create-event").fetchSemanticsNode().boundsInRoot
        val icon = ui.onNodeWithTag("create-event-icon", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(ui.activity.resources.getDrawable(DesignResources.drawable.ic_proton_plus, ui.activity.theme).intrinsicWidth > 0)
        assertTrue(kotlin.math.abs(touch.width - 48f * density) < 2f)
        assertTrue(kotlin.math.abs(icon.width - 24f * density) < 2f)
        assertTrue(kotlin.math.abs(icon.center.x - touch.center.x) < 2f)
        assertTrue(kotlin.math.abs(icon.center.y - touch.center.y) < 2f)
        ui.onNodeWithTag("create-event").assertHasClickAction()
    }

    @Test fun repeatNumberAndUnitGlideInlineWithoutPopupOrKeyboard() {
        ui.onNodeWithTag("create-event").performClick()
        ui.onNodeWithTag("event-repeat-row").performScrollTo().performClick()
        ui.onNodeWithTag("event-repeat-every").assertTextEquals("Every")
        val labelLayouts = mutableListOf<TextLayoutResult>()
        ui.onNodeWithTag("event-repeat-every", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(labelLayouts) }
        assertEquals("Inline label matches the value typography", 16.sp, labelLayouts.single().layoutInput.style.fontSize)
        val density = ui.activity.resources.displayMetrics.density
        val interval = ui.onNodeWithTag("event-repeat-interval", useUnmergedTree = true)
        interval.assertTextEquals("1")
        val numberWheel = ui.onNodeWithTag("event-repeat-interval-adjuster", useUnmergedTree = true)
        assertFalse("No text input or keyboard", numberWheel.fetchSemanticsNode().config.contains(SemanticsActions.SetText))
        assertEquals(0f..30f, numberWheel.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.ProgressBarRangeInfo].range)
        val numberBounds = numberWheel.fetchSemanticsNode().boundsInRoot
        val unitBounds = ui.onNodeWithTag("event-repeat-unit-adjuster", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(numberBounds.height >= 46f * density)
        assertTrue("Compact 64dp number surface", kotlin.math.abs(numberBounds.width - 64f * density) < 2f)
        assertTrue("Readable 96dp unit surface", kotlin.math.abs(unitBounds.width - 96f * density) < 2f)
        assertTrue("Controls keep Proton's 8dp spacing", kotlin.math.abs(unitBounds.left - numberBounds.right - 8f * density) < 2f)
        val editorRight = ui.onNodeWithTag("event-editor", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.right
        assertTrue("Unit remains within the editor on compact screens", unitBounds.right < editorRight - 12f * density)
        val fieldPixels = numberWheel.captureToImage().toPixelMap()
        assertEquals("Inline choices stay quiet at rest",
            ui.activity.resources.getColor(ProtonResources.color.background_norm, ui.activity.theme),
            fieldPixels[fieldPixels.width - 10, fieldPixels.height / 2].toArgb())
        numberWheel.performTouchInput { swipeUp() }
        assertTrue(ui.onNodeWithTag("event-repeat-interval", useUnmergedTree = true).fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString("").toInt() > 1)
        numberWheel.performSemanticsAction(SemanticsActions.SetProgress) { it(30f) }
        ui.onNodeWithTag("event-repeat-interval", useUnmergedTree = true).assertTextEquals("31")
        ui.onNodeWithTag("event-repeat-unit-adjuster", useUnmergedTree = true).performTouchInput { swipeUp() }
        ui.onNodeWithTag("event-repeat-unit", useUnmergedTree = true).assertTextEquals("Week")
        ui.onNodeWithTag("event-repeat-interval", useUnmergedTree = true).assertTextEquals("5")
        assertEquals(0f..4f, numberWheel.fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.ProgressBarRangeInfo].range)
        ui.onNodeWithTag("event-repeat-unit-adjuster", useUnmergedTree = true).performTouchInput { swipeDown() }
        ui.onNodeWithTag("event-repeat-unit", useUnmergedTree = true).assertTextEquals("Day")
        ui.onNodeWithTag("event-repeat-interval-popup").assertDoesNotExist()
        ui.onNodeWithTag("event-repeat-unit-popup").assertDoesNotExist()
        val centers = listOf("event-repeat-every", "event-repeat-interval", "event-repeat-unit").map { tag ->
            ui.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center.y
        }
        assertTrue("Every, interval and unit share a row", centers.max() - centers.min() < 8f * density)
    }

    @Test fun monthlyChoicesAreFreeAndNewSeriesHaveNoEndingPicker() {
        ui.onNodeWithTag("create-event").performClick()
        ui.onNodeWithTag("event-repeat-row").performScrollTo().performClick()
        ui.onNodeWithTag("event-repeat-unit-adjuster", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(2f) }
        ui.onNodeWithTag("event-repeat-unit", useUnmergedTree = true).assertTextEquals("Month")
        ui.onNodeWithTag("event-repeat-month-interval", useUnmergedTree = true).performTextReplacement("12")
        ui.onNodeWithTag("event-repeat-month-interval", useUnmergedTree = true).assertTextEquals("12")
        ui.onNodeWithTag("event-month-day-adjuster", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(30f) }
        ui.onNodeWithTag("event-month-day", useUnmergedTree = true).assertTextEquals("31")
        ui.onNodeWithTag("event-month-pattern-adjuster", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(1f) }
        ui.onNodeWithTag("event-month-pattern", useUnmergedTree = true).assertTextEquals("Weekday")
        ui.onNodeWithTag("event-month-ordinal-adjuster", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(4f) }
        ui.onNodeWithTag("event-month-ordinal", useUnmergedTree = true).assertTextEquals("Fifth")
        ui.onNodeWithTag("event-month-weekday-adjuster", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        ui.onNodeWithTag("event-month-weekday", useUnmergedTree = true).assertTextEquals("Monday")
        listOf("event-repeat-until", "event-repeat-count", "event-repeat-ending-date", "event-repeat-ending-count").forEach {
            ui.onNodeWithTag(it).assertDoesNotExist()
        }
    }

    @Test fun tappingEachInlineSelectorOpensAStableScrollableChoicePopup() {
        ui.onNodeWithTag("create-event").performClick()
        ui.onNodeWithTag("event-repeat-row").performScrollTo().performClick()
        ui.onNodeWithTag("event-repeat-interval-adjuster").performTouchInput { click() }
        val dayList = ui.onNodeWithTag("event-repeat-interval-popup-list")
        val density = ui.activity.resources.displayMetrics.density
        val firstChoice = ui.onNodeWithTag("event-repeat-interval-popup-item-0")
        firstChoice.assertIsSelected()
        assertTrue("First choice is centered, not pinned to the top",
            kotlin.math.abs(firstChoice.fetchSemanticsNode().boundsInRoot.center.y -
                dayList.fetchSemanticsNode().boundsInRoot.center.y) < 3f * density)
        dayList.assertExists().performScrollToIndex(30)
        val lastChoice = ui.onNodeWithTag("event-repeat-interval-popup-item-30")
        lastChoice.assertIsSelected()
        assertTrue("Last choice is also centered",
            kotlin.math.abs(lastChoice.fetchSemanticsNode().boundsInRoot.center.y -
                dayList.fetchSemanticsNode().boundsInRoot.center.y) < 3f * density)
        lastChoice.performClick()
        ui.onNodeWithTag("event-repeat-interval-popup").assertDoesNotExist()
        ui.onNodeWithTag("event-repeat-interval", useUnmergedTree = true).assertTextEquals("31")
        ui.onNodeWithTag("event-repeat-unit-adjuster").performTouchInput { click() }
        ui.onNodeWithTag("event-repeat-unit-popup-list").assertExists()
        ui.onNodeWithTag("event-repeat-unit-popup-item-1").performClick()
        ui.onNodeWithTag("event-repeat-unit-popup").assertDoesNotExist()
        ui.onNodeWithTag("event-repeat-unit", useUnmergedTree = true).assertTextEquals("Week")
        ui.onNodeWithTag("event-repeat-interval", useUnmergedTree = true).assertTextEquals("5")
        ui.onNodeWithTag("event-repeat-interval-adjuster").performTouchInput { click() }
        ui.onNodeWithTag("event-repeat-interval-popup-list").performScrollToIndex(0)
        ui.onNodeWithTag("event-repeat-interval-popup-cancel").performClick()
        ui.onNodeWithTag("event-repeat-interval", useUnmergedTree = true).assertTextEquals("5")
        ui.onNodeWithTag("event-repeat-unit-adjuster").performTouchInput { click() }
        ui.onNodeWithTag("event-repeat-unit-popup-item-2").performClick()
        ui.onNodeWithTag("event-repeat-unit-popup").assertDoesNotExist()
        ui.onNodeWithTag("event-repeat-unit", useUnmergedTree = true).assertTextEquals("Month")
        ui.onNodeWithTag("event-month-pattern-adjuster").performTouchInput { click() }
        ui.onNodeWithTag("event-month-pattern-popup-item-1").performClick()
        ui.onNodeWithTag("event-month-pattern-popup").assertDoesNotExist()
        ui.onNodeWithTag("event-month-pattern", useUnmergedTree = true).assertTextEquals("Weekday")
        ui.onNodeWithTag("event-month-ordinal-adjuster").performScrollTo().performTouchInput { click() }
        ui.onNodeWithTag("event-month-ordinal-popup-list").performScrollToIndex(5)
        ui.onNodeWithTag("event-month-ordinal-popup-item-5").performClick()
        ui.onNodeWithTag("event-month-ordinal-popup").assertDoesNotExist()
        ui.onNodeWithTag("event-month-ordinal", useUnmergedTree = true).assertTextEquals("Last")
        ui.onNodeWithTag("event-month-weekday-adjuster").performScrollTo().performTouchInput { click() }
        ui.onNodeWithTag("event-month-weekday-popup-list").performScrollToIndex(6)
        ui.onNodeWithTag("event-month-weekday-popup-item-6").performClick()
        ui.onNodeWithTag("event-month-weekday-popup").assertDoesNotExist()
        ui.onNodeWithTag("event-month-weekday", useUnmergedTree = true).assertTextEquals("Sunday")
        ui.onNodeWithTag("event-month-pattern-adjuster").performScrollTo().performTouchInput { click() }
        ui.onNodeWithTag("event-month-pattern-popup-item-0").performClick()
        ui.onNodeWithTag("event-month-pattern-popup").assertDoesNotExist()
        ui.onNodeWithTag("event-month-day-adjuster").performScrollTo().performTouchInput { click() }
        ui.onNodeWithTag("event-month-day-popup-list").performScrollToIndex(30)
        ui.onNodeWithTag("event-month-day-popup-item-30").performClick()
        ui.onNodeWithTag("event-month-day-popup").assertDoesNotExist()
        ui.onNodeWithTag("event-month-day", useUnmergedTree = true).assertTextEquals("31")
    }

    @Test fun popupSwipeSelectsTheCenteredValueWithoutAnotherTap() {
        ui.onNodeWithTag("create-event").performClick()
        ui.onNodeWithTag("event-repeat-row").performScrollTo().performClick()
        ui.onNodeWithTag("event-repeat-interval-adjuster").performTouchInput { click() }
        val list = ui.onNodeWithTag("event-repeat-interval-popup-list")
        list.performTouchInput { swipeUp() }
        ui.waitForIdle()
        val selected = ui.onAllNodes(isSelected(), useUnmergedTree = true).fetchSemanticsNodes()
            .filter { node -> node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { "" }
                .startsWith("event-repeat-interval-popup-item-") }
        assertEquals(1, selected.size)
        val value = selected.single().config[androidx.compose.ui.semantics.SemanticsProperties.TestTag]
            .substringAfterLast('-').toInt() + 1
        assertTrue("Scroll moves away from the initial choice", value > 1)
        assertTrue("Chosen row remains at the list center",
            kotlin.math.abs(selected.single().boundsInRoot.center.y - list.fetchSemanticsNode().boundsInRoot.center.y) <
                3f * ui.activity.resources.displayMetrics.density)
        ui.onNodeWithTag("event-repeat-interval-popup-confirm").performClick()
        ui.onNodeWithTag("event-repeat-interval", useUnmergedTree = true).assertTextEquals(value.toString())
    }

    @Test fun editorHasProtonStyleSectionOrderAndTopActions() {
        ui.onNodeWithTag("create-event").performClick()
        ui.onNodeWithTag("event-editor", useUnmergedTree = true).assertExists()
        ui.onNodeWithText("All day selected").assertDoesNotExist()
        ui.onNodeWithText("Start date").assertDoesNotExist()
        ui.onNodeWithText("End date").assertDoesNotExist()
        ui.onNodeWithText("Add a title", useUnmergedTree = true).assertExists()
        val titleHeight = ui.onNodeWithTag("event-title", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.height
        val fontPixels = ui.activity.resources.displayMetrics.density * ui.activity.resources.configuration.fontScale
        assertTrue("Title should wrap its text without a forced 54dp height", titleHeight < 30f * fontPixels)
        listOf("🗓️", "🌐", "🔁", "📝").forEach { emoji ->
            ui.onAllNodesWithText(emoji, useUnmergedTree = true).assertCountEquals(0)
        }
        listOf(DesignResources.drawable.ic_proton_clock, DesignResources.drawable.ic_proton_earth,
            DesignResources.drawable.ic_proton_arrows_rotate, DesignResources.drawable.ic_proton_text_align_left).forEach { icon ->
            assertTrue(ui.activity.resources.getDrawable(icon, ui.activity.theme).intrinsicWidth > 0)
        }
        val dateLayouts = mutableListOf<TextLayoutResult>()
        ui.onNodeWithTag("event-date", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(dateLayouts) }
        assertTrue("Date and time rows use 14sp", dateLayouts.single().layoutInput.style.fontSize == 14.sp)
        assertTrue(top("event-close") < top("event-title"))
        assertTrue(top("event-save") < top("event-title"))
        val saveHeight = ui.onNodeWithTag("event-save").fetchSemanticsNode().boundsInRoot.height
        assertTrue("Shared Proton text button touch height ${saveHeight / ui.activity.resources.displayMetrics.density}dp", saveHeight >= 46f * ui.activity.resources.displayMetrics.density)
        assertTrue(top("event-title") < top("event-all-day-switch"))
        assertTrue(top("event-all-day-switch") < top("event-date"))
        val density = ui.activity.resources.displayMetrics.density
        val allDayHeight = ui.onNodeWithTag("event-all-day-switch", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.height
        assertTrue("All-day touch row should be 48dp", allDayHeight <= 50f * density)
        assertTrue("Date rows should not add extra vertical padding", top("event-end-date") - top("event-date") <= 50f * density)
        val editorLeft = ui.onNodeWithTag("event-editor", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left
        val dateLeft = ui.onNodeWithTag("event-date", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left
        assertTrue("Proton-style content gutter", dateLeft - editorLeft > 35f)
        fun mid(tag: String) = ui.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center.y
        assertTrue(kotlin.math.abs(mid("event-all-day-icon") - mid("event-all-day-switch")) < 8f)
        assertTrue(kotlin.math.abs(mid("event-zone-icon") - mid("event-zone")) < 8f)
        assertTrue(kotlin.math.abs(mid("event-repeat-icon") - mid("event-repeat")) < 8f)
        assertTrue("Repeat label should sit at the center of its row", kotlin.math.abs(mid("event-repeat") - mid("event-repeat-row")) < 4f)
        assertTrue(kotlin.math.abs(mid("event-description-icon") - mid("event-description")) < 22f)
        assertTrue(top("event-date") < top("event-end-date"))
        assertTrue(top("event-end-date") < top("event-repeat"))
        assertTrue(top("event-repeat") < top("event-description"))
        ui.onNodeWithTag("event-all-day-switch").assertIsOff()
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).assertExists()
        ui.onNodeWithTag("event-end-hour", useUnmergedTree = true).assertExists()
        assertTrue(kotlin.math.abs(top("event-date") - top("event-hour")) < 5f)
        assertTrue(kotlin.math.abs(top("event-end-date") - top("event-end-hour")) < 5f)
        ui.onNodeWithTag("event-all-day-switch").performClick().assertIsOn()
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).assertDoesNotExist()
        ui.onNodeWithTag("event-close").performClick()
        ui.onNodeWithTag("event-editor", useUnmergedTree = true).assertDoesNotExist()
    }
}

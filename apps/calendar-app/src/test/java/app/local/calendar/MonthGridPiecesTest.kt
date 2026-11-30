package app.local.calendar

import app.suite.design.SuiteColors
import androidx.compose.ui.graphics.Color
import org.junit.Assert.*
import org.junit.Test

class MonthGridPiecesTest {
    @Test fun monthRulesKeepSixRowsAndSixColumnDividers() {
        val lines = monthGridSegments(width = 700f, height = 600f)
        assertEquals(12, lines.size)
        assertEquals(0f, lines.first().from.y, 0.001f)
        assertEquals(500f, lines[5].from.y, 0.001f)
        assertEquals(100f, lines[6].from.x, 0.001f)
        assertEquals(600f, lines.last().from.x, 0.001f)
    }

    @Test fun dateTextAndEventBandsRetainTodaySpilloverAndPastColors() {
        assertEquals(SuiteColors.Accent, monthDateColor(true, false, SuiteColors.Accent, SuiteColors.Muted, SuiteColors.Ink))
        assertEquals(SuiteColors.Muted, monthDateColor(false, false, SuiteColors.Accent, SuiteColors.Muted, SuiteColors.Ink))
        assertEquals(SuiteColors.Ink, monthDateColor(false, true, SuiteColors.Accent, SuiteColors.Muted, SuiteColors.Ink))
        val current = monthBarPalette(false, SuiteColors.Accent, SuiteColors.Muted,
            SuiteColors.Soft, SuiteColors.Line, SuiteColors.Ink)
        assertEquals(SuiteColors.Accent, current.fill)
        assertEquals(Color.White, current.ink)
        assertEquals(SuiteColors.Ink, current.strip)
        val past = monthBarPalette(true, SuiteColors.Accent, SuiteColors.Muted,
            SuiteColors.Soft, SuiteColors.Line, SuiteColors.Ink)
        assertEquals(SuiteColors.Soft, past.fill)
        assertEquals(SuiteColors.Muted, past.ink)
        assertEquals(SuiteColors.Line, past.strip)
    }
}

package app.local.audiobook

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class LabelTypographyTest {
    @Test fun labelSizesUseThemedRolesAndOnlyCustomSizesOverrideTheBody() {
        val headline = TextStyle(fontSize = 23.sp)
        val small = TextStyle(fontSize = 13.sp)
        val body = TextStyle(fontSize = 17.sp, letterSpacing = 1.sp)

        assertSame(headline, labelTypography(24, headline, small, body))
        assertSame(small, labelTypography(14, headline, small, body))
        assertSame(body, labelTypography(16, headline, small, body))
        assertSame(body, labelTypography(18, headline, small, body))
        assertEquals(body.copy(fontSize = 20.sp), labelTypography(20, headline, small, body))
    }
}

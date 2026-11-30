package app.local.calendar

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.*
import org.junit.Test

class ReadableValueTest {
    @Test fun unchangedOrEmptyDraftUsesIdentityMapping() {
        for (input in listOf("", "09:30")) {
            val result = ReadableValue { it }.filter(AnnotatedString(input))
            assertEquals(input, result.text.text)
            assertEquals(input.length, result.offsetMapping.originalToTransformed(input.length))
            assertEquals(input.length, result.offsetMapping.transformedToOriginal(input.length))
        }
        val empty = ReadableValue { "Readable" }.filter(AnnotatedString(""))
        assertEquals("", empty.text.text)
        assertEquals(0, empty.offsetMapping.originalToTransformed(0))
    }

    @Test fun displayedDateKeepsCursorOffsetsInsideBothStrings() {
        val result = ReadableValue { "Saturday, 6 February" }.filter(AnnotatedString("2027-02-06"))
        assertEquals("Saturday, 6 February", result.text.text)
        assertEquals(0, result.offsetMapping.originalToTransformed(-5))
        assertEquals(result.text.length, result.offsetMapping.originalToTransformed(10))
        assertEquals(10, result.offsetMapping.transformedToOriginal(result.text.length + 9))
    }
}

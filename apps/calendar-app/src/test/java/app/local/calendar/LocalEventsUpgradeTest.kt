package app.local.calendar

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalEventsUpgradeTest {
    @Test fun legacyEndsPreserveAllDayDateAndAnElapsedHourAcrossMidnightOrGap() {
        val midnight = LocalDate.parse("2027-02-06")
        assertEquals(midnight to null, legacyV1End(midnight, null, "UTC"))
        assertEquals(midnight.plusDays(1) to LocalTime.of(0, 30),
            legacyV1End(midnight, LocalTime.of(23, 30), "UTC"))
        val gap = LocalDate.parse("2027-03-28")
        assertEquals(gap to LocalTime.of(3, 30),
            legacyV1End(gap, LocalTime.of(1, 30), "Europe/Paris"))
    }

    @Test fun onlyEarlierKnownVersionsMayUpgradeToSeven() {
        for (version in 1..6) assertTrue(isSupportedDbUpgrade(version, 7))
        for (version in listOf(0, 7, 8)) assertFalse(isSupportedDbUpgrade(version, 7))
        for (version in listOf(0, 6, 9)) assertFalse(isSupportedDbUpgrade(5, version))
        for (version in 1..7) assertTrue(isSupportedDbUpgrade(version, 8))
        for (version in listOf(0, 8, 9)) assertFalse(isSupportedDbUpgrade(version, 8))
    }
}

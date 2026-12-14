package io.github.alpaca233114514.iridium

import java.time.*
import org.junit.Assert.*
import org.junit.Test

class TimeTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private fun life(birth: String, now: String, z: ZoneId = zone) =
        Life(Profile(LocalDateTime.parse(birth), z), LocalDateTime.parse(now).atZone(z).toInstant())

    @Test fun birthdayAtMidnightEvenForEveningBirth() {
        val before = life("2004-12-15T19:32", "2026-12-14T23:59:59")
        val after = Life(before.profile, before.now.plusSeconds(1))
        assertEquals(21, before.age)
        assertFalse(before.birthday)
        assertEquals(22, after.age)
        assertTrue(after.shouldCelebrate(false))
        assertFalse(after.shouldCelebrate(true))
        assertEquals(before.elapsed + 1, after.elapsed)
        assertEquals(21, after.exact.years)
        assertEquals(22, Life(after.profile, after.now.plusSeconds(70320)).exact.years)
        assertTrue(Life(after.profile, after.now.plusSeconds(86399)).birthday)
        assertFalse(Life(after.profile, after.now.plusSeconds(86400)).birthday)
    }

    @Test fun leapsAndNewYear() {
        val leap = life("2000-02-29T00:00", "2027-02-28T00:00")
        assertTrue(leap.birthday)
        assertEquals(27, leap.exact.years)
        assertEquals(LocalDate.of(2028, 2, 29), leap.next)
        assertFalse(life("2000-02-29T00:00", "2028-02-28T23:59:59").birthday)
        assertTrue(life("2000-02-29T00:00", "2028-02-29T00:00").birthday)
        assertTrue(life("2016-01-01T12:00", "2026-01-01T00:00").birthday)
        assertFalse(life("2026-01-01T00:00", "2026-01-01T00:00").birthday)
    }

    @Test fun weeksAndLimits() {
        val birth = life("2000-01-01T00:00", "2000-01-01T00:00")
        assertEquals(4175, birth.profile.weeks)
        assertEquals(0, birth.week)
        assertEquals(1, Life(birth.profile, birth.now.plusSeconds(604800)).week)
        val later = Life(birth.profile, birth.profile.end.plusSeconds(1))
        assertEquals(1.0, later.fraction, 0.0)
        assertEquals(0L, later.remaining)
        assertEquals(Span(0,0,0,0,0,0), later.left)
        assertFalse(birth.profile.valid(birth.now.minusSeconds(1)))
    }

    @Test fun calendarAcrossDstAndMonthEnd() {
        val ny = ZoneId.of("America/New_York")
        val a = life("2026-03-07T12:00", "2026-03-08T12:00", ny)
        assertEquals(23 * 3600L, a.elapsed)
        assertEquals(1, a.exact.days)
        val b = life("2026-10-31T12:00", "2026-11-01T12:00", ny)
        assertEquals(25 * 3600L, b.elapsed)
        assertEquals(1, b.exact.days)
        assertEquals(Span(0,1,0,0,0,0), life("2025-01-31T12:00", "2025-02-28T12:00").exact)
    }

    @Test fun decimalNeverRollsOverBeforeMidnight() {
        for (year in 1905..2100) {
            for (date in listOf("1904-02-29", "1904-01-01", "1904-12-15")) {
                val p = Profile(LocalDate.parse(date).atTime(16, 30), zone)
                val boundary = p.date.withYear(year).atStartOfDay(zone).toInstant()
                val before = Life(p, boundary.minusMillis(1))
                val after = Life(p, boundary)
                assertEquals("99999", before.decimals)
                assertEquals("00000", after.decimals)
                assertEquals(before.age + 1, after.age)
                assertTrue(after.birthday)
                assertFalse(before.birthday)
            }
        }
    }

    @Test fun ignitionTransitions() {
        for (age in listOf(1, 10, 20, 100, 150)) {
            assertEquals(Glow(age-1, 1f), ignition(age, 0f))
            assertEquals(Glow(age, 1f), ignition(age, 1f))
            for (i in 0..1000) assertTrue(ignition(age, i / 1000f).power in 0f..1f)
        }
    }
}

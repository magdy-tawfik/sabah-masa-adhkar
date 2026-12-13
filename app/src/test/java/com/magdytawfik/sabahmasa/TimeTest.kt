package com.magdytawfik.sabahmasa
import org.junit.Assert.*
import org.junit.Test
import java.time.*
class TimeTest {
    @Test fun localMidnightNotUtc() {
        val cairo = ZoneId.of("Africa/Cairo")
        val before = DayProvider(Clock.fixed(Instant.parse("2026-12-13T21:59:59Z"), ZoneOffset.UTC)) { cairo }
        val after = DayProvider(Clock.fixed(Instant.parse("2026-12-13T22:00:01Z"), ZoneOffset.UTC)) { cairo }
        assertEquals("2026-12-13",before.today()); assertEquals("2026-12-14",after.today())
    }
    @Test fun reminderKeepsWallTimeAcrossDst() {
        val cairo=ZoneId.of("Africa/Cairo")
        val start=ZonedDateTime.of(2026,4,23,19,0,0,0,cairo)
        val next=nextReminder(start,7*60+15)
        assertEquals(LocalDate.of(2026,4,24),next.toLocalDate()); assertEquals(LocalTime.of(7,15),next.toLocalTime())
    }
    @Test fun hapticPulsesFollowCommittedCount() {
        assertEquals(Pulse.TAP,pulseFor(1,100))
        assertEquals(Pulse.TEN,pulseFor(10,100))
        assertEquals(Pulse.TAP,pulseFor(11,100))
        assertEquals(Pulse.COMPLETE,pulseFor(100,100))
        assertEquals(Pulse.COMPLETE,pulseFor(3,3))
    }
    @Test fun countsAreNotNegative() { assertEquals(0,Item(Dhikr("1","morning",1,"",3,"",""),3).remaining) }
}

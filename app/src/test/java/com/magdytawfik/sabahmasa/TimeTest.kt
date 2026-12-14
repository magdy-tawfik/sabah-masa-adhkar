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

class OfflineTimingTest {
    @org.junit.Test fun fastGapsReachAndLeaveSlowPulse() {
        org.junit.Assert.assertEquals(1,nextFastRun(0,160))
        org.junit.Assert.assertEquals(2,nextFastRun(1,180))
        org.junit.Assert.assertEquals(0,nextFastRun(2,181))
    }
    @org.junit.Test fun habitFallbackAndOffset() {
        org.junit.Assert.assertEquals(420,habitReminder(listOf(415,425),420))
        org.junit.Assert.assertEquals(407,habitReminder(listOf(400,415,420,470),420))
        org.junit.Assert.assertEquals(0,habitReminder(listOf(0,2,8),420))
    }
    @org.junit.Test fun cairoOffsetsAndDarkBoundary() {
        val zone=java.time.ZoneId.of("Africa/Cairo")
        val date=java.time.LocalDate.of(2026,12,13)
        val p=cairoPrayers(date,zone)!!
        org.junit.Assert.assertEquals(p.fajr.toInstant().plusSeconds(600),prayerReminder(Group.MORNING,date,zone)!!.toInstant())
        org.junit.Assert.assertEquals(p.asr.toInstant().plusSeconds(600),prayerReminder(Group.EVENING,date,zone)!!.toInstant())
        val sunset=p.maghrib.toInstant().atZone(zone)
        org.junit.Assert.assertEquals(false,afterSunset(sunset.minusSeconds(1)))
        org.junit.Assert.assertEquals(true,afterSunset(sunset))
        org.junit.Assert.assertNull(prayerReminder(Group.MORNING,date,java.time.ZoneOffset.UTC))
    }
}

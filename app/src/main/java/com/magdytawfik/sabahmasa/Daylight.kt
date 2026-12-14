package com.magdytawfik.sabahmasa

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.time.*

// Local-only preset. When the device is outside Egypt's time zone, do not guess a city.
internal fun cairoPrayers(date: LocalDate, zone: ZoneId): PrayerTimes? = if(zone.id!="Africa/Cairo") null else
    PrayerTimes(Coordinates(30.0444,31.2357),DateComponents(date.year,date.monthValue,date.dayOfMonth),CalculationMethod.EGYPTIAN.parameters)

internal fun prayerReminder(group:Group, date:LocalDate, zone:ZoneId): ZonedDateTime? {
    val p=cairoPrayers(date,zone) ?: return null
    return (if(group==Group.MORNING) p.fajr else p.asr)?.toInstant()?.atZone(zone)?.plusMinutes(10)
}
internal fun afterSunset(now:ZonedDateTime):Boolean? {
    val p=cairoPrayers(now.toLocalDate(),now.zone) ?: return null
    val sunset=p.maghrib?.toInstant() ?: return null
    val sunrise=p.sunrise?.toInstant() ?: return null
    val i=now.toInstant()
    return !i.isBefore(sunset) || i.isBefore(sunrise)
}
internal fun habitReminder(samples:List<Int>, fallback:Int):Int {
    if(samples.size<3) return fallback
    val ordered=samples.sorted()
    val median=(ordered[(ordered.size-1)/2]+ordered[ordered.size/2])/2
    return (median-10).coerceAtLeast(0)
}

// Two consecutive very short gaps trigger the slower visual pulse, never a count limit.
internal fun nextFastRun(previous:Int,gapMs:Long):Int = if(gapMs in 0..180) (previous+1).coerceAtMost(2) else 0

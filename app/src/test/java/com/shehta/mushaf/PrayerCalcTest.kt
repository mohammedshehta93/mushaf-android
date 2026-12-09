package com.shehta.mushaf

import com.shehta.mushaf.data.Methods
import com.shehta.mushaf.data.PrayerCalc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checked against published timetables (Umm al-Qura for Makkah, the Egyptian authority for Cairo). */
class PrayerCalcTest {
    private fun minutes(h: Double) = Math.round(h * 60).toInt()

    @Test fun makkahUmmAlQura() {
        val t = PrayerCalc.compute(2026, 11, 12, 21.4225, 39.8262, 3.0, Methods.byId("umm_alqura"), 1)
        assertEquals(5 * 60 + 11, minutes(t.fajr), 3)
        assertEquals(12 * 60 + 5, minutes(t.dhuhr), 2)
        assertEquals(minutes(t.maghrib) + 90, minutes(t.isha))
    }

    /** Manama, 5 Dec 2026, Gulf method — same as the AlAdhan API (api.aladhan.com, method 8) for these coordinates. */
    @Test fun manamaGulfMatchesAlAdhan() {
        val t = PrayerCalc.compute(2026, 12, 5, 26.2235, 50.5876, 3.0, Methods.byId("gulf"), 1)
        assertEquals(4 * 60 + 42, minutes(t.fajr), 1)
        assertEquals(6 * 60 + 11, minutes(t.sunrise), 1)
        assertEquals(11 * 60 + 28, minutes(t.dhuhr), 1)
        assertEquals(14 * 60 + 26, minutes(t.asr), 1)
        assertEquals(16 * 60 + 46, minutes(t.maghrib), 1)
        assertEquals(18 * 60 + 16, minutes(t.isha), 1)
    }

    /** The official Bahrain timetable as published daily, 29 Nov – 5 Dec 2026 (Manama): every prayer to the minute. */
    @Test fun bahrainOfficialTimetable() {
        val official = mapOf(
            intArrayOf(11, 29) to "04:44 06:06 11:27 14:25 16:46 18:06", intArrayOf(11, 30) to "04:45 06:06 11:27 14:25 16:46 18:06",
            intArrayOf(12, 1) to "04:45 06:07 11:28 14:26 16:46 18:06", intArrayOf(12, 2) to "04:46 06:08 11:28 14:26 16:46 18:06",
            intArrayOf(12, 3) to "04:47 06:08 11:29 14:26 16:46 18:06", intArrayOf(12, 4) to "04:47 06:09 11:29 14:26 16:46 18:06",
            intArrayOf(12, 5) to "04:48 06:10 11:29 14:26 16:46 18:07",
        )
        val m = Methods.resolve(Methods.AUTO, 26.2235, 50.5876)
        assertTrue(m.id == "bahrain")
        for ((d, want) in official) {
            val t = PrayerCalc.compute(2026, d[0], d[1], 26.2235, 50.5876, 3.0, m, 1)
            val got = t.list().joinToString(" ") { val x = minutes(it); String.format(java.util.Locale.US, "%02d:%02d", x / 60, x % 60) }
            org.junit.Assert.assertEquals("${d[0]}/${d[1]}", want, got)
        }
    }

    @Test fun cairoEgyptian() {
        val t = PrayerCalc.compute(2026, 11, 12, 30.0444, 31.2357, 2.0, Methods.byId("egypt"), 1)
        assertTrue(minutes(t.fajr) in (4 * 60 + 45)..(4 * 60 + 55))
        assertTrue(minutes(t.maghrib) in (16 * 60 + 58)..(17 * 60 + 4))
    }

    @Test fun qiblaDirections() {
        assertEquals(246.0, PrayerCalc.qibla(26.2235, 50.5876), 1.5)   // Manama
        assertEquals(136.0, PrayerCalc.qibla(30.0444, 31.2357), 1.5)   // Cairo
        assertEquals(119.0, PrayerCalc.qibla(51.5074, -0.1278), 1.5)   // London
    }

    @Test fun highLatitudeNeverNaN() {
        val t = PrayerCalc.compute(2026, 6, 21, 51.5074, -0.1278, 1.0, Methods.byId("mwl"), 1)
        assertTrue(t.list().none { it.isNaN() })
    }

    private fun assertEquals(expected: Int, actual: Int, tolerance: Int) =
        assertTrue("expected $expected±$tolerance but was $actual", kotlin.math.abs(expected - actual) <= tolerance)
}

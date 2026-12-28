package com.kewen.pureheadphone

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

class SyncedAtTest {
    private val utc = ZoneOffset.UTC

    @Test
    fun epochZero_formatsAsMidnight() {
        assertEquals("00:00", formatSyncedAt(0L, utc))
    }

    @Test
    fun format_padsHoursAndMinutes() {
        val millis = ZonedDateTime.of(2026, 12, 28, 9, 5, 59, 0, utc).toInstant().toEpochMilli()
        assertEquals("09:05", formatSyncedAt(millis, utc))
    }

    @Test
    fun format_truncatesSeconds() {
        val millis = ZonedDateTime.of(2026, 12, 28, 23, 59, 59, 999_000_000, utc).toInstant().toEpochMilli()
        assertEquals("23:59", formatSyncedAt(millis, utc))
    }

    @Test
    fun format_usesProvidedZone() {
        val millis = ZonedDateTime.of(2026, 12, 28, 16, 30, 0, 0, utc).toInstant().toEpochMilli()
        assertEquals("00:30", formatSyncedAt(millis, ZoneId.of("Asia/Shanghai")))
        assertEquals("11:30", formatSyncedAt(millis, ZoneId.of("America/New_York")))
    }

    @Test
    fun format_handlesDayBoundaryAcrossZones() {
        val millis = ZonedDateTime.of(2026, 12, 28, 0, 15, 0, 0, utc).toInstant().toEpochMilli()
        assertEquals("08:15", formatSyncedAt(millis, ZoneId.of("Asia/Shanghai")))
        assertEquals("19:15", formatSyncedAt(millis, ZoneId.of("America/New_York")))
    }
}

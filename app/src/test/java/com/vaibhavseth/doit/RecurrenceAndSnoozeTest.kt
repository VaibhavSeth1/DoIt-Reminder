package com.vaibhavseth.doit

import com.vaibhavseth.doit.data.local.entity.RecurrenceEndType
import com.vaibhavseth.doit.data.local.entity.RecurrenceType
import com.vaibhavseth.doit.data.local.entity.ReminderEntity
import com.vaibhavseth.doit.domain.RecurrenceCalculator
import com.vaibhavseth.doit.domain.SmartSnoozeCalculator
import com.vaibhavseth.doit.domain.SmartSnoozeOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

class RecurrenceAndSnoozeTest {

    @Test
    fun dailyRecurrenceAdvancesByOneDay() {
        val zone = ZoneId.of("UTC")
        val base = ZonedDateTime.of(2026, 12, 9, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val reminder = ReminderEntity(
            id = "r1",
            title = "Hydrate",
            dueAtMillis = base,
            recurrenceType = RecurrenceType.DAILY,
            recurrenceInterval = 1
        )
        val next = RecurrenceCalculator.nextOccurrenceMillis(reminder, base, base, zone)
        assertNotNull(next)
        val expected = ZonedDateTime.of(2026, 12, 10, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, next)
    }

    @Test
    fun selectedWeekdaysSkipsToNextMatchingDay() {
        val zone = ZoneId.of("UTC")
        // 2026-12-09 is Wednesday
        val base = ZonedDateTime.of(2026, 12, 9, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val mask = RecurrenceCalculator.dayOfWeekToBit(DayOfWeek.MONDAY) or
            RecurrenceCalculator.dayOfWeekToBit(DayOfWeek.FRIDAY)
        val reminder = ReminderEntity(
            id = "r2",
            title = "Standup",
            dueAtMillis = base,
            recurrenceType = RecurrenceType.SELECTED_WEEKDAYS,
            recurrenceWeekdaysMask = mask
        )
        val next = RecurrenceCalculator.nextOccurrenceMillis(reminder, base, base, zone)
        val expected = ZonedDateTime.of(2026, 12, 11, 10, 0, 0, 0, zone).toInstant().toEpochMilli() // Friday
        assertEquals(expected, next)
    }

    @Test
    fun multipleTimesPerDayPicksLaterTimeSameDay() {
        val zone = ZoneId.of("UTC")
        val base = ZonedDateTime.of(2026, 12, 9, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val reminder = ReminderEntity(
            id = "r3",
            title = "Medicine",
            dueAtMillis = base,
            recurrenceType = RecurrenceType.MULTIPLE_TIMES_PER_DAY,
            recurrenceTimesCsv = "09:00,14:00,21:00"
        )
        val next = RecurrenceCalculator.nextOccurrenceMillis(reminder, base, base, zone)
        val expected = ZonedDateTime.of(2026, 12, 9, 14, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, next)
    }

    @Test
    fun untilDateStopsAfterEndDate() {
        val zone = ZoneId.of("UTC")
        val base = ZonedDateTime.of(2026, 12, 9, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        val end = ZonedDateTime.of(2026, 12, 9, 23, 59, 0, 0, zone).toInstant().toEpochMilli()
        val reminder = ReminderEntity(
            id = "r4",
            title = "Short Sprint",
            dueAtMillis = base,
            recurrenceType = RecurrenceType.DAILY,
            recurrenceEndType = RecurrenceEndType.UNTIL_DATE,
            recurrenceEndAtMillis = end
        )
        val next = RecurrenceCalculator.nextOccurrenceMillis(reminder, base, base, zone)
        assertNull(next)
    }

    @Test
    fun smartSnoozeComputesFutureTargets() {
        val zone = ZoneId.of("UTC")
        val now = ZonedDateTime.of(2026, 12, 9, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val plus15 = SmartSnoozeCalculator.calculateTargetMillis(SmartSnoozeOption.MINUTES_15, now, null, zone)
        assertEquals(now + 15 * 60_000L, plus15)

        val tonight = SmartSnoozeCalculator.calculateTargetMillis(SmartSnoozeOption.TONIGHT, now, null, zone)
        val expectedTonight = ZonedDateTime.of(2026, 12, 9, 20, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expectedTonight, tonight)

        val nextMon = SmartSnoozeCalculator.calculateTargetMillis(SmartSnoozeOption.NEXT_MONDAY, now, null, zone)
        assertTrue(nextMon > now)
    }
}

package com.vaibhavseth.doit.domain

import com.vaibhavseth.doit.data.local.entity.RecurrenceEndType
import com.vaibhavseth.doit.data.local.entity.RecurrenceType
import com.vaibhavseth.doit.data.local.entity.ReminderEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object RecurrenceCalculator {

    /**
     * Bitmask mapping: Mon=1, Tue=2, Wed=4, Thu=8, Fri=16, Sat=32, Sun=64
     */
    fun dayOfWeekToBit(day: DayOfWeek): Int = when (day) {
        DayOfWeek.MONDAY -> 1
        DayOfWeek.TUESDAY -> 2
        DayOfWeek.WEDNESDAY -> 4
        DayOfWeek.THURSDAY -> 8
        DayOfWeek.FRIDAY -> 16
        DayOfWeek.SATURDAY -> 32
        DayOfWeek.SUNDAY -> 64
    }

    fun isDaySelected(mask: Int, day: DayOfWeek): Boolean = (mask and dayOfWeekToBit(day)) != 0

    fun toggleDay(mask: Int, day: DayOfWeek): Int = mask xor dayOfWeekToBit(day)

    fun parseTimesCsv(csv: String): List<LocalTime> {
        if (csv.isBlank()) return emptyList()
        return csv.split(",")
            .mapNotNull { token ->
                val parts = token.trim().split(":")
                if (parts.size == 2) {
                    val h = parts[0].toIntOrNull()
                    val m = parts[1].toIntOrNull()
                    if (h != null && m != null && h in 0..23 && m in 0..59) {
                        LocalTime.of(h, m)
                    } else null
                } else null
            }
            .distinct()
            .sorted()
    }

    fun formatTimesCsv(times: List<LocalTime>): String {
        return times.distinct().sorted().joinToString(",") {
            "%02d:%02d".format(it.hour, it.minute)
        }
    }

    /**
     * Computes the next occurrence timestamp strictly after [fromMillis] (or advancing from [currentDueMillis]),
     * preserving future occurrences and respecting [RecurrenceEndType]. Returns null if recurrence has ended.
     */
    fun nextOccurrenceMillis(
        reminder: ReminderEntity,
        currentDueMillis: Long,
        referenceNowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (reminder.recurrenceType == RecurrenceType.NONE) return null

        val interval = reminder.recurrenceInterval.coerceAtLeast(1)
        val anchor = Instant.ofEpochMilli(currentDueMillis).atZone(zoneId)
        val nowZdt = Instant.ofEpochMilli(referenceNowMillis).atZone(zoneId)

        var candidate = advanceOnce(reminder, anchor, interval, zoneId)
        // Ensure next occurrence for recurring reminders advances into the future if missed
        var guard = 0
        while (candidate.toInstant().toEpochMilli() <= referenceNowMillis && guard < 1000) {
            candidate = advanceOnce(reminder, candidate, interval, zoneId)
            guard++
        }

        val candidateMillis = candidate.toInstant().toEpochMilli()
        if (reminder.recurrenceEndType == RecurrenceEndType.UNTIL_DATE &&
            reminder.recurrenceEndAtMillis != null &&
            candidateMillis > reminder.recurrenceEndAtMillis
        ) {
            return null
        }
        return candidateMillis
    }

    private fun advanceOnce(
        reminder: ReminderEntity,
        from: ZonedDateTime,
        interval: Int,
        zoneId: ZoneId
    ): ZonedDateTime {
        return when (reminder.recurrenceType) {
            RecurrenceType.NONE -> from
            RecurrenceType.DAILY -> from.plusDays(interval.toLong())
            RecurrenceType.WEEKLY -> from.plusWeeks(interval.toLong())
            RecurrenceType.MONTHLY -> from.plusMonths(interval.toLong())
            RecurrenceType.YEARLY -> from.plusYears(interval.toLong())
            RecurrenceType.CUSTOM_INTERVAL -> when (reminder.recurrenceIntervalUnit.uppercase()) {
                "HOURS" -> from.plusHours(interval.toLong())
                "WEEKS" -> from.plusWeeks(interval.toLong())
                "MONTHS" -> from.plusMonths(interval.toLong())
                else -> from.plusDays(interval.toLong())
            }
            RecurrenceType.SELECTED_WEEKDAYS -> {
                val mask = reminder.recurrenceWeekdaysMask
                if (mask == 0) {
                    from.plusWeeks(1)
                } else {
                    var probe = from.plusDays(1)
                    for (i in 0 until 7) {
                        if (isDaySelected(mask, probe.dayOfWeek)) {
                            return probe
                        }
                        probe = probe.plusDays(1)
                    }
                    from.plusWeeks(1)
                }
            }
            RecurrenceType.MULTIPLE_TIMES_PER_DAY -> {
                val times = parseTimesCsv(reminder.recurrenceTimesCsv)
                if (times.isEmpty()) {
                    from.plusDays(1)
                } else {
                    val currentLocalTime = from.toLocalTime()
                    val laterToday = times.firstOrNull { it.isAfter(currentLocalTime) }
                    if (laterToday != null) {
                        ZonedDateTime.of(from.toLocalDate(), laterToday, zoneId)
                    } else {
                        ZonedDateTime.of(from.toLocalDate().plusDays(1), times.first(), zoneId)
                    }
                }
            }
        }
    }

    fun describeRecurrence(reminder: ReminderEntity): String {
        val interval = reminder.recurrenceInterval.coerceAtLeast(1)
        return when (reminder.recurrenceType) {
            RecurrenceType.NONE -> "One-time"
            RecurrenceType.DAILY -> if (interval == 1) "Every day" else "Every $interval days"
            RecurrenceType.WEEKLY -> if (interval == 1) "Every week" else "Every $interval weeks"
            RecurrenceType.MONTHLY -> if (interval == 1) "Every month" else "Every $interval months"
            RecurrenceType.YEARLY -> if (interval == 1) "Every year" else "Every $interval years"
            RecurrenceType.CUSTOM_INTERVAL -> "Every $interval ${reminder.recurrenceIntervalUnit.lowercase()}"
            RecurrenceType.SELECTED_WEEKDAYS -> {
                val days = DayOfWeek.entries.filter { isDaySelected(reminder.recurrenceWeekdaysMask, it) }
                if (days.isEmpty()) "Weekly"
                else days.joinToString(", ") { it.name.take(3).lowercase().replaceFirstChar { c -> c.uppercase() } }
            }
            RecurrenceType.MULTIPLE_TIMES_PER_DAY -> {
                val times = parseTimesCsv(reminder.recurrenceTimesCsv)
                if (times.isEmpty()) "Multiple times/day"
                else "${times.size}x/day (${times.joinToString(", ")})"
            }
        }
    }
}

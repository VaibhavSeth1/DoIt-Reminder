package com.vaibhavseth.doit.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

enum class SmartSnoozeOption(val label: String) {
    MINUTES_5("5 minutes"),
    MINUTES_10("10 minutes"),
    MINUTES_15("15 minutes"),
    MINUTES_30("30 minutes"),
    HOUR_1("1 hour"),
    TONIGHT("Tonight (8:00 PM)"),
    TOMORROW_MORNING("Tomorrow morning (8:00 AM)"),
    NEXT_MONDAY("Next Monday (9:00 AM)"),
    CUSTOM("Custom time")
}

object SmartSnoozeCalculator {

    fun calculateTargetMillis(
        option: SmartSnoozeOption,
        nowMillis: Long = System.currentTimeMillis(),
        customMillis: Long? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val now = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val target: ZonedDateTime = when (option) {
            SmartSnoozeOption.MINUTES_5 -> now.plusMinutes(5)
            SmartSnoozeOption.MINUTES_10 -> now.plusMinutes(10)
            SmartSnoozeOption.MINUTES_15 -> now.plusMinutes(15)
            SmartSnoozeOption.MINUTES_30 -> now.plusMinutes(30)
            SmartSnoozeOption.HOUR_1 -> now.plusHours(1)
            SmartSnoozeOption.TONIGHT -> {
                val tonight = ZonedDateTime.of(now.toLocalDate(), LocalTime.of(20, 0), zoneId)
                if (tonight.isAfter(now.plusMinutes(5))) tonight else tonight.plusDays(1)
            }
            SmartSnoozeOption.TOMORROW_MORNING -> {
                ZonedDateTime.of(now.toLocalDate().plusDays(1), LocalTime.of(8, 0), zoneId)
            }
            SmartSnoozeOption.NEXT_MONDAY -> {
                val nextMon = now.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                ZonedDateTime.of(nextMon, LocalTime.of(9, 0), zoneId)
            }
            SmartSnoozeOption.CUSTOM -> {
                return customMillis?.coerceAtLeast(nowMillis + 60_000L) ?: (nowMillis + 10 * 60_000L)
            }
        }
        return target.toInstant().toEpochMilli()
    }
}

package com.vaibhavseth.doit.data.local.entity

enum class ReminderStatus {
    INBOX,
    SCHEDULED,
    COMPLETED,
    ARCHIVED
}

enum class Priority(val level: Int, val label: String) {
    HIGH(3, "High"),
    MEDIUM(2, "Medium"),
    LOW(1, "Low")
}

enum class RecurrenceType(val label: String) {
    NONE("One-time"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    SELECTED_WEEKDAYS("Selected weekdays"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM_INTERVAL("Custom interval"),
    MULTIPLE_TIMES_PER_DAY("Multiple times/day")
}

enum class RecurrenceEndType(val label: String) {
    FOREVER("Never ends"),
    UNTIL_DATE("Repeat until date"),
    UNTIL_COMPLETED("Repeat until completed")
}

enum class OccurrenceState {
    PENDING,
    ALERTING,
    ACKNOWLEDGED,
    SNOOZED,
    COMPLETED,
    SKIPPED
}

enum class AttachmentType {
    PHOTO,
    VIDEO,
    AUDIO
}

enum class TimerState {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED
}

enum class HistoryEventType {
    CREATED,
    COMPLETED,
    SNOOZED,
    ACKNOWLEDGED,
    MISSED,
    ARCHIVED,
    RESTORED,
    TIMER_COMPLETED
}

package com.vaibhavseth.doit.data.local

import androidx.room.TypeConverter
import com.vaibhavseth.doit.data.local.entity.AttachmentType
import com.vaibhavseth.doit.data.local.entity.HistoryEventType
import com.vaibhavseth.doit.data.local.entity.OccurrenceState
import com.vaibhavseth.doit.data.local.entity.Priority
import com.vaibhavseth.doit.data.local.entity.RecurrenceEndType
import com.vaibhavseth.doit.data.local.entity.RecurrenceType
import com.vaibhavseth.doit.data.local.entity.ReminderStatus
import com.vaibhavseth.doit.data.local.entity.TimerState

class DoItTypeConverters {
    @TypeConverter fun fromReminderStatus(v: ReminderStatus): String = v.name
    @TypeConverter fun toReminderStatus(v: String): ReminderStatus = ReminderStatus.valueOf(v)

    @TypeConverter fun fromPriority(v: Priority): String = v.name
    @TypeConverter fun toPriority(v: String): Priority = Priority.valueOf(v)

    @TypeConverter fun fromRecurrenceType(v: RecurrenceType): String = v.name
    @TypeConverter fun toRecurrenceType(v: String): RecurrenceType = RecurrenceType.valueOf(v)

    @TypeConverter fun fromRecurrenceEndType(v: RecurrenceEndType): String = v.name
    @TypeConverter fun toRecurrenceEndType(v: String): RecurrenceEndType = RecurrenceEndType.valueOf(v)

    @TypeConverter fun fromOccurrenceState(v: OccurrenceState): String = v.name
    @TypeConverter fun toOccurrenceState(v: String): OccurrenceState = OccurrenceState.valueOf(v)

    @TypeConverter fun fromAttachmentType(v: AttachmentType): String = v.name
    @TypeConverter fun toAttachmentType(v: String): AttachmentType = AttachmentType.valueOf(v)

    @TypeConverter fun fromTimerState(v: TimerState): String = v.name
    @TypeConverter fun toTimerState(v: String): TimerState = TimerState.valueOf(v)

    @TypeConverter fun fromHistoryEventType(v: HistoryEventType): String = v.name
    @TypeConverter fun toHistoryEventType(v: String): HistoryEventType = HistoryEventType.valueOf(v)
}

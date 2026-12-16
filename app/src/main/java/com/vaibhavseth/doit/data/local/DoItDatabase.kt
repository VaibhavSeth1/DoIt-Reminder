package com.vaibhavseth.doit.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.vaibhavseth.doit.data.local.dao.CategoryDao
import com.vaibhavseth.doit.data.local.dao.HistoryDao
import com.vaibhavseth.doit.data.local.dao.NotificationSettingsDao
import com.vaibhavseth.doit.data.local.dao.PreferenceDao
import com.vaibhavseth.doit.data.local.dao.ReminderDao
import com.vaibhavseth.doit.data.local.dao.TagDao
import com.vaibhavseth.doit.data.local.dao.TimerDao
import com.vaibhavseth.doit.data.local.dao.VoiceNoteDao
import com.vaibhavseth.doit.data.local.entity.AttachmentEntity
import com.vaibhavseth.doit.data.local.entity.CategoryEntity
import com.vaibhavseth.doit.data.local.entity.ChecklistItemEntity
import com.vaibhavseth.doit.data.local.entity.HistoryEntity
import com.vaibhavseth.doit.data.local.entity.NotificationSettingsEntity
import com.vaibhavseth.doit.data.local.entity.PreferenceEntity
import com.vaibhavseth.doit.data.local.entity.ReminderEntity
import com.vaibhavseth.doit.data.local.entity.ReminderOccurrenceEntity
import com.vaibhavseth.doit.data.local.entity.ReminderTagCrossRef
import com.vaibhavseth.doit.data.local.entity.TagEntity
import com.vaibhavseth.doit.data.local.entity.TimerSessionEntity
import com.vaibhavseth.doit.data.local.entity.VoiceNoteEntity

@Database(
    entities = [
        ReminderEntity::class,
        ReminderOccurrenceEntity::class,
        AttachmentEntity::class,
        CategoryEntity::class,
        TagEntity::class,
        ReminderTagCrossRef::class,
        ChecklistItemEntity::class,
        VoiceNoteEntity::class,
        TimerSessionEntity::class,
        NotificationSettingsEntity::class,
        HistoryEntity::class,
        PreferenceEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(DoItTypeConverters::class)
abstract class DoItDatabase : RoomDatabase() {
    abstract fun reminderDao(): ReminderDao
    abstract fun categoryDao(): CategoryDao
    abstract fun tagDao(): TagDao
    abstract fun voiceNoteDao(): VoiceNoteDao
    abstract fun timerDao(): TimerDao
    abstract fun notificationSettingsDao(): NotificationSettingsDao
    abstract fun historyDao(): HistoryDao
    abstract fun preferenceDao(): PreferenceDao

    companion object {
        const val DATABASE_NAME = "doit_offline.db"

        val DEFAULT_CATEGORIES = listOf(
            CategoryEntity("cat_personal", "Personal", 0xFF2563EB, "person", true, 0),
            CategoryEntity("cat_work", "Work", 0xFF7C3AED, "work", true, 1),
            CategoryEntity("cat_shopping", "Shopping", 0xFF059669, "shopping_cart", true, 2),
            CategoryEntity("cat_health", "Health", 0xFFDC2626, "favorite", true, 3),
            CategoryEntity("cat_finance", "Finance", 0xFFD97706, "account_balance_wallet", true, 4),
            CategoryEntity("cat_important", "Important", 0xFFE11D48, "priority_high", true, 5),
            CategoryEntity("cat_ideas", "Ideas", 0xFF0891B2, "lightbulb", true, 6),
            CategoryEntity("cat_other", "Other", 0xFF475569, "category", true, 7)
        )

        /**
         * Reference future migration example (1 -> 2) ensuring zero destructive data loss.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Schema v1 baseline; future columns/indexes migrate cleanly here.
            }
        }

        @Volatile
        private var INSTANCE: DoItDatabase? = null

        fun getInstance(context: Context): DoItDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): DoItDatabase {
            return Room.databaseBuilder(
                context,
                DoItDatabase::class.java,
                DATABASE_NAME
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        db.beginTransaction()
                        try {
                            DEFAULT_CATEGORIES.forEach { cat ->
                                db.execSQL(
                                    "INSERT OR IGNORE INTO categories (id, name, colorHex, iconName, isDefault, sortOrder) VALUES (?, ?, ?, ?, ?, ?)",
                                    arrayOf<Any>(cat.id, cat.name, cat.colorHex, cat.iconName, 1, cat.sortOrder)
                                )
                            }
                            db.execSQL(
                                """INSERT OR IGNORE INTO notification_settings 
                                (id, defaultRepeatEnabled, defaultRepeatIntervalMinutes, defaultMaxDurationMinutes, 
                                quietHoursEnabled, quietStartMinutes, quietEndMinutes, allowHighPriorityInQuietHours, 
                                respectDnd, vibrateEnabled, hideLockScreenContent, useFullScreenWhenAllowed) 
                                VALUES ('default', 1, 5, 60, 0, 1320, 420, 1, 1, 1, 0, 0)"""
                            )
                            db.setTransactionSuccessful()
                        } finally {
                            db.endTransaction()
                        }
                    }
                })
                .build()
        }
    }
}

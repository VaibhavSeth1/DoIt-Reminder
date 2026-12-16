package com.vaibhavseth.doit

import android.app.Application
import com.vaibhavseth.doit.alarm.AlarmScheduler
import com.vaibhavseth.doit.alarm.NotificationHelper
import com.vaibhavseth.doit.backup.BackupManager
import com.vaibhavseth.doit.data.local.DoItDatabase
import com.vaibhavseth.doit.data.local.PreferencesDataStore
import com.vaibhavseth.doit.data.repository.ReminderRepository
import com.vaibhavseth.doit.data.repository.TimerRepository
import com.vaibhavseth.doit.media.MediaRepository

class DoItApplication : Application() {

    val database: DoItDatabase by lazy { DoItDatabase.getInstance(this) }
    val preferencesDataStore: PreferencesDataStore by lazy { PreferencesDataStore(this) }
    val alarmScheduler: AlarmScheduler by lazy { AlarmScheduler(this) }
    val notificationHelper: NotificationHelper by lazy { NotificationHelper(this) }
    val mediaRepository: MediaRepository by lazy { MediaRepository(this) }

    val reminderRepository: ReminderRepository by lazy {
        ReminderRepository(
            context = this,
            db = database,
            alarmScheduler = alarmScheduler,
            notificationHelper = notificationHelper
        )
    }

    val timerRepository: TimerRepository by lazy {
        TimerRepository(
            timerDao = database.timerDao(),
            alarmScheduler = alarmScheduler,
            notificationHelper = notificationHelper
        )
    }

    val backupManager: BackupManager by lazy {
        BackupManager(
            context = this,
            db = database,
            mediaRepository = mediaRepository,
            reminderRepository = reminderRepository
        )
    }

    override fun onCreate() {
        super.onCreate()
        notificationHelper.ensureChannels()
    }
}

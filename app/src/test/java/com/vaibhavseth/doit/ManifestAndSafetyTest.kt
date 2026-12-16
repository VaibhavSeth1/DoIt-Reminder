package com.vaibhavseth.doit

import com.vaibhavseth.doit.alarm.AlarmScheduler
import com.vaibhavseth.doit.alarm.NotificationHelper
import com.vaibhavseth.doit.data.local.WidgetConfig
import com.vaibhavseth.doit.data.local.WidgetThemePalette
import com.vaibhavseth.doit.data.local.entity.NotificationSettingsEntity
import com.vaibhavseth.doit.data.local.entity.Priority
import com.vaibhavseth.doit.data.local.entity.RecurrenceType
import com.vaibhavseth.doit.data.local.entity.ReminderEntity
import com.vaibhavseth.doit.domain.RecurrenceCalculator
import com.vaibhavseth.doit.ui.AppIconOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ManifestAndSafetyTest {

    @Test
    fun stableRequestCodesArePositiveAndDistinctFromTimers() {
        val rCode = AlarmScheduler.stableRequestCode("rem-123")
        val tCode = AlarmScheduler.timerRequestCode("rem-123")
        assertTrue(rCode > 0)
        assertTrue(tCode > 0)
        assertNotEquals(rCode, tCode)
    }

    @Test
    fun recurrenceDescriptionIsHumanReadable() {
        val r = ReminderEntity(
            id = "1",
            title = "Workout",
            recurrenceType = RecurrenceType.CUSTOM_INTERVAL,
            recurrenceInterval = 3,
            recurrenceIntervalUnit = "DAYS"
        )
        assertEquals("Every 3 days", RecurrenceCalculator.describeRecurrence(r))
    }

    @Test
    fun defaultNotificationSettingsAreSafe() {
        val defaults = NotificationSettingsEntity()
        assertTrue(defaults.defaultRepeatEnabled)
        assertEquals(5, defaults.defaultRepeatIntervalMinutes)
        assertTrue(defaults.respectDnd)
        assertFalse(defaults.hideLockScreenContent)
    }

    @Test
    fun widgetThemePaletteResolvesAllAndFallsBackSafely() {
        WidgetThemePalette.entries.forEach { pal ->
            assertEquals(pal, WidgetThemePalette.fromId(pal.id))
        }
        assertEquals(WidgetThemePalette.SKY_BREEZE, WidgetThemePalette.fromId("NON_EXISTENT"))
        assertEquals(WidgetThemePalette.SKY_BREEZE, WidgetThemePalette.fromId(null))

        val cfg = WidgetConfig()
        assertTrue(cfg.showQuickReminder)
        assertTrue(cfg.showWriteText)
        assertTrue(cfg.showRecordVoice)
        assertTrue(cfg.showAddMedia)
    }

    @Test
    fun priorityRoutesToDistinctNotificationChannels() {
        assertEquals(
            NotificationHelper.CHANNEL_REMINDERS_LOW,
            NotificationHelper.channelIdForPriority(Priority.LOW, quiet = false)
        )
        assertEquals(
            NotificationHelper.CHANNEL_REMINDERS_MEDIUM,
            NotificationHelper.channelIdForPriority(Priority.MEDIUM, quiet = false)
        )
        assertEquals(
            NotificationHelper.CHANNEL_REMINDERS_HIGH,
            NotificationHelper.channelIdForPriority(Priority.HIGH, quiet = false)
        )
        assertEquals(
            NotificationHelper.CHANNEL_REMINDERS_SILENT,
            NotificationHelper.channelIdForPriority(Priority.HIGH, quiet = true)
        )
    }

    @Test
    fun manifestExcludesInternetAndDeclaresWidgetsAndPermissions() {
        val manifestFile = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        ).firstOrNull { it.exists() }
        if (manifestFile != null) {
            val xml = manifestFile.readText()
            assertTrue(xml.contains("""android:name="android.permission.INTERNET""""))
            assertTrue(xml.contains("""tools:node="remove""""))
            assertTrue(xml.contains("android.permission.CAMERA"))
            assertTrue(xml.contains("android.permission.RECORD_AUDIO"))
            assertTrue(xml.contains("android.permission.READ_MEDIA_IMAGES"))
            assertTrue(xml.contains("android.permission.POST_NOTIFICATIONS"))
            assertTrue(xml.contains("android.permission.USE_FULL_SCREEN_INTENT"))
            assertTrue(xml.contains("<queries>"))
            assertTrue(xml.contains(".LauncherClassic"))
            assertTrue(xml.contains(".LauncherBell"))
            assertTrue(xml.contains(".LauncherMono"))
            assertTrue(xml.contains(".ui.alert.ReminderAlertActivity"))
            assertTrue(xml.contains(".widget.DoItWidgetReceiver"))
            assertTrue(xml.contains(".widget.DoItMiniWidgetReceiver"))
            assertTrue(xml.contains(".widget.DoItCustomWidgetReceiver"))
            assertTrue(xml.contains(".receiver.BootAndTimeReceiver"))
        }
    }

    @Test
    fun appIconOptionsIncludeThreeDistinctLaunchers() {
        assertEquals(3, AppIconOption.entries.size)
        AppIconOption.entries.forEach { opt ->
            assertEquals(opt, AppIconOption.fromId(opt.id))
            assertTrue(opt.aliasClassName.startsWith("com.vaibhavseth.doit.Launcher"))
        }
        assertEquals("doit_reminders_high_v3", NotificationHelper.CHANNEL_REMINDERS_HIGH)
    }
}

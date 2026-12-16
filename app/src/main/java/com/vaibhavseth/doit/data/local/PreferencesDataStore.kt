package com.vaibhavseth.doit.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "doit_prefs")

enum class WidgetThemePalette(
    val id: String,
    val label: String,
    val bgHex: Long,
    val cardHex: Long,
    val accentHex: Long,
    val textHex: Long,
    val subTextHex: Long,
    val chipBgHex: Long,
    val chipTextHex: Long
) {
    SKY_BREEZE(
        id = "SKY_BREEZE",
        label = "Sky Breeze",
        bgHex = 0xFFF0F9FF,
        cardHex = 0xFFFFFFFF,
        accentHex = 0xFF0284C7,
        textHex = 0xFF0F172A,
        subTextHex = 0xFF475569,
        chipBgHex = 0xFFE0F2FE,
        chipTextHex = 0xFF0369A1
    ),
    BLOSSOM_PINK(
        id = "BLOSSOM_PINK",
        label = "Blossom Pink",
        bgHex = 0xFFFFF1F5,
        cardHex = 0xFFFFFFFF,
        accentHex = 0xFFE11D48,
        textHex = 0xFF3B0764,
        subTextHex = 0xFF831843,
        chipBgHex = 0xFFFFE4E6,
        chipTextHex = 0xFFBE123C
    ),
    MINT_MATCHA(
        id = "MINT_MATCHA",
        label = "Mint Matcha",
        bgHex = 0xFFECFDF5,
        cardHex = 0xFFFFFFFF,
        accentHex = 0xFF059669,
        textHex = 0xFF064E3B,
        subTextHex = 0xFF047857,
        chipBgHex = 0xFFD1FAE5,
        chipTextHex = 0xFF065F46
    ),
    LAVENDER_CLOUD(
        id = "LAVENDER_CLOUD",
        label = "Lavender Cloud",
        bgHex = 0xFFF5F3FF,
        cardHex = 0xFFFFFFFF,
        accentHex = 0xFF7C3AED,
        textHex = 0xFF2E1065,
        subTextHex = 0xFF5B21B6,
        chipBgHex = 0xFFEDE9FE,
        chipTextHex = 0xFF6D28D9
    ),
    SUNSET_PEACH(
        id = "SUNSET_PEACH",
        label = "Sunset Peach",
        bgHex = 0xFFFFF7ED,
        cardHex = 0xFFFFFFFF,
        accentHex = 0xFFEA580C,
        textHex = 0xFF431407,
        subTextHex = 0xFF9A3412,
        chipBgHex = 0xFFFFEDD5,
        chipTextHex = 0xFFC2410C
    ),
    MIDNIGHT_INK(
        id = "MIDNIGHT_INK",
        label = "Midnight Ink",
        bgHex = 0xFF0F172A,
        cardHex = 0xFF1E293B,
        accentHex = 0xFF38BDF8,
        textHex = 0xFFF8FAFC,
        subTextHex = 0xFF94A3B8,
        chipBgHex = 0xFF1E3A5F,
        chipTextHex = 0xFF7DD3FC
    );

    companion object {
        fun fromId(id: String?): WidgetThemePalette =
            entries.firstOrNull { it.id == id } ?: SKY_BREEZE
    }
}

data class WidgetConfig(
    val themeId: String = WidgetThemePalette.SKY_BREEZE.id,
    val customTitle: String = "DoIt ✨",
    val showHeader: Boolean = true,
    val showQuickReminder: Boolean = true,
    val showWriteText: Boolean = true,
    val showRecordVoice: Boolean = true,
    val showAddMedia: Boolean = true,
    val showTimer: Boolean = false,
    val showTodayTasks: Boolean = true,
    val maxTasks: Int = 3,
    val compactMode: Boolean = false
)

data class UserAppPreferences(
    val onboardingCompleted: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val hideLockScreenContent: Boolean = false,
    val defaultCategoryId: String = "cat_personal",
    val themeMode: String = "SYSTEM" // SYSTEM, LIGHT, DARK
)

class PreferencesDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
        val HIDE_LOCKSCREEN_CONTENT = booleanPreferencesKey("hide_lockscreen_content")
        val DEFAULT_CATEGORY_ID = stringPreferencesKey("default_category_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")

        val WIDGET_THEME_ID = stringPreferencesKey("widget_theme_id")
        val WIDGET_CUSTOM_TITLE = stringPreferencesKey("widget_custom_title")
        val WIDGET_SHOW_HEADER = booleanPreferencesKey("widget_show_header")
        val WIDGET_SHOW_QUICK_REMINDER = booleanPreferencesKey("widget_show_quick_reminder")
        val WIDGET_SHOW_WRITE_TEXT = booleanPreferencesKey("widget_show_write_text")
        val WIDGET_SHOW_RECORD_VOICE = booleanPreferencesKey("widget_show_record_voice")
        val WIDGET_SHOW_ADD_MEDIA = booleanPreferencesKey("widget_show_add_media")
        val WIDGET_SHOW_TIMER = booleanPreferencesKey("widget_show_timer")
        val WIDGET_SHOW_TODAY_TASKS = booleanPreferencesKey("widget_show_today_tasks")
        val WIDGET_MAX_TASKS = intPreferencesKey("widget_max_tasks")
        val WIDGET_COMPACT_MODE = booleanPreferencesKey("widget_compact_mode")
    }

    val preferencesFlow: Flow<UserAppPreferences> = context.dataStore.data.map { prefs ->
        UserAppPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            hideLockScreenContent = prefs[Keys.HIDE_LOCKSCREEN_CONTENT] ?: false,
            defaultCategoryId = prefs[Keys.DEFAULT_CATEGORY_ID] ?: "cat_personal",
            themeMode = prefs[Keys.THEME_MODE] ?: "SYSTEM"
        )
    }

    val widgetConfigFlow: Flow<WidgetConfig> = context.dataStore.data.map { prefs ->
        mapWidgetConfig(prefs)
    }

    suspend fun getWidgetConfigSync(): WidgetConfig {
        return mapWidgetConfig(context.dataStore.data.first())
    }

    private fun mapWidgetConfig(prefs: Preferences): WidgetConfig {
        return WidgetConfig(
            themeId = prefs[Keys.WIDGET_THEME_ID] ?: WidgetThemePalette.SKY_BREEZE.id,
            customTitle = prefs[Keys.WIDGET_CUSTOM_TITLE] ?: "DoIt ✨",
            showHeader = prefs[Keys.WIDGET_SHOW_HEADER] ?: true,
            showQuickReminder = prefs[Keys.WIDGET_SHOW_QUICK_REMINDER] ?: true,
            showWriteText = prefs[Keys.WIDGET_SHOW_WRITE_TEXT] ?: true,
            showRecordVoice = prefs[Keys.WIDGET_SHOW_RECORD_VOICE] ?: true,
            showAddMedia = prefs[Keys.WIDGET_SHOW_ADD_MEDIA] ?: true,
            showTimer = prefs[Keys.WIDGET_SHOW_TIMER] ?: false,
            showTodayTasks = prefs[Keys.WIDGET_SHOW_TODAY_TASKS] ?: true,
            maxTasks = (prefs[Keys.WIDGET_MAX_TASKS] ?: 3).coerceIn(1, 5),
            compactMode = prefs[Keys.WIDGET_COMPACT_MODE] ?: false
        )
    }

    suspend fun saveWidgetConfig(config: WidgetConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WIDGET_THEME_ID] = config.themeId
            prefs[Keys.WIDGET_CUSTOM_TITLE] = config.customTitle.ifBlank { "DoIt" }
            prefs[Keys.WIDGET_SHOW_HEADER] = config.showHeader
            prefs[Keys.WIDGET_SHOW_QUICK_REMINDER] = config.showQuickReminder
            prefs[Keys.WIDGET_SHOW_WRITE_TEXT] = config.showWriteText
            prefs[Keys.WIDGET_SHOW_RECORD_VOICE] = config.showRecordVoice
            prefs[Keys.WIDGET_SHOW_ADD_MEDIA] = config.showAddMedia
            prefs[Keys.WIDGET_SHOW_TIMER] = config.showTimer
            prefs[Keys.WIDGET_SHOW_TODAY_TASKS] = config.showTodayTasks
            prefs[Keys.WIDGET_MAX_TASKS] = config.maxTasks.coerceIn(1, 5)
            prefs[Keys.WIDGET_COMPACT_MODE] = config.compactMode
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setHideLockScreenContent(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_LOCKSCREEN_CONTENT] = hide }
    }

    suspend fun setDefaultCategoryId(categoryId: String) {
        context.dataStore.edit { it[Keys.DEFAULT_CATEGORY_ID] = categoryId }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode }
    }
}

package com.vaibhavseth.doit.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

enum class AppIconOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val aliasClassName: String,
    val bgHex: Long,
    val accentHex: Long
) {
    CLASSIC(
        id = "CLASSIC",
        title = "Check Ring",
        subtitle = "Classic DoIt slate & sky check",
        aliasClassName = "com.vaibhavseth.doit.LauncherClassic",
        bgHex = 0xFF0F172A,
        accentHex = 0xFF38BDF8
    ),
    BELL(
        id = "BELL",
        title = "Pulse Bell",
        subtitle = "Violet & amber reminder bell",
        aliasClassName = "com.vaibhavseth.doit.LauncherBell",
        bgHex = 0xFF31105F,
        accentHex = 0xFFFBBF24
    ),
    MONO(
        id = "MONO",
        title = "DoIt Mono",
        subtitle = "Emerald geometric D monogram",
        aliasClassName = "com.vaibhavseth.doit.LauncherMono",
        bgHex = 0xFF064E3B,
        accentHex = 0xFF34D399
    );

    companion object {
        fun fromId(id: String?): AppIconOption = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

object AppIconManager {

    fun getActiveIcon(context: Context): AppIconOption {
        val pm = context.packageManager
        for (option in AppIconOption.entries) {
            val state = runCatching {
                pm.getComponentEnabledSetting(ComponentName(context.packageName, option.aliasClassName))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return option
            }
        }
        return AppIconOption.CLASSIC
    }

    fun applyIcon(context: Context, selected: AppIconOption): Boolean {
        return runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            // Enable the chosen alias first so launcher never sees 0 launchable activities
            pm.setComponentEnabledSetting(
                ComponentName(pkg, selected.aliasClassName),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            AppIconOption.entries.filter { it != selected }.forEach { other ->
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, other.aliasClassName),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
            true
        }.getOrDefault(false)
    }
}

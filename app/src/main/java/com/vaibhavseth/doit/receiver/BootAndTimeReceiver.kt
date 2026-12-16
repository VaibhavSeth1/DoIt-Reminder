package com.vaibhavseth.doit.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vaibhavseth.doit.DoItApplication
import com.vaibhavseth.doit.widget.DoItWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootAndTimeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        val app = context.applicationContext as DoItApplication
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.reminderRepository.rescheduleAllPendingAlarms()
                app.timerRepository.rescheduleRunningTimerIfAny()
                DoItWidgetUpdater.requestUpdate(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
    }
}

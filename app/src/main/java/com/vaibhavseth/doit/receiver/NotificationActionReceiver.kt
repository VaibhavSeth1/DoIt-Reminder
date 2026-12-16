package com.vaibhavseth.doit.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vaibhavseth.doit.DoItApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
        val occurrenceId = intent.getStringExtra(EXTRA_OCCURRENCE_ID)
        val pendingResult = goAsync()
        val app = context.applicationContext as DoItApplication

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_I_SAW_IT -> app.reminderRepository.acknowledgeReminder(reminderId, occurrenceId)
                    ACTION_DONE -> app.reminderRepository.completeReminder(reminderId, occurrenceId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_I_SAW_IT = "com.vaibhavseth.doit.ACTION_I_SAW_IT"
        const val ACTION_DONE = "com.vaibhavseth.doit.ACTION_DONE"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_OCCURRENCE_ID = "extra_occurrence_id"
    }
}

package com.vaibhavseth.doit.ui.snooze

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vaibhavseth.doit.DoItApplication
import com.vaibhavseth.doit.domain.SmartSnoozeCalculator
import com.vaibhavseth.doit.domain.SmartSnoozeOption
import com.vaibhavseth.doit.ui.theme.DoItTheme
import kotlinx.coroutines.launch

class SnoozePickerActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID)
        val occurrenceId = intent.getStringExtra(EXTRA_OCCURRENCE_ID)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Reminder"

        if (reminderId.isNullOrBlank()) {
            finish()
            return
        }

        val app = application as DoItApplication

        setContent {
            DoItTheme {
                val scope = rememberCoroutineScope()
                SnoozePickerCard(
                    title = title,
                    onPick = { option ->
                        scope.launch {
                            val target = SmartSnoozeCalculator.calculateTargetMillis(option)
                            app.reminderRepository.snoozeReminder(reminderId, occurrenceId, target)
                            finish()
                        }
                    },
                    onCancel = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_OCCURRENCE_ID = "extra_occurrence_id"
        const val EXTRA_TITLE = "extra_title"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SnoozePickerCard(
    title: String,
    onPick: (SmartSnoozeOption) -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Smart Snooze",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmartSnoozeOption.entries
                    .filter { it != SmartSnoozeOption.CUSTOM }
                    .forEach { option ->
                        FilledTonalButton(onClick = { onPick(option) }) {
                            Text(option.label)
                        }
                    }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onCancel) {
                    Text("Cancel")
                }
                Button(onClick = { onPick(SmartSnoozeOption.MINUTES_10) }) {
                    Text("Snooze 10m")
                }
            }
        }
    }
}

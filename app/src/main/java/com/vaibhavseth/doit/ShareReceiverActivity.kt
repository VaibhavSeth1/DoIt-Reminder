package com.vaibhavseth.doit

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.vaibhavseth.doit.data.local.entity.AttachmentEntity
import kotlinx.coroutines.launch

class ShareReceiverActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as DoItApplication

        lifecycleScope.launch {
            val savedId = runCatching { handleIncomingShare(intent, app) }.getOrNull()
            if (savedId != null) {
                Toast.makeText(this@ShareReceiverActivity, "Saved to DoIt Inbox", Toast.LENGTH_SHORT).show()
                runCatching {
                    startActivity(
                        Intent(this@ShareReceiverActivity, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(MainActivity.EXTRA_REMINDER_ID, savedId)
                        }
                    )
                }
            } else {
                Toast.makeText(this@ShareReceiverActivity, "Unable to import shared item", Toast.LENGTH_SHORT).show()
            }
            finish()
        }
    }

    private suspend fun handleIncomingShare(intent: Intent?, app: DoItApplication): String? {
        if (intent == null) return null
        val action = intent.action ?: return null
        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()

        val uris = mutableListOf<Uri>()
        when (action) {
            Intent.ACTION_SEND -> {
                getParcelableUri(intent)?.let { uris.add(it) }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                getParcelableUriList(intent)?.let { uris.addAll(it) }
            }
            else -> return null
        }

        val attachments = mutableListOf<AttachmentEntity>()
        for (uri in uris) {
            app.mediaRepository.importUriToPrivateAttachment(uri)?.let { attachments.add(it) }
        }

        if (sharedText.isBlank() && sharedSubject.isBlank() && attachments.isEmpty()) {
            return null
        }

        val title = when {
            sharedSubject.isNotBlank() -> sharedSubject.take(120)
            sharedText.isNotBlank() -> sharedText.lineSequence().firstOrNull()?.take(120) ?: "Shared item"
            attachments.size == 1 -> "Shared ${attachments.first().type.name.lowercase()}"
            else -> "Shared ${attachments.size} attachments"
        }

        val desc = if (sharedSubject.isNotBlank() && sharedText.isNotBlank()) sharedText
        else if (sharedText.length > 120) sharedText else ""

        return app.reminderRepository.quickCaptureToInbox(
            title = title,
            description = desc,
            attachments = attachments
        )
    }

    @Suppress("DEPRECATION")
    private fun getParcelableUri(intent: Intent): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }

    @Suppress("DEPRECATION")
    private fun getParcelableUriList(intent: Intent): ArrayList<Uri>? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
        }
    }
}

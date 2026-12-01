package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URLEncoder

data class WhatsAppNotificationItem(
    val id: String,
    val sender: String,
    val message: String,
    val packageName: String,
    val timestamp: Long,
    val canDirectReply: Boolean,
    val replyAction: Notification.Action? = null
)

object WhatsAppInboxStore {
    private val _messages = MutableStateFlow<List<WhatsAppNotificationItem>>(emptyList())
    val messages: StateFlow<List<WhatsAppNotificationItem>> = _messages.asStateFlow()

    private val _isCapturePaused = MutableStateFlow(false)
    val isCapturePaused: StateFlow<Boolean> = _isCapturePaused.asStateFlow()

    fun addIncoming(item: WhatsAppNotificationItem) {
        if (_isCapturePaused.value) return
        val current = _messages.value.filterNot {
            it.sender == item.sender && it.message == item.message && (item.timestamp - it.timestamp) < 3_000L
        }
        _messages.value = (listOf(item) + current).take(30)
    }

    fun setCapturePaused(paused: Boolean) {
        _isCapturePaused.value = paused
    }

    fun clearAll() {
        _messages.value = emptyList()
    }
}

class JarvisNotificationListenerService : NotificationListenerService() {

    private val whatsAppPackages = setOf("com.whatsapp", "com.whatsapp.w4b")

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg !in whatsAppPackages) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isBlank() || text.isBlank()) return
        // Ignore generic summary notifications
        if (title.equals("WhatsApp", ignoreCase = true) && text.contains("messages from", ignoreCase = true)) {
            return
        }

        val replyAction = notification.actions?.firstOrNull { action ->
            action.remoteInputs != null && action.remoteInputs.isNotEmpty()
        }

        WhatsAppInboxStore.addIncoming(
            WhatsAppNotificationItem(
                id = "${sbn.key}_${sbn.postTime}",
                sender = title,
                message = text,
                packageName = pkg,
                timestamp = sbn.postTime,
                canDirectReply = replyAction != null,
                replyAction = replyAction
            )
        )
    }
}

object WhatsAppIntegrationHelper {

    fun isNotificationAccessEnabled(context: Context): Boolean {
        val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
        return enabledPackages.contains(context.packageName)
    }

    fun openNotificationAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun sendDirectReply(context: Context, item: WhatsAppNotificationItem, replyText: String): Result<String> {
        val action = item.replyAction
            ?: return Result.failure(IllegalStateException("Direct reply action unavailable for this notification."))
        val remoteInputs = action.remoteInputs
            ?: return Result.failure(IllegalStateException("RemoteInput unavailable."))
        return try {
            val replyIntent = Intent()
            val bundle = Bundle()
            remoteInputs.forEach { input ->
                bundle.putCharSequence(input.resultKey, replyText)
            }
            android.app.RemoteInput.addResultsToIntent(remoteInputs, replyIntent, bundle)
            action.actionIntent.send(context, 0, replyIntent)
            Result.success("Reply sent via WhatsApp notification channel to ${item.sender}, Sir.")
        } catch (e: PendingIntent.CanceledException) {
            Result.failure(IllegalStateException("Notification reply expired. Opening WhatsApp composer instead."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openWhatsAppWithMessage(context: Context, phoneDigits: String?, message: String): Result<String> {
        return try {
            val cleanedPhone = phoneDigits?.filter { it.isDigit() }.orEmpty()
            val encodedMsg = URLEncoder.encode(message, "UTF-8")
            if (cleanedPhone.isNotBlank()) {
                val uri = Uri.parse("https://wa.me/$cleanedPhone?text=$encodedMsg")
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                Result.success("Opened WhatsApp chat for $cleanedPhone with your drafted message, Sir.")
            } else {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    setPackage("com.whatsapp")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(sendIntent)
                    Result.success("Opened WhatsApp share composer with your drafted message, Sir.")
                } catch (_: Exception) {
                    val chooser = Intent.createChooser(
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, message)
                        },
                        "Share Message via JARVIS"
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(chooser)
                    Result.success("Opened Android share sheet for your message, Sir.")
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

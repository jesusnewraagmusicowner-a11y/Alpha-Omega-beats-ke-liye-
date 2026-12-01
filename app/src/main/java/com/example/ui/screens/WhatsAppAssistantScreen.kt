package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.service.WhatsAppIntegrationHelper
import com.example.service.WhatsAppNotificationItem
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudEmerald
import com.example.ui.theme.JarvisNeonCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurpleGlow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WhatsAppAssistantScreen(
    inbox: List<WhatsAppNotificationItem>,
    isAccessEnabled: Boolean,
    isCapturePaused: Boolean,
    recipientPhone: String,
    draftMessage: String,
    onBack: () -> Unit,
    onRefreshAccess: () -> Unit,
    onRecipientChange: (String) -> Unit,
    onDraftChange: (String) -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onClearInbox: () -> Unit,
    onVoiceDraft: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showConfirmSend by remember { mutableStateOf(false) }
    var directReplyTarget by remember { mutableStateOf<WhatsAppNotificationItem?>(null) }
    var directReplyText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onRefreshAccess()
    }

    if (showConfirmSend) {
        AlertDialog(
            onDismissRequest = { showConfirmSend = false },
            containerColor = NavySurface,
            title = { Text("Confirm WhatsApp Message", color = TextPrimary) },
            text = {
                Text(
                    "Sir, confirm opening official WhatsApp composer with:\n\n\"$draftMessage\"",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmSend = false
                    val res = WhatsAppIntegrationHelper.openWhatsAppWithMessage(
                        context = context,
                        phoneDigits = recipientPhone.takeIf { it.isNotBlank() },
                        message = draftMessage
                    )
                    onFeedback(res.fold({ it }, { it.localizedMessage ?: "Unable to launch WhatsApp" }))
                }) { Text("Confirm & Open", color = HudEmerald) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmSend = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    directReplyTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { directReplyTarget = null },
            containerColor = NavySurface,
            title = { Text("Confirm Reply to ${item.sender}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Incoming: ${item.message}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    OutlinedTextField(
                        value = directReplyText,
                        onValueChange = { directReplyText = it },
                        label = { Text("Your Reply (EN / हिंदी)", color = TextSecondary) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = directReplyText.isNotBlank(),
                    onClick = {
                        val textToSend = directReplyText.trim()
                        directReplyTarget = null
                        val res = WhatsAppIntegrationHelper.sendDirectReply(context, item, textToSend)
                        if (res.isSuccess) {
                            onFeedback(res.getOrThrow())
                        } else {
                            // Official share fallback
                            val fb = WhatsAppIntegrationHelper.openWhatsAppWithMessage(context, null, textToSend)
                            onFeedback(fb.fold({ it }, { it.localizedMessage ?: "Reply failed" }))
                        }
                    }
                ) { Text("Confirm & Send", color = HudEmerald) }
            },
            dismissButton = {
                TextButton(onClick = { directReplyTarget = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                        }
                        Column {
                            Text("WHATSAPP ASSISTANT", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("Opt-in notifications & confirmed official replies", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    IconButton(onClick = onRefreshAccess, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh status", tint = NeonCyan)
                    }
                }
            }

            // Notification Access Control Card
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = if (isAccessEnabled) HudEmerald else HudAmber
                        )
                        Text(
                            text = if (isAccessEnabled) "NOTIFICATION READER ENABLED" else "NOTIFICATION ACCESS REQUIRED",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isAccessEnabled) HudEmerald else HudAmber
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "JARVIS reads incoming WhatsApp notifications only when you grant Android Notification Access. Messages stay strictly in memory and are never secretly logged.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { WhatsAppIntegrationHelper.openNotificationAccessSettings(context) },
                            modifier = Modifier.testTag("whatsapp_enable_access_button")
                        ) {
                            Text(if (isAccessEnabled) "Manage Access" else "Enable Access", color = NeonCyan)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Pause", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = isCapturePaused,
                                onCheckedChange = onTogglePause,
                                colors = SwitchDefaults.colors(checkedThumbColor = NavyVoid, checkedTrackColor = HudAmber)
                            )
                        }
                    }
                }
            }

            // Draft & Confirmed Send Composer
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("DRAFT & SEND WHATSAPP MESSAGE", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = recipientPhone,
                        onValueChange = onRecipientChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Recipient Phone with Country Code (optional, e.g. 9198...)", color = TextSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = draftMessage,
                        onValueChange = onDraftChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whatsapp_draft_input"),
                        label = { Text("Message Draft (English or हिंदी)", color = TextSecondary) },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("I'll call shortly, Sir.", "मैं थोड़ी देर में कॉल करता हूँ।").forEach { quick ->
                            OutlinedButton(
                                onClick = { onDraftChange(quick) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(quick, style = MaterialTheme.typography.labelSmall, color = NeonCyan, maxLines = 1)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (draftMessage.isBlank()) {
                                    onFeedback("Please write or dictate a message first, Sir.")
                                } else {
                                    showConfirmSend = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = HudEmerald),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("whatsapp_confirm_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = NavyVoid)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Review & Send", color = NavyVoid)
                        }
                        OutlinedButton(onClick = onVoiceDraft) {
                            Icon(Icons.Filled.Mic, contentDescription = "Voice draft", tint = NeonPurpleGlow)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Voice", color = TextPrimary)
                        }
                    }
                }
            }

            // Incoming Notifications List
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("LIVE WHATSAPP NOTIFICATIONS (${inbox.size})", style = MaterialTheme.typography.labelMedium, color = NeonPurpleGlow)
                    if (inbox.isNotEmpty()) {
                        TextButton(onClick = onClearInbox) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = TextSecondary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear", color = TextSecondary)
                        }
                    }
                }
            }

            if (inbox.isEmpty()) {
                item {
                    JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isAccessEnabled) {
                                "No incoming WhatsApp notifications captured yet, Sir. New messages will appear here automatically."
                            } else {
                                "Enable Android Notification Access above to view and reply to incoming WhatsApp notifications."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            } else {
                items(inbox, key = { it.id }) { item ->
                    val time = remember(item.timestamp) {
                        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(item.timestamp))
                    }
                    JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(item.sender, style = MaterialTheme.typography.titleSmall, color = NeonCyan)
                            Text(time, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(item.message, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                directReplyText = ""
                                directReplyTarget = item
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, tint = HudEmerald)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (item.canDirectReply) "Direct Reply (Confirmed)" else "Reply in WhatsApp",
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

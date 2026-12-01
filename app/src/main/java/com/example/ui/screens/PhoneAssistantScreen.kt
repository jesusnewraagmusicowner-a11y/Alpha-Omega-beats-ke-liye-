package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.service.ContactEntry
import com.example.service.PhoneAssistantManager
import com.example.service.PhoneCapabilitiesState
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudCoral
import com.example.ui.theme.HudEmerald
import com.example.ui.theme.JarvisNeonCard
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurpleGlow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PhoneAssistantScreen(
    phoneManager: PhoneAssistantManager,
    capabilities: PhoneCapabilitiesState,
    contacts: List<ContactEntry>,
    query: String,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onRefreshCapabilities: () -> Unit,
    onPickedContactUri: (android.net.Uri) -> Unit,
    onVoiceDialPrompt: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingCallTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val contactsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshCapabilities() }

    val multiPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { onRefreshCapabilities() }

    val pickContactLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data
        if (uri != null) onPickedContactUri(uri)
    }

    LaunchedEffect(Unit) {
        onRefreshCapabilities()
    }

    // Explicit Confirmation Dialog Before Initiating Any Call
    pendingCallTarget?.let { (name, number) ->
        AlertDialog(
            onDismissRequest = { pendingCallTarget = null },
            containerColor = NavySurface,
            title = { Text("Confirm Phone Call", color = TextPrimary) },
            text = {
                Text(
                    "Sir, confirm calling $name ($number)? JARVIS never places calls without your confirmation.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingCallTarget = null
                    val res = phoneManager.initiatePhoneCall(number, preferDirectCall = capabilities.hasCallPermission)
                    onFeedback(res.fold({ it }, { it.localizedMessage ?: "Call failed" }))
                }) { Text(if (capabilities.hasCallPermission) "Call Now" else "Open Dialer", color = HudEmerald) }
            },
            dismissButton = {
                TextButton(onClick = { pendingCallTarget = null }) { Text("Cancel", color = TextSecondary) }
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
                            Text("PHONE CALL ASSISTANT", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("Contacts, voice dial & Android Telecom controls", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    IconButton(onClick = onRefreshCapabilities, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh call status", tint = NeonCyan)
                    }
                }
            }

            // Live Incoming / Telecom Call Status Card
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.PhoneInTalk, contentDescription = null, tint = NeonCyan)
                        Text("TELECOM & CALL STATE", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Line Status: ${capabilities.currentCallStateLabel}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (capabilities.isRinging || capabilities.isInCall) HudEmerald else TextPrimary
                    )
                    Text(
                        text = "Default Dialer Role: ${if (capabilities.isDefaultDialer) "Active" else "Not Default (OS restricts background call takeover)"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val res = phoneManager.acceptRingingCall()
                                onFeedback(res.fold({ it }, { it.localizedMessage ?: "Unable to answer" }))
                            },
                            enabled = capabilities.hasAnswerCallsPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = HudEmerald),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null, tint = NavyVoid)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Answer", color = NavyVoid)
                        }
                        Button(
                            onClick = {
                                val res = phoneManager.endActiveCall()
                                onFeedback(res.fold({ it }, { it.localizedMessage ?: "Unable to end call" }))
                            },
                            enabled = capabilities.hasAnswerCallsPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = HudCoral),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CallEnd, contentDescription = null, tint = NavyVoid)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("End Call", color = NavyVoid)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val perms = buildList {
                                    add(Manifest.permission.READ_PHONE_STATE)
                                    add(Manifest.permission.CALL_PHONE)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        add(Manifest.permission.ANSWER_PHONE_CALLS)
                                    }
                                }.toTypedArray()
                                multiPermLauncher.launch(perms)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Grant Telecom Perms", color = NeonCyan)
                        }
                        OutlinedButton(
                            onClick = { phoneManager.openDefaultDialerSettings() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Default Dialer", color = NeonPurpleGlow)
                        }
                    }
                }
            }

            // Dial / Search Contact Card
            item {
                JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("SEARCH CONTACTS OR DIAL NUMBER", style = MaterialTheme.typography.labelMedium, color = NeonPurpleGlow)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phone_search_input"),
                        placeholder = { Text("Enter contact name or phone number...", color = TextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (query.any { it.isDigit() }) {
                                    pendingCallTarget = query to query
                                } else if (contacts.isNotEmpty()) {
                                    val first = contacts.first()
                                    pendingCallTarget = first.name to first.phoneNumber
                                } else {
                                    onFeedback("Enter a phone number or select a contact, Sir.")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("phone_call_confirm_button")
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null, tint = NavyVoid)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Dial", color = NavyVoid)
                        }
                        OutlinedButton(
                            onClick = {
                                val pickIntent = android.content.Intent(
                                    android.content.Intent.ACTION_PICK,
                                    android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                                )
                                runCatching { pickContactLauncher.launch(pickIntent) }
                                    .onFailure { onFeedback("Contacts picker unavailable on this device, Sir.") }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Contacts, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pick Contact", color = TextPrimary)
                        }
                        IconButton(
                            onClick = onVoiceDialPrompt,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = "Voice dial", tint = NeonPurpleGlow)
                        }
                    }
                    if (!capabilities.hasContactsPermission) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS) }) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = HudAmber)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Grant Contacts Permission for Live Search", color = HudAmber)
                        }
                    }
                }
            }

            items(contacts, key = { "${it.id}_${it.phoneNumber}" }) { entry ->
                JarvisNeonCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { pendingCallTarget = entry.name to entry.phoneNumber }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(entry.phoneNumber, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Icon(Icons.Filled.Call, contentDescription = "Call ${entry.name}", tint = HudEmerald)
                    }
                }
            }
        }
    }
}

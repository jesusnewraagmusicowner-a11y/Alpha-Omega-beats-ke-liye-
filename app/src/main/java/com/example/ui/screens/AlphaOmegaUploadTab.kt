package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ArtistClientEntity
import com.example.data.local.DistributorConnectionEntity
import com.example.data.local.LabelEntity
import com.example.data.local.MusicReleaseEntity
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudCoral
import com.example.ui.theme.HudEmerald
import com.example.ui.theme.JarvisNeonCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleGlow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ReleaseDraftState
import com.example.viewmodel.ReleaseValidationReport

@Composable
fun AlphaOmegaUploadWizardSection(
    draft: ReleaseDraftState,
    validation: ReleaseValidationReport,
    labels: List<LabelEntity>,
    artistsClients: List<ArtistClientEntity>,
    distributors: List<DistributorConnectionEntity>,
    onUpdateDraft: ((ReleaseDraftState) -> ReleaseDraftState) -> Unit,
    onAttachAudio: (Uri) -> Unit,
    onAttachArtwork: (Uri) -> Unit,
    onApproveAndSubmit: () -> Unit
) {
    var showApprovalDialog by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onAttachAudio(uri) }

    val artworkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onAttachArtwork(uri) }

    if (showApprovalDialog) {
        AlertDialog(
            onDismissRequest = { showApprovalDialog = false },
            containerColor = NavySurface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = HudEmerald)
                    Text("Owner Approval Required, Sir", color = TextPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Please confirm complete submission details before JARVIS records this release and opens ${draft.distributorName}:", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("• Song Title: ${draft.title}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Text("• Artist: ${draft.artistName}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    if (draft.clientName.isNotBlank()) {
                        Text("• Client: ${draft.clientName}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    Text("• Label: ${draft.labelName}", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                    Text("• Single Target Distributor: ${draft.distributorName}", style = MaterialTheme.typography.bodySmall, color = HudEmerald)
                    Text("• ISRC: ${draft.isrc.ifBlank { "Assigned by Distributor" }} | UPC: ${draft.upc.ifBlank { "Assigned by Distributor" }}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("• Release Date: ${draft.releaseDate} | Genre: ${draft.genre}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("• Master Audio: ${draft.audioFileName.ifBlank { "Select inside portal" }}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("• Cover Artwork: ${draft.artworkDimensions.ifBlank { "Select inside portal" }}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("• DSPs: ${draft.dspTargets}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showApprovalDialog = false
                        onApproveAndSubmit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HudEmerald),
                    modifier = Modifier.testTag("aob_confirm_approval_button")
                ) {
                    Text("Approve & Open ${draft.distributorName}", color = NavyVoid)
                }
            },
            dismissButton = {
                TextButton(onClick = { showApprovalDialog = false }) {
                    Text("Review Again", color = TextSecondary)
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Step 1: Label, Artist & Single Target Distributor Selector
        JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
            Text("1. LABEL, ARTIST & TARGET DISTRIBUTOR", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Single-distributor lock prevents accidental duplicate uploads across multiple distributors.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text("Label", style = MaterialTheme.typography.labelSmall, color = NeonPurpleGlow)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val labelChoices = labels.map { it.name }.ifEmpty { listOf("ALPHA OMEGA BEATS") }
                labelChoices.forEach { labelName ->
                    val selected = draft.labelName.equals(labelName, ignoreCase = true)
                    SelectionChip(
                        text = labelName,
                        selected = selected,
                        onClick = { onUpdateDraft { it.copy(labelName = labelName) } }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Target Distributor (Single Selection)", style = MaterialTheme.typography.labelSmall, color = HudEmerald)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val distChoices = distributors.ifEmpty {
                    listOf(
                        DistributorConnectionEntity(
                            id = 0,
                            name = "MusicSpark",
                            dashboardUrl = "https://musicspark.io/",
                            isPrimary = true
                        )
                    )
                }
                distChoices.forEach { dist ->
                    val selected = draft.distributorName.equals(dist.name, ignoreCase = true)
                    SelectionChip(
                        text = if (dist.isPrimary) "${dist.name} ★" else dist.name,
                        selected = selected,
                        onClick = {
                            onUpdateDraft {
                                it.copy(distributorId = dist.id, distributorName = dist.name)
                            }
                        }
                    )
                }
            }

            if (artistsClients.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text("Quick Pick Saved Artist / Client", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    artistsClients.forEach { person ->
                        val selected = draft.artistName.equals(person.stageName, ignoreCase = true)
                        SelectionChip(
                            text = "${person.stageName} (${person.roleType})",
                            selected = selected,
                            onClick = {
                                onUpdateDraft {
                                    it.copy(
                                        artistName = person.stageName,
                                        clientName = if (person.roleType.equals("Client", true)) person.stageName else it.clientName,
                                        labelName = person.labelName.ifBlank { it.labelName }
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        // Step 2: Master Audio & Cover Artwork
        JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
            Text("2. MASTER AUDIO & COVER ARTWORK", style = MaterialTheme.typography.labelMedium, color = NeonPurpleGlow)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("aob_pick_audio_button")
                ) {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, tint = NavyVoid)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Master Audio", color = NavyVoid)
                }
                OutlinedButton(
                    onClick = { artworkPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("aob_pick_artwork_button")
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, tint = NeonPurpleGlow)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cover Art", color = TextPrimary)
                }
            }

            if (draft.audioFileName.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Audio: ${draft.audioFileName}", style = MaterialTheme.typography.bodySmall, color = HudEmerald)
            }
            if (draft.artworkUri.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AsyncImage(
                        model = Uri.parse(draft.artworkUri),
                        contentDescription = "Selected cover artwork preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, NeonCyan, RoundedCornerShape(10.dp))
                    )
                    Column {
                        Text("Cover Artwork Attached", style = MaterialTheme.typography.labelMedium, color = HudEmerald)
                        Text("Dimensions: ${draft.artworkDimensions}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }

        // Step 3: Complete Song Metadata (ISRC, UPC, Release Date, DSPs)
        JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
            Text("3. SONG METADATA, ISRC, UPC & DSPS", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
            Spacer(modifier = Modifier.height(8.dp))

            val tfColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonCyan,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )

            OutlinedTextField(
                value = draft.title,
                onValueChange = { v -> onUpdateDraft { it.copy(title = v) } },
                label = { Text("Song Title *", color = TextSecondary) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("aob_song_title_input"),
                colors = tfColors
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.artistName,
                    onValueChange = { v -> onUpdateDraft { it.copy(artistName = v) } },
                    label = { Text("Primary Artist *", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("aob_artist_input"),
                    colors = tfColors
                )
                OutlinedTextField(
                    value = draft.clientName,
                    onValueChange = { v -> onUpdateDraft { it.copy(clientName = v) } },
                    label = { Text("Client Name", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = tfColors
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.isrc,
                    onValueChange = { v -> onUpdateDraft { it.copy(isrc = v) } },
                    label = { Text("ISRC (e.g. IN-AOB-26-00001)", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("aob_isrc_input"),
                    colors = tfColors
                )
                OutlinedTextField(
                    value = draft.upc,
                    onValueChange = { v -> onUpdateDraft { it.copy(upc = v) } },
                    label = { Text("UPC / EAN (12-13 digits)", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("aob_upc_input"),
                    colors = tfColors
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.releaseDate,
                    onValueChange = { v -> onUpdateDraft { it.copy(releaseDate = v) } },
                    label = { Text("Release Date (YYYY-MM-DD)", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = tfColors
                )
                OutlinedTextField(
                    value = draft.genre,
                    onValueChange = { v -> onUpdateDraft { it.copy(genre = v) } },
                    label = { Text("Genre", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = tfColors
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = draft.language,
                onValueChange = { v -> onUpdateDraft { it.copy(language = v) } },
                label = { Text("Song Language (Hindi, Punjabi, English...)", color = TextSecondary) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = tfColors
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = draft.dspTargets,
                onValueChange = { v -> onUpdateDraft { it.copy(dspTargets = v) } },
                label = { Text("Target DSP Stores", color = TextSecondary) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
                colors = tfColors
            )
        }

        // Step 4: Live Validation, Duplicate Guard & Approval Trigger
        JarvisNeonCard(
            modifier = Modifier.fillMaxWidth(),
            accentStart = if (validation.isValid) HudEmerald else HudCoral,
            accentEnd = NeonCyan
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (validation.isValid) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = if (validation.isValid) HudEmerald else HudCoral
                )
                Text(
                    text = if (validation.isValid) "METADATA & DUPLICATE CHECK PASSED" else "VALIDATION & DUPLICATE GUARD",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (validation.isValid) HudEmerald else HudCoral
                )
            }
            Spacer(modifier = Modifier.height(6.dp))

            validation.blockingErrors.forEach { err ->
                Text("• $err", style = MaterialTheme.typography.bodySmall, color = HudCoral)
            }
            validation.warnings.forEach { warn ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = HudAmber, modifier = Modifier.size(14.dp))
                    Text(warn, style = MaterialTheme.typography.bodySmall, color = HudAmber)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { showApprovalDialog = true },
                enabled = validation.isValid,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("aob_review_approve_button")
            ) {
                Icon(Icons.Filled.RocketLaunch, contentDescription = null, tint = NavyVoid)
                Spacer(modifier = Modifier.width(8.dp))
                Text("REVIEW & APPROVE FOR ${draft.distributorName.uppercase()}", color = NavyVoid)
            }
        }
    }
}

@Composable
private fun SelectionChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (selected) Brush.horizontalGradient(listOf(NeonCyan, NeonPurple))
                else Brush.horizontalGradient(listOf(NavyDeep, NavyDeep))
            )
            .border(1.dp, if (selected) NeonCyan else TextMuted.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) NavyVoid else TextPrimary
        )
    }
}

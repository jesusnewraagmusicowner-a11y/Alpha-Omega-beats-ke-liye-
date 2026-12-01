package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.ArtistClientEntity
import com.example.data.local.DistributorConnectionEntity
import com.example.data.local.DistributorConnectionStatus
import com.example.data.local.DistributorIntegrationMode
import com.example.data.local.LabelEntity
import com.example.data.local.MusicReleaseEntity
import com.example.data.local.ReleaseStatus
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
fun AlphaOmegaBusinessScreen(
    initialTab: Int = 0,
    labels: List<LabelEntity>,
    artistsClients: List<ArtistClientEntity>,
    distributors: List<DistributorConnectionEntity>,
    releases: List<MusicReleaseEntity>,
    selectedStatusFilter: String,
    draft: ReleaseDraftState,
    validation: ReleaseValidationReport,
    onBack: () -> Unit,
    onSetStatusFilter: (String) -> Unit,
    onOpenDistributorPortal: (DistributorConnectionEntity, MusicReleaseEntity?) -> Unit,
    onOpenMusicSparkPrimary: (MusicReleaseEntity?) -> Unit,
    onUpdateDraft: ((ReleaseDraftState) -> ReleaseDraftState) -> Unit,
    onAttachAudio: (Uri) -> Unit,
    onAttachArtwork: (Uri) -> Unit,
    onApproveAndSubmitRelease: () -> Unit,
    onUpdateReleaseStatus: (MusicReleaseEntity, ReleaseStatus, String) -> Unit,
    onDeleteRelease: (Long) -> Unit,
    onAddLabel: (String, String) -> Unit,
    onDeleteLabel: (Long) -> Unit,
    onAddArtistClient: (String, String, String, String, String, Int, String) -> Unit,
    onDeleteArtistClient: (Long) -> Unit,
    onAddDistributor: (String, String, DistributorIntegrationMode, String, String) -> Unit,
    onUpdateDistributorStatus: (DistributorConnectionEntity, DistributorConnectionStatus) -> Unit,
    onVerifyPartnerApi: (DistributorConnectionEntity, String) -> Unit,
    onDeleteDistributor: (Long) -> Unit,
    onExportReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    val tabs = listOf("Releases", "Upload Song", "Clients & Labels", "Distributors")

    var statusEditRelease by remember { mutableStateOf<MusicReleaseEntity?>(null) }
    var rejectionNoteInput by remember { mutableStateOf("") }
    var showAddLabelDialog by remember { mutableStateOf(false) }
    var showAddArtistDialog by remember { mutableStateOf(false) }
    var showAddDistributorDialog by remember { mutableStateOf(false) }
    var apiCheckDistributor by remember { mutableStateOf<DistributorConnectionEntity?>(null) }
    var sessionApiToken by remember { mutableStateOf("") }

    // Update Release Status Dialog
    statusEditRelease?.let { rel ->
        AlertDialog(
            onDismissRequest = { statusEditRelease = null },
            containerColor = NavySurface,
            title = { Text("Update Delivery Status: ${rel.title}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Distributor: ${rel.distributorName} • Current: ${rel.status}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    ReleaseStatus.entries.forEach { st ->
                        OutlinedButton(
                            onClick = {
                                onUpdateReleaseStatus(rel, st, if (st == ReleaseStatus.REJECTED) rejectionNoteInput else "")
                                statusEditRelease = null
                                rejectionNoteInput = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(st.label, color = statusColor(st.name))
                        }
                    }
                    OutlinedTextField(
                        value = rejectionNoteInput,
                        onValueChange = { rejectionNoteInput = it },
                        label = { Text("Rejection Note (optional if Rejected)", color = TextSecondary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { statusEditRelease = null }) { Text("Close", color = NeonCyan) }
            }
        )
    }

    // Add Label Dialog
    if (showAddLabelDialog) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddLabelDialog = false },
            containerColor = NavySurface,
            title = { Text("Add Sub-Label / Imprint", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Label Name *", color = TextSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Label Code (e.g. AOB2)", color = TextSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddLabel(name, code)
                        showAddLabelDialog = false
                    },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                ) { Text("Save Label", color = NavyVoid) }
            },
            dismissButton = { TextButton(onClick = { showAddLabelDialog = false }) { Text("Cancel", color = TextSecondary) } }
        )
    }

    // Add Artist / Client Dialog
    if (showAddArtistDialog) {
        var stage by remember { mutableStateOf("") }
        var legal by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("Artist") }
        var label by remember { mutableStateOf(labels.firstOrNull()?.name ?: "ALPHA OMEGA BEATS") }
        var contact by remember { mutableStateOf("") }
        var split by remember { mutableStateOf("50") }
        AlertDialog(
            onDismissRequest = { showAddArtistDialog = false },
            containerColor = NavySurface,
            title = { Text("Add Artist / Client", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Artist", "Client", "Producer").forEach { r ->
                            val sel = role == r
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) NeonCyan else NavyDeep)
                                    .clickable { role = r }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(r, style = MaterialTheme.typography.labelSmall, color = if (sel) NavyVoid else TextPrimary)
                            }
                        }
                    }
                    OutlinedTextField(value = stage, onValueChange = { stage = it }, label = { Text("Stage / Client Name *", color = TextSecondary) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary))
                    OutlinedTextField(value = legal, onValueChange = { legal = it }, label = { Text("Legal Name", color = TextSecondary) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary))
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label", color = TextSecondary) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary))
                    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Phone / Email", color = TextSecondary) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary))
                    OutlinedTextField(value = split, onValueChange = { split = it.filter(Char::isDigit) }, label = { Text("Royalty Split %", color = TextSecondary) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddArtistClient(stage, legal, role, label, contact, split.toIntOrNull() ?: 50, "")
                        showAddArtistDialog = false
                    },
                    enabled = stage.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                ) { Text("Save", color = NavyVoid) }
            },
            dismissButton = { TextButton(onClick = { showAddArtistDialog = false }) { Text("Cancel", color = TextSecondary) } }
        )
    }

    // Add Authorized Distributor Connection Dialog
    if (showAddDistributorDialog) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("https://") }
        var account by remember { mutableStateOf("") }
        var mode by remember { mutableStateOf(DistributorIntegrationMode.WEB_PORTAL_MANUAL) }
        AlertDialog(
            onDismissRequest = { showAddDistributorDialog = false },
            containerColor = NavySurface,
            title = { Text("Connect Authorized Distributor", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Distributor Name (e.g. Believe, DistroKid)", color = TextSecondary) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary))
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Official Dashboard / API URL", color = TextSecondary) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary))
                    OutlinedTextField(value = account, onValueChange = { account = it }, label = { Text("Account Label (no passwords)", color = TextSecondary) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary))
                    Text("Integration Mode:", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    DistributorIntegrationMode.entries.forEach { m ->
                        val sel = mode == m
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) NeonPurple.copy(alpha = 0.35f) else NavyDeep)
                                .border(1.dp, if (sel) NeonCyan else TextMuted.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                .clickable { mode = m }
                                .padding(8.dp)
                        ) {
                            Column {
                                Text(m.label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                Text(m.requirementNote, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddDistributor(name, url, mode, account, mode.requirementNote)
                        showAddDistributorDialog = false
                    },
                    enabled = name.isNotBlank() && url.length > 8,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                ) { Text("Add Connection", color = NavyVoid) }
            },
            dismissButton = { TextButton(onClick = { showAddDistributorDialog = false }) { Text("Cancel", color = TextSecondary) } }
        )
    }

    // Optional In-Memory Partner API Endpoint Check Dialog
    apiCheckDistributor?.let { dist ->
        AlertDialog(
            onDismissRequest = { apiCheckDistributor = null; sessionApiToken = "" },
            containerColor = NavySurface,
            title = { Text("Verify ${dist.name} API Endpoint", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Token is used in memory for this single check and never saved to disk or logged, Sir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = sessionApiToken,
                        onValueChange = { sessionApiToken = it },
                        label = { Text("Optional Session Bearer Token", color = TextSecondary) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onVerifyPartnerApi(dist, sessionApiToken)
                        sessionApiToken = ""
                        apiCheckDistributor = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                ) { Text("Check Endpoint", color = NavyVoid) }
            },
            dismissButton = {
                TextButton(onClick = { apiCheckDistributor = null; sessionApiToken = "" }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    val liveCount = releases.count { it.status == ReleaseStatus.LIVE.name }
    val pendingCount = releases.count { it.status == ReleaseStatus.PENDING.name || it.status == ReleaseStatus.PROCESSING.name }
    val rejectedCount = releases.count { it.status == ReleaseStatus.REJECTED.name }

    val filteredReleases = remember(releases, selectedStatusFilter) {
        if (selectedStatusFilter == "ALL") releases
        else releases.filter { it.status.equals(selectedStatusFilter, ignoreCase = true) }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("aob_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                        }
                        Column {
                            Text("ALPHA OMEGA BEATS", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("MusicSpark Primary Partner • Multi-Distributor Command", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                        }
                    }
                    IconButton(
                        onClick = onExportReport,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("aob_export_report_button")
                    ) {
                        Icon(Icons.Filled.Assessment, contentDescription = "Export business report", tint = HudEmerald)
                    }
                }
            }

            // MusicSpark Quick Launch + KPI Bar
            item {
                JarvisNeonCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentStart = NeonCyan,
                    accentEnd = NeonPurple
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PRIMARY PARTNER: MUSICSPARK", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                            Text("musicspark.io • Authorized Web Dashboard", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Button(
                            onClick = { onOpenMusicSparkPrimary(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                            modifier = Modifier.testTag("aob_open_musicspark_button")
                        ) {
                            Icon(Icons.Filled.Launch, contentDescription = null, tint = NavyVoid, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Portal", color = NavyVoid)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KpiBadge("TOTAL", "${releases.size}", NeonCyan, Modifier.weight(1f))
                        KpiBadge("LIVE", "$liveCount", HudEmerald, Modifier.weight(1f))
                        KpiBadge("PENDING", "$pendingCount", HudAmber, Modifier.weight(1f))
                        KpiBadge("REJECTED", "$rejectedCount", HudCoral, Modifier.weight(1f))
                    }
                }
            }

            // Sub-Navigation Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) Brush.horizontalGradient(listOf(NeonCyan, NeonPurple))
                                    else Brush.horizontalGradient(listOf(NavyDeep, NavyDeep))
                                )
                                .border(1.dp, if (selected) NeonCyan else TextMuted.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .testTag("aob_tab_$idx")
                                .clickable { activeTab = idx }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) NavyVoid else TextPrimary
                            )
                        }
                    }
                }
            }

            // TAB 0: RELEASES & DSP TRACKER
            if (activeTab == 0) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("ALL", "PENDING", "PROCESSING", "LIVE", "REJECTED", "DRAFT").forEach { filter ->
                            val sel = selectedStatusFilter.equals(filter, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) NeonPurple else NavyDeep)
                                    .border(1.dp, if (sel) NeonCyan else TextMuted.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                                    .clickable { onSetStatusFilter(filter) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(filter, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                }

                if (filteredReleases.isEmpty()) {
                    item {
                        JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(38.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("No releases in this view yet, Sir.", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    "Zero demo songs are prefilled. Tap Upload Song to prepare your next ALPHA OMEGA BEATS release for MusicSpark.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { activeTab = 1 },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                                ) {
                                    Text("Prepare New Song Release", color = NavyVoid)
                                }
                            }
                        }
                    }
                } else {
                    items(filteredReleases, key = { it.id }) { rel ->
                        JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rel.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("${rel.artistName} • ${rel.labelName}", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(statusColor(rel.status).copy(alpha = 0.16f))
                                        .border(1.dp, statusColor(rel.status), RoundedCornerShape(999.dp))
                                        .clickable { statusEditRelease = rel }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(rel.status, style = MaterialTheme.typography.labelSmall, color = statusColor(rel.status))
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Distributor: ${rel.distributorName} • Release: ${rel.releaseDate.ifBlank { "TBD" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "ISRC: ${rel.isrc.ifBlank { "Pending" }} • UPC: ${rel.upc.ifBlank { "Pending" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            if (rel.clientName.isNotBlank()) {
                                Text("Client: ${rel.clientName}", style = MaterialTheme.typography.labelSmall, color = NeonPurpleGlow)
                            }
                            if (rel.rejectionReason.isNotBlank()) {
                                Text("Rejection Note: ${rel.rejectionReason}", style = MaterialTheme.typography.labelSmall, color = HudCoral)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { statusEditRelease = rel },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Update Status", color = NeonCyan)
                                }
                                Button(
                                    onClick = {
                                        val match = distributors.firstOrNull { it.name.equals(rel.distributorName, true) }
                                        if (match != null) onOpenDistributorPortal(match, rel)
                                        else onOpenMusicSparkPrimary(rel)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Submit Portal", color = TextPrimary)
                                }
                                IconButton(onClick = { onDeleteRelease(rel.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete release", tint = HudCoral)
                                }
                            }
                        }
                    }
                }
            }

            // TAB 1: UPLOAD / PREPARE SONG WIZARD
            if (activeTab == 1) {
                item {
                    AlphaOmegaUploadWizardSection(
                        draft = draft,
                        validation = validation,
                        labels = labels,
                        artistsClients = artistsClients,
                        distributors = distributors,
                        onUpdateDraft = onUpdateDraft,
                        onAttachAudio = onAttachAudio,
                        onAttachArtwork = onAttachArtwork,
                        onApproveAndSubmit = onApproveAndSubmitRelease
                    )
                }
            }

            // TAB 2: LABELS, ARTISTS & CLIENT-WISE RECORDS
            if (activeTab == 2) {
                item {
                    JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("LABELS (${labels.size})", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                            OutlinedButton(onClick = { showAddLabelDialog = true }) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Label", color = TextPrimary)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        labels.forEach { lbl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (lbl.isPrimary) "${lbl.name} (Primary)" else lbl.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text("Code: ${lbl.code.ifBlank { "N/A" }} • Releases: ${releases.count { it.labelName.equals(lbl.name, true) }}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                if (!lbl.isPrimary) {
                                    IconButton(onClick = { onDeleteLabel(lbl.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete label", tint = HudCoral)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ARTISTS & CLIENTS (${artistsClients.size})", style = MaterialTheme.typography.labelMedium, color = NeonPurpleGlow)
                            Button(
                                onClick = { showAddArtistDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = NavyVoid, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Artist/Client", color = NavyVoid)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (artistsClients.isEmpty()) {
                            Text("No artists or clients added yet. Add your real roster to track client-wise songs and royalty splits.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        } else {
                            artistsClients.forEach { person ->
                                val songCount = releases.count {
                                    it.artistName.equals(person.stageName, true) || it.clientName.equals(person.stageName, true)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${person.stageName} • ${person.roleType}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            "Label: ${person.labelName} • Split: ${person.royaltySplitPercent}% • Songs: $songCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyan
                                        )
                                        if (person.contactInfo.isNotBlank()) {
                                            Text(person.contactInfo, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteArtistClient(person.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete client", tint = HudCoral)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // TAB 3: MULTIPLE AUTHORIZED DISTRIBUTION CONNECTIONS
            if (activeTab == 3) {
                item {
                    JarvisNeonCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("DISTRIBUTION CONNECTIONS", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                                Text("Each distributor has isolated login, status & release tracking.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Button(
                                onClick = { showAddDistributorDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                modifier = Modifier.testTag("aob_add_distributor_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = NavyVoid, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Connect", color = NavyVoid)
                            }
                        }
                    }
                }

                items(distributors, key = { it.id }) { dist ->
                    val distReleases = releases.count { it.distributorName.equals(dist.name, true) }
                    val statusEnum = runCatching { DistributorConnectionStatus.valueOf(dist.connectionStatus) }
                        .getOrDefault(DistributorConnectionStatus.NEEDS_LOGIN)
                    val modeEnum = runCatching { DistributorIntegrationMode.valueOf(dist.integrationMode) }
                        .getOrDefault(DistributorIntegrationMode.WEB_PORTAL_MANUAL)

                    JarvisNeonCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentStart = if (dist.isPrimary) NeonCyan else NeonPurple,
                        accentEnd = NeonPurple
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CloudQueue, contentDescription = null, tint = NeonCyan)
                                Column {
                                    Text(
                                        text = if (dist.isPrimary) "${dist.name} ★ PRIMARY" else dist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(dist.dashboardUrl, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                }
                            }
                            Text(
                                text = statusEnum.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = when (statusEnum) {
                                    DistributorConnectionStatus.PORTAL_ACTIVE, DistributorConnectionStatus.API_VERIFIED -> HudEmerald
                                    DistributorConnectionStatus.NEEDS_LOGIN -> HudAmber
                                    DistributorConnectionStatus.NOT_CONNECTED -> TextMuted
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Mode: ${modeEnum.label} • Releases Tracked: $distReleases", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        if (dist.notes.isNotBlank()) {
                            Text(dist.notes, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onOpenDistributorPortal(dist, null) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Launch, contentDescription = null, tint = NavyVoid, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Dashboard", color = NavyVoid)
                            }
                            if (modeEnum == DistributorIntegrationMode.OFFICIAL_REST_API) {
                                OutlinedButton(
                                    onClick = { apiCheckDistributor = dist },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = HudEmerald, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Check API", color = HudEmerald)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        val next = if (statusEnum == DistributorConnectionStatus.PORTAL_ACTIVE) {
                                            DistributorConnectionStatus.NEEDS_LOGIN
                                        } else {
                                            DistributorConnectionStatus.PORTAL_ACTIVE
                                        }
                                        onUpdateDistributorStatus(dist, next)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        if (statusEnum == DistributorConnectionStatus.PORTAL_ACTIVE) "Mark Logged Out" else "Mark Active",
                                        color = TextPrimary
                                    )
                                }
                            }
                            if (!dist.isPrimary) {
                                IconButton(onClick = { onDeleteDistributor(dist.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove distributor", tint = HudCoral)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiBadge(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(NavyDeep)
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

private fun statusColor(status: String): Color = when (status.uppercase()) {
    "LIVE" -> HudEmerald
    "PENDING", "PROCESSING" -> HudAmber
    "REJECTED" -> HudCoral
    else -> NeonCyan
}

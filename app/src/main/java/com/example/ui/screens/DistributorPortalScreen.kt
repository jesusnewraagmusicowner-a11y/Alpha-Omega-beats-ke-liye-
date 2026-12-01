package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.MusicReleaseEntity
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudEmerald
import com.example.ui.theme.JarvisNeonCard
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DistributorPortalScreen(
    distributorName: String,
    portalUrl: String,
    activeRelease: MusicReleaseEntity?,
    onBack: () -> Unit,
    onMarkSessionActive: () -> Unit,
    onCopyField: (label: String, value: String) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var loadProgress by remember { mutableIntStateOf(0) }
    var currentUrl by remember(portalUrl) { mutableStateOf(portalUrl) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var showAssistBar by remember(activeRelease) { mutableStateOf(activeRelease != null) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        pendingFileCallback?.onReceiveValue(if (uris.isNotEmpty()) uris.toTypedArray() else null)
        pendingFileCallback = null
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top HUD Navigation & Security Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavyDeep)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("portal_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$distributorName • OFFICIAL PORTAL",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = currentUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { webViewRef?.reload() },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("portal_reload_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reload portal", tint = NeonCyan)
            }
            IconButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.onFailure {
                        onFeedback("Unable to open external browser: ${it.localizedMessage}")
                    }
                },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("portal_external_browser_button")
            ) {
                Icon(Icons.Filled.OpenInBrowser, contentDescription = "Open in external browser", tint = NeonPurpleGlow)
            }
        }

        // Security & Compliance Notice + Mark Session Active action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavyVoid)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = HudEmerald, modifier = Modifier.size(14.dp))
                Text(
                    text = "Manual login only — JARVIS never reads passwords/OTPs or bypasses 2FA/CAPTCHA.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 2
                )
            }
            TextButton(
                onClick = onMarkSessionActive,
                modifier = Modifier.testTag("portal_mark_active_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = HudEmerald, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Session Active", color = HudEmerald, style = MaterialTheme.typography.labelSmall)
            }
        }

        // Approved Release 1-Tap Copy Submission Assist Bar
        if (activeRelease != null) {
            JarvisNeonCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                accentStart = NeonCyan,
                accentEnd = NeonPurple
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "APPROVED SUBMISSION: ${activeRelease.title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = HudEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (showAssistBar) "Hide" else "Show Copy Bar",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan,
                        modifier = Modifier
                            .clickable { showAssistBar = !showAssistBar }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                if (showAssistBar) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val copyItems = buildList {
                        add("Title" to activeRelease.title)
                        add("Artist" to activeRelease.artistName)
                        add("Label" to activeRelease.labelName)
                        if (activeRelease.isrc.isNotBlank()) add("ISRC" to activeRelease.isrc)
                        if (activeRelease.upc.isNotBlank()) add("UPC" to activeRelease.upc)
                        if (activeRelease.releaseDate.isNotBlank()) add("Date" to activeRelease.releaseDate)
                        if (activeRelease.genre.isNotBlank()) add("Genre" to activeRelease.genre)
                        if (activeRelease.language.isNotBlank()) add("Language" to activeRelease.language)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        copyItems.forEach { (label, value) ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NavyDeep)
                                    .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                    .clickable { onCopyField(label, value) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy $label", tint = NeonCyan, modifier = Modifier.size(12.dp))
                                Text("$label: $value", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                    if (activeRelease.audioFileName.isNotBlank() || activeRelease.artworkDimensions.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Files ready on device: ${activeRelease.audioFileName.ifBlank { "No audio" }} • Cover: ${activeRelease.artworkDimensions.ifBlank { "Not attached" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = HudAmber
                        )
                    }
                }
            }
        }

        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = NeonCyan,
                trackColor = NavyDeep
            )
        }

        // Official Authorized WebView (Cookies enabled for standard user login, file chooser enabled for audio/cover upload)
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("distributor_portal_webview"),
            factory = { ctx ->
                WebView(ctx).apply {
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val target = request?.url?.toString() ?: return false
                            if (target.startsWith("http://") || target.startsWith("https://")) {
                                currentUrl = target
                                return false
                            }
                            return true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) currentUrl = url
                            CookieManager.getInstance().flush()
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            loadProgress = newProgress
                        }

                        override fun onShowFileChooser(
                            webView: WebView?,
                            filePathCallback: ValueCallback<Array<Uri>>?,
                            fileChooserParams: FileChooserParams?
                        ): Boolean {
                            pendingFileCallback?.onReceiveValue(null)
                            pendingFileCallback = filePathCallback
                            val acceptTypes = fileChooserParams?.acceptTypes
                                ?.filter { it.isNotBlank() }
                                ?.toTypedArray()
                                ?.takeIf { it.isNotEmpty() }
                                ?: arrayOf("*/*")
                            fileChooserLauncher.launch(acceptTypes)
                            return true
                        }
                    }

                    loadUrl(portalUrl)
                    webViewRef = this
                }
            },
            update = { view ->
                webViewRef = view
            }
        )
    }
}

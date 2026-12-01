package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudEmerald
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleGlow
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun JarvisAvatarStage(
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    isOnline: Boolean,
    useOfflineHologram: Boolean,
    rmsLevel: Float,
    mouthOpenness: Float,
    energyPercent: Int,
    avatarSize: Dp = 236.dp,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_avatar_motion")

    // Subtle natural breathing motion
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.024f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )
    val breathOffsetY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_offset"
    )

    // Continuous orbital ring rotation
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )

    // Listening sonar pulse
    val sonarPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sonar_pulse"
    )

    // Periodic realistic eye blink (every 3.2 - 5.2 seconds)
    var blinkTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(3000L, 5200L))
            blinkTarget = 1f
            delay(135L)
            blinkTarget = 0f
        }
    }
    val blinkProgress by animateFloatAsState(
        targetValue = blinkTarget,
        animationSpec = tween(durationMillis = 105),
        label = "eye_blink"
    )

    val smoothMouth by animateFloatAsState(
        targetValue = if (isSpeaking) mouthOpenness else 0f,
        animationSpec = tween(durationMillis = 65),
        label = "mouth_sync"
    )

    val smoothRms by animateFloatAsState(
        targetValue = if (isListening) rmsLevel else 0f,
        animationSpec = tween(durationMillis = 80),
        label = "rms_smooth"
    )

    val showHologramFallback = useOfflineHologram || !isOnline
    val statusColor = when {
        isListening -> NeonCyan
        isSpeaking -> NeonPurpleGlow
        isThinking -> HudAmber
        !isOnline -> HudAmber
        else -> HudEmerald
    }
    val statusText = when {
        isListening -> "LISTENING"
        isSpeaking -> "SPEAKING"
        isThinking -> "PROCESSING"
        !isOnline -> "OFFLINE CORE"
        else -> "AI ENERGY ${energyPercent}%"
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(avatarSize + 44.dp),
            contentAlignment = Alignment.Center
        ) {
            // Outer orbital cyan-purple energy rings & sonar waves
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = (avatarSize.toPx() / 2f) + 10.dp.toPx()

                // Ambient glow halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonCyan.copy(alpha = if (isListening || isSpeaking) 0.28f else 0.16f),
                            NeonPurple.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = baseRadius + 24.dp.toPx()
                    ),
                    radius = baseRadius + 24.dp.toPx(),
                    center = center
                )

                // Listening expanding sonar ring
                if (isListening || isSpeaking) {
                    val expand = sonarPulse * 20.dp.toPx() + smoothRms * 12.dp.toPx() + smoothMouth * 10.dp.toPx()
                    val ringAlpha = (1f - sonarPulse) * 0.65f
                    drawCircle(
                        color = if (isListening) NeonCyan.copy(alpha = ringAlpha) else NeonPurpleGlow.copy(alpha = ringAlpha),
                        radius = baseRadius + expand,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                // Rotating AI Energy Arc 1 (Cyan)
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color.Transparent, NeonCyan, NeonPurple, Color.Transparent)
                    ),
                    startAngle = orbitAngle,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius, center.y - baseRadius),
                    size = Size(baseRadius * 2f, baseRadius * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Counter-rotating inner orbital arc (Purple)
                val innerR = baseRadius - 6.dp.toPx()
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color.Transparent, NeonPurpleGlow, NeonCyan, Color.Transparent)
                    ),
                    startAngle = -orbitAngle * 1.3f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(center.x - innerR, center.y - innerR),
                    size = Size(innerR * 2f, innerR * 2f),
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Circular Framed Portrait with Breathing, Blinking, and Lip-Sync overlays
            Box(
                modifier = Modifier
                    .size(avatarSize)
                    .clip(CircleShape)
                    .background(NavyDeep)
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(NeonCyan, NeonPurple, NeonCyan)
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(
                        id = if (showHologramFallback) {
                            R.drawable.img_jarvis_avatar_offline_1796044814088
                        } else {
                            R.drawable.img_jarvis_avatar_1796044812340
                        }
                    ),
                    contentDescription = stringResource(R.string.avatar_content_desc),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = breathScale + (smoothMouth * 0.014f)
                            scaleY = breathScale + (smoothMouth * 0.014f)
                            translationY = breathOffsetY
                        }
                )

                // Subtle eyelid blink + speaking mouth resonance overlay on photorealistic portrait
                if (!showHologramFallback) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Subtle natural eye blink eyelids aligned with centered portrait eyes
                        if (blinkProgress > 0.04f) {
                            val lidHeight = h * 0.032f * blinkProgress
                            val lidColor = Color(0xFF8A624A).copy(alpha = 0.72f * blinkProgress)
                            // Left eye
                            drawOval(
                                color = lidColor,
                                topLeft = Offset(w * 0.375f, h * 0.312f),
                                size = Size(w * 0.095f, lidHeight)
                            )
                            // Right eye
                            drawOval(
                                color = lidColor,
                                topLeft = Offset(w * 0.530f, h * 0.312f),
                                size = Size(w * 0.095f, lidHeight)
                            )
                        }

                        // Subtle lip-sync vocal animation aligned over mouth region while speaking
                        if (smoothMouth > 0.05f) {
                            val mouthH = h * (0.014f + smoothMouth * 0.026f)
                            val mouthW = w * (0.095f + smoothMouth * 0.025f)
                            val mouthLeft = (w - mouthW) / 2f
                            val mouthTop = h * 0.448f - (mouthH / 2f)
                            drawOval(
                                color = Color(0xFF421A1D).copy(alpha = 0.48f * smoothMouth),
                                topLeft = Offset(mouthLeft, mouthTop),
                                size = Size(mouthW, mouthH)
                            )
                            // Soft cyan holographic voice shimmer along jawline
                            drawOval(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        NeonCyan.copy(alpha = 0.24f * smoothMouth),
                                        Color.Transparent
                                    ),
                                    center = Offset(w / 2f, h * 0.46f),
                                    radius = w * 0.24f
                                ),
                                topLeft = Offset(w * 0.26f, h * 0.28f),
                                size = Size(w * 0.48f, h * 0.36f)
                            )
                        }
                    }
                }

                // Bottom futuristic gradient vignette + live vocal equalizer strip inside avatar frame
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxSize(0.36f)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, NavyVoid.copy(alpha = 0.78f))
                            )
                        )
                )

                if (isSpeaking || isListening) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val driver = if (isListening) (0.25f + smoothRms * 0.75f) else (0.25f + smoothMouth * 0.75f)
                        val barMultipliers = listOf(0.45f, 0.8f, 1.0f, 0.7f, 0.92f, 0.55f)
                        barMultipliers.forEachIndexed { idx, mult ->
                            val barH = (6f + 16f * driver * mult).dp
                            Box(
                                modifier = Modifier
                                    .width(3.5.dp)
                                    .height(barH)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (idx % 2 == 0) NeonCyan else NeonPurpleGlow
                                    )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Animated AI Energy Status Pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(NavyDeep.copy(alpha = 0.92f))
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(listOf(statusColor.copy(alpha = 0.8f), NeonPurple.copy(alpha = 0.6f))),
                    shape = RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Canvas(modifier = Modifier.size(8.dp)) {
                drawCircle(color = statusColor)
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary
            )
            // Compact animated energy bar
            Canvas(
                modifier = Modifier
                    .width(42.dp)
                    .height(5.dp)
            ) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.14f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                val fillFraction = when {
                    isListening -> (0.45f + smoothRms * 0.55f).coerceIn(0.35f, 1f)
                    isSpeaking -> (0.50f + smoothMouth * 0.50f).coerceIn(0.4f, 1f)
                    else -> (energyPercent / 100f).coerceIn(0.25f, 1f)
                }
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(NeonCyan, NeonPurpleGlow)),
                    size = Size(size.width * fillFraction, size.height),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }
    }
}

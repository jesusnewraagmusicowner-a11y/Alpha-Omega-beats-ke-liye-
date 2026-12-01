package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.HudCoral
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleGlow
import com.example.ui.theme.TextPrimary

@Composable
fun VoiceOrbButton(
    isListening: Boolean,
    isSpeaking: Boolean,
    rmsLevel: Float,
    onClick: () -> Unit,
    size: Dp = 74.dp,
    tag: String = "voice_orb_button",
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "voice_orb_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_pulse"
    )

    Box(
        modifier = modifier
            .size(size + 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size + 28.dp)) {
            val baseR = size.toPx() / 2f
            val extra = if (isListening) (pulse * 14.dp.toPx() + rmsLevel * 8.dp.toPx()) else (pulse * 8.dp.toPx())
            val alpha = if (isListening || isSpeaking) (1f - pulse) * 0.72f else (1f - pulse) * 0.35f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isListening) NeonCyan else NeonPurple).copy(alpha = 0.28f),
                        Color.Transparent
                    )
                ),
                radius = baseR + 14.dp.toPx()
            )
            drawCircle(
                color = if (isListening) NeonCyan.copy(alpha = alpha) else NeonPurpleGlow.copy(alpha = alpha),
                radius = baseR + extra,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .size(size)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = when {
                            isListening -> listOf(NeonCyan, NeonPurple)
                            isSpeaking -> listOf(NeonPurple, HudCoral)
                            else -> listOf(NeonCyan, NeonPurple)
                        }
                    )
                )
                .border(
                    width = 2.dp,
                    color = TextPrimary.copy(alpha = 0.55f),
                    shape = CircleShape
                )
                .testTag(tag)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when {
                    isListening -> Icons.Filled.GraphicEq
                    isSpeaking -> Icons.Filled.Stop
                    else -> Icons.Filled.Mic
                },
                contentDescription = stringResource(R.string.voice_button_content_desc),
                tint = NavyVoid,
                modifier = Modifier.size(size * 0.44f)
            )
        }
    }
}

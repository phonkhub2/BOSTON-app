package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AccentTheme
import com.example.ui.theme.LocalPhonkExtras
import com.example.ui.theme.OnlineEmerald
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun BassEqualizerBars(
    modifier: Modifier = Modifier,
    barCount: Int = 14,
    active: Boolean = true,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary,
) {
    val transition = rememberInfiniteTransition(label = "bass_eq")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )
    val kick = transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_kick"
    )

    Canvas(modifier = modifier) {
        val spacing = 3.dp.toPx()
        val totalSpacing = spacing * (barCount - 1)
        val barWidth = ((size.width - totalSpacing) / barCount).coerceAtLeast(2f)
        val p = phase.value
        val k = kick.value

        for (i in 0 until barCount) {
            val norm = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val wave = if (active) {
                val centerBias = 1f - abs(norm - 0.5f) * 1.1f
                val s1 = abs(sin(p + i * 0.65f))
                val s2 = abs(sin(p * 1.7f - i * 0.42f))
                ((s1 * 0.6f + s2 * 0.4f) * k * centerBias + 0.16f).coerceIn(0.14f, 1f)
            } else {
                0.18f
            }
            val barH = size.height * wave
            val x = i * (barWidth + spacing)
            val y = (size.height - barH) / 2f
            val brush = Brush.verticalGradient(
                colors = listOf(secondaryColor, primaryColor)
            )
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun SubwooferPulseRing(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary,
    content: @Composable () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "sub_ring")
    val pulse = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring"
    )
    val rotation = transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_spin"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxR = size.minDimension / 2f
            val p = pulse.value
            drawCircle(
                color = color.copy(alpha = (1f - p) * 0.55f),
                radius = maxR * (0.68f + p * 0.32f),
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = secondaryColor.copy(alpha = (1f - p) * 0.38f),
                radius = maxR * (0.58f + p * 0.25f),
                style = Stroke(width = 2.dp.toPx())
            )
            val sweepRadius = maxR * 0.78f
            drawArc(
                brush = Brush.sweepGradient(listOf(color, secondaryColor, Color.Transparent, color)),
                startAngle = rotation.value,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = Offset(center.x - sweepRadius, center.y - sweepRadius),
                size = Size(sweepRadius * 2f, sweepRadius * 2f),
                style = Stroke(width = 3.dp.toPx())
            )
        }
        content()
    }
}

@Composable
fun NeonGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.outline,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val isDark = LocalPhonkExtras.current.isDark
    val borderColor = if (isDark) accentColor.copy(alpha = 0.45f) else accentColor.copy(alpha = 0.35f)
    val containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.88f else 0.96f)
    val clickableModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Surface(
        modifier = modifier
            .clip(shape)
            .then(clickableModifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = if (isDark) 2.dp else 1.dp,
    ) {
        content()
    }
}

@Composable
fun RoleChip(
    role: String,
    modifier: Modifier = Modifier,
) {
    val extras = LocalPhonkExtras.current
    val (label, color) = when (role.uppercase()) {
        "OWNER" -> "HOST" to extras.glowPrimary
        "MOD" -> "MOD" to extras.glowCyan
        else -> "MEMBER" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun EncryptionTag(
    tagText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = LocalPhonkExtras.current.glowCyan
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Encrypted",
                tint = color,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = tagText,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun PhonkAvatar(
    name: String,
    presetIndex: Long = 0L,
    accentTheme: String = "CRIMSON",
    thumbBase64: String = "",
    size: Dp = 44.dp,
    showOnlineDot: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val accent = AccentTheme.fromRaw(accentTheme)
    val bitmap = remember(thumbBase64) {
        if (thumbBase64.isBlank()) null else try {
            val bytes = Base64.decode(thumbBase64, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
    val presetIcon = when ((presetIndex % 6L).toInt()) {
        0 -> Icons.Rounded.Bolt
        1 -> Icons.Rounded.GraphicEq
        2 -> Icons.Rounded.Headphones
        3 -> Icons.Rounded.Shield
        4 -> Icons.Rounded.AutoAwesome
        else -> Icons.Rounded.Star
    }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(accent.primary, accent.secondary)
                    )
                )
                .border(1.5.dp, accent.primary.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "$name avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (name.isNotBlank()) {
                Icon(
                    imageVector = presetIcon,
                    contentDescription = "$name avatar icon",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.48f),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = "Avatar",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.48f),
                )
            }
        }
        if (showOnlineDot) {
            Box(
                modifier = Modifier
                    .size(size * 0.28f)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(OnlineEmerald)
                    .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape)
            )
        }
    }
}

@Composable
fun VoiceWaveformBubbleContent(
    bars: List<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    progress: Float,
    tintColor: Color,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeBars = remember(bars) {
        if (bars.isEmpty()) List(20) { i -> 25L + ((i * 23) % 65) } else bars.take(28)
    }
    val secs = (durationMs / 1000L).coerceAtLeast(1L)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(
            onClick = onTogglePlay,
            modifier = Modifier
                .background(tintColor.copy(alpha = 0.2f), CircleShape),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                tint = tintColor,
            )
        }
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
        ) {
            val count = safeBars.size.coerceAtLeast(1)
            val gap = 2.5.dp.toPx()
            val bw = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
            safeBars.forEachIndexed { idx, value ->
                val ratio = idx.toFloat() / count.toFloat()
                val frac = (value.toFloat() / 100f).coerceIn(0.18f, 1f)
                val h = size.height * frac
                val color = if (isPlaying && ratio <= progress) tintColor else tintColor.copy(alpha = 0.42f)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(idx * (bw + gap), (size.height - h) / 2f),
                    size = Size(bw, h),
                    cornerRadius = CornerRadius(bw / 2f, bw / 2f),
                )
            }
        }
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = "${secs}s",
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            color = tintColor,
        )
    }
}

package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ReactionEvent
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import kotlin.math.roundToInt
import kotlin.math.sin

fun avatarResForKey(key: String): Int? = when (key) {
    "maya" -> R.drawable.img_avatar_maya_1798614734713
    "leo" -> R.drawable.img_avatar_leo_1798614734155
    "sofia" -> R.drawable.img_avatar_sofia_1798614735488
    else -> null
}

@Composable
fun AvatarImage(
    avatarKey: String,
    name: String,
    size: Dp,
    modifier: Modifier = Modifier,
    ringColor: Color? = null,
) {
    val resId = avatarResForKey(avatarKey)
    val boxModifier = modifier
        .size(size)
        .then(
            if (ringColor != null) {
                Modifier
                    .border(2.dp, ringColor, CircleShape)
                    .padding(3.dp)
            } else {
                Modifier
            }
        )
        .clip(CircleShape)

    if (resId != null) {
        val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
        AsyncImage(
            model = resId,
            contentDescription = name,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = boxModifier,
        )
    } else {
        val initials = name.trim().split(" ").take(2).joinToString("") { it.take(1).uppercase() }.ifEmpty { "FT" }
        Box(
            contentAlignment = Alignment.Center,
            modifier = boxModifier.background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary,
                    )
                )
            ),
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

@Composable
fun PresenceDot(isOnline: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.background)
            .padding(2.dp)
            .clip(CircleShape)
            .background(if (isOnline) EmeraldOnline else MaterialTheme.colorScheme.onSurfaceVariant)
    )
}

@Composable
fun AudioWaveIndicator(
    color: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "audio_wave")
    val barHeights = List(4) { idx ->
        infinite.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 360 + idx * 110, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "bar_$idx",
        )
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        barHeights.forEach { anim ->
            val h = if (isActive) (4f + anim.value * 12f).dp else 4.dp
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun FloatingReactionsOverlay(
    reactions: List<ReactionEvent>,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        reactions.forEach { event ->
            val progress = remember(event.id) { Animatable(0f) }
            LaunchedEffect(event.id) {
                progress.animateTo(1f, tween(durationMillis = 2200, easing = FastOutSlowInEasing))
            }
            val p = progress.value
            val x = (event.startXFraction * w + sin(p * 8f) * 36f).roundToInt()
            val y = (h * 0.72f - p * h * 0.56f).roundToInt()
            Text(
                text = event.emoji,
                fontSize = (28 + p * 14).sp,
                modifier = Modifier
                    .offset { IntOffset(x, y) }
                    .alpha((1f - p).coerceIn(0f, 1f)),
            )
        }
    }
}

@Composable
fun CameraPermissionCard(
    onGrantCamera: () -> Unit,
    onUseDemoAvatar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = SlateCard.copy(alpha = 0.94f),
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, SlateBorder, RoundedCornerShape(28.dp)),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary,
                            )
                        )
                    ),
            ) {
                Icon(
                    imageVector = Icons.Filled.Videocam,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.permission_camera_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.permission_camera_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onGrantCamera,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("grant_camera_button"),
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.permission_grant))
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onUseDemoAvatar,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("use_demo_avatar_button"),
            ) {
                Text(stringResource(R.string.permission_use_demo))
            }
        }
    }
}

fun formatCallDuration(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%d:%02d".format(mins, secs)
}

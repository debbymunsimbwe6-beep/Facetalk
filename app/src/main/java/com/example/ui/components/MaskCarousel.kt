package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MaskPresetEntity
import com.example.data.model.ArMaskId
import com.example.data.model.ArTintOption
import com.example.data.model.ArTintOptions
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard

@Composable
fun ArMaskCarousel(
    selectedMask: ArMaskId,
    presets: List<MaskPresetEntity>,
    onSelectMask: (ArMaskId) -> Unit,
    onToggleFavorite: (ArMaskId) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        items(ArMaskId.entries, key = { it.name }) { mask ->
            val isSelected = mask == selectedMask
            val isFav = presets.find { it.maskId == mask.name }?.isFavorite == true
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) mask.defaultAccent else SlateBorder,
                label = "mask_border_${mask.name}",
            )
            val cardSize by animateDpAsState(
                targetValue = if (isSelected) 72.dp else 64.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "mask_size_${mask.name}",
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(78.dp)
                    .clickable { onSelectMask(mask) }
                    .testTag("mask_item_${mask.name.lowercase()}"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(cardSize)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isSelected) {
                                Brush.linearGradient(
                                    listOf(
                                        mask.defaultAccent.copy(alpha = 0.28f),
                                        SlateCard.copy(alpha = 0.92f),
                                    )
                                )
                            } else {
                                Brush.linearGradient(
                                    listOf(SlateCard.copy(alpha = 0.85f), SlateCard.copy(alpha = 0.65f))
                                )
                            }
                        )
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(20.dp),
                        ),
                ) {
                    MaskThumbnailGlyph(
                        mask = mask,
                        modifier = Modifier.size(44.dp),
                    )
                    if (isFav) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = mask.displayName,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isSelected && mask != ArMaskId.NONE) {
                    IconButton(
                        onClick = { onToggleFavorite(mask) },
                        modifier = Modifier.testTag("favorite_mask_${mask.name.lowercase()}"),
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isFav) "Remove favorite mask" else "Favorite mask",
                            tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ArMaskCustomizationBar(
    selectedMask: ArMaskId,
    selectedTint: ArTintOption,
    intensity: Float,
    onSelectTint: (ArTintOption) -> Unit,
    onIntensityChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (selectedMask == ArMaskId.NONE) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(ArTintOptions, key = { it.id }) { option ->
                    val active = option.id == selectedTint.id
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onSelectTint(option) }
                            .testTag("tint_${option.id}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (active) 28.dp else 22.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(option.primary, option.secondary))
                                )
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) Color.White else SlateBorder,
                                    shape = CircleShape,
                                )
                        )
                    }
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Depth",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(44.dp),
            )
            Slider(
                value = intensity,
                onValueChange = onIntensityChange,
                valueRange = 0.35f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = selectedMask.defaultAccent,
                    activeTrackColor = selectedMask.defaultAccent,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("mask_intensity_slider"),
            )
            Text(
                text = "${(intensity * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(38.dp),
            )
        }
    }
}

@Composable
fun MaskThumbnailGlyph(
    mask: ArMaskId,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val p = mask.defaultAccent
        val s = mask.secondaryAccent

        when (mask) {
            ArMaskId.NONE -> {
                drawCircle(p.copy(alpha = 0.65f), radius = w * 0.32f, style = Stroke(width = 4f))
                drawLine(p.copy(alpha = 0.65f), Offset(cx - w * 0.22f, cy + h * 0.22f), Offset(cx + w * 0.22f, cy - h * 0.22f), strokeWidth = 4f, cap = StrokeCap.Round)
            }
            ArMaskId.CYBER_VISOR -> {
                val path = Path().apply {
                    moveTo(w * 0.1f, cy - h * 0.16f)
                    lineTo(w * 0.9f, cy - h * 0.16f)
                    lineTo(w * 0.85f, cy + h * 0.18f)
                    lineTo(cx, cy + h * 0.06f)
                    lineTo(w * 0.15f, cy + h * 0.18f)
                    close()
                }
                drawPath(path, brush = Brush.horizontalGradient(listOf(p, s)))
                drawPath(path, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 2.5f))
            }
            ArMaskId.KITSUNE_FOX -> {
                val earL = Path().apply { moveTo(w * 0.18f, h * 0.42f); lineTo(w * 0.2f, h * 0.1f); lineTo(w * 0.44f, h * 0.32f); close() }
                val earR = Path().apply { moveTo(w * 0.82f, h * 0.42f); lineTo(w * 0.8f, h * 0.1f); lineTo(w * 0.56f, h * 0.32f); close() }
                drawPath(earL, color = s); drawPath(earR, color = s)
                drawPath(earL, color = p, style = Stroke(width = 3f))
                drawPath(earR, color = p, style = Stroke(width = 3f))
                val face = Path().apply {
                    moveTo(w * 0.18f, h * 0.42f)
                    lineTo(w * 0.82f, h * 0.42f)
                    lineTo(cx, h * 0.88f)
                    close()
                }
                drawPath(face, color = s)
                drawCircle(p, radius = w * 0.08f, center = Offset(cx, h * 0.48f))
                drawLine(p, Offset(w * 0.28f, h * 0.58f), Offset(w * 0.42f, h * 0.62f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(p, Offset(w * 0.72f, h * 0.58f), Offset(w * 0.58f, h * 0.62f), strokeWidth = 3f, cap = StrokeCap.Round)
            }
            ArMaskId.ROYAL_CROWN -> {
                val crown = Path().apply {
                    moveTo(w * 0.14f, h * 0.74f)
                    lineTo(w * 0.18f, h * 0.34f)
                    lineTo(w * 0.38f, h * 0.52f)
                    lineTo(cx, h * 0.2f)
                    lineTo(w * 0.62f, h * 0.52f)
                    lineTo(w * 0.82f, h * 0.34f)
                    lineTo(w * 0.86f, h * 0.74f)
                    close()
                }
                drawPath(crown, brush = Brush.verticalGradient(listOf(Color(0xFFFFF7D6), p, Color(0xFFB45309))))
                drawCircle(s, radius = w * 0.08f, center = Offset(cx, h * 0.58f))
            }
            ArMaskId.NEON_BUNNY -> {
                drawOval(s, topLeft = Offset(w * 0.22f, h * 0.08f), size = Size(w * 0.22f, h * 0.64f))
                drawOval(p, topLeft = Offset(w * 0.27f, h * 0.16f), size = Size(w * 0.12f, h * 0.44f))
                drawOval(s, topLeft = Offset(w * 0.56f, h * 0.08f), size = Size(w * 0.22f, h * 0.64f))
                drawOval(p, topLeft = Offset(w * 0.61f, h * 0.16f), size = Size(w * 0.12f, h * 0.44f))
                drawCircle(p, radius = w * 0.09f, center = Offset(cx, h * 0.8f))
            }
            ArMaskId.ASTRO_HELMET -> {
                drawCircle(brush = Brush.radialGradient(listOf(p.copy(alpha = 0.25f), s.copy(alpha = 0.5f))), radius = w * 0.34f, center = Offset(cx, cy))
                drawCircle(p, radius = w * 0.34f, center = Offset(cx, cy), style = Stroke(width = 3.5f))
                drawOval(s, topLeft = Offset(w * 0.06f, h * 0.38f), size = Size(w * 0.88f, h * 0.24f), style = Stroke(width = 3f))
            }
            ArMaskId.GOLDEN_SUNNIES -> {
                drawOval(brush = Brush.verticalGradient(listOf(Color(0xFF0F172A), s, p)), topLeft = Offset(w * 0.08f, h * 0.36f), size = Size(w * 0.36f, h * 0.34f))
                drawOval(p, topLeft = Offset(w * 0.08f, h * 0.36f), size = Size(w * 0.36f, h * 0.34f), style = Stroke(width = 3f))
                drawOval(brush = Brush.verticalGradient(listOf(Color(0xFF0F172A), s, p)), topLeft = Offset(w * 0.56f, h * 0.36f), size = Size(w * 0.36f, h * 0.34f))
                drawOval(p, topLeft = Offset(w * 0.56f, h * 0.36f), size = Size(w * 0.36f, h * 0.34f), style = Stroke(width = 3f))
                drawLine(p, Offset(w * 0.44f, h * 0.46f), Offset(w * 0.56f, h * 0.46f), strokeWidth = 3f)
            }
            ArMaskId.DRAGON_HORNS -> {
                val hornL = Path().apply { moveTo(w * 0.22f, h * 0.72f); quadraticTo(w * 0.1f, h * 0.4f, w * 0.32f, h * 0.12f); quadraticTo(w * 0.28f, h * 0.42f, w * 0.4f, h * 0.72f); close() }
                val hornR = Path().apply { moveTo(w * 0.78f, h * 0.72f); quadraticTo(w * 0.9f, h * 0.4f, w * 0.68f, h * 0.12f); quadraticTo(w * 0.72f, h * 0.42f, w * 0.6f, h * 0.72f); close() }
                drawPath(hornL, brush = Brush.verticalGradient(listOf(s, p, Color(0xFF1F1215))))
                drawPath(hornR, brush = Brush.verticalGradient(listOf(s, p, Color(0xFF1F1215))))
                drawCircle(s, radius = w * 0.08f, center = Offset(cx, h * 0.74f))
            }
            ArMaskId.FACE_MESH -> {
                val pts = listOf(
                    Offset(cx, h * 0.16f),
                    Offset(w * 0.26f, h * 0.44f),
                    Offset(w * 0.74f, h * 0.44f),
                    Offset(cx, h * 0.56f),
                    Offset(cx, h * 0.86f),
                )
                listOf(0 to 1, 0 to 2, 1 to 2, 1 to 3, 2 to 3, 1 to 4, 2 to 4, 3 to 4).forEach { (a, b) ->
                    drawLine(p, pts[a], pts[b], strokeWidth = 2.5f)
                }
                pts.forEach { drawCircle(s, radius = 4f, center = it) }
            }
        }
    }
}

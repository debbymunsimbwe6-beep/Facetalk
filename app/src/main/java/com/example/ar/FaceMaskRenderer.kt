package com.example.ar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.data.model.ArMaskId
import com.example.data.model.ArTintOption
import com.example.data.model.FaceTrackingState

fun resolveMaskColors(mask: ArMaskId, tint: ArTintOption): Pair<Color, Color> {
    return if (tint.id == "default") {
        mask.defaultAccent to mask.secondaryAccent
    } else {
        tint.primary to tint.secondary
    }
}

fun particleModeFor(mask: ArMaskId): ParticleMode = when (mask) {
    ArMaskId.KITSUNE_FOX -> ParticleMode.SAKURA
    ArMaskId.DRAGON_HORNS -> ParticleMode.FIRE_BREATH
    ArMaskId.ROYAL_CROWN, ArMaskId.NEON_BUNNY, ArMaskId.GOLDEN_SUNNIES -> ParticleMode.SPARKLE
    ArMaskId.CYBER_VISOR -> ParticleMode.CYBER_PULSE
    else -> ParticleMode.NONE
}

fun DrawScope.renderArFaceMask(
    face: FaceTrackingState,
    mask: ArMaskId,
    tint: ArTintOption,
    intensity: Float,
    timeSec: Float,
    physics: ArPhysicsState,
    showDebugMesh: Boolean = false,
) {
    if (!face.detected || face.width <= 1f) return
    val pose = buildHeadPose3D(face)
    val (primary, secondary) = resolveMaskColors(mask, tint)

    if (showDebugMesh && mask != ArMaskId.FACE_MESH) {
        drawFaceMeshHud(face, pose, Color(0xFF34D399), Color(0xFF22D3EE), 0.7f, timeSec)
    }

    when (mask) {
        ArMaskId.NONE -> Unit
        ArMaskId.CYBER_VISOR -> drawCyberVisorMask(pose, primary, secondary, intensity, timeSec)
        ArMaskId.KITSUNE_FOX -> drawKitsuneFoxMask(pose, primary, secondary, intensity, timeSec)
        ArMaskId.ROYAL_CROWN -> drawRoyalCrownMask(pose, primary, secondary, intensity, timeSec)
        ArMaskId.NEON_BUNNY -> drawNeonBunnyMask(pose, physics, primary, secondary, intensity)
        ArMaskId.ASTRO_HELMET -> drawAstroHelmetMask(pose, primary, secondary, intensity, timeSec)
        ArMaskId.GOLDEN_SUNNIES -> drawGoldenAviatorsMask(pose, primary, secondary, intensity, timeSec)
        ArMaskId.DRAGON_HORNS -> drawDragonHornsMask(pose, primary, secondary, intensity, timeSec)
        ArMaskId.FACE_MESH -> drawFaceMeshHud(face, pose, primary, secondary, intensity, timeSec)
    }

    // Render reactive physics particles on top
    physics.particles.forEach { p ->
        val progress = (p.life / p.maxLife).coerceIn(0f, 1f)
        val fade = (1f - progress) * intensity.coerceIn(0.3f, 1f)
        val pos = Offset(p.x, p.y)
        when (p.kind) {
            0 -> {
                rotate(degrees = p.rotation, pivot = pos) {
                    drawSparkleStar(pos, p.size * (1f - progress * 0.4f), p.color.copy(alpha = fade))
                }
            }
            1 -> {
                rotate(degrees = p.rotation, pivot = pos) {
                    drawOval(
                        color = p.color.copy(alpha = fade * 0.9f),
                        topLeft = Offset(pos.x - p.size, pos.y - p.size * 0.55f),
                        size = androidx.compose.ui.geometry.Size(p.size * 2f, p.size * 1.1f),
                    )
                }
            }
            2 -> {
                val r = p.size * (1f + progress * 0.9f)
                drawCircle(p.color.copy(alpha = fade * 0.85f), radius = r, center = pos)
            }
            3 -> {
                val r = p.size * (1f + progress * 2.8f)
                drawCircle(p.color.copy(alpha = fade * 0.85f), radius = r, center = pos, style = Stroke(width = 4f))
            }
        }
    }
}

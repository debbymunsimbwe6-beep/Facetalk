package com.example.ar

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawCyberVisorMask(
    pose: HeadPose3D,
    primary: Color,
    secondary: Color,
    intensity: Float,
    timeSec: Float,
) {
    val alpha = intensity.coerceIn(0.25f, 1f)
    val yawSide = pose.yawRad

    // 3D Temple arms going back toward ears (depth-sorted)
    val leftArmStart = pose.project(Vec3(-0.56f, -0.02f, 0.24f))
    val leftArmEnd = pose.project(Vec3(-0.66f, 0.01f, -0.34f))
    val rightArmStart = pose.project(Vec3(0.56f, -0.02f, 0.24f))
    val rightArmEnd = pose.project(Vec3(0.66f, 0.01f, -0.34f))

    val armStroke = (pose.faceWidth * 0.055f).coerceAtLeast(6f)
    drawLine(Color(0xFF0F172A).copy(alpha = 0.92f * alpha), leftArmStart.offset, leftArmEnd.offset, strokeWidth = armStroke, cap = StrokeCap.Round)
    drawLine(primary.copy(alpha = 0.85f * alpha), leftArmStart.offset, leftArmEnd.offset, strokeWidth = armStroke * 0.28f, cap = StrokeCap.Round)
    drawLine(Color(0xFF0F172A).copy(alpha = 0.92f * alpha), rightArmStart.offset, rightArmEnd.offset, strokeWidth = armStroke, cap = StrokeCap.Round)
    drawLine(secondary.copy(alpha = 0.85f * alpha), rightArmStart.offset, rightArmEnd.offset, strokeWidth = armStroke * 0.28f, cap = StrokeCap.Round)

    // Curved wrap-around visor silhouette projected from 3D arc
    val topCurve = (-6..6).map { i ->
        val t = i / 6f
        pose.project(Vec3(t * 0.59f, -0.17f + abs(t) * 0.04f, 0.36f - t * t * 0.24f)).offset
    }
    val botCurve = (6 downTo -6).map { i ->
        val t = i / 6f
        val notch = if (abs(t) < 0.22f) (0.22f - abs(t)) * 0.32f else 0f
        pose.project(Vec3(t * 0.56f, 0.16f - notch - abs(t) * 0.03f, 0.34f - t * t * 0.24f)).offset
    }

    val visorPath = Path().apply {
        moveTo(topCurve.first().x, topCurve.first().y)
        for (p in topCurve.drop(1)) lineTo(p.x, p.y)
        for (p in botCurve) lineTo(p.x, p.y)
        close()
    }

    // Soft ambient shadow behind visor
    drawPath(
        path = visorPath,
        color = Color.Black.copy(alpha = 0.35f * alpha),
        style = Stroke(width = pose.faceWidth * 0.06f, join = StrokeJoin.Round),
    )

    // Main translucent iridescent lens
    val lensLeft = topCurve.first()
    val lensRight = topCurve.last()
    val glassBrush = Brush.linearGradient(
        colors = listOf(
            primary.copy(alpha = 0.62f * alpha),
            Color(0xFF0A1024).copy(alpha = 0.82f * alpha),
            secondary.copy(alpha = 0.62f * alpha),
        ),
        start = lensLeft,
        end = lensRight,
    )
    drawPath(visorPath, brush = glassBrush)

    // Parallax specular reflection bar shifting with yaw + time
    val shift = (-yawSide * 0.45f + sin(timeSec * 1.4f) * 0.14f).coerceIn(-0.45f, 0.45f)
    val glStart = pose.project(Vec3(shift - 0.12f, -0.15f, 0.36f)).offset
    val glEnd = pose.project(Vec3(shift + 0.04f, 0.13f, 0.35f)).offset
    drawLine(
        color = Color.White.copy(alpha = 0.45f * alpha),
        start = glStart,
        end = glEnd,
        strokeWidth = pose.faceWidth * 0.055f,
        cap = StrokeCap.Round,
    )

    // Animated scanlines inside visor
    val scanY = -0.13f + ((timeSec * 0.45f) % 1f) * 0.27f
    val sLeft = pose.project(Vec3(-0.49f, scanY, 0.33f)).offset
    val sRight = pose.project(Vec3(0.49f, scanY, 0.33f)).offset
    drawLine(
        color = primary.copy(alpha = 0.9f * alpha),
        start = sLeft,
        end = sRight,
        strokeWidth = 3f,
    )

    // HUD target reticles aligned with real eyes
    val retR = pose.faceWidth * 0.095f * (1f + pose.mouthOpenRatio * 0.25f)
    listOf(pose.leftEyeScreen to primary, pose.rightEyeScreen to secondary).forEach { (eye, c) ->
        rotate(degrees = timeSec * 45f, pivot = eye) {
            drawArc(
                color = c.copy(alpha = 0.9f * alpha),
                startAngle = 0f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(eye.x - retR, eye.y - retR),
                size = Size(retR * 2f, retR * 2f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round),
            )
            drawArc(
                color = c.copy(alpha = 0.9f * alpha),
                startAngle = 180f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(eye.x - retR, eye.y - retR),
                size = Size(retR * 2f, retR * 2f),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round),
            )
        }
        drawCircle(c.copy(alpha = 0.95f * alpha), radius = 3.5f, center = eye)
    }

    // Glowing 3D neon frame rim
    drawPath(
        path = visorPath,
        brush = Brush.horizontalGradient(listOf(primary, Color.White, secondary)),
        style = Stroke(width = (pose.faceWidth * 0.022f).coerceAtLeast(3.5f), join = StrokeJoin.Round),
    )

    // Mouth-open cyber voice wave bar
    if (pose.mouthOpenRatio > 0.14f) {
        val barCount = 9
        val barSpan = pose.faceWidth * 0.44f
        for (i in 0 until barCount) {
            val t = i / (barCount - 1f) - 0.5f
            val h = pose.faceWidth * (0.04f + pose.mouthOpenRatio * 0.16f * (0.5f + 0.5f * abs(sin(timeSec * 12f + i))))
            val bx = pose.mouthCenter.x + t * barSpan
            drawLine(
                color = if (i % 2 == 0) primary else secondary,
                start = Offset(bx, pose.mouthCenter.y - h * 0.5f),
                end = Offset(bx, pose.mouthCenter.y + h * 0.5f),
                strokeWidth = 5f,
                cap = StrokeCap.Round,
            )
        }
    }
}

internal fun DrawScope.drawKitsuneFoxMask(
    pose: HeadPose3D,
    primary: Color,
    secondary: Color,
    intensity: Float,
    timeSec: Float,
) {
    val alpha = intensity.coerceIn(0.25f, 1f)

    // 3D Sculpted fox ears sticking out from top of mask (sorted back behind rim if turned)
    fun drawEar(side: Float) {
        val baseOuter = pose.project(Vec3(side * 0.46f, -0.34f, 0.08f)).offset
        val baseInner = pose.project(Vec3(side * 0.16f, -0.44f, 0.18f)).offset
        val tip = pose.project(Vec3(side * 0.49f, -0.92f, 0.12f)).offset

        val outerPath = Path().apply {
            moveTo(baseOuter.x, baseOuter.y)
            lineTo(tip.x, tip.y)
            lineTo(baseInner.x, baseInner.y)
            close()
        }
        drawPath(
            path = outerPath,
            brush = Brush.linearGradient(
                listOf(Color(0xFFFFFFFF).copy(alpha = 0.96f * alpha), Color(0xFFE2E8F0).copy(alpha = 0.92f * alpha)),
                start = tip,
                end = baseOuter,
            ),
        )
        // Inner vermilion ear recess
        val inOuter = pose.project(Vec3(side * 0.41f, -0.39f, 0.12f)).offset
        val inInner = pose.project(Vec3(side * 0.23f, -0.45f, 0.20f)).offset
        val inTip = pose.project(Vec3(side * 0.46f, -0.80f, 0.16f)).offset
        val innerPath = Path().apply {
            moveTo(inOuter.x, inOuter.y)
            lineTo(inTip.x, inTip.y)
            lineTo(inInner.x, inInner.y)
            close()
        }
        drawPath(
            path = innerPath,
            brush = Brush.linearGradient(
                listOf(primary.copy(alpha = 0.95f * alpha), primary.copy(alpha = 0.55f * alpha)),
                start = inTip,
                end = inInner,
            ),
        )
        drawPath(
            outerPath,
            color = primary.copy(alpha = 0.85f * alpha),
            style = Stroke(width = 3f, join = StrokeJoin.Round),
        )
    }

    if (pose.yawRad >= 0f) {
        drawEar(-1f); drawEar(1f)
    } else {
        drawEar(1f); drawEar(-1f)
    }

    // Half-face ceramic spirit mask wrapping brow, eyes, and nose bridge
    val foreheadL = pose.project(Vec3(-0.49f, -0.31f, 0.12f)).offset
    val foreheadC = pose.project(Vec3(0f, -0.50f, 0.28f)).offset
    val foreheadR = pose.project(Vec3(0.49f, -0.31f, 0.12f)).offset
    val cheekL = pose.project(Vec3(-0.56f, 0.16f, 0.08f)).offset
    val cheekR = pose.project(Vec3(0.56f, 0.16f, 0.08f)).offset
    val snoutTip = pose.project(Vec3(0f, 0.34f, 0.42f)).offset

    val maskPath = Path().apply {
        moveTo(foreheadL.x, foreheadL.y)
        quadraticTo(foreheadC.x, foreheadC.y, foreheadR.x, foreheadR.y)
        lineTo(cheekR.x, cheekR.y)
        quadraticTo(snoutTip.x + pose.faceWidth * 0.22f, snoutTip.y - pose.faceWidth * 0.02f, snoutTip.x, snoutTip.y)
        quadraticTo(snoutTip.x - pose.faceWidth * 0.22f, snoutTip.y - pose.faceWidth * 0.02f, cheekL.x, cheekL.y)
        close()
    }

    drawPath(
        path = maskPath,
        brush = Brush.radialGradient(
            colors = listOf(
                secondary.copy(alpha = 0.96f * alpha),
                Color(0xFFECEFF4).copy(alpha = 0.92f * alpha),
                Color(0xFFCBD5E1).copy(alpha = 0.88f * alpha),
            ),
            center = pose.project(Vec3(-0.08f, -0.15f, 0.38f)).offset,
            radius = pose.faceWidth * 0.72f,
        ),
    )

    // Gold/vermilion nose bridge stripe & sacred forehead diamond
    val browMarkTop = pose.project(Vec3(0f, -0.43f, 0.30f)).offset
    val browMarkBot = pose.project(Vec3(0f, -0.14f, 0.36f)).offset
    val browMarkL = pose.project(Vec3(-0.08f, -0.28f, 0.34f)).offset
    val browMarkR = pose.project(Vec3(0.08f, -0.28f, 0.34f)).offset
    val crest = Path().apply {
        moveTo(browMarkTop.x, browMarkTop.y)
        lineTo(browMarkR.x, browMarkR.y)
        lineTo(browMarkBot.x, browMarkBot.y)
        lineTo(browMarkL.x, browMarkL.y)
        close()
    }
    drawPath(crest, color = primary.copy(alpha = 0.95f * alpha))

    // Cheek flame markings
    listOf(-1f, 1f).forEach { side ->
        val c1 = pose.project(Vec3(side * 0.14f, 0.12f, 0.31f)).offset
        val c2 = pose.project(Vec3(side * 0.44f, 0.05f, 0.19f)).offset
        val c3 = pose.project(Vec3(side * 0.38f, 0.18f, 0.21f)).offset
        val flame = Path().apply {
            moveTo(c1.x, c1.y)
            quadraticTo(c2.x, c2.y - 8f, c2.x, c2.y)
            quadraticTo(c3.x, c3.y + 6f, c1.x, c1.y)
            close()
        }
        drawPath(flame, color = primary.copy(alpha = 0.9f * alpha))
    }

    // Slanted spirit eye slits that blink in real time!
    listOf(-1f to pose.leftEyeOpenProb, 1f to pose.rightEyeOpenProb).forEach { (side, openProb) ->
        val outer = pose.project(Vec3(side * 0.34f, -0.04f, 0.28f)).offset
        val inner = pose.project(Vec3(side * 0.09f, 0.04f, 0.35f)).offset
        val topMid = pose.project(Vec3(side * 0.22f, -0.05f - openProb * 0.04f, 0.32f)).offset
        val botMid = pose.project(Vec3(side * 0.22f, 0.01f + openProb * 0.045f, 0.32f)).offset

        val eyePath = Path().apply {
            moveTo(outer.x, outer.y)
            quadraticTo(topMid.x, topMid.y, inner.x, inner.y)
            quadraticTo(botMid.x, botMid.y, outer.x, outer.y)
            close()
        }
        drawPath(eyePath, color = Color(0xFF0B0F1A).copy(alpha = 0.96f * alpha))
        if (openProb > 0.25f) {
            val glowColor = if (pose.smilingProb > 0.55f) Color(0xFFFBBF24) else primary
            drawCircle(
                color = glowColor.copy(alpha = (0.75f + 0.25f * sin(timeSec * 4f)) * alpha),
                radius = pose.faceWidth * 0.025f * openProb,
                center = Offset((topMid.x + botMid.x) * 0.5f, (topMid.y + botMid.y) * 0.5f),
            )
        }
    }

    // Cute dark snout tip
    drawCircle(
        color = Color(0xFF1E293B).copy(alpha = alpha),
        radius = pose.faceWidth * 0.042f,
        center = snoutTip,
    )

    // Crimson rim outline
    drawPath(
        path = maskPath,
        color = primary.copy(alpha = 0.9f * alpha),
        style = Stroke(width = (pose.faceWidth * 0.018f).coerceAtLeast(3f), join = StrokeJoin.Round),
    )
}

internal fun DrawScope.drawRoyalCrownMask(
    pose: HeadPose3D,
    primary: Color,
    secondary: Color,
    intensity: Float,
    timeSec: Float,
) {
    val alpha = intensity.coerceIn(0.25f, 1f)
    val baseR = 0.54f
    val baseY = -0.52f
    val tipY = -0.94f

    // Back band (drawn first for real 3D occlusion!)
    val backBand = Path()
    for (i in 0..12) {
        val angle = Math.PI + i * (Math.PI / 12.0)
        val pt = pose.project(Vec3(cos(angle).toFloat() * baseR, baseY, sin(angle).toFloat() * baseR)).offset
        if (i == 0) backBand.moveTo(pt.x, pt.y) else backBand.lineTo(pt.x, pt.y)
    }
    drawPath(
        path = backBand,
        color = Color(0xFF92400E).copy(alpha = 0.85f * alpha),
        style = Stroke(width = pose.faceWidth * 0.09f, cap = StrokeCap.Round),
    )

    // Velvet inner cap glow
    val velvetTop = pose.project(Vec3(0f, -0.78f, 0f)).offset
    val frontL = pose.project(Vec3(-baseR, baseY, 0.05f)).offset
    val frontR = pose.project(Vec3(baseR, baseY, 0.05f)).offset
    val velvetPath = Path().apply {
        moveTo(frontL.x, frontL.y)
        quadraticTo(velvetTop.x, velvetTop.y - pose.faceWidth * 0.1f, frontR.x, frontR.y)
        close()
    }
    drawPath(
        path = velvetPath,
        brush = Brush.verticalGradient(listOf(secondary.copy(alpha = 0.8f * alpha), Color(0xFF4C0519).copy(alpha = 0.85f * alpha))),
    )

    // 5 Sculpted 3D crown peaks depth-sorted by z!
    val peakAngles = listOf(-1.25f, -0.62f, 0f, 0.62f, 1.25f)
    data class Peak(val idx: Int, val tip: ProjectedPoint, val bl: Offset, val br: Offset, val jewelColor: Color)

    val peaks = peakAngles.mapIndexed { idx, a ->
        val pHeight = if (idx == 2) tipY - 0.14f else tipY
        val tip = pose.project(Vec3(sin(a) * baseR * 1.06f, pHeight, cos(a) * baseR * 1.06f))
        val bl = pose.project(Vec3(sin(a - 0.28f) * baseR, baseY + 0.02f, cos(a - 0.28f) * baseR)).offset
        val br = pose.project(Vec3(sin(a + 0.28f) * baseR, baseY + 0.02f, cos(a + 0.28f) * baseR)).offset
        val gem = if (idx % 2 == 0) secondary else Color(0xFF38BDF8)
        Peak(idx, tip, bl, br, gem)
    }.sortedBy { it.tip.z }

    peaks.forEach { peak ->
        val p = Path().apply {
            moveTo(peak.bl.x, peak.bl.y)
            lineTo(peak.tip.offset.x, peak.tip.offset.y)
            lineTo(peak.br.x, peak.br.y)
            close()
        }
        val sheen = (0.5f + 0.5f * sin(timeSec * 2.5f + peak.idx + pose.yawRad * 3f))
        drawPath(
            path = p,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFF7D6).copy(alpha = alpha),
                    primary.copy(alpha = 0.96f * alpha),
                    Color(0xFFB45309).copy(alpha = 0.95f * alpha),
                ),
                start = peak.tip.offset,
                end = peak.br,
            ),
        )
        drawPath(p, color = Color(0xFFFFFBEB).copy(alpha = (0.5f + 0.4f * sheen) * alpha), style = Stroke(width = 2.5f, join = StrokeJoin.Round))

        // Top gold orb
        val orbR = pose.faceWidth * (if (peak.idx == 2) 0.055f else 0.038f) * peak.tip.scale
        drawCircle(
            brush = Brush.radialGradient(listOf(Color.White, primary, Color(0xFF92400E))),
            radius = orbR,
            center = peak.tip.offset,
        )

        // Faceted center ruby / sapphire
        val gemCenter = Offset(
            (peak.bl.x + peak.br.x + peak.tip.offset.x) / 3f,
            (peak.bl.y + peak.br.y + peak.tip.offset.y * 0.6f) / 2.6f,
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(Color.White, peak.jewelColor, Color.Black)),
            radius = orbR * 0.85f,
            center = gemCenter,
        )
    }

    // Front thick beveled gold band
    val frontBand = Path()
    for (i in 0..14) {
        val angle = -Math.PI * 0.02 + i * (Math.PI * 1.04 / 14.0)
        val pt = pose.project(Vec3(cos(angle).toFloat() * baseR, baseY, sin(angle).toFloat() * baseR)).offset
        if (i == 0) frontBand.moveTo(pt.x, pt.y) else frontBand.lineTo(pt.x, pt.y)
    }
    drawPath(
        path = frontBand,
        brush = Brush.horizontalGradient(listOf(Color(0xFFB45309), primary, Color(0xFFFFF7D6), primary, Color(0xFF92400E))),
        style = Stroke(width = pose.faceWidth * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = frontBand,
        color = Color(0xFFFFFBEB).copy(alpha = 0.6f * alpha),
        style = Stroke(width = 3f, cap = StrokeCap.Round),
    )
}

internal fun DrawScope.drawNeonBunnyMask(
    pose: HeadPose3D,
    physics: ArPhysicsState,
    primary: Color,
    secondary: Color,
    intensity: Float,
) {
    val alpha = intensity.coerceIn(0.25f, 1f)

    // Spring-physics flopping plush bunny ears
    fun drawFloppyEar(side: Float, springAngle: Float) {
        val base = pose.project(Vec3(side * 0.28f, -0.48f, 0.04f)).offset
        val earLen = pose.faceWidth * 0.82f
        val earW = pose.faceWidth * 0.22f
        val totalAngleDeg = Math.toDegrees((pose.rollRad + side * 0.18f + springAngle).toDouble()).toFloat()

        rotate(degrees = totalAngleDeg, pivot = base) {
            // Outer plush silhouette
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(secondary.copy(alpha = alpha), Color(0xFFE2E8F0).copy(alpha = 0.94f * alpha)),
                    startY = base.y - earLen,
                    endY = base.y,
                ),
                topLeft = Offset(base.x - earW * 0.5f, base.y - earLen),
                size = Size(earW, earLen + earW * 0.25f),
            )
            // Inner glowing pink ear
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(primary.copy(alpha = 0.92f * alpha), primary.copy(alpha = 0.45f * alpha)),
                    startY = base.y - earLen * 0.86f,
                    endY = base.y - earW * 0.15f,
                ),
                topLeft = Offset(base.x - earW * 0.28f, base.y - earLen * 0.84f),
                size = Size(earW * 0.56f, earLen * 0.72f),
            )
            // Soft neon rim
            drawOval(
                color = primary.copy(alpha = 0.75f * alpha),
                topLeft = Offset(base.x - earW * 0.5f, base.y - earLen),
                size = Size(earW, earLen + earW * 0.25f),
                style = Stroke(width = 3.5f),
            )
        }
    }

    drawFloppyEar(-1f, physics.earAngleLeft)
    drawFloppyEar(1f, physics.earAngleRight)

    // Rosy glowing blush cheeks
    val blushR = pose.faceWidth * 0.14f
    listOf(pose.leftCheek, pose.rightCheek).forEach { cheek ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.55f * alpha), Color.Transparent),
                center = cheek,
                radius = blushR,
            ),
            radius = blushR,
            center = cheek,
        )
    }

    // 3D Heart nose
    val nt = pose.noseTip
    val nr = pose.faceWidth * 0.068f
    val heart = Path().apply {
        moveTo(nt.x, nt.y + nr * 0.65f)
        cubicTo(nt.x - nr * 1.15f, nt.y + nr * 0.05f, nt.x - nr * 0.85f, nt.y - nr * 0.85f, nt.x, nt.y - nr * 0.28f)
        cubicTo(nt.x + nr * 0.85f, nt.y - nr * 0.85f, nt.x + nr * 1.15f, nt.y + nr * 0.05f, nt.x, nt.y + nr * 0.65f)
        close()
    }
    drawPath(heart, brush = Brush.radialGradient(listOf(Color.White, primary), center = Offset(nt.x - nr * 0.25f, nt.y - nr * 0.2f), radius = nr * 1.2f))

    // Twitching whiskers reacting to smile
    val twitch = pose.smilingProb * 0.12f
    listOf(-1f, 1f).forEach { side ->
        for (k in -1..1) {
            val start = Offset(nt.x + side * nr * 1.05f, nt.y + k * nr * 0.35f)
            val end = Offset(nt.x + side * pose.faceWidth * 0.42f, nt.y + (k * 0.16f - twitch) * pose.faceWidth * 0.5f)
            drawLine(
                color = Color.White.copy(alpha = 0.85f * alpha),
                start = start,
                end = end,
                strokeWidth = 3f,
                cap = StrokeCap.Round,
            )
        }
    }

    // Headband arc
    val bandL = pose.project(Vec3(-0.46f, -0.46f, 0.06f)).offset
    val bandC = pose.project(Vec3(0f, -0.56f, 0.16f)).offset
    val bandR = pose.project(Vec3(0.46f, -0.46f, 0.06f)).offset
    val bandPath = Path().apply {
        moveTo(bandL.x, bandL.y)
        quadraticTo(bandC.x, bandC.y, bandR.x, bandR.y)
    }
    drawPath(bandPath, color = primary.copy(alpha = 0.85f * alpha), style = Stroke(width = pose.faceWidth * 0.048f, cap = StrokeCap.Round))
}

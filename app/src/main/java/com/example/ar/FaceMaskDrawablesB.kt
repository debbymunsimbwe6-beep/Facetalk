package com.example.ar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawAstroHelmetMask(
    pose: HeadPose3D,
    primary: Color,
    secondary: Color,
    intensity: Float,
    timeSec: Float,
) {
    val alpha = intensity.coerceIn(0.25f, 1f)
    val domeCenter = pose.project(Vec3(0f, 0.03f, 0f)).offset
    val domeR = pose.faceWidth * 0.82f

    // Orbiting Saturn planet — back pass when behind head
    val orbitAngle = timeSec * 1.1f + pose.yawRad * 1.6f
    val planetX = cos(orbitAngle) * 0.96f
    val planetZ = sin(orbitAngle) * 0.96f
    val planetY = -0.35f + sin(orbitAngle * 1.5f) * 0.14f
    val planetProj = pose.project(Vec3(planetX, planetY, planetZ))

    fun drawSaturn() {
        val pr = pose.faceWidth * 0.085f * planetProj.scale
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White, primary, Color(0xFF0F172A)),
                center = Offset(planetProj.offset.x - pr * 0.3f, planetProj.offset.y - pr * 0.3f),
                radius = pr * 1.4f,
            ),
            radius = pr,
            center = planetProj.offset,
        )
        rotate(degrees = -18f, pivot = planetProj.offset) {
            drawOval(
                color = secondary.copy(alpha = 0.85f * alpha),
                topLeft = Offset(planetProj.offset.x - pr * 1.85f, planetProj.offset.y - pr * 0.42f),
                size = Size(pr * 3.7f, pr * 0.84f),
                style = Stroke(width = pr * 0.25f),
            )
        }
    }

    if (planetZ < 0f) drawSaturn()

    // Twinkling starfield around visor
    for (s in 0..9) {
        val sa = s * 0.63f + timeSec * 0.22f
        val sp = pose.project(Vec3(cos(sa) * 0.92f, sin(sa * 1.3f) * 0.72f, sin(sa) * 0.3f)).offset
        val pulse = 0.35f + 0.65f * abs(sin(timeSec * 3f + s))
        drawCircle(Color.White.copy(alpha = pulse * 0.85f * alpha), radius = 3f + pulse * 2.5f, center = sp)
    }

    // Translucent spherical glass helmet dome
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                primary.copy(alpha = 0.14f * alpha),
                secondary.copy(alpha = 0.34f * alpha),
            ),
            center = domeCenter,
            radius = domeR,
        ),
        radius = domeR,
        center = domeCenter,
    )

    // Helmet rim + glowing collar ring
    drawCircle(
        brush = Brush.linearGradient(listOf(primary, Color.White.copy(alpha = 0.9f), secondary)),
        radius = domeR,
        center = domeCenter,
        style = Stroke(width = (pose.faceWidth * 0.03f).coerceAtLeast(4f)),
    )

    // Curved specular dome reflection highlight
    drawArc(
        color = Color.White.copy(alpha = 0.45f * alpha),
        startAngle = 200f,
        sweepAngle = 55f,
        useCenter = false,
        topLeft = Offset(domeCenter.x - domeR * 0.86f, domeCenter.y - domeR * 0.86f),
        size = Size(domeR * 1.72f, domeR * 1.72f),
        style = Stroke(width = pose.faceWidth * 0.06f, cap = StrokeCap.Round),
    )

    // 3D Metallic neck collar
    val colL = pose.project(Vec3(-0.68f, 0.76f, 0.05f)).offset
    val colC = pose.project(Vec3(0f, 0.88f, 0.25f)).offset
    val colR = pose.project(Vec3(0.68f, 0.76f, 0.05f)).offset
    val collarPath = Path().apply {
        moveTo(colL.x, colL.y)
        quadraticTo(colC.x, colC.y, colR.x, colR.y)
    }
    drawPath(collarPath, color = Color(0xFFCBD5E1).copy(alpha = 0.92f * alpha), style = Stroke(width = pose.faceWidth * 0.12f, cap = StrokeCap.Round))
    drawPath(collarPath, color = primary.copy(alpha = 0.9f * alpha), style = Stroke(width = pose.faceWidth * 0.025f, cap = StrokeCap.Round))

    if (planetZ >= 0f) drawSaturn()
}

internal fun DrawScope.drawGoldenAviatorsMask(
    pose: HeadPose3D,
    primary: Color,
    secondary: Color,
    intensity: Float,
    timeSec: Float,
) {
    val alpha = intensity.coerceIn(0.25f, 1f)
    val rollDeg = Math.toDegrees(pose.rollRad.toDouble()).toFloat()
    val lensW = pose.faceWidth * 0.40f
    val lensH = pose.faceWidth * 0.31f

    // Warm sunset studio glow wash
    drawCircle(
        brush = Brush.radialGradient(
            listOf(primary.copy(alpha = 0.14f * alpha), Color.Transparent),
            center = pose.eyeMid,
            radius = pose.faceWidth * 1.1f,
        ),
        radius = pose.faceWidth * 1.1f,
        center = pose.eyeMid,
    )

    // Temple arms
    val lStart = pose.project(Vec3(-0.48f, -0.02f, 0.2f)).offset
    val lEnd = pose.project(Vec3(-0.62f, 0.02f, -0.35f)).offset
    val rStart = pose.project(Vec3(0.48f, -0.02f, 0.2f)).offset
    val rEnd = pose.project(Vec3(0.62f, 0.02f, -0.35f)).offset
    drawLine(primary.copy(alpha = alpha), lStart, lEnd, strokeWidth = 5f, cap = StrokeCap.Round)
    drawLine(primary.copy(alpha = alpha), rStart, rEnd, strokeWidth = 5f, cap = StrokeCap.Round)

    // Double gold nose bridge
    val bridgeTopL = pose.project(Vec3(-0.14f, -0.10f, 0.34f)).offset
    val bridgeTopR = pose.project(Vec3(0.14f, -0.10f, 0.34f)).offset
    val bridgeBotL = pose.project(Vec3(-0.08f, 0.01f, 0.35f)).offset
    val bridgeBotR = pose.project(Vec3(0.08f, 0.01f, 0.35f)).offset
    drawLine(primary.copy(alpha = alpha), bridgeTopL, bridgeTopR, strokeWidth = pose.faceWidth * 0.024f, cap = StrokeCap.Round)
    drawLine(primary.copy(alpha = alpha), bridgeBotL, bridgeBotR, strokeWidth = pose.faceWidth * 0.022f, cap = StrokeCap.Round)

    val blinked = pose.leftEyeOpenProb < 0.32f || pose.rightEyeOpenProb < 0.32f
    val horizonShift = pose.pitchRad * lensH * 0.4f

    listOf(-1f to pose.leftEyeScreen, 1f to pose.rightEyeScreen).forEach { (side, eye) ->
        rotate(degrees = rollDeg, pivot = eye) {
            val lw = lensW * (1f - abs(pose.yawRad) * 0.14f * side)
            val lensPath = Path().apply {
                moveTo(eye.x - lw * 0.48f, eye.y - lensH * 0.38f)
                quadraticTo(eye.x, eye.y - lensH * 0.48f, eye.x + lw * 0.48f, eye.y - lensH * 0.38f)
                cubicTo(
                    eye.x + lw * 0.56f, eye.y + lensH * 0.12f,
                    eye.x + lw * 0.25f, eye.y + lensH * 0.62f,
                    eye.x, eye.y + lensH * 0.56f,
                )
                cubicTo(
                    eye.x - lw * 0.25f, eye.y + lensH * 0.62f,
                    eye.x - lw * 0.56f, eye.y + lensH * 0.12f,
                    eye.x - lw * 0.48f, eye.y - lensH * 0.38f,
                )
                close()
            }

            // Sunset reflective horizon gradient inside aviator lens
            drawPath(
                path = lensPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F172A).copy(alpha = 0.90f * alpha),
                        secondary.copy(alpha = 0.65f * alpha),
                        primary.copy(alpha = 0.72f * alpha),
                    ),
                    startY = eye.y - lensH * 0.45f + horizonShift,
                    endY = eye.y + lensH * 0.55f + horizonShift,
                ),
            )

            // Crisp diagonal sheen
            val sheenX = eye.x + (-pose.yawRad * lw * 0.35f) + sin(timeSec * 1.2f) * lw * 0.08f
            drawLine(
                color = Color.White.copy(alpha = (if (blinked) 0.85f else 0.38f) * alpha),
                start = Offset(sheenX - lw * 0.14f, eye.y - lensH * 0.30f),
                end = Offset(sheenX + lw * 0.06f, eye.y + lensH * 0.28f),
                strokeWidth = lw * 0.13f,
                cap = StrokeCap.Round,
            )

            // Blink star glint!
            if (blinked) {
                drawSparkleStar(
                    center = Offset(eye.x + side * lw * 0.24f, eye.y - lensH * 0.22f),
                    radius = lw * 0.22f,
                    color = Color.White,
                )
            }

            // Sculpted gold rim
            drawPath(
                path = lensPath,
                brush = Brush.linearGradient(listOf(Color(0xFFFFF7D6), primary, Color(0xFF92400E))),
                style = Stroke(width = (pose.faceWidth * 0.025f).coerceAtLeast(3.5f), join = StrokeJoin.Round),
            )
        }
    }
}

internal fun DrawScope.drawDragonHornsMask(
    pose: HeadPose3D,
    primary: Color,
    secondary: Color,
    intensity: Float,
    timeSec: Float,
) {
    val alpha = intensity.coerceIn(0.25f, 1f)

    // Molten ember brow crack glow
    if (pose.mouthOpenRatio > 0.22f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.55f * alpha), primary.copy(alpha = 0.28f * alpha), Color.Transparent),
                center = pose.mouthCenter,
                radius = pose.faceWidth * 0.52f,
            ),
            radius = pose.faceWidth * 0.52f,
            center = pose.mouthCenter,
        )
    }

    // Twisted 3D obsidian & molten-ember curved horns
    fun drawHorn(side: Float) {
        val segments = 8
        val pts = (0..segments).map { i ->
            val t = i / segments.toFloat()
            val x = side * (0.28f + t * 0.28f + sin(t * PI.toFloat()) * 0.10f)
            val y = -0.44f - t * 0.62f + t * t * 0.10f
            val z = 0.10f - t * 0.18f
            pose.project(Vec3(x, y, z))
        }

        // Draw thick obsidian tapered cone segments
        for (i in 0 until segments) {
            val t = i / segments.toFloat()
            val segW = pose.faceWidth * (0.19f * (1f - t * 0.82f)) * pts[i].scale
            drawLine(
                color = Color(0xFF181119).copy(alpha = alpha),
                start = pts[i].offset,
                end = pts[i + 1].offset,
                strokeWidth = segW,
                cap = StrokeCap.Round,
            )
            // Glowing magma ridge ring every segment
            val glow = (0.55f + 0.45f * sin(timeSec * 5f - t * 6f)) * (0.65f + pose.mouthOpenRatio * 0.5f)
            drawCircle(
                color = (if (i > 4) secondary else primary).copy(alpha = (glow * 0.85f).coerceIn(0f, 1f) * alpha),
                radius = (segW * 0.26f).coerceAtLeast(2f),
                center = pts[i].offset,
            )
        }
    }

    if (pose.yawRad >= 0f) {
        drawHorn(-1f); drawHorn(1f)
    } else {
        drawHorn(1f); drawHorn(-1f)
    }

    // Glowing draconic eye iris slits when mouth opens or subtle always
    val eyeGlow = (0.45f + pose.mouthOpenRatio * 0.55f) * alpha
    listOf(pose.leftEyeScreen, pose.rightEyeScreen).forEach { eye ->
        drawCircle(
            brush = Brush.radialGradient(
                listOf(secondary.copy(alpha = eyeGlow), primary.copy(alpha = eyeGlow * 0.6f), Color.Transparent),
                center = eye,
                radius = pose.faceWidth * 0.08f,
            ),
            radius = pose.faceWidth * 0.08f,
            center = eye,
        )
    }

    // Forehead obsidian gem emblem
    val fc = pose.project(Vec3(0f, -0.34f, 0.28f)).offset
    val gr = pose.faceWidth * 0.068f
    val diamond = Path().apply {
        moveTo(fc.x, fc.y - gr * 1.4f)
        lineTo(fc.x + gr * 0.9f, fc.y)
        lineTo(fc.x, fc.y + gr * 1.1f)
        lineTo(fc.x - gr * 0.9f, fc.y)
        close()
    }
    drawPath(diamond, brush = Brush.radialGradient(listOf(secondary, primary, Color(0xFF450A0A)), center = fc, radius = gr * 1.3f))
    drawPath(diamond, color = secondary.copy(alpha = 0.8f * alpha), style = Stroke(width = 2.5f, join = StrokeJoin.Round))
}

internal fun DrawScope.drawFaceMeshHud(
    face: com.example.data.model.FaceTrackingState,
    pose: HeadPose3D,
    primary: Color,
    secondary: Color,
    intensity: Float,
    timeSec: Float,
) {
    val alpha = intensity.coerceIn(0.25f, 1f)

    // Wireframe face contour
    if (face.faceContour.size >= 4) {
        val contourPath = Path().apply {
            moveTo(face.faceContour.first().x, face.faceContour.first().y)
            for (p in face.faceContour.drop(1)) lineTo(p.x, p.y)
            close()
        }
        drawPath(contourPath, color = primary.copy(alpha = 0.72f * alpha), style = Stroke(width = 2.5f))
    }

    // Connect triangulation mesh lines between key ML Kit landmarks
    val keyPts = listOf(
        pose.forehead,
        pose.leftEyeScreen,
        pose.rightEyeScreen,
        pose.noseTip,
        pose.leftCheek,
        pose.rightCheek,
        pose.mouthCenter,
        pose.chin,
    )
    val edges = listOf(
        0 to 1, 0 to 2, 0 to 3,
        1 to 2, 1 to 3, 2 to 3,
        1 to 4, 2 to 5, 3 to 4, 3 to 5,
        3 to 6, 4 to 6, 5 to 6,
        4 to 7, 5 to 7, 6 to 7,
    )
    edges.forEach { (a, b) ->
        drawLine(
            color = primary.copy(alpha = 0.48f * alpha),
            start = keyPts[a],
            end = keyPts[b],
            strokeWidth = 2f,
        )
    }

    // Draw detailed eye/eyebrow/lip contours
    fun strokePoly(pts: List<Offset>, color: Color, closed: Boolean = false) {
        if (pts.size < 2) return
        val p = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (pt in pts.drop(1)) lineTo(pt.x, pt.y)
            if (closed) close()
        }
        drawPath(p, color = color, style = Stroke(width = 2.2f))
    }

    strokePoly(face.leftEyebrowContour, secondary.copy(alpha = 0.85f * alpha))
    strokePoly(face.rightEyebrowContour, secondary.copy(alpha = 0.85f * alpha))
    strokePoly(face.leftEyeContour, Color.White.copy(alpha = 0.8f * alpha), closed = true)
    strokePoly(face.rightEyeContour, Color.White.copy(alpha = 0.8f * alpha), closed = true)
    strokePoly(face.upperLipContour, secondary.copy(alpha = 0.85f * alpha))
    strokePoly(face.lowerLipContour, secondary.copy(alpha = 0.85f * alpha))
    strokePoly(face.noseBridgeContour, primary.copy(alpha = 0.8f * alpha))
    strokePoly(face.noseBottomContour, primary.copy(alpha = 0.8f * alpha))

    // Landmark pulsing nodes
    keyPts.forEachIndexed { idx, pt ->
        val r = 4.5f + 2f * sin(timeSec * 4f + idx)
        drawCircle(secondary.copy(alpha = 0.95f * alpha), radius = r, center = pt)
        drawCircle(Color.White.copy(alpha = alpha), radius = 2f, center = pt)
    }

    // Corner 3D bounding brackets
    val box = face.boundingBox
    if (!box.isEmpty) {
        val len = box.width * 0.14f
        val corners = listOf(
            Offset(box.left, box.top) to Offset(1f, 1f),
            Offset(box.right, box.top) to Offset(-1f, 1f),
            Offset(box.left, box.bottom) to Offset(1f, -1f),
            Offset(box.right, box.bottom) to Offset(-1f, -1f),
        )
        corners.forEach { (c, dir) ->
            drawLine(primary.copy(alpha = 0.9f * alpha), c, Offset(c.x + dir.x * len, c.y), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(primary.copy(alpha = 0.9f * alpha), c, Offset(c.x, c.y + dir.y * len), strokeWidth = 4f, cap = StrokeCap.Round)
        }
    }
}

internal fun DrawScope.drawSparkleStar(center: Offset, radius: Float, color: Color) {
    val p = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(p, color = color)
}

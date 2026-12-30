package com.example.ar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.data.model.FaceTrackingState
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight 3D point in head-local coordinate space:
 * +X = viewer right, +Y = viewer down, +Z = toward camera (out of face).
 */
data class Vec3(val x: Float, val y: Float, val z: Float)

data class ProjectedPoint(val offset: Offset, val z: Float, val scale: Float)

/**
 * Smoothed 3D pose basis computed from ML Kit FaceTrackingState.
 */
data class HeadPose3D(
    val origin: Offset,
    val faceWidth: Float,
    val faceHeight: Float,
    val yawRad: Float,
    val pitchRad: Float,
    val rollRad: Float,
    val leftEyeScreen: Offset,
    val rightEyeScreen: Offset,
    val eyeMid: Offset,
    val eyeDistance: Float,
    val noseTip: Offset,
    val mouthCenter: Offset,
    val forehead: Offset,
    val chin: Offset,
    val leftCheek: Offset,
    val rightCheek: Offset,
    val smilingProb: Float,
    val mouthOpenRatio: Float,
    val leftEyeOpenProb: Float,
    val rightEyeOpenProb: Float,
    val focalLength: Float,
) {
    /**
     * Rotates a head-local 3D point (normalized in units of faceWidth, centered at eyeMid)
     * by pitch (X), yaw (Y), and roll (Z), then applies perspective projection.
     */
    fun project(local: Vec3, anchor: Offset = eyeMid): ProjectedPoint {
        val sx = local.x * faceWidth
        val sy = local.y * faceWidth
        val sz = local.z * faceWidth

        // Pitch around X
        val cp = cos(pitchRad)
        val sp = sin(pitchRad)
        val y1 = sy * cp - sz * sp
        val z1 = sy * sp + sz * cp

        // Yaw around Y
        val cy = cos(yawRad)
        val syaw = sin(yawRad)
        val x2 = sx * cy + z1 * syaw
        val z2 = -sx * syaw + z1 * cy

        // Roll around Z
        val cr = cos(rollRad)
        val sr = sin(rollRad)
        val x3 = x2 * cr - y1 * sr
        val y3 = x2 * sr + y1 * cr

        val perspective = focalLength / (focalLength - z2).coerceAtLeast(focalLength * 0.25f)
        return ProjectedPoint(
            offset = Offset(anchor.x + x3 * perspective, anchor.y + y3 * perspective),
            z = z2,
            scale = perspective,
        )
    }
}

fun buildHeadPose3D(face: FaceTrackingState): HeadPose3D {
    val eyeA = face.leftEye
    val eyeB = face.rightEye
    val screenLeftEye = if (eyeA.x <= eyeB.x) eyeA else eyeB
    val screenRightEye = if (eyeA.x <= eyeB.x) eyeB else eyeA
    val eyeMid = Offset(
        (screenLeftEye.x + screenRightEye.x) * 0.5f,
        (screenLeftEye.y + screenRightEye.y) * 0.5f,
    )
    val dx = screenRightEye.x - screenLeftEye.x
    val dy = screenRightEye.y - screenLeftEye.y
    val eyeDist = hypot(dx, dy).coerceAtLeast(face.width * 0.28f)
    val rollRad = if (eyeDist > 1f) atan2(dy, dx) else Math.toRadians(face.roll.toDouble()).toFloat()

    // Use normalized Euler angles; mirror yaw sign when preview is mirrored
    val rawYawDeg = if (face.isMirrored && !face.isDemo) -face.yaw else face.yaw
    val yawRad = Math.toRadians(rawYawDeg.coerceIn(-65f, 65f).toDouble()).toFloat()
    val pitchRad = Math.toRadians((-face.pitch).coerceIn(-45f, 45f).toDouble()).toFloat()

    val faceW = face.width.coerceAtLeast(eyeDist * 2.25f)
    val faceH = face.height.coerceAtLeast(faceW * 1.25f)

    return HeadPose3D(
        origin = face.center,
        faceWidth = faceW,
        faceHeight = faceH,
        yawRad = yawRad,
        pitchRad = pitchRad,
        rollRad = rollRad,
        leftEyeScreen = screenLeftEye,
        rightEyeScreen = screenRightEye,
        eyeMid = eyeMid,
        eyeDistance = eyeDist,
        noseTip = face.noseTip,
        mouthCenter = face.mouthCenter,
        forehead = face.foreheadCenter,
        chin = face.chin,
        leftCheek = if (face.leftCheek.x <= face.rightCheek.x) face.leftCheek else face.rightCheek,
        rightCheek = if (face.leftCheek.x <= face.rightCheek.x) face.rightCheek else face.leftCheek,
        smilingProb = face.smilingProb.coerceIn(0f, 1f),
        mouthOpenRatio = face.mouthOpenRatio.coerceIn(0f, 1f),
        leftEyeOpenProb = face.leftEyeOpenProb.coerceIn(0f, 1f),
        rightEyeOpenProb = face.rightEyeOpenProb.coerceIn(0f, 1f),
        focalLength = faceW * 2.8f,
    )
}

/**
 * Spring physics & particle system kept alive across frames inside Compose.
 */
class ArPhysicsState {
    // Bunny ear bounce spring
    var earAngleLeft = 0f
    var earVelLeft = 0f
    var earAngleRight = 0f
    var earVelRight = 0f
    private var prevYaw = 0f
    private var prevPitch = 0f
    private var prevRoll = 0f
    private var initialized = false

    // Smoothed pose
    var smoothYaw = 0f
    var smoothPitch = 0f
    var smoothRoll = 0f
    var smoothMouthOpen = 0f
    var smoothSmile = 0f

    // Particles
    data class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var size: Float,
        var life: Float,
        var maxLife: Float,
        var rotation: Float,
        var rotSpeed: Float,
        var color: Color,
        var kind: Int, // 0=sparkle, 1=petal, 2=ember/fire, 3=ring
    )

    val particles = ArrayList<Particle>(96)
    private val rng = Random(42)
    private var spawnAccumulator = 0f

    fun step(dt: Float, pose: HeadPose3D, emitMode: ParticleMode, primary: Color, secondary: Color) {
        val clampedDt = dt.coerceIn(0.001f, 0.05f)
        val alpha = 1f - kotlin.math.exp(-16f * clampedDt)
        smoothYaw += (pose.yawRad - smoothYaw) * alpha
        smoothPitch += (pose.pitchRad - smoothPitch) * alpha
        smoothRoll += (pose.rollRad - smoothRoll) * alpha
        smoothMouthOpen += (pose.mouthOpenRatio - smoothMouthOpen) * alpha
        smoothSmile += (pose.smilingProb - smoothSmile) * alpha

        if (!initialized) {
            prevYaw = pose.yawRad
            prevPitch = pose.pitchRad
            prevRoll = pose.rollRad
            initialized = true
        }

        val dYaw = (pose.yawRad - prevYaw) / clampedDt
        val dPitch = (pose.pitchRad - prevPitch) / clampedDt
        val dRoll = (pose.rollRad - prevRoll) / clampedDt
        prevYaw = pose.yawRad
        prevPitch = pose.pitchRad
        prevRoll = pose.rollRad

        // Damped harmonic oscillator for plush ears / tassels
        val stiffness = 62f
        val damping = 6.2f
        val impulseL = (-dRoll * 0.25f + dYaw * 0.14f + dPitch * 0.08f).coerceIn(-4f, 4f)
        val impulseR = (-dRoll * 0.25f - dYaw * 0.14f - dPitch * 0.08f).coerceIn(-4f, 4f)

        earVelLeft += (-stiffness * earAngleLeft - damping * earVelLeft + impulseL * 18f) * clampedDt
        earAngleLeft = (earAngleLeft + earVelLeft * clampedDt).coerceIn(-0.48f, 0.48f)

        earVelRight += (-stiffness * earAngleRight - damping * earVelRight + impulseR * 18f) * clampedDt
        earAngleRight = (earAngleRight + earVelRight * clampedDt).coerceIn(-0.48f, 0.48f)

        // Update existing particles
        var i = particles.size - 1
        while (i >= 0) {
            val p = particles[i]
            p.life += clampedDt
            if (p.life >= p.maxLife) {
                particles.removeAt(i)
            } else {
                p.x += p.vx * clampedDt
                p.y += p.vy * clampedDt
                p.rotation += p.rotSpeed * clampedDt
                if (p.kind == 1) {
                    p.vx += sin(p.life * 4f + p.rotation) * 28f * clampedDt
                } else if (p.kind == 2) {
                    p.vy -= 110f * clampedDt
                    p.vx *= 0.985f
                }
            }
            i--
        }

        // Spawn ambient / expression-triggered particles
        spawnAccumulator += clampedDt
        val rate = when (emitMode) {
            ParticleMode.NONE -> 999f
            ParticleMode.SAKURA -> if (pose.smilingProb > 0.45f) 0.045f else 0.16f
            ParticleMode.FIRE_BREATH -> if (pose.mouthOpenRatio > 0.28f) 0.018f else 0.13f
            ParticleMode.SPARKLE -> if (pose.leftEyeOpenProb < 0.35f || pose.rightEyeOpenProb < 0.35f || pose.smilingProb > 0.5f) 0.05f else 0.18f
            ParticleMode.CYBER_PULSE -> if (pose.mouthOpenRatio > 0.28f) 0.06f else 0.24f
        }
        if (spawnAccumulator >= rate && particles.size < 88) {
            spawnAccumulator = 0f
            spawnParticle(pose, emitMode, primary, secondary)
        }
    }

    private fun spawnParticle(pose: HeadPose3D, mode: ParticleMode, primary: Color, secondary: Color) {
        val fw = pose.faceWidth
        when (mode) {
            ParticleMode.SAKURA -> {
                val spreadX = (rng.nextFloat() - 0.5f) * fw * 1.6f
                particles.add(
                    Particle(
                        x = pose.eyeMid.x + spreadX,
                        y = pose.forehead.y - fw * 0.35f,
                        vx = (rng.nextFloat() - 0.3f) * fw * 0.25f,
                        vy = fw * (0.28f + rng.nextFloat() * 0.25f),
                        size = fw * (0.045f + rng.nextFloat() * 0.035f),
                        life = 0f,
                        maxLife = 2.0f + rng.nextFloat() * 1.1f,
                        rotation = rng.nextFloat() * 360f,
                        rotSpeed = (rng.nextFloat() - 0.5f) * 180f,
                        color = if (rng.nextBoolean()) primary.copy(alpha = 0.9f) else Color(0xFFFFD1DC),
                        kind = 1,
                    )
                )
            }
            ParticleMode.FIRE_BREATH -> {
                val isBreathing = pose.mouthOpenRatio > 0.28f
                val origin = if (isBreathing) pose.mouthCenter else pose.forehead
                val vx = (rng.nextFloat() - 0.5f) * fw * (if (isBreathing) 0.55f else 0.8f)
                val vy = if (isBreathing) fw * (0.35f + rng.nextFloat() * 0.3f) else -fw * (0.25f + rng.nextFloat() * 0.22f)
                particles.add(
                    Particle(
                        x = origin.x + (rng.nextFloat() - 0.5f) * fw * (if (isBreathing) 0.18f else 0.7f),
                        y = origin.y - (if (isBreathing) 0f else fw * 0.25f),
                        vx = vx,
                        vy = vy,
                        size = fw * (if (isBreathing) 0.075f + rng.nextFloat() * 0.06f else 0.025f + rng.nextFloat() * 0.02f),
                        life = 0f,
                        maxLife = if (isBreathing) 0.65f + rng.nextFloat() * 0.35f else 1.2f + rng.nextFloat() * 0.6f,
                        rotation = rng.nextFloat() * 360f,
                        rotSpeed = (rng.nextFloat() - 0.5f) * 120f,
                        color = if (rng.nextFloat() > 0.38f) primary else secondary,
                        kind = 2,
                    )
                )
            }
            ParticleMode.SPARKLE -> {
                val angle = rng.nextFloat() * (2f * PI.toFloat())
                val radius = fw * (0.48f + rng.nextFloat() * 0.42f)
                particles.add(
                    Particle(
                        x = pose.eyeMid.x + cos(angle) * radius,
                        y = pose.eyeMid.y - fw * 0.15f + sin(angle) * radius * 0.7f,
                        vx = cos(angle) * fw * 0.06f,
                        vy = -fw * 0.1f,
                        size = fw * (0.032f + rng.nextFloat() * 0.03f),
                        life = 0f,
                        maxLife = 0.85f + rng.nextFloat() * 0.55f,
                        rotation = rng.nextFloat() * 90f,
                        rotSpeed = 60f,
                        color = if (rng.nextBoolean()) primary else Color.White,
                        kind = 0,
                    )
                )
            }
            ParticleMode.CYBER_PULSE -> {
                if (pose.mouthOpenRatio > 0.28f) {
                    particles.add(
                        Particle(
                            x = pose.mouthCenter.x,
                            y = pose.mouthCenter.y,
                            vx = 0f,
                            vy = 0f,
                            size = fw * 0.18f,
                            life = 0f,
                            maxLife = 0.75f,
                            rotation = 0f,
                            rotSpeed = 0f,
                            color = primary,
                            kind = 3,
                        )
                    )
                } else {
                    particles.add(
                        Particle(
                            x = pose.eyeMid.x + (rng.nextFloat() - 0.5f) * fw * 1.15f,
                            y = pose.eyeMid.y + (rng.nextFloat() - 0.5f) * fw * 0.45f,
                            vx = (rng.nextFloat() - 0.5f) * fw * 0.12f,
                            vy = -fw * 0.12f,
                            size = fw * 0.022f,
                            life = 0f,
                            maxLife = 1.0f,
                            rotation = 0f,
                            rotSpeed = 0f,
                            color = if (rng.nextBoolean()) primary else secondary,
                            kind = 0,
                        )
                    )
                }
            }
            ParticleMode.NONE -> Unit
        }
    }
}

enum class ParticleMode { NONE, SAKURA, FIRE_BREATH, SPARKLE, CYBER_PULSE }

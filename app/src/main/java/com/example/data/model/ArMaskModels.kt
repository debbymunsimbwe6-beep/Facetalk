package com.example.data.model

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color

enum class ArMaskId(
    val displayName: String,
    val tag: String,
    val triggerHint: String,
    val defaultAccent: Color,
    val secondaryAccent: Color,
    val is3DMask: Boolean = true,
) {
    NONE(
        displayName = "Original",
        tag = "Clean",
        triggerHint = "Natural studio lens",
        defaultAccent = Color(0xFF94A3B8),
        secondaryAccent = Color(0xFF475569),
        is3DMask = false,
    ),
    CYBER_VISOR(
        displayName = "Holo Visor",
        tag = "3D Sci-Fi",
        triggerHint = "Open mouth to pulse",
        defaultAccent = Color(0xFF22D3EE),
        secondaryAccent = Color(0xFFD946EF),
    ),
    KITSUNE_FOX(
        displayName = "Kitsune",
        tag = "3D Spirit",
        triggerHint = "Smile for sakura petals",
        defaultAccent = Color(0xFFFF5E62),
        secondaryAccent = Color(0xFFF8FAFC),
    ),
    ROYAL_CROWN(
        displayName = "Sovereign",
        tag = "3D Gold",
        triggerHint = "Tilt to glint jewels",
        defaultAccent = Color(0xFFFBBF24),
        secondaryAccent = Color(0xFFF43F5E),
    ),
    NEON_BUNNY(
        displayName = "Plush Ears",
        tag = "3D Spring",
        triggerHint = "Nod to bounce ears",
        defaultAccent = Color(0xFFF472B6),
        secondaryAccent = Color(0xFFFEF0F6),
    ),
    ASTRO_HELMET(
        displayName = "Astro Dome",
        tag = "3D Space",
        triggerHint = "Turn head for 3D orbit",
        defaultAccent = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFFA78BFA),
    ),
    GOLDEN_SUNNIES(
        displayName = "Aviators",
        tag = "3D Shades",
        triggerHint = "Blink for lens glint",
        defaultAccent = Color(0xFFF59E0B),
        secondaryAccent = Color(0xFFEC4899),
    ),
    DRAGON_HORNS(
        displayName = "Ember Horns",
        tag = "3D Flame",
        triggerHint = "Open mouth for fire",
        defaultAccent = Color(0xFFFF6B35),
        secondaryAccent = Color(0xFFFDE047),
    ),
    FACE_MESH(
        displayName = "AR Mesh",
        tag = "3D HUD",
        triggerHint = "Live ML Kit landmarks",
        defaultAccent = Color(0xFF34D399),
        secondaryAccent = Color(0xFF22D3EE),
    ),
}

data class ArTintOption(
    val id: String,
    val label: String,
    val primary: Color,
    val secondary: Color,
)

val ArTintOptions = listOf(
    ArTintOption("default", "Auto", Color(0xFF22D3EE), Color(0xFFFF5E62)),
    ArTintOption("coral", "Coral", Color(0xFFFF5E62), Color(0xFFFFB74D)),
    ArTintOption("cyan", "Cyber", Color(0xFF22D3EE), Color(0xFFA78BFA)),
    ArTintOption("gold", "Gold", Color(0xFFFBBF24), Color(0xFFFB7185)),
    ArTintOption("emerald", "Mint", Color(0xFF34D399), Color(0xFF38BDF8)),
    ArTintOption("violet", "Prism", Color(0xFFC084FC), Color(0xFFF472B6)),
)

data class FaceTrackingState(
    val detected: Boolean = false,
    val isDemo: Boolean = false,
    val isMirrored: Boolean = true,
    val boundingBox: Rect = Rect.Zero,
    val center: Offset = Offset.Zero,
    val width: Float = 0f,
    val height: Float = 0f,
    val pitch: Float = 0f, // X: nod up (+) / down (-)
    val yaw: Float = 0f,   // Y: turn head left/right
    val roll: Float = 0f,  // Z: tilt head
    val leftEye: Offset = Offset.Zero,
    val rightEye: Offset = Offset.Zero,
    val noseBridgeTop: Offset = Offset.Zero,
    val noseTip: Offset = Offset.Zero,
    val mouthLeft: Offset = Offset.Zero,
    val mouthRight: Offset = Offset.Zero,
    val mouthCenter: Offset = Offset.Zero,
    val leftCheek: Offset = Offset.Zero,
    val rightCheek: Offset = Offset.Zero,
    val leftEar: Offset = Offset.Zero,
    val rightEar: Offset = Offset.Zero,
    val foreheadCenter: Offset = Offset.Zero,
    val chin: Offset = Offset.Zero,
    val leftEyeOpenProb: Float = 1f,
    val rightEyeOpenProb: Float = 1f,
    val smilingProb: Float = 0f,
    val mouthOpenRatio: Float = 0f, // 0..1
    val faceContour: List<Offset> = emptyList(),
    val leftEyeContour: List<Offset> = emptyList(),
    val rightEyeContour: List<Offset> = emptyList(),
    val leftEyebrowContour: List<Offset> = emptyList(),
    val rightEyebrowContour: List<Offset> = emptyList(),
    val upperLipContour: List<Offset> = emptyList(),
    val lowerLipContour: List<Offset> = emptyList(),
    val noseBridgeContour: List<Offset> = emptyList(),
    val noseBottomContour: List<Offset> = emptyList(),
)

data class ReactionEvent(
    val id: Long,
    val emoji: String,
    val startXFraction: Float,
)

data class ChatMessage(
    val id: Long,
    val senderName: String,
    val text: String,
    val isMine: Boolean,
    val timestampMs: Long,
)

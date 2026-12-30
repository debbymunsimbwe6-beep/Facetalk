package com.example.ar

import android.annotation.SuppressLint
import android.graphics.PointF
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.ArMaskId
import com.example.data.model.ArTintOption
import com.example.data.model.FaceTrackingState
import com.example.ui.theme.ObsidianBg
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@SuppressLint("RestrictedApi")
@Composable
fun CameraArViewport(
    selectedMask: ArMaskId,
    selectedTint: ArTintOption,
    intensity: Float,
    isFrontCamera: Boolean,
    useDemoAvatar: Boolean,
    cameraEnabled: Boolean,
    showDebugMesh: Boolean,
    demoAvatarRes: Int = R.drawable.img_avatar_maya_1798614734713,
    modifier: Modifier = Modifier,
    onTrackingUpdated: ((FaceTrackingState) -> Unit)? = null,
) {
    val isInspection = LocalInspectionMode.current
    val physics = remember { ArPhysicsState() }
    var timeSec by remember { mutableFloatStateOf(0f) }
    var trackedFace by remember { mutableStateOf(FaceTrackingState()) }

    val (primary, secondary) = remember(selectedMask, selectedTint) {
        resolveMaskColors(selectedMask, selectedTint)
    }

    // 60fps animation & spring physics ticker
    LaunchedEffect(selectedMask, useDemoAvatar, cameraEnabled) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) lastNanos = nanos
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                timeSec += dt
                if (trackedFace.detected && trackedFace.width > 1f) {
                    val pose = buildHeadPose3D(trackedFace)
                    physics.step(dt, pose, particleModeFor(selectedMask), primary, secondary)
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.background(ObsidianBg)) {
        val density = LocalDensity.current
        val viewWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val viewHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        if (!cameraEnabled) {
            // Camera turned off placeholder backdrop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF1D2640), ObsidianBg),
                        )
                    )
            )
            return@BoxWithConstraints
        }

        if (useDemoAvatar || isInspection) {
            // Demo Studio Avatar with smooth animated head pose driving the SAME 3D AR mask engine!
            val demoYaw = sin(timeSec * 0.75f) * 14f
            val demoPitch = sin(timeSec * 0.55f + 1.1f) * 6f
            val demoRoll = sin(timeSec * 0.45f) * 5.5f
            val demoBlinkCycle = timeSec % 4.2f
            val demoEyeOpen = if (demoBlinkCycle in 3.85f..4.02f) 0.12f else 1f
            val demoSmile = (0.45f + 0.45f * sin(timeSec * 0.9f)).coerceIn(0f, 1f)
            val demoMouthOpen = ((sin(timeSec * 1.35f) - 0.55f) * 1.9f).coerceIn(0f, 0.75f)

            val cx = viewWidthPx * 0.5f + sin(timeSec * 0.75f) * (viewWidthPx * 0.025f)
            val cy = viewHeightPx * 0.43f + sin(timeSec * 0.55f) * (viewHeightPx * 0.012f)
            val fw = minOf(viewWidthPx, viewHeightPx) * 0.44f
            val fh = fw * 1.28f

            val demoFace = remember(viewWidthPx, viewHeightPx, (timeSec * 60f).toInt()) {
                buildDemoFaceState(
                    cx = cx,
                    cy = cy,
                    fw = fw,
                    fh = fh,
                    yaw = demoYaw,
                    pitch = demoPitch,
                    roll = demoRoll,
                    eyeOpen = demoEyeOpen,
                    smile = demoSmile,
                    mouthOpen = demoMouthOpen,
                )
            }

            LaunchedEffect(demoFace) {
                trackedFace = demoFace
                onTrackingUpdated?.invoke(demoFace)
            }

            Image(
                painter = painterResource(demoAvatarRes),
                contentDescription = "Studio avatar preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 0.44f)
                        rotationZ = demoRoll * 0.35f
                        translationX = sin(timeSec * 0.75f) * 10f
                        translationY = sin(timeSec * 0.55f) * 5f
                        scaleX = 1.06f
                        scaleY = 1.06f
                    },
            )
        } else {
            // Real CameraX + ML Kit Face Detection Pipeline
            val context = LocalContext.current
            val lifecycleOwner = LocalLifecycleOwner.current
            val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

            val faceDetector = remember {
                val options = FaceDetectorOptions.Builder()
                    .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                    .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                    .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
                    .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                    .setMinFaceSize(0.15f)
                    .enableTracking()
                    .build()
                FaceDetection.getClient(options)
            }

            val cameraController = remember(context) {
                LifecycleCameraController(context).apply {
                    cameraSelector = if (isFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    imageAnalysisBackpressureStrategy = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                }
            }

            // Switch camera selector live when user flips camera
            LaunchedEffect(isFrontCamera) {
                val selector = if (isFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                if (cameraController.hasCamera(selector)) {
                    cameraController.cameraSelector = selector
                }
            }

            DisposableEffect(lifecycleOwner, cameraController, faceDetector, isFrontCamera) {
                val analyzer = MlKitAnalyzer(
                    listOf(faceDetector),
                    ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED,
                    mainExecutor,
                ) { result ->
                    val err = result.getThrowable(faceDetector)
                    if (err != null) {
                        Log.w("CameraArViewport", "ML Kit face detection error", err)
                        return@MlKitAnalyzer
                    }
                    val faces = result.getValue(faceDetector).orEmpty()
                    val primaryFace = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                    val mapped = if (primaryFace != null) {
                        mapMlKitFaceToState(primaryFace, isMirrored = isFrontCamera)
                    } else {
                        FaceTrackingState(detected = false, isMirrored = isFrontCamera)
                    }
                    trackedFace = mapped
                    onTrackingUpdated?.invoke(mapped)
                }

                cameraController.setImageAnalysisAnalyzer(mainExecutor, analyzer)
                try {
                    cameraController.bindToLifecycle(lifecycleOwner)
                } catch (e: Exception) {
                    Log.w("CameraArViewport", "Camera bind failed", e)
                }

                onDispose {
                    cameraController.clearImageAnalysisAnalyzer()
                    cameraController.unbind()
                }
            }

            DisposableEffect(faceDetector) {
                onDispose {
                    faceDetector.close()
                }
            }

            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        controller = cameraController
                    }
                },
                update = { previewView ->
                    if (previewView.controller !== cameraController) {
                        previewView.controller = cameraController
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Hardware-accelerated 3D AR face mask overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle cinema vignette for richer AR depth
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f)),
                    radius = maxOf(size.width, size.height) * 0.72f,
                )
            )
            // Read timeSec to trigger 60fps redraw
            val frameTime = timeSec
            renderArFaceMask(
                face = trackedFace,
                mask = selectedMask,
                tint = selectedTint,
                intensity = intensity,
                timeSec = frameTime,
                physics = physics,
                showDebugMesh = showDebugMesh,
            )
        }
    }
}

private fun PointF.toOffset() = Offset(x, y)

private fun mapMlKitFaceToState(face: Face, isMirrored: Boolean): FaceTrackingState {
    val box = face.boundingBox
    val rect = Rect(box.left.toFloat(), box.top.toFloat(), box.right.toFloat(), box.bottom.toFloat())
    val cx = rect.center.x
    val cy = rect.center.y
    val fw = rect.width.coerceAtLeast(1f)
    val fh = rect.height.coerceAtLeast(1f)

    val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position?.toOffset()
        ?: Offset(cx - fw * 0.2f, cy - fh * 0.1f)
    val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position?.toOffset()
        ?: Offset(cx + fw * 0.2f, cy - fh * 0.1f)
    val noseTip = face.getLandmark(FaceLandmark.NOSE_BASE)?.position?.toOffset()
        ?: Offset(cx, cy + fh * 0.08f)
    val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position?.toOffset()
        ?: Offset(cx - fw * 0.18f, cy + fh * 0.26f)
    val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position?.toOffset()
        ?: Offset(cx + fw * 0.18f, cy + fh * 0.26f)
    val mouthBottom = face.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position?.toOffset()
        ?: Offset(cx, cy + fh * 0.31f)
    val leftCheek = face.getLandmark(FaceLandmark.LEFT_CHEEK)?.position?.toOffset()
        ?: Offset(cx - fw * 0.28f, cy + fh * 0.1f)
    val rightCheek = face.getLandmark(FaceLandmark.RIGHT_CHEEK)?.position?.toOffset()
        ?: Offset(cx + fw * 0.28f, cy + fh * 0.1f)
    val leftEar = face.getLandmark(FaceLandmark.LEFT_EAR)?.position?.toOffset()
        ?: Offset(rect.left, cy)
    val rightEar = face.getLandmark(FaceLandmark.RIGHT_EAR)?.position?.toOffset()
        ?: Offset(rect.right, cy)

    val upperLipBot = face.getContour(FaceContour.UPPER_LIP_BOTTOM)?.points.orEmpty().map { it.toOffset() }
    val lowerLipTop = face.getContour(FaceContour.LOWER_LIP_TOP)?.points.orEmpty().map { it.toOffset() }
    val mouthGap = if (upperLipBot.isNotEmpty() && lowerLipTop.isNotEmpty()) {
        val uMid = upperLipBot[upperLipBot.size / 2]
        val lMid = lowerLipTop[lowerLipTop.size / 2]
        hypot(lMid.x - uMid.x, lMid.y - uMid.y)
    } else {
        0f
    }
    val mouthOpenRatio = ((mouthGap / fh) * 6.5f).coerceIn(0f, 1f)

    val mouthCenter = Offset(
        (mouthLeft.x + mouthRight.x) * 0.5f,
        (mouthLeft.y + mouthRight.y + mouthBottom.y) / 3f,
    )

    val noseBridgeContour = face.getContour(FaceContour.NOSE_BRIDGE)?.points.orEmpty().map { it.toOffset() }
    val noseBridgeTop = noseBridgeContour.firstOrNull() ?: Offset((leftEye.x + rightEye.x) * 0.5f, (leftEye.y + rightEye.y) * 0.5f)
    val foreheadCenter = Offset(cx, rect.top + fh * 0.08f)
    val chin = Offset(cx, rect.bottom)

    return FaceTrackingState(
        detected = true,
        isDemo = false,
        isMirrored = isMirrored,
        boundingBox = rect,
        center = Offset(cx, cy),
        width = fw,
        height = fh,
        pitch = face.headEulerAngleX,
        yaw = face.headEulerAngleY,
        roll = face.headEulerAngleZ,
        leftEye = leftEye,
        rightEye = rightEye,
        noseBridgeTop = noseBridgeTop,
        noseTip = noseTip,
        mouthLeft = mouthLeft,
        mouthRight = mouthRight,
        mouthCenter = mouthCenter,
        leftCheek = leftCheek,
        rightCheek = rightCheek,
        leftEar = leftEar,
        rightEar = rightEar,
        foreheadCenter = foreheadCenter,
        chin = chin,
        leftEyeOpenProb = face.leftEyeOpenProbability ?: 1f,
        rightEyeOpenProb = face.rightEyeOpenProbability ?: 1f,
        smilingProb = face.smilingProbability ?: 0f,
        mouthOpenRatio = mouthOpenRatio,
        faceContour = face.getContour(FaceContour.FACE)?.points.orEmpty().map { it.toOffset() },
        leftEyeContour = face.getContour(FaceContour.LEFT_EYE)?.points.orEmpty().map { it.toOffset() },
        rightEyeContour = face.getContour(FaceContour.RIGHT_EYE)?.points.orEmpty().map { it.toOffset() },
        leftEyebrowContour = face.getContour(FaceContour.LEFT_EYEBROW_TOP)?.points.orEmpty().map { it.toOffset() },
        rightEyebrowContour = face.getContour(FaceContour.RIGHT_EYEBROW_TOP)?.points.orEmpty().map { it.toOffset() },
        upperLipContour = face.getContour(FaceContour.UPPER_LIP_TOP)?.points.orEmpty().map { it.toOffset() },
        lowerLipContour = face.getContour(FaceContour.LOWER_LIP_BOTTOM)?.points.orEmpty().map { it.toOffset() },
        noseBridgeContour = noseBridgeContour,
        noseBottomContour = face.getContour(FaceContour.NOSE_BOTTOM)?.points.orEmpty().map { it.toOffset() },
    )
}

private fun buildDemoFaceState(
    cx: Float,
    cy: Float,
    fw: Float,
    fh: Float,
    yaw: Float,
    pitch: Float,
    roll: Float,
    eyeOpen: Float,
    smile: Float,
    mouthOpen: Float,
): FaceTrackingState {
    val rad = Math.toRadians(roll.toDouble()).toFloat()
    val cr = cos(rad)
    val sr = sin(rad)
    val yawOff = (yaw / 45f) * fw * 0.14f
    val pitchOff = -(pitch / 35f) * fh * 0.08f

    fun pt(lx: Float, ly: Float): Offset {
        val x = lx * fw + yawOff
        val y = ly * fh + pitchOff
        return Offset(cx + x * cr - y * sr, cy + x * sr + y * cr)
    }

    val ovalContour = (0 until 20).map { i ->
        val a = (i / 20.0) * Math.PI * 2.0
        pt(cos(a).toFloat() * 0.46f, sin(a).toFloat() * 0.48f)
    }

    val rect = Rect(cx - fw * 0.5f, cy - fh * 0.5f, cx + fw * 0.5f, cy + fh * 0.5f)
    return FaceTrackingState(
        detected = true,
        isDemo = true,
        isMirrored = false,
        boundingBox = rect,
        center = Offset(cx, cy),
        width = fw,
        height = fh,
        pitch = pitch,
        yaw = yaw,
        roll = roll,
        leftEye = pt(-0.19f, -0.07f),
        rightEye = pt(0.19f, -0.07f),
        noseBridgeTop = pt(0f, -0.08f),
        noseTip = pt(0f, 0.09f),
        mouthLeft = pt(-0.18f, 0.25f),
        mouthRight = pt(0.18f, 0.25f),
        mouthCenter = pt(0f, 0.26f),
        leftCheek = pt(-0.29f, 0.10f),
        rightCheek = pt(0.29f, 0.10f),
        leftEar = pt(-0.48f, -0.02f),
        rightEar = pt(0.48f, -0.02f),
        foreheadCenter = pt(0f, -0.44f),
        chin = pt(0f, 0.47f),
        leftEyeOpenProb = eyeOpen,
        rightEyeOpenProb = eyeOpen,
        smilingProb = smile,
        mouthOpenRatio = mouthOpen,
        faceContour = ovalContour,
        leftEyeContour = listOf(pt(-0.26f, -0.07f), pt(-0.19f, -0.11f), pt(-0.12f, -0.07f), pt(-0.19f, -0.04f)),
        rightEyeContour = listOf(pt(0.12f, -0.07f), pt(0.19f, -0.11f), pt(0.26f, -0.07f), pt(0.19f, -0.04f)),
        leftEyebrowContour = listOf(pt(-0.28f, -0.16f), pt(-0.19f, -0.19f), pt(-0.10f, -0.16f)),
        rightEyebrowContour = listOf(pt(0.10f, -0.16f), pt(0.19f, -0.19f), pt(0.28f, -0.16f)),
        upperLipContour = listOf(pt(-0.17f, 0.24f), pt(0f, 0.22f), pt(0.17f, 0.24f)),
        lowerLipContour = listOf(pt(-0.15f, 0.27f), pt(0f, 0.30f + mouthOpen * 0.05f), pt(0.15f, 0.27f)),
        noseBridgeContour = listOf(pt(0f, -0.08f), pt(0f, 0.07f)),
        noseBottomContour = listOf(pt(-0.08f, 0.11f), pt(0f, 0.13f), pt(0.08f, 0.11f)),
    )
}

package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ar.CameraArViewport
import com.example.data.local.ContactEntity
import com.example.data.local.MaskPresetEntity
import com.example.data.model.ArMaskId
import com.example.data.model.ArTintOption
import com.example.data.model.FaceTrackingState
import com.example.ui.components.ArMaskCarousel
import com.example.ui.components.ArMaskCustomizationBar
import com.example.ui.components.CameraPermissionCard
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.StudioGold
import kotlin.math.roundToInt

@Composable
fun StudioScreen(
    selectedMask: ArMaskId,
    selectedTint: ArTintOption,
    intensity: Float,
    presets: List<MaskPresetEntity>,
    isFrontCamera: Boolean,
    useDemoAvatar: Boolean,
    showDebugMesh: Boolean,
    trackingState: FaceTrackingState,
    snapshotBanner: String?,
    contacts: List<ContactEntity>,
    onSelectMask: (ArMaskId) -> Unit,
    onSelectTint: (ArTintOption) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onToggleFavoriteMask: (ArMaskId) -> Unit,
    onFlipCamera: () -> Unit,
    onSetDemoAvatar: (Boolean) -> Unit,
    onToggleDebugMesh: () -> Unit,
    onTrackingUpdated: (FaceTrackingState) -> Unit,
    onSnapshot: () -> Unit,
    onStartCallWithMask: (ContactEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showCustomize by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.CAMERA] == true
        hasCameraPermission = granted
        if (granted) onSetDemoAvatar(false)
    }

    val effectiveDemo = useDemoAvatar || !hasCameraPermission

    Box(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        if (hasCameraPermission || useDemoAvatar) {
            CameraArViewport(
                selectedMask = selectedMask,
                selectedTint = selectedTint,
                intensity = intensity,
                isFrontCamera = isFrontCamera,
                useDemoAvatar = effectiveDemo,
                cameraEnabled = true,
                showDebugMesh = showDebugMesh,
                onTrackingUpdated = onTrackingUpdated,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // Subtle backdrop behind permission card
            CameraArViewport(
                selectedMask = selectedMask,
                selectedTint = selectedTint,
                intensity = intensity,
                isFrontCamera = true,
                useDemoAvatar = true,
                cameraEnabled = true,
                showDebugMesh = false,
                onTrackingUpdated = onTrackingUpdated,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = 0.65f))
            )
        }

        // Top HUD Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Status Pill (Live Camera vs Demo Preview)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = GlassSurface,
                    modifier = Modifier
                        .border(1.dp, SlateBorder, RoundedCornerShape(50))
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            if (hasCameraPermission) {
                                onSetDemoAvatar(!useDemoAvatar)
                            } else {
                                permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                            }
                        }
                        .testTag("studio_mode_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        effectiveDemo -> StudioGold
                                        trackingState.detected -> EmeraldOnline
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                effectiveDemo -> stringResource(R.string.status_demo_preview)
                                trackingState.detected -> stringResource(R.string.tracking_face_found)
                                else -> stringResource(R.string.tracking_searching)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    }
                }

                // Right studio controls
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (showDebugMesh) MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f) else GlassSurface,
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, if (showDebugMesh) MaterialTheme.colorScheme.secondary else SlateBorder, CircleShape),
                    ) {
                        IconButton(
                            onClick = onToggleDebugMesh,
                            modifier = Modifier.testTag("studio_mesh_toggle"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridOn,
                                contentDescription = "Toggle 3D face tracking mesh",
                                tint = if (showDebugMesh) MaterialTheme.colorScheme.secondary else Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = GlassSurface,
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, SlateBorder, CircleShape),
                    ) {
                        IconButton(
                            onClick = {
                                if (hasCameraPermission && !useDemoAvatar) {
                                    onFlipCamera()
                                } else {
                                    onSetDemoAvatar(!useDemoAvatar)
                                }
                            },
                            modifier = Modifier.testTag("studio_flip_camera"),
                        ) {
                            Icon(
                                imageVector = if (hasCameraPermission && !useDemoAvatar) Icons.Filled.Cameraswitch else Icons.Filled.Face,
                                contentDescription = "Switch camera or preview mode",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Live Telemetry readout when mesh HUD is active
            AnimatedVisibility(visible = showDebugMesh && trackingState.detected) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GlassSurface,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                ) {
                    Text(
                        text = "YAW ${trackingState.yaw.roundToInt()}° · PITCH ${trackingState.pitch.roundToInt()}° · ROLL ${trackingState.roll.roundToInt()}° · SMILE ${(trackingState.smilingProb * 100).roundToInt()}% · MOUTH ${(trackingState.mouthOpenRatio * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Snapshot confirmation toast
        AnimatedVisibility(
            visible = snapshotBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 120.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
            ) {
                Text(
                    text = snapshotBanner.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }

        // First-launch Camera Permission Overlay (only if not yet granted AND user hasn't picked Demo Preview)
        if (!hasCameraPermission && !useDemoAvatar) {
            CameraPermissionCard(
                onGrantCamera = {
                    permissionLauncher.launch(
                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                    )
                },
                onUseDemoAvatar = { onSetDemoAvatar(true) },
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
            )
        } else {
            // Bottom AR Mask Dock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                ObsidianBg.copy(alpha = 0.85f),
                                ObsidianBg.copy(alpha = 0.96f),
                            )
                        )
                    )
                    .padding(top = 24.dp, bottom = 12.dp),
            ) {
                // Active Mask hint + Customize toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedMask.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = selectedMask.triggerHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = selectedMask.defaultAccent,
                        )
                    }
                    IconButton(
                        onClick = { showCustomize = !showCustomize },
                        modifier = Modifier.testTag("studio_customize_toggle"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Customize mask tint and intensity",
                            tint = if (showCustomize) selectedMask.defaultAccent else Color.White,
                        )
                    }
                }

                AnimatedVisibility(visible = showCustomize) {
                    ArMaskCustomizationBar(
                        selectedMask = selectedMask,
                        selectedTint = selectedTint,
                        intensity = intensity,
                        onSelectTint = onSelectTint,
                        onIntensityChange = onIntensityChange,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                    )
                }

                Spacer(Modifier.height(8.dp))

                ArMaskCarousel(
                    selectedMask = selectedMask,
                    presets = presets,
                    onSelectMask = onSelectMask,
                    onToggleFavorite = onToggleFavoriteMask,
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = GlassSurface,
                        modifier = Modifier
                            .size(52.dp)
                            .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                    ) {
                        IconButton(
                            onClick = onSnapshot,
                            modifier = Modifier.testTag("studio_snapshot_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Capture AR snapshot",
                                tint = Color.White,
                            )
                        }
                    }

                    val defaultFriend = contacts.firstOrNull { it.isOnline } ?: contacts.firstOrNull()
                    Button(
                        onClick = { defaultFriend?.let(onStartCallWithMask) },
                        enabled = defaultFriend != null,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("studio_call_with_mask_button"),
                    ) {
                        Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (defaultFriend != null) {
                                "Call ${defaultFriend.name.substringBefore(" ")} with Mask"
                            } else {
                                stringResource(R.string.action_start_call)
                            }
                        )
                    }
                }
            }
        }
    }
}

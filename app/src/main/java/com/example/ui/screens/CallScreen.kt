package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.ar.CameraArViewport
import com.example.data.local.MaskPresetEntity
import com.example.data.model.ArMaskId
import com.example.data.model.ArTintOption
import com.example.data.model.ReactionEvent
import com.example.ui.components.ArMaskCarousel
import com.example.ui.components.ArMaskCustomizationBar
import com.example.ui.components.AudioWaveIndicator
import com.example.ui.components.AvatarImage
import com.example.ui.components.FloatingReactionsOverlay
import com.example.ui.components.avatarResForKey
import com.example.ui.components.formatCallDuration
import com.example.ui.state.CallSessionState
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallScreen(
    session: CallSessionState,
    selectedMask: ArMaskId,
    selectedTint: ArTintOption,
    intensity: Float,
    presets: List<MaskPresetEntity>,
    isFrontCamera: Boolean,
    useDemoAvatar: Boolean,
    reactions: List<ReactionEvent>,
    onSelectMask: (ArMaskId) -> Unit,
    onSelectTint: (ArTintOption) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onToggleFavoriteMask: (ArMaskId) -> Unit,
    onFlipCamera: () -> Unit,
    onTriggerReaction: (String) -> Unit,
    onToggleMute: () -> Unit,
    onToggleVideo: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onTogglePipSwap: () -> Unit,
    onToggleMaskDrawer: () -> Unit,
    onSetChatVisible: (Boolean) -> Unit,
    onSendChat: (String) -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onEndCall() }

    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    val contact = session.contact
    val effectiveDemo = useDemoAvatar || !hasCameraPermission

    Box(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        // Primary full-bleed stream (remote friend or swapped self AR camera!)
        if (session.isPipSwapped) {
            CameraArViewport(
                selectedMask = selectedMask,
                selectedTint = selectedTint,
                intensity = intensity,
                isFrontCamera = isFrontCamera,
                useDemoAvatar = effectiveDemo,
                cameraEnabled = session.isVideoEnabled,
                showDebugMesh = false,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            RemoteParticipantCanvas(
                contactName = contact?.name ?: "FaceTalk",
                avatarKey = contact?.avatarKey ?: "maya",
                isConnected = session.isConnected,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Top call header
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = GlassSurface,
                modifier = Modifier.border(1.dp, SlateBorder, RoundedCornerShape(20.dp)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    AvatarImage(
                        avatarKey = contact?.avatarKey ?: "maya",
                        name = contact?.name ?: "Friend",
                        size = 36.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = contact?.name ?: "FaceTalk Call",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (session.isConnected) EmeraldOnline else MaterialTheme.colorScheme.tertiary)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (session.isConnected) {
                                    "${formatCallDuration(session.elapsedSeconds)} · ${stringResource(R.string.call_connected)}"
                                } else {
                                    stringResource(R.string.call_connecting)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    AudioWaveIndicator(
                        color = MaterialTheme.colorScheme.secondary,
                        isActive = session.isConnected && !session.isMuted,
                    )
                }
            }

            // Draggable-style PiP preview showing the OTHER feed (tap to swap!)
            Box(
                modifier = Modifier
                    .width(110.dp)
                    .height(152.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        width = 2.dp,
                        color = if (!session.isPipSwapped) selectedMask.defaultAccent else SlateBorder,
                        shape = RoundedCornerShape(20.dp),
                    )
                    .clickable(onClick = onTogglePipSwap)
                    .testTag("call_pip_preview"),
            ) {
                if (session.isPipSwapped) {
                    RemoteParticipantCanvas(
                        contactName = contact?.name ?: "Friend",
                        avatarKey = contact?.avatarKey ?: "maya",
                        isConnected = session.isConnected,
                        compact = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    CameraArViewport(
                        selectedMask = selectedMask,
                        selectedTint = selectedTint,
                        intensity = intensity,
                        isFrontCamera = isFrontCamera,
                        useDemoAvatar = effectiveDemo,
                        cameraEnabled = session.isVideoEnabled,
                        showDebugMesh = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Small swap badge
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(26.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = "Swap video view",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                if (!hasCameraPermission && !useDemoAvatar && !session.isPipSwapped) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .clickable { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    ) {
                        Text(
                            text = "Use Live Cam",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 6.dp),
                        )
                    }
                }
            }
        }

        // Floating Emoji Reactions
        FloatingReactionsOverlay(reactions = reactions)

        // Bottom Controls + Collapsible AR Mask Carousel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            ObsidianBg.copy(alpha = 0.86f),
                            ObsidianBg.copy(alpha = 0.97f),
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(top = 18.dp, bottom = 14.dp),
        ) {
            // Quick Reactions Bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                listOf("❤️", "😂", "🔥", "✨", "🎉").forEach { emoji ->
                    Surface(
                        shape = CircleShape,
                        color = GlassSurface,
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, SlateBorder, CircleShape)
                            .clip(CircleShape)
                            .clickable { onTriggerReaction(emoji) }
                            .testTag("reaction_$emoji"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = emoji, fontSize = 20.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Expandable AR Mask Carousel inside Video Call
            AnimatedVisibility(
                visible = session.showMaskDrawer,
                enter = slideInVertically(initialOffsetY = { it / 2 }),
                exit = slideOutVertically(targetOffsetY = { it / 2 }),
            ) {
                Column(modifier = Modifier.padding(bottom = 12.dp)) {
                    ArMaskCarousel(
                        selectedMask = selectedMask,
                        presets = presets,
                        onSelectMask = onSelectMask,
                        onToggleFavorite = onToggleFavoriteMask,
                    )
                    if (selectedMask != ArMaskId.NONE) {
                        ArMaskCustomizationBar(
                            selectedMask = selectedMask,
                            selectedTint = selectedTint,
                            intensity = intensity,
                            onSelectTint = onSelectTint,
                            onIntensityChange = onIntensityChange,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            // Primary Call Control Dock
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                CallDockButton(
                    icon = if (session.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    contentDescription = if (session.isMuted) "Unmute microphone" else "Mute microphone",
                    active = session.isMuted,
                    activeColor = MaterialTheme.colorScheme.error,
                    onClick = onToggleMute,
                    testTag = "call_mute_button",
                )
                CallDockButton(
                    icon = if (session.isVideoEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                    contentDescription = if (session.isVideoEnabled) "Turn camera off" else "Turn camera on",
                    active = !session.isVideoEnabled,
                    activeColor = MaterialTheme.colorScheme.error,
                    onClick = onToggleVideo,
                    testTag = "call_video_button",
                )
                CallDockButton(
                    icon = Icons.Filled.AutoAwesome,
                    contentDescription = "Toggle AR 3D face masks",
                    active = session.showMaskDrawer,
                    activeColor = MaterialTheme.colorScheme.secondary,
                    onClick = onToggleMaskDrawer,
                    testTag = "call_ar_toggle_button",
                )
                CallDockButton(
                    icon = Icons.Filled.Cameraswitch,
                    contentDescription = "Flip camera",
                    active = false,
                    activeColor = MaterialTheme.colorScheme.secondary,
                    onClick = onFlipCamera,
                    testTag = "call_flip_button",
                )
                CallDockButton(
                    icon = if (session.isSpeakerOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = "Toggle speaker",
                    active = false,
                    activeColor = MaterialTheme.colorScheme.secondary,
                    onClick = onToggleSpeaker,
                    testTag = "call_speaker_button",
                )
                CallDockButton(
                    icon = Icons.Filled.ChatBubble,
                    contentDescription = "Open in-call chat",
                    active = session.showChatSheet,
                    activeColor = MaterialTheme.colorScheme.tertiary,
                    onClick = { onSetChatVisible(true) },
                    testTag = "call_chat_button",
                )
                // End Call Pill
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(54.dp),
                ) {
                    IconButton(
                        onClick = onEndCall,
                        modifier = Modifier.testTag("call_end_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CallEnd,
                            contentDescription = "End call",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }

    if (session.showChatSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var draft by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { onSetChatVisible(false) },
            sheetState = sheetState,
            containerColor = SlateCard,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = stringResource(R.string.chat_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                ) {
                    items(session.messages, key = { it.id }) { msg ->
                        Row(
                            horizontalArrangement = if (msg.isMine) Arrangement.End else Arrangement.Start,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (msg.isMine) MaterialTheme.colorScheme.primary else ObsidianBg,
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                    if (!msg.isMine) {
                                        Text(
                                            text = msg.senderName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text(stringResource(R.string.chat_placeholder)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("call_chat_input"),
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp),
                    ) {
                        IconButton(
                            onClick = {
                                if (draft.isNotBlank()) {
                                    onSendChat(draft)
                                    draft = ""
                                }
                            },
                            modifier = Modifier.testTag("call_chat_send"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message",
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoteParticipantCanvas(
    contactName: String,
    avatarKey: String,
    isConnected: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val resId = avatarResForKey(avatarKey)
    Box(modifier = modifier.background(ObsidianBg)) {
        if (resId != null) {
            val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
            AsyncImage(
                model = resId,
                contentDescription = "$contactName video stream",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.55f),
                            )
                        )
                    )
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(MaterialTheme.colorScheme.primaryContainer, ObsidianBg)
                        )
                    ),
            ) {
                AvatarImage(
                    avatarKey = avatarKey,
                    name = contactName,
                    size = if (compact) 48.dp else 120.dp,
                )
            }
        }

        if (!isConnected && !compact) {
            Surface(
                shape = RoundedCornerShape(50),
                color = GlassSurface,
                modifier = Modifier.align(Alignment.Center),
            ) {
                Text(
                    text = stringResource(R.string.call_connecting),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun CallDockButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = CircleShape,
        color = if (active) activeColor.copy(alpha = 0.9f) else GlassSurface,
        modifier = Modifier
            .size(48.dp)
            .border(1.dp, if (active) activeColor else SlateBorder, CircleShape),
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

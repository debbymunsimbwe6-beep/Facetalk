package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CallLogEntity
import com.example.data.local.ContactEntity
import com.example.data.local.FaceTalkDatabase
import com.example.data.local.MaskPresetEntity
import com.example.data.model.ArMaskId
import com.example.data.model.ArTintOption
import com.example.data.model.ArTintOptions
import com.example.data.model.ChatMessage
import com.example.data.model.FaceTrackingState
import com.example.data.model.ReactionEvent
import com.example.data.repository.FaceTalkRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CallSessionState(
    val contact: ContactEntity? = null,
    val isConnected: Boolean = false,
    val elapsedSeconds: Int = 0,
    val isMuted: Boolean = false,
    val isVideoEnabled: Boolean = true,
    val isSpeakerOn: Boolean = true,
    val isPipSwapped: Boolean = false,
    val showMaskDrawer: Boolean = true,
    val showChatSheet: Boolean = false,
    val messages: List<ChatMessage> = emptyList(),
)

class FaceTalkViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FaceTalkRepository(
        FaceTalkDatabase.getInstance(application).faceTalkDao()
    )

    val contacts: StateFlow<List<ContactEntity>> = repository.contacts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val callLogs: StateFlow<List<CallLogEntity>> = repository.callLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val maskPresets: StateFlow<List<MaskPresetEntity>> = repository.maskPresets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val _selectedMask = MutableStateFlow(ArMaskId.CYBER_VISOR)
    val selectedMask: StateFlow<ArMaskId> = _selectedMask.asStateFlow()

    private val _selectedTint = MutableStateFlow(ArTintOptions.first())
    val selectedTint: StateFlow<ArTintOption> = _selectedTint.asStateFlow()

    private val _maskIntensity = MutableStateFlow(1f)
    val maskIntensity: StateFlow<Float> = _maskIntensity.asStateFlow()

    private val _isFrontCamera = MutableStateFlow(true)
    val isFrontCamera: StateFlow<Boolean> = _isFrontCamera.asStateFlow()

    private val _useDemoAvatar = MutableStateFlow(false)
    val useDemoAvatar: StateFlow<Boolean> = _useDemoAvatar.asStateFlow()

    private val _showDebugMesh = MutableStateFlow(false)
    val showDebugMesh: StateFlow<Boolean> = _showDebugMesh.asStateFlow()

    private val _trackingState = MutableStateFlow(FaceTrackingState())
    val trackingState: StateFlow<FaceTrackingState> = _trackingState.asStateFlow()

    private val _reactions = MutableStateFlow<List<ReactionEvent>>(emptyList())
    val reactions: StateFlow<List<ReactionEvent>> = _reactions.asStateFlow()

    private val _callSession = MutableStateFlow(CallSessionState())
    val callSession: StateFlow<CallSessionState> = _callSession.asStateFlow()

    private val _snapshotBanner = MutableStateFlow<String?>(null)
    val snapshotBanner: StateFlow<String?> = _snapshotBanner.asStateFlow()

    private var reactionCounter = 1L
    private var messageCounter = 1L
    private var callTimerActive = false

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectMask(mask: ArMaskId) {
        _selectedMask.value = mask
        val existing = maskPresets.value.find { it.maskId == mask.name }
        val tint = ArTintOptions.find { it.id == existing?.tintId } ?: ArTintOptions.first()
        _selectedTint.value = tint
        _maskIntensity.value = existing?.intensity ?: 1f
        viewModelScope.launch {
            repository.upsertMaskPreset(
                MaskPresetEntity(
                    maskId = mask.name,
                    isFavorite = existing?.isFavorite ?: false,
                    useCount = (existing?.useCount ?: 0) + 1,
                    intensity = _maskIntensity.value,
                    tintId = tint.id,
                )
            )
        }
    }

    fun selectTint(tint: ArTintOption) {
        _selectedTint.value = tint
        persistCurrentPreset()
    }

    fun setMaskIntensity(value: Float) {
        _maskIntensity.value = value.coerceIn(0.25f, 1f)
        persistCurrentPreset()
    }

    fun toggleMaskFavorite(mask: ArMaskId) {
        val existing = maskPresets.value.find { it.maskId == mask.name }
        viewModelScope.launch {
            repository.upsertMaskPreset(
                MaskPresetEntity(
                    maskId = mask.name,
                    isFavorite = !(existing?.isFavorite ?: false),
                    useCount = existing?.useCount ?: 0,
                    intensity = existing?.intensity ?: 1f,
                    tintId = existing?.tintId ?: "default",
                )
            )
        }
    }

    private fun persistCurrentPreset() {
        val mask = _selectedMask.value
        val existing = maskPresets.value.find { it.maskId == mask.name }
        viewModelScope.launch {
            repository.upsertMaskPreset(
                MaskPresetEntity(
                    maskId = mask.name,
                    isFavorite = existing?.isFavorite ?: false,
                    useCount = existing?.useCount ?: 0,
                    intensity = _maskIntensity.value,
                    tintId = _selectedTint.value.id,
                )
            )
        }
    }

    fun flipCamera() {
        _isFrontCamera.update { !it }
    }

    fun setUseDemoAvatar(useDemo: Boolean) {
        _useDemoAvatar.value = useDemo
    }

    fun toggleDebugMesh() {
        _showDebugMesh.update { !it }
    }

    fun updateTracking(state: FaceTrackingState) {
        _trackingState.value = state
    }

    fun addContact(name: String, handle: String, preferredMask: ArMaskId) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addContact(name, handle, preferredMask)
        }
    }

    fun toggleContactFavorite(contact: ContactEntity) {
        viewModelScope.launch {
            repository.setContactFavorite(contact.id, !contact.isFavorite)
        }
    }

    fun deleteContact(contactId: Long) {
        viewModelScope.launch {
            repository.deleteContact(contactId)
        }
    }

    fun deleteCallLog(id: Long) {
        viewModelScope.launch { repository.deleteCallLog(id) }
    }

    fun clearCallLogs() {
        viewModelScope.launch { repository.clearCallLogs() }
    }

    fun triggerReaction(emoji: String) {
        val id = reactionCounter++
        val startX = 0.22f + ((id * 37) % 56) / 100f
        _reactions.update { it + ReactionEvent(id, emoji, startX) }
        viewModelScope.launch {
            delay(2400)
            _reactions.update { list -> list.filterNot { it.id == id } }
        }
    }

    fun captureSnapshot() {
        val maskName = _selectedMask.value.displayName
        _snapshotBanner.value = "Captured with $maskName"
        viewModelScope.launch {
            delay(2200)
            _snapshotBanner.value = null
        }
    }

    fun startCall(contact: ContactEntity, overrideMask: ArMaskId? = null) {
        overrideMask?.let { selectMask(it) }
        _callSession.value = CallSessionState(
            contact = contact,
            isConnected = false,
            elapsedSeconds = 0,
            isMuted = false,
            isVideoEnabled = true,
            isSpeakerOn = true,
            isPipSwapped = false,
            showMaskDrawer = true,
            showChatSheet = false,
            messages = listOf(
                ChatMessage(
                    id = messageCounter++,
                    senderName = contact.name.substringBefore(" "),
                    text = "Hey! Try the ${_selectedMask.value.displayName} filter!",
                    isMine = false,
                    timestampMs = System.currentTimeMillis(),
                )
            ),
        )
        callTimerActive = true
        viewModelScope.launch {
            delay(750)
            _callSession.update { it.copy(isConnected = true) }
            while (callTimerActive && _callSession.value.contact?.id == contact.id) {
                delay(1000)
                _callSession.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
            }
        }
    }

    fun endCall() {
        val session = _callSession.value
        callTimerActive = false
        val contact = session.contact
        if (contact != null) {
            val duration = session.elapsedSeconds.coerceAtLeast(1)
            val mask = _selectedMask.value
            viewModelScope.launch {
                repository.recordCall(
                    contact = contact,
                    maskId = mask,
                    durationSeconds = duration,
                    isVideo = session.isVideoEnabled,
                )
            }
        }
        _callSession.value = CallSessionState()
    }

    fun toggleMute() {
        _callSession.update { it.copy(isMuted = !it.isMuted) }
    }

    fun toggleCallVideo() {
        _callSession.update { it.copy(isVideoEnabled = !it.isVideoEnabled) }
    }

    fun toggleSpeaker() {
        _callSession.update { it.copy(isSpeakerOn = !it.isSpeakerOn) }
    }

    fun togglePipSwap() {
        _callSession.update { it.copy(isPipSwapped = !it.isPipSwapped) }
    }

    fun toggleMaskDrawer() {
        _callSession.update { it.copy(showMaskDrawer = !it.showMaskDrawer) }
    }

    fun setChatSheetVisible(visible: Boolean) {
        _callSession.update { it.copy(showChatSheet = visible) }
    }

    fun sendChatMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val newMsg = ChatMessage(
            id = messageCounter++,
            senderName = "You",
            text = trimmed,
            isMine = true,
            timestampMs = System.currentTimeMillis(),
        )
        _callSession.update { it.copy(messages = it.messages + newMsg) }
    }
}

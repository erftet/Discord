package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BtuthPreferences
import com.example.data.BtuthSeedData
import com.example.model.ActiveCallSession
import com.example.model.AvatarTone
import com.example.model.BtuthContact
import com.example.model.BtuthUiState
import com.example.model.CallFilter
import com.example.model.CallRecord
import com.example.model.CallType
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.FriendRequest
import com.example.model.MainTab
import com.example.model.MessageKind
import com.example.model.ScreenShareQuality
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class BtuthViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = BtuthPreferences(application)

    private val _uiState = MutableStateFlow(
        BtuthUiState(
            selectedTab = MainTab.CHATS,
            isDarkTheme = preferences.isDarkTheme(),
            contacts = BtuthSeedData.contacts(),
            threads = BtuthSeedData.threads(),
            calls = BtuthSeedData.calls(),
            friendRequests = BtuthSeedData.friendRequests(),
            defaultQuality = preferences.getScreenShareQuality(),
            notificationsEnabled = preferences.isNotificationsEnabled(),
        ),
    )
    val uiState: StateFlow<BtuthUiState> = _uiState.asStateFlow()

    private var callTimerJob: Job? = null
    private var voicePlaybackJob: Job? = null

    fun selectTab(tab: MainTab) {
        _uiState.update { state ->
            state.copy(
                selectedTab = tab,
                activeChatId = if (tab != MainTab.CHATS) state.activeChatId else state.activeChatId,
            )
        }
    }

    fun toggleTheme() {
        val next = !_uiState.value.isDarkTheme
        preferences.setDarkTheme(next)
        _uiState.update { it.copy(isDarkTheme = next) }
    }

    fun setDarkTheme(enabled: Boolean) {
        preferences.setDarkTheme(enabled)
        _uiState.update { it.copy(isDarkTheme = enabled) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openChat(contactId: String) {
        _uiState.update { state ->
            val exists = state.threads.any { it.contactId == contactId }
            val updatedThreads = if (exists) {
                state.threads.map { thread ->
                    if (thread.contactId == contactId) thread.copy(unreadCount = 0) else thread
                }
            } else {
                listOf(
                    ChatThread(
                        contactId = contactId,
                        messages = emptyList(),
                        unreadCount = 0,
                        lastTimestampOverride = currentClockTime(),
                    ),
                ) + state.threads
            }
            state.copy(
                selectedTab = MainTab.CHATS,
                activeChatId = contactId,
                threads = updatedThreads,
                showNewChatSheet = false,
            )
        }
    }

    fun closeActiveChat() {
        stopVoicePlayback()
        _uiState.update { it.copy(activeChatId = null, showAttachSheet = false) }
    }

    fun sendMessage(rawText: String, kind: MessageKind = MessageKind.TEXT, voiceSeconds: Int = 0) {
        val text = rawText.trim()
        val contactId = _uiState.value.activeChatId ?: return
        if (text.isEmpty()) return

        val now = currentClockTime()
        val newMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            text = text,
            timestamp = now,
            isOutgoing = true,
            isRead = true,
            kind = kind,
            voiceDurationSeconds = voiceSeconds,
        )

        _uiState.update { state ->
            val updatedThreads = state.threads.map { thread ->
                if (thread.contactId == contactId) {
                    thread.copy(
                        messages = thread.messages + newMsg,
                        unreadCount = 0,
                        lastTimestampOverride = now,
                    )
                } else {
                    thread
                }
            }.sortedByDescending { it.contactId == contactId }

            state.copy(
                threads = updatedThreads,
                showAttachSheet = false,
            )
        }
    }

    fun toggleVoicePlayback(message: ChatMessage) {
        val current = _uiState.value.playingVoiceMessageId
        if (current == message.id) {
            stopVoicePlayback()
            return
        }
        stopVoicePlayback()
        _uiState.update { it.copy(playingVoiceMessageId = message.id) }
        voicePlaybackJob = viewModelScope.launch {
            delay(3500L)
            _uiState.update { it.copy(playingVoiceMessageId = null) }
        }
    }

    private fun stopVoicePlayback() {
        voicePlaybackJob?.cancel()
        voicePlaybackJob = null
        _uiState.update { it.copy(playingVoiceMessageId = null) }
    }

    fun startCall(
        contactId: String? = null,
        isVideo: Boolean,
        isScreenSharing: Boolean = false,
    ) {
        val state = _uiState.value
        val targetContact = if (contactId != null) {
            state.contacts.find { it.id == contactId }
        } else {
            state.contacts.firstOrNull { it.isOnline } ?: state.contacts.firstOrNull()
        } ?: return

        callTimerJob?.cancel()
        val session = ActiveCallSession(
            contactId = targetContact.id,
            contactName = targetContact.name,
            initials = targetContact.initials,
            tone = targetContact.tone,
            isVideo = isVideo,
            isScreenSharing = isScreenSharing,
            isCameraOn = isVideo,
            elapsedSeconds = 0,
        )

        _uiState.update {
            it.copy(
                activeCall = session,
                showAttachSheet = false,
            )
        }

        callTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { current ->
                    val call = current.activeCall ?: return@update current
                    current.copy(activeCall = call.copy(elapsedSeconds = call.elapsedSeconds + 1))
                }
            }
        }
    }

    fun toggleCallMute() {
        _uiState.update { state ->
            state.activeCall?.let { call ->
                state.copy(activeCall = call.copy(isMuted = !call.isMuted))
            } ?: state
        }
    }

    fun toggleCallSpeaker() {
        _uiState.update { state ->
            state.activeCall?.let { call ->
                state.copy(activeCall = call.copy(isSpeakerOn = !call.isSpeakerOn))
            } ?: state
        }
    }

    fun toggleCallCamera() {
        _uiState.update { state ->
            state.activeCall?.let { call ->
                state.copy(activeCall = call.copy(isCameraOn = !call.isCameraOn))
            } ?: state
        }
    }

    fun toggleCallScreenShare() {
        _uiState.update { state ->
            state.activeCall?.let { call ->
                state.copy(activeCall = call.copy(isScreenSharing = !call.isScreenSharing))
            } ?: state
        }
    }

    fun endCall() {
        callTimerJob?.cancel()
        callTimerJob = null

        _uiState.update { state ->
            val call = state.activeCall ?: return@update state
            val durationText = formatDuration(call.elapsedSeconds.coerceAtLeast(1))
            val type = when {
                call.isScreenSharing -> CallType.SCREEN_SHARE
                call.isVideo -> CallType.VIDEO
                else -> CallType.AUDIO
            }
            val typeLabel = when (type) {
                CallType.VIDEO -> "مكالمة فيديو"
                CallType.AUDIO -> "مكالمة صوتية"
                CallType.SCREEN_SHARE -> "مشاركة شاشة"
                CallType.MISSED -> "مكالمة فائتة"
            }
            val record = CallRecord(
                id = UUID.randomUUID().toString(),
                contactId = call.contactId,
                contactName = call.contactName,
                initials = call.initials,
                tone = call.tone,
                type = type,
                metaText = "$typeLabel • $durationText",
            )
            state.copy(
                activeCall = null,
                calls = listOf(record) + state.calls,
            )
        }
    }

    fun selectCallFilter(filter: CallFilter) {
        _uiState.update { it.copy(callFilter = filter) }
    }

    fun acceptFriendRequest(request: FriendRequest) {
        _uiState.update { state ->
            val newContact = BtuthContact(
                id = request.id,
                name = request.name,
                shortName = request.shortName,
                initials = request.initials,
                handle = request.handle,
                isOnline = true,
                tone = AvatarTone.PRIMARY,
            )
            state.copy(
                friendRequests = state.friendRequests.filterNot { it.id == request.id },
                contacts = state.contacts + newContact,
                snackbarMessage = "تم قبول طلب صداقة ${request.name}",
            )
        }
    }

    fun rejectFriendRequest(request: FriendRequest) {
        _uiState.update { state ->
            state.copy(
                friendRequests = state.friendRequests.filterNot { it.id == request.id },
                snackbarMessage = "تم رفض طلب صداقة ${request.name}",
            )
        }
    }

    fun setScreenShareQuality(quality: ScreenShareQuality) {
        preferences.setScreenShareQuality(quality)
        _uiState.update {
            it.copy(
                defaultQuality = quality,
                showQualitySheet = false,
            )
        }
    }

    fun toggleNotifications() {
        val next = !_uiState.value.notificationsEnabled
        preferences.setNotificationsEnabled(next)
        _uiState.update { it.copy(notificationsEnabled = next) }
    }

    fun setShowNewChatSheet(show: Boolean) {
        _uiState.update { it.copy(showNewChatSheet = show) }
    }

    fun setShowAttachSheet(show: Boolean) {
        _uiState.update { it.copy(showAttachSheet = show) }
    }

    fun setShowQualitySheet(show: Boolean) {
        _uiState.update { it.copy(showQualitySheet = show) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun currentClockTime(): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Date())

    companion object {
        fun formatDuration(totalSeconds: Int): String {
            val mins = totalSeconds / 60
            val secs = totalSeconds % 60
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}

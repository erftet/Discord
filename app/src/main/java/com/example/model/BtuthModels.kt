package com.example.model

import androidx.compose.runtime.Immutable

enum class MainTab {
    HOME,
    CHATS,
    CALLS,
    FRIENDS,
    PROFILE,
}

enum class AvatarTone {
    SECONDARY,
    PRIMARY,
    TERTIARY,
    NEUTRAL,
    ERROR,
}

enum class CallType {
    VIDEO,
    AUDIO,
    SCREEN_SHARE,
    MISSED,
}

enum class CallFilter {
    ALL,
    MISSED,
    VIDEO,
}

enum class MessageKind {
    TEXT,
    VOICE,
    DOCUMENT,
    PHOTO,
}

enum class ScreenShareQuality(val label: String, val fpsLabel: String) {
    FHD_60("1080p • 60FPS", "60 FPS"),
    HD_60("720p • 60FPS", "60 FPS"),
    FHD_30("1080p • 30FPS", "30 FPS"),
}

@Immutable
data class BtuthContact(
    val id: String,
    val name: String,
    val shortName: String,
    val initials: String,
    val handle: String,
    val isOnline: Boolean,
    val isTyping: Boolean = false,
    val tone: AvatarTone = AvatarTone.SECONDARY,
)

@Immutable
data class ChatMessage(
    val id: String,
    val text: String,
    val timestamp: String,
    val isOutgoing: Boolean,
    val isRead: Boolean = true,
    val kind: MessageKind = MessageKind.TEXT,
    val voiceDurationSeconds: Int = 0,
)

@Immutable
data class ChatThread(
    val contactId: String,
    val messages: List<ChatMessage>,
    val unreadCount: Int,
    val lastTimestampOverride: String? = null,
) {
    val lastMessage: ChatMessage? get() = messages.lastOrNull()
    val displayTimestamp: String get() = lastTimestampOverride ?: lastMessage?.timestamp.orEmpty()
}

@Immutable
data class CallRecord(
    val id: String,
    val contactId: String,
    val contactName: String,
    val initials: String,
    val tone: AvatarTone,
    val type: CallType,
    val metaText: String,
)

@Immutable
data class FriendRequest(
    val id: String,
    val name: String,
    val shortName: String,
    val initials: String,
    val handle: String,
    val tone: AvatarTone = AvatarTone.SECONDARY,
)

@Immutable
data class ActiveCallSession(
    val contactId: String,
    val contactName: String,
    val initials: String,
    val tone: AvatarTone,
    val isVideo: Boolean,
    val isScreenSharing: Boolean,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = true,
    val isCameraOn: Boolean = isVideo,
    val elapsedSeconds: Int = 0,
)

@Immutable
data class BtuthUiState(
    val selectedTab: MainTab = MainTab.CHATS,
    val isDarkTheme: Boolean = false,
    val searchQuery: String = "",
    val contacts: List<BtuthContact> = emptyList(),
    val threads: List<ChatThread> = emptyList(),
    val calls: List<CallRecord> = emptyList(),
    val callFilter: CallFilter = CallFilter.ALL,
    val friendRequests: List<FriendRequest> = emptyList(),
    val activeChatId: String? = null,
    val activeCall: ActiveCallSession? = null,
    val defaultQuality: ScreenShareQuality = ScreenShareQuality.FHD_60,
    val notificationsEnabled: Boolean = true,
    val showNewChatSheet: Boolean = false,
    val showAttachSheet: Boolean = false,
    val showQualitySheet: Boolean = false,
    val playingVoiceMessageId: String? = null,
    val snackbarMessage: String? = null,
) {
    val totalUnreadCount: Int
        get() = threads.sumOf { it.unreadCount }

    val onlineFriendsCount: Int
        get() = contacts.count { it.isOnline }

    val activeContact: BtuthContact?
        get() = activeChatId?.let { id -> contacts.find { it.id == id } }

    val activeThread: ChatThread?
        get() = activeChatId?.let { id -> threads.find { it.contactId == id } }
}

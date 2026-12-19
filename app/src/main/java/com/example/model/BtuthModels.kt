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

@Immutable
data class BtuthContact(
    val id: String,
    val name: String,
    val shortName: String,
    val initials: String,
    val handle: String,
    val isOnline: Boolean = false,
    val tone: AvatarTone = AvatarTone.SECONDARY,
)

@Immutable
data class ChatMessage(
    val id: String,
    val text: String,
    val timestamp: String,
    val isOutgoing: Boolean,
)

@Immutable
data class ChatThread(
    val contactId: String,
    val messages: List<ChatMessage>,
    val lastTimestampOverride: String? = null,
    val lastMessagePreview: String? = null,
) {
    val lastMessage: ChatMessage? get() = messages.lastOrNull()
    val displayTimestamp: String get() = lastTimestampOverride ?: lastMessage?.timestamp.orEmpty()
}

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
data class BtuthUiState(
    val isAuthenticated: Boolean = false,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val profileName: String = "",
    val profileEmail: String = "",
    val profileHandle: String = "",
    val profilePhotoUrl: String = "",
    val selectedTab: MainTab = MainTab.CHATS,
    val isDarkTheme: Boolean = false,
    val searchQuery: String = "",
    val contacts: List<BtuthContact> = emptyList(),
    val threads: List<ChatThread> = emptyList(),
    val friendRequests: List<FriendRequest> = emptyList(),
    val activeChatId: String? = null,
    val showNewChatSheet: Boolean = false,
    val showAddFriendDialog: Boolean = false,
    val snackbarMessage: String? = null,
    val updateChecking: Boolean = false,
    val updateAvailable: Boolean = false,
    val updateVersionName: String = "",
    val updateMessage: String? = null,
) {
    val totalUnreadCount: Int get() = 0
    val onlineFriendsCount: Int get() = contacts.count { it.isOnline }

    val activeContact: BtuthContact?
        get() = activeChatId?.let { id -> contacts.find { it.id == id } }

    val activeThread: ChatThread?
        get() = activeChatId?.let { id -> threads.find { it.contactId == id } }
}

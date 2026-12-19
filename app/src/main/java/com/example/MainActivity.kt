package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.MainTab
import com.example.model.MessageKind
import com.example.ui.BtuthViewModel
import com.example.ui.components.BtuthBackdrop
import com.example.ui.components.BtuthFloatingNavBar
import com.example.ui.components.BtuthSideNavigationRail
import com.example.ui.components.BtuthTopHeader
import com.example.ui.components.tabTitleResource
import com.example.ui.screens.ActiveCallOverlay
import com.example.ui.screens.AttachMediaBottomSheet
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NewChatBottomSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QualityPickerBottomSheet
import com.example.ui.theme.BtuthConnectTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: BtuthViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BtuthConnectTheme(darkTheme = uiState.isDarkTheme) {
                BtuthConnectApp(
                    viewModel = viewModel,
                    uiState = uiState,
                )
            }
        }
    }
}

@Composable
private fun BtuthConnectApp(
    viewModel: BtuthViewModel,
    uiState: com.example.model.BtuthUiState,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeSnackbar()
        }
    }

    val photoAttachmentText = stringResource(R.string.sent_attachment_photo)
    val docAttachmentText = stringResource(R.string.sent_attachment_doc)
    val voiceAttachmentText = stringResource(R.string.sent_attachment_voice)

    BtuthBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 600.dp
            val navBottomPadding = if (isExpanded) {
                PaddingValues(bottom = 16.dp)
            } else {
                PaddingValues(bottom = 96.dp)
            }

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (isExpanded) 16.dp else 92.dp),
                    )
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding()),
                ) {
                    if (isExpanded) {
                        BtuthSideNavigationRail(
                            selectedTab = uiState.selectedTab,
                            unreadChatsCount = uiState.totalUnreadCount,
                            pendingRequestsCount = uiState.friendRequests.size,
                            onSelectTab = viewModel::selectTab,
                            modifier = Modifier.fillMaxHeight(),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = if (isExpanded) 720.dp else 560.dp),
                        ) {
                            BtuthTopHeader(
                                title = stringResource(tabTitleResource(uiState.selectedTab)),
                                isDarkTheme = uiState.isDarkTheme,
                                onToggleTheme = viewModel::toggleTheme,
                                onNewChatClick = { viewModel.setShowNewChatSheet(true) },
                            )

                            AnimatedContent(
                                targetState = uiState.selectedTab,
                                transitionSpec = {
                                    fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                label = "tab_content",
                            ) { tab ->
                                when (tab) {
                                    MainTab.HOME -> HomeScreen(
                                        uiState = uiState,
                                        bottomPadding = navBottomPadding,
                                        onStartVideoCall = {
                                            viewModel.startCall(isVideo = true, isScreenSharing = false)
                                        },
                                        onStartScreenShare = {
                                            viewModel.startCall(isVideo = true, isScreenSharing = true)
                                        },
                                        onOpenChat = viewModel::openChat,
                                        onViewAllChats = { viewModel.selectTab(MainTab.CHATS) },
                                    )

                                    MainTab.CHATS -> ChatsScreen(
                                        uiState = uiState,
                                        bottomPadding = navBottomPadding,
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onOpenChat = viewModel::openChat,
                                        onCloseChat = viewModel::closeActiveChat,
                                        onSendMessage = { text -> viewModel.sendMessage(text) },
                                        onAttachClick = { viewModel.setShowAttachSheet(true) },
                                        onVoiceCall = { contactId ->
                                            viewModel.startCall(contactId = contactId, isVideo = false)
                                        },
                                        onVideoCall = { contactId ->
                                            viewModel.startCall(contactId = contactId, isVideo = true)
                                        },
                                        onToggleVoicePlayback = viewModel::toggleVoicePlayback,
                                    )

                                    MainTab.CALLS -> CallsScreen(
                                        uiState = uiState,
                                        bottomPadding = navBottomPadding,
                                        onSelectFilter = viewModel::selectCallFilter,
                                        onStartCall = { contactId, isVideo, isScreenShare ->
                                            viewModel.startCall(
                                                contactId = contactId,
                                                isVideo = isVideo,
                                                isScreenSharing = isScreenShare,
                                            )
                                        },
                                    )

                                    MainTab.FRIENDS -> FriendsScreen(
                                        uiState = uiState,
                                        bottomPadding = navBottomPadding,
                                        onAcceptRequest = viewModel::acceptFriendRequest,
                                        onRejectRequest = viewModel::rejectFriendRequest,
                                        onOpenChat = viewModel::openChat,
                                        onCallFriend = { contactId ->
                                            viewModel.startCall(contactId = contactId, isVideo = false)
                                        },
                                    )

                                    MainTab.PROFILE -> ProfileScreen(
                                        uiState = uiState,
                                        bottomPadding = navBottomPadding,
                                        onOpenQualitySheet = { viewModel.setShowQualitySheet(true) },
                                        onToggleNotifications = viewModel::toggleNotifications,
                                        onToggleTheme = viewModel::toggleTheme,
                                    )
                                }
                            }
                        }

                        if (!isExpanded) {
                            BtuthFloatingNavBar(
                                selectedTab = uiState.selectedTab,
                                unreadChatsCount = uiState.totalUnreadCount,
                                pendingRequestsCount = uiState.friendRequests.size,
                                onSelectTab = viewModel::selectTab,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }
            }
        }

        // Full-Screen Active Call & Screen Share Overlay
        AnimatedVisibility(
            visible = uiState.activeCall != null,
            enter = fadeIn(tween(240)) + slideInVertically(initialOffsetY = { it / 6 }),
            exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { it / 6 }),
        ) {
            uiState.activeCall?.let { session ->
                ActiveCallOverlay(
                    session = session,
                    quality = uiState.defaultQuality,
                    onToggleMute = viewModel::toggleCallMute,
                    onToggleSpeaker = viewModel::toggleCallSpeaker,
                    onToggleCamera = viewModel::toggleCallCamera,
                    onToggleScreenShare = viewModel::toggleCallScreenShare,
                    onEndCall = viewModel::endCall,
                )
            }
        }

        // Bottom Sheets
        if (uiState.showNewChatSheet) {
            NewChatBottomSheet(
                contacts = uiState.contacts,
                onSelectContact = viewModel::openChat,
                onDismiss = { viewModel.setShowNewChatSheet(false) },
            )
        }

        if (uiState.showAttachSheet) {
            AttachMediaBottomSheet(
                onSendPhoto = {
                    viewModel.sendMessage(photoAttachmentText, kind = MessageKind.PHOTO)
                },
                onSendDocument = {
                    viewModel.sendMessage(docAttachmentText, kind = MessageKind.DOCUMENT)
                },
                onSendVoice = {
                    viewModel.sendMessage(voiceAttachmentText, kind = MessageKind.VOICE, voiceSeconds = 18)
                },
                onStartScreenShare = {
                    viewModel.startCall(
                        contactId = uiState.activeChatId,
                        isVideo = true,
                        isScreenSharing = true,
                    )
                },
                onDismiss = { viewModel.setShowAttachSheet(false) },
            )
        }

        if (uiState.showQualitySheet) {
            QualityPickerBottomSheet(
                selectedQuality = uiState.defaultQuality,
                onSelectQuality = viewModel::setScreenShareQuality,
                onDismiss = { viewModel.setShowQualitySheet(false) },
            )
        }
    }
}

package com.example

import android.os.Bundle
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.media.ToneGenerator
import android.media.AudioManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.MainTab
import com.example.ui.BtuthViewModel
import com.example.ui.components.BtuthBackdrop
import com.example.ui.components.BtuthFloatingNavBar
import com.example.ui.components.BtuthSideNavigationRail
import com.example.ui.components.BtuthTopHeader
import com.example.ui.components.tabTitleResource
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NewChatBottomSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.BtuthConnectTheme
import com.example.ui.screens.IntroScreen
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: BtuthViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var showIntro by remember { mutableStateOf(true) }

            BtuthConnectTheme(darkTheme = uiState.isDarkTheme) {
                if (showIntro) {
                    IntroScreen()
                    LaunchedEffect(Unit) {
                        playIntroFeedback()
                        delay(3000)
                        showIntro = false
                    }
                } else {
                    if (!uiState.isAuthenticated) {
                        AuthScreen(
                            busy = uiState.authBusy,
                            errorMessage = uiState.authError,
                            onSignIn = viewModel::signIn,
                            onCreateAccount = viewModel::createAccount,
                        )
                    } else {
                        BtuthConnectApp(
                            viewModel = viewModel,
                            uiState = uiState,
                        )
                    }
                }
            }
        }
    }

    private fun playIntroFeedback() {
        val vibrator = if (Build.VERSION.SDK_INT >= 31) {
            val manager = getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as? Vibrator
        }
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator?.vibrate(
                VibrationEffect.createWaveform(
                    longArrayOf(0, 90, 70, 180),
                    intArrayOf(0, 90, 0, 170),
                    -1,
                ),
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(longArrayOf(0, 90, 70, 180), -1)
        }
        try {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 55)
            tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 240)
            android.os.Handler(mainLooper).postDelayed({ tone.release() }, 320)
        } catch (_: RuntimeException) {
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
                                    val forward = targetState.ordinal >= initialState.ordinal
                                    val enterOffset = if (forward) 38 else -38
                                    val exitOffset = if (forward) -38 else 38
                                    (fadeIn(
                                        tween(
                                            durationMillis = 220,
                                            delayMillis = 60,
                                            easing = FastOutSlowInEasing,
                                        ),
                                    ) + slideInHorizontally(
                                        initialOffsetX = { enterOffset },
                                        animationSpec = tween(
                                            durationMillis = 320,
                                            easing = FastOutSlowInEasing,
                                        ),
                                    )) togetherWith (
                                        fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                            slideOutHorizontally(
                                                targetOffsetX = { exitOffset },
                                                animationSpec = tween(
                                                    durationMillis = 320,
                                                    easing = FastOutSlowInEasing,
                                                ),
                                            )
                                        )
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
                                    )

                                    MainTab.CALLS -> CallsScreen(
                                        bottomPadding = navBottomPadding,
                                    )

                                    MainTab.FRIENDS -> FriendsScreen(
                                        uiState = uiState,
                                        bottomPadding = navBottomPadding,
                                        onAcceptRequest = viewModel::acceptFriendRequest,
                                        onRejectRequest = viewModel::rejectFriendRequest,
                                        onOpenChat = viewModel::openChat,
                                        showAddFriendDialog = uiState.showAddFriendDialog,
                                        onShowAddFriendDialog = viewModel::setShowAddFriendDialog,
                                        onSendFriendRequest = viewModel::sendFriendRequest,
                                    )

                                    MainTab.PROFILE -> ProfileScreen(
                                        uiState = uiState,
                                        bottomPadding = navBottomPadding,
                                        onToggleTheme = viewModel::toggleTheme,
                                        onSignOut = viewModel::signOut,
                                        onCheckUpdate = viewModel::checkForUpdate,
                                        onInstallUpdate = viewModel::downloadAndInstallUpdate,
                                        onInstallUpdateFromFile = viewModel::installUpdateFromUri,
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

        // Bottom Sheets
        if (uiState.showNewChatSheet) {
            NewChatBottomSheet(
                contacts = uiState.contacts,
                onSelectContact = viewModel::openChat,
                onDismiss = { viewModel.setShowNewChatSheet(false) },
            )
        }

    }
}

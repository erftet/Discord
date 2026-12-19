package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PresentToAll
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActiveCallSession
import com.example.model.ScreenShareQuality
import com.example.ui.BtuthViewModel
import com.example.ui.components.ContactAvatar
import com.example.ui.theme.BtuthThemeExtras
import com.example.ui.theme.MonoBodyStyle
import com.example.ui.theme.MonoSmallStyle

@Composable
fun ActiveCallOverlay(
    session: ActiveCallSession,
    quality: ScreenShareQuality,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleCamera: () -> Unit,
    onToggleScreenShare: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onEndCall)

    val scheme = MaterialTheme.colorScheme
    val extended = BtuthThemeExtras.colors

    val pulseTransition = rememberInfiniteTransition(label = "call_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        scheme.surfaceContainerLowest,
                        scheme.primary.copy(alpha = 0.22f),
                        scheme.surfaceContainerLow,
                    ),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 500.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Status Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = extended.online.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, extended.online.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = extended.online,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.call_encrypted),
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.online,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = extended.glassSurfaceElevated,
                    border = BorderStroke(1.dp, extended.glassBorder),
                ) {
                    Text(
                        text = quality.label,
                        style = MonoSmallStyle,
                        color = scheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // Center Avatar & Live Timer
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (session.isScreenSharing) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = scheme.primaryContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PresentToAll,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.call_screen_sharing_active),
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.primary,
                            )
                        }
                    }
                }

                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(148.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(scheme.primary.copy(alpha = 0.14f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .clip(CircleShape)
                            .background(scheme.primary.copy(alpha = 0.20f)),
                    )
                    ContactAvatar(
                        initials = session.initials,
                        tone = session.tone,
                        isOnline = true,
                        size = 98.dp,
                    )
                }

                Text(
                    text = session.contactName,
                    style = MaterialTheme.typography.headlineLarge,
                    color = scheme.onSurface,
                )

                Text(
                    text = if (session.elapsedSeconds == 0) {
                        stringResource(R.string.call_connecting)
                    } else {
                        BtuthViewModel.formatDuration(session.elapsedSeconds)
                    },
                    style = MonoBodyStyle,
                    color = extended.online,
                )
            }

            // Bottom Glass Controls Capsule
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                color = extended.glassSurfaceElevated,
                border = BorderStroke(1.dp, extended.glassBorder),
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        CallControlButton(
                            icon = if (session.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            label = stringResource(
                                if (session.isMuted) R.string.call_unmute else R.string.call_mute,
                            ),
                            isActive = session.isMuted,
                            onClick = onToggleMute,
                            testTag = "call_mute_button",
                        )
                        CallControlButton(
                            icon = if (session.isSpeakerOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            label = stringResource(R.string.call_speaker),
                            isActive = session.isSpeakerOn,
                            onClick = onToggleSpeaker,
                            testTag = "call_speaker_button",
                        )
                        CallControlButton(
                            icon = if (session.isCameraOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                            label = stringResource(R.string.call_camera),
                            isActive = session.isCameraOn,
                            onClick = onToggleCamera,
                            testTag = "call_camera_button",
                        )
                        CallControlButton(
                            icon = if (session.isScreenSharing) {
                                Icons.Rounded.StopScreenShare
                            } else {
                                Icons.Rounded.PresentToAll
                            },
                            label = stringResource(R.string.call_share),
                            isActive = session.isScreenSharing,
                            onClick = onToggleScreenShare,
                            testTag = "call_screen_share_button",
                        )
                    }

                    // End Call Pill Button
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onEndCall)
                            .testTag("end_call_button"),
                        shape = CircleShape,
                        color = scheme.error,
                        contentColor = scheme.onError,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = stringResource(R.string.call_end),
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = stringResource(R.string.call_end),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallControlButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(if (isActive) scheme.primary else scheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) scheme.onPrimary else scheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) scheme.primary else scheme.onSurfaceVariant,
        )
    }
}

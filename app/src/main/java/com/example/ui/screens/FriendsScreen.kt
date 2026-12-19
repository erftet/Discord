package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BtuthContact
import com.example.model.BtuthUiState
import com.example.model.FriendRequest
import com.example.ui.components.ContactAvatar
import com.example.ui.components.GlassCard
import com.example.ui.theme.BtuthThemeExtras
import com.example.ui.theme.MonoSmallStyle

@Composable
fun FriendsScreen(
    uiState: BtuthUiState,
    bottomPadding: PaddingValues,
    onAcceptRequest: (FriendRequest) -> Unit,
    onRejectRequest: (FriendRequest) -> Unit,
    onOpenChat: (String) -> Unit,
    showAddFriendDialog: Boolean,
    onShowAddFriendDialog: (Boolean) -> Unit,
    onSendFriendRequest: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val extended = BtuthThemeExtras.colors
    var friendUsername by remember(showAddFriendDialog) { mutableStateOf("") }

    if (showAddFriendDialog) {
        AlertDialog(
            onDismissRequest = { onShowAddFriendDialog(false) },
            title = { Text("إضافة صديق") },
            text = {
                OutlinedTextField(
                    value = friendUsername,
                    onValueChange = { friendUsername = it },
                    label = { Text("اسم المستخدم للحساب") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { onSendFriendRequest(friendUsername.trim()) },
                    enabled = friendUsername.trim().removePrefix("@").length >= 3,
                ) {
                    Text("إرسال الطلب")
                }
            },
            dismissButton = {
                TextButton(onClick = { onShowAddFriendDialog(false) }) {
                    Text("إلغاء")
                }
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Friend Requests Card (matches HTML)
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Button(
                        onClick = { onShowAddFriendDialog(true) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("إضافة صديق باسم المستخدم")
                    }
                    Text(
                        text = stringResource(R.string.friends_requests_title, uiState.friendRequests.size),
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                    )

                    if (uiState.friendRequests.isEmpty()) {
                        Text(
                            text = stringResource(R.string.friends_no_requests),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    } else {
                        uiState.friendRequests.forEachIndexed { idx, req ->
                            FriendRequestRow(
                                request = req,
                                onAccept = { onAcceptRequest(req) },
                                onReject = { onRejectRequest(req) },
                            )
                            if (idx < uiState.friendRequests.lastIndex) {
                                HorizontalDivider(color = extended.glassBorder)
                            }
                        }
                    }
                }
            }
        }

        // Friends List Header
        item {
            Text(
                text = stringResource(R.string.friends_list_title, uiState.contacts.size),
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        // Connected Friends Rows
        items(uiState.contacts, key = { it.id }) { friend ->
            FriendRowCard(
                friend = friend,
                onOpenChat = { onOpenChat(friend.id) },
            )
        }
    }
}

@Composable
private fun FriendRequestRow(
    request: FriendRequest,
    onAccept: () -> Unit,
    onReject: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            ContactAvatar(
                initials = request.initials,
                tone = request.tone,
                isOnline = false,
                size = 42.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = request.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = request.handle,
                    style = MonoSmallStyle,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onAccept,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("accept_friend_${request.id}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary,
                ),
            ) {
                Text(
                    text = stringResource(R.string.friends_accept),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Button(
                onClick = onReject,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("reject_friend_${request.id}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurface,
                ),
            ) {
                Text(
                    text = stringResource(R.string.friends_reject),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun FriendRowCard(
    friend: BtuthContact,
    onOpenChat: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("friend_row_${friend.id}"),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(12.dp),
        onClick = onOpenChat,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                ContactAvatar(
                    initials = friend.initials,
                    tone = friend.tone,
                    isOnline = friend.isOnline,
                    size = 44.dp,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = friend.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = friend.handle,
                        style = MonoSmallStyle,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }

            IconButton(
                onClick = onOpenChat,
                modifier = Modifier.testTag("friend_chat_${friend.id}"),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = stringResource(R.string.nav_chats),
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BtuthContact
import com.example.model.BtuthUiState
import com.example.model.ChatThread
import com.example.ui.components.ContactAvatar
import com.example.ui.components.GlassCard
import com.example.ui.theme.BtuthThemeExtras
import com.example.ui.theme.MonoSmallStyle

@Composable
fun HomeScreen(
    uiState: BtuthUiState,
    bottomPadding: PaddingValues,
    onOpenChat: (String) -> Unit,
    onViewAllChats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val extended = BtuthThemeExtras.colors

    val contactMap = uiState.contacts.associateBy { it.id }
    val recentItems = uiState.threads.take(2).mapNotNull { thread ->
        contactMap[thread.contactId]?.let { contact -> contact to thread }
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
        // Hero Card with subtle flowing glass background art
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = extended.glassSurfaceElevated,
                border = BorderStroke(1.dp, extended.glassBorder),
                shadowElevation = 2.dp,
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_home_hero_bg_1797684566601),
                        contentDescription = stringResource(R.string.cd_hero_bg),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(if (uiState.isDarkTheme) 0.14f else 0.34f),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(extended.online.copy(alpha = 0.15f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_status_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extended.online,
                                )
                            }
                            Text(
                                text = stringResource(R.string.app_version_short),
                                style = MonoSmallStyle,
                                color = scheme.onSurfaceVariant,
                            )
                        }

                        Text(
                            text = stringResource(R.string.home_hero_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = scheme.onSurface,
                        )

                        Text(
                            text = stringResource(R.string.home_hero_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                    }
                }
            }
        }

        // Friend count from the authenticated user's Firestore friend list.
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
            ) {
                    Text(
                        text = stringResource(R.string.stat_friends),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = uiState.contacts.size.toString(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = scheme.primary,
                    )
            }
        }

        // Quick access to recent conversations
        if (recentItems.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.home_recent_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                    )
                    TextButton(
                        onClick = onViewAllChats,
                        modifier = Modifier.testTag("home_view_all_chats"),
                    ) {
                        Text(
                            text = stringResource(R.string.home_view_all),
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.primary,
                        )
                    }
                }
            }

            items(recentItems, key = { it.first.id }) { (contact, thread) ->
                HomeQuickChatCard(
                    contact = contact,
                    thread = thread,
                    onClick = { onOpenChat(contact.id) },
                )
            }
        }
    }
}

@Composable
private fun HomeQuickChatCard(
    contact: BtuthContact,
    thread: ChatThread,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(12.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ContactAvatar(
                initials = contact.initials,
                tone = contact.tone,
                isOnline = contact.isOnline,
                size = 46.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = thread.displayTimestamp,
                        style = MonoSmallStyle,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = thread.lastMessage?.text ?: thread.lastMessagePreview.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BtuthContact
import com.example.model.BtuthUiState
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.MessageKind
import com.example.ui.components.ContactAvatar
import com.example.ui.components.GlassCard
import com.example.ui.theme.BtuthThemeExtras
import com.example.ui.theme.MonoSmallStyle

@Composable
fun ChatsScreen(
    uiState: BtuthUiState,
    bottomPadding: PaddingValues,
    onSearchQueryChange: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onCloseChat: () -> Unit,
    onSendMessage: (String) -> Unit,
    onAttachClick: () -> Unit,
    onVoiceCall: (String) -> Unit,
    onVideoCall: (String) -> Unit,
    onToggleVoicePlayback: (ChatMessage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeContact = uiState.activeContact
    val activeThread = uiState.activeThread

    if (activeContact != null && activeThread != null) {
        BackHandler(onBack = onCloseChat)
    }

    AnimatedContent(
        targetState = activeContact != null && activeThread != null,
        transitionSpec = {
            fadeIn(tween(220)) togetherWith fadeOut(tween(160))
        },
        modifier = modifier.fillMaxSize(),
        label = "chats_view_transition",
    ) { showingChat ->
        if (showingChat && activeContact != null && activeThread != null) {
            ActiveChatView(
                contact = activeContact,
                thread = activeThread,
                playingVoiceMessageId = uiState.playingVoiceMessageId,
                bottomPadding = bottomPadding,
                onBack = onCloseChat,
                onSendMessage = onSendMessage,
                onAttachClick = onAttachClick,
                onVoiceCall = { onVoiceCall(activeContact.id) },
                onVideoCall = { onVideoCall(activeContact.id) },
                onToggleVoicePlayback = onToggleVoicePlayback,
            )
        } else {
            ChatListView(
                uiState = uiState,
                bottomPadding = bottomPadding,
                onSearchQueryChange = onSearchQueryChange,
                onOpenChat = onOpenChat,
            )
        }
    }
}

@Composable
private fun ChatListView(
    uiState: BtuthUiState,
    bottomPadding: PaddingValues,
    onSearchQueryChange: (String) -> Unit,
    onOpenChat: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val extended = BtuthThemeExtras.colors

    val contactMap = remember(uiState.contacts) { uiState.contacts.associateBy { it.id } }
    val headerContacts = remember(uiState.contacts) { uiState.contacts.take(4) }

    val filteredThreads by remember(uiState.threads, uiState.contacts, uiState.searchQuery) {
        derivedStateOf {
            val q = uiState.searchQuery.trim()
            uiState.threads.mapNotNull { thread ->
                val contact = contactMap[thread.contactId] ?: return@mapNotNull null
                if (q.isEmpty()) {
                    contact to thread
                } else {
                    val matchesName = contact.name.contains(q, ignoreCase = true) ||
                        contact.handle.contains(q, ignoreCase = true)
                    val matchesMessage = thread.messages.any { it.text.contains(q, ignoreCase = true) }
                    if (matchesName || matchesMessage) contact to thread else null
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Pill Search Field
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                color = extended.glassSurface,
                border = BorderStroke(1.dp, extended.glassBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (uiState.searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.chats_search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = scheme.onSurface,
                            ),
                            cursorBrush = SolidColor(scheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_search_input"),
                        )
                    }
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.testTag("clear_search_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Online Contacts Row (matches أحمد، سارة، خالد، نورة)
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp),
            ) {
                items(headerContacts, key = { it.id }) { contact ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenChat(contact.id) }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("online_contact_${contact.id}"),
                    ) {
                        ContactAvatar(
                            initials = contact.initials,
                            tone = contact.tone,
                            isOnline = contact.isOnline,
                            size = 50.dp,
                            showBorder = true,
                        )
                        Text(
                            text = contact.shortName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (contact.isOnline) scheme.onSurface else scheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (filteredThreads.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(28.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = stringResource(R.string.chats_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.chats_empty_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(filteredThreads, key = { it.first.id }) { (contact, thread) ->
                ChatRowCard(
                    contact = contact,
                    thread = thread,
                    onClick = { onOpenChat(contact.id) },
                )
            }
        }
    }
}

@Composable
private fun ChatRowCard(
    contact: BtuthContact,
    thread: ChatThread,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isTypingActive = contact.isTyping && thread.unreadCount > 0

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_row_${contact.id}"),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(14.dp),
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
                size = 50.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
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
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = thread.displayTimestamp,
                        style = MonoSmallStyle,
                        color = if (thread.unreadCount > 0) scheme.primary else scheme.onSurfaceVariant,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isTypingActive) {
                            stringResource(R.string.chat_typing)
                        } else {
                            thread.lastMessage?.text.orEmpty()
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isTypingActive) scheme.primary else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (thread.unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(scheme.primary)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = thread.unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onPrimary,
                            )
                        }
                    } else if (thread.lastMessage?.isOutgoing == true && thread.lastMessage?.isRead == true) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = stringResource(R.string.cd_read_receipt),
                            tint = scheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveChatView(
    contact: BtuthContact,
    thread: ChatThread,
    playingVoiceMessageId: String?,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onAttachClick: () -> Unit,
    onVoiceCall: () -> Unit,
    onVideoCall: () -> Unit,
    onToggleVoicePlayback: (ChatMessage) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val extended = BtuthThemeExtras.colors
    var draftText by rememberSaveable(contact.id) { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(thread.messages.size) {
        if (thread.messages.isNotEmpty()) {
            listState.animateScrollToItem(thread.messages.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomPadding.calculateBottomPadding() + 12.dp,
            ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(24.dp),
            color = extended.glassSurfaceElevated,
            border = BorderStroke(1.dp, extended.glassBorder),
            shadowElevation = 2.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Active Chat Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("close_chat_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(scheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = scheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        ContactAvatar(
                            initials = contact.initials,
                            tone = contact.tone,
                            isOnline = contact.isOnline,
                            size = 38.dp,
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Column {
                            Text(
                                text = contact.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(
                                    if (contact.isOnline) R.string.chat_status_online
                                    else R.string.chat_status_offline,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (contact.isOnline) extended.online else scheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onVoiceCall,
                            modifier = Modifier.testTag("chat_voice_call_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(scheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = stringResource(R.string.cd_voice_call),
                                    tint = scheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = onVideoCall,
                            modifier = Modifier.testTag("chat_video_call_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(scheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = stringResource(R.string.cd_video_call),
                                    tint = scheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = extended.glassBorder)

                // Messages List
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(thread.messages, key = { it.id }) { msg ->
                        MessageBubble(
                            message = msg,
                            isPlayingVoice = playingVoiceMessageId == msg.id,
                            onToggleVoice = { onToggleVoicePlayback(msg) },
                        )
                    }
                }

                // Composer Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = onAttachClick,
                        modifier = Modifier.testTag("attach_media_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(scheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AttachFile,
                                contentDescription = stringResource(R.string.cd_attach_media),
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        color = scheme.surface,
                        border = BorderStroke(1.dp, extended.glassBorder),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (draftText.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.chat_message_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant.copy(alpha = 0.72f),
                                )
                            }
                            BasicTextField(
                                value = draftText,
                                onValueChange = { draftText = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    color = scheme.onSurface,
                                ),
                                cursorBrush = SolidColor(scheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (draftText.isNotBlank()) {
                                            onSendMessage(draftText)
                                            draftText = ""
                                        }
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_message_input"),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (draftText.isNotBlank()) {
                                onSendMessage(draftText)
                                draftText = ""
                            }
                        },
                        modifier = Modifier.testTag("send_message_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(scheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.cd_send_message),
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    isPlayingVoice: Boolean,
    onToggleVoice: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isOutgoing = message.isOutgoing
    val bubbleColor = if (isOutgoing) scheme.primary else scheme.surfaceContainerHigh
    val textColor = if (isOutgoing) scheme.onPrimary else scheme.onSurface
    val metaColor = if (isOutgoing) scheme.onPrimary.copy(alpha = 0.85f) else scheme.onSurfaceVariant

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isOutgoing) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isOutgoing) 20.dp else 6.dp,
                bottomEnd = if (isOutgoing) 6.dp else 20.dp,
            ),
            color = bubbleColor,
            modifier = Modifier.widthIn(max = 280.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                when (message.kind) {
                    MessageKind.VOICE -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(textColor.copy(alpha = 0.16f))
                                    .clickable(onClick = onToggleVoice),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isPlayingVoice) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = message.text,
                                    tint = textColor,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = message.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textColor,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    listOf(6, 12, 8, 16, 10, 14, 7, 11, 6, 15, 9, 13).forEachIndexed { idx, h ->
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(h.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isPlayingVoice && idx < 7) textColor
                                                    else textColor.copy(alpha = 0.45f),
                                                )
                                                .align(Alignment.CenterVertically),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    MessageKind.DOCUMENT -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = textColor,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = textColor,
                            )
                        }
                    }

                    else -> {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = textColor,
                        )
                    }
                }

                Row(
                    modifier = Modifier.align(if (isOutgoing) Alignment.End else Alignment.Start),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = message.timestamp,
                        style = MonoSmallStyle,
                        color = metaColor,
                    )
                    if (isOutgoing && message.isRead) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = stringResource(R.string.cd_read_receipt),
                            tint = metaColor,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

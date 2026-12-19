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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.PresentToAll
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BtuthUiState
import com.example.model.CallFilter
import com.example.model.CallRecord
import com.example.model.CallType
import com.example.ui.components.ContactAvatar
import com.example.ui.components.GlassCard
import com.example.ui.theme.BtuthThemeExtras

@Composable
fun CallsScreen(
    uiState: BtuthUiState,
    bottomPadding: PaddingValues,
    onSelectFilter: (CallFilter) -> Unit,
    onStartCall: (contactId: String, isVideo: Boolean, isScreenShare: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val filteredCalls = remember(uiState.calls, uiState.callFilter) {
        when (uiState.callFilter) {
            CallFilter.ALL -> uiState.calls
            CallFilter.MISSED -> uiState.calls.filter { it.type == CallType.MISSED }
            CallFilter.VIDEO -> uiState.calls.filter {
                it.type == CallType.VIDEO || it.type == CallType.SCREEN_SHARE
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Filter Chips Row
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CallFilterChip(
                    label = stringResource(R.string.calls_filter_all),
                    selected = uiState.callFilter == CallFilter.ALL,
                    onClick = { onSelectFilter(CallFilter.ALL) },
                    testTag = "calls_filter_all",
                )
                CallFilterChip(
                    label = stringResource(R.string.calls_filter_video),
                    selected = uiState.callFilter == CallFilter.VIDEO,
                    onClick = { onSelectFilter(CallFilter.VIDEO) },
                    testTag = "calls_filter_video",
                )
                CallFilterChip(
                    label = stringResource(R.string.calls_filter_missed),
                    selected = uiState.callFilter == CallFilter.MISSED,
                    onClick = { onSelectFilter(CallFilter.MISSED) },
                    testTag = "calls_filter_missed",
                )
            }
        }

        if (filteredCalls.isEmpty()) {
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
                            imageVector = Icons.Rounded.Call,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = stringResource(R.string.calls_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.calls_empty_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(filteredCalls, key = { it.id }) { call ->
                CallRecordRow(
                    record = call,
                    onCallClick = {
                        onStartCall(
                            call.contactId,
                            call.type == CallType.VIDEO,
                            call.type == CallType.SCREEN_SHARE,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun CallFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val scheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
            )
        },
        shape = CircleShape,
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = scheme.primary,
            selectedLabelColor = scheme.onPrimary,
            containerColor = BtuthThemeExtras.colors.glassSurface,
            labelColor = scheme.onSurfaceVariant,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = BtuthThemeExtras.colors.glassBorder,
            selectedBorderColor = scheme.primary,
        ),
    )
}

@Composable
private fun CallRecordRow(
    record: CallRecord,
    onCallClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val extended = BtuthThemeExtras.colors

    val metaColor = when (record.type) {
        CallType.MISSED -> scheme.error
        CallType.VIDEO, CallType.SCREEN_SHARE -> extended.online
        CallType.AUDIO -> scheme.onSurfaceVariant
    }

    val actionIcon = when (record.type) {
        CallType.VIDEO -> Icons.Rounded.Videocam
        CallType.SCREEN_SHARE -> Icons.Rounded.PresentToAll
        CallType.AUDIO, CallType.MISSED -> Icons.Rounded.Call
    }

    val actionDesc = when (record.type) {
        CallType.VIDEO -> stringResource(R.string.cd_video_call)
        CallType.SCREEN_SHARE -> stringResource(R.string.action_screen_share)
        CallType.AUDIO, CallType.MISSED -> stringResource(R.string.cd_call_back)
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("call_row_${record.id}"),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(14.dp),
        onClick = onCallClick,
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
                    initials = record.initials,
                    tone = record.tone,
                    isOnline = false,
                    size = 46.dp,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = record.contactName,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = record.metaText,
                        style = MaterialTheme.typography.bodySmall,
                        color = metaColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = onCallClick,
                modifier = Modifier.testTag("call_action_${record.id}"),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(scheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = actionDesc,
                        tint = scheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

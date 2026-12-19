package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BtuthUiState
import com.example.ui.components.GlassCard
import com.example.ui.theme.BtuthThemeExtras
import com.example.ui.theme.MonoSmallStyle

@Composable
fun ProfileScreen(
    uiState: BtuthUiState,
    bottomPadding: PaddingValues,
    onOpenQualitySheet: () -> Unit,
    onToggleNotifications: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val extended = BtuthThemeExtras.colors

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
        // Profile Header Card (matches HTML)
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(22.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(scheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "أ ط",
                            style = MaterialTheme.typography.headlineMedium,
                            color = scheme.onPrimary,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.profile_display_name),
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.profile_handle),
                            style = MonoSmallStyle,
                            color = scheme.onSurfaceVariant,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = stringResource(R.string.cd_verified_email),
                                tint = extended.success,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = stringResource(R.string.profile_email_verified),
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.success,
                            )
                        }
                    }
                }
            }
        }

        // Settings Card (matches HTML rows + interactive controls)
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            ) {
                // Default Screen Share Quality
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenQualitySheet)
                        .padding(vertical = 12.dp)
                        .testTag("profile_quality_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.profile_default_quality),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = uiState.defaultQuality.label,
                        style = MonoSmallStyle,
                        color = scheme.primary,
                    )
                }

                HorizontalDivider(color = extended.glassBorder)

                // Notifications Toggle Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleNotifications)
                        .padding(vertical = 12.dp)
                        .testTag("profile_notifications_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.profile_notifications),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (uiState.notificationsEnabled) extended.success.copy(alpha = 0.15f)
                                else scheme.surfaceContainerHigh,
                            )
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (uiState.notificationsEnabled) R.string.profile_notifications_on
                                else R.string.profile_notifications_off,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.notificationsEnabled) extended.success else scheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = extended.glassBorder)

                // Dark Mode Toggle Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleTheme)
                        .padding(vertical = 12.dp)
                        .testTag("profile_theme_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.profile_dark_mode),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (uiState.isDarkTheme) scheme.primary.copy(alpha = 0.16f)
                                else scheme.surfaceContainerHigh,
                            )
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (uiState.isDarkTheme) R.string.profile_dark_on
                                else R.string.profile_dark_off,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.isDarkTheme) scheme.primary else scheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = extended.glassBorder)

                // Encryption Badge Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.profile_encryption_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.profile_encryption_value),
                        style = MonoSmallStyle,
                        color = extended.success,
                    )
                }

                HorizontalDivider(color = extended.glassBorder)

                // App Version Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.profile_app_version),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.app_version_full),
                        style = MonoSmallStyle,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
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
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
    onCheckUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onInstallUpdateFromFile: (android.net.Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val extended = BtuthThemeExtras.colors
    val apkPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let(onInstallUpdateFromFile)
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
        // Profile Header Card (matches HTML)
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(22.dp),
            ) {
                Column {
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
                            if (uiState.profilePhotoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = uiState.profilePhotoUrl,
                                    contentDescription = "صورة الملف الشخصي",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Text(
                                    text = uiState.profileName.trim()
                                        .split(Regex("\\s+"))
                                        .take(2)
                                        .mapNotNull { it.firstOrNull()?.toString() }
                                        .joinToString("")
                                        .ifBlank { "BT" },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = scheme.onPrimary,
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = uiState.profileName,
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.onSurface,
                            )
                            Text(
                                text = uiState.profileHandle.ifBlank { uiState.profileEmail },
                                style = MonoSmallStyle,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = "حساب محلي على هذا الجهاز",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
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

                HorizontalDivider(color = extended.glassBorder)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (uiState.updateAvailable) {
                        Text(
                            text = "يتوفر إصدار جديد ${uiState.updateVersionName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.primary,
                        )
                        TextButton(
                            onClick = onInstallUpdate,
                            enabled = !uiState.updateChecking,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (uiState.updateChecking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text("تنزيل وتثبيت التحديث")
                            }
                        }
                    } else {
                        TextButton(
                            onClick = onCheckUpdate,
                            enabled = !uiState.updateChecking,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (uiState.updateChecking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text("فحص التحديث")
                            }
                        }
                    }
                    TextButton(
                        onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive")) },
                        enabled = !uiState.updateChecking,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("اختيار APK مرسل للتحديث")
                    }
                    uiState.updateMessage?.let { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = extended.glassBorder)
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_sign_out"),
                ) {
                    Text("تسجيل الخروج", color = scheme.error)
                }
            }
        }
    }
}

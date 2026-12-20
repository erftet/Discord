package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.components.BtuthBackdrop

@Composable
fun AuthScreen(
    busy: Boolean,
    errorMessage: String?,
    isOnlineMode: Boolean,
    canUseLocalMode: Boolean,
    canUseOnlineMode: Boolean,
    isGoogleSignInEnabled: Boolean,
    onSignIn: (String, String) -> Unit,
    onCreateAccount: (String, String, String, String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onSelectLocalMode: () -> Unit,
    onSelectOnlineMode: () -> Unit,
) {
    var isCreatingAccount by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    BtuthBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                tonalElevation = 4.dp,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "BTUTH Connect",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = if (isOnlineMode) {
                            if (isCreatingAccount) "أنشئ حساباً متصلاً" else "سجّل الدخول إلى حسابك"
                        } else {
                            if (isCreatingAccount) "أنشئ حساباً محلياً" else "سجّل الدخول إلى حسابك المحلي"
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )

                    Text(
                        text = if (isOnlineMode) {
                            "حسابك متصل بخدمات Firebase. استخدم البريد واسم المستخدم نفسه لإرسال واستقبال طلبات الصداقة."
                        } else {
                            "حساب محلي على هذا الهاتف فقط. لا يستطيع إرسال طلبات صداقة عبر الإنترنت. اربط Firebase لتمكين الحسابات والطلبات الحقيقية."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )

                    if (isCreatingAccount) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("الاسم") },
                            singleLine = true,
                            enabled = !busy,
                        )
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it.lowercase().filter { char ->
                                char in 'a'..'z' || char in '0'..'9' || char == '.' || char == '_'
                            }.take(20) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("اسم المستخدم (3-20 حرفاً)") },
                            singleLine = true,
                            enabled = !busy,
                        )
                    }
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("البريد الإلكتروني") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        enabled = !busy,
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("كلمة المرور") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        enabled = !busy,
                    )

                    (validationError ?: errorMessage)?.let { message ->
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    Button(
                        onClick = {
                            validationError = when {
                                email.isBlank() || password.isBlank() -> "أدخل البريد الإلكتروني وكلمة المرور."
                                isCreatingAccount && displayName.isBlank() -> "أدخل اسمك."
                                isCreatingAccount && !username.matches(Regex("[a-z0-9._]{3,20}")) ->
                                    "اسم المستخدم يجب أن يتكون من 3 إلى 20 حرفاً أو رقماً."
                                password.length < 8 -> "يجب أن تتكون كلمة المرور من 8 أحرف على الأقل."
                                else -> null
                            }
                            if (validationError == null) {
                                if (isCreatingAccount) {
                                    onCreateAccount(email, password, displayName, username)
                                } else {
                                    onSignIn(email, password)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.height(20.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(if (isCreatingAccount) "إنشاء الحساب" else "تسجيل الدخول")
                        }
                    }

                    if (isGoogleSignInEnabled) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = onGoogleSignIn,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !busy,
                        ) {
                            Text("المتابعة باستخدام Google")
                        }
                    }

                    if (canUseLocalMode && isOnlineMode) {
                        androidx.compose.material3.TextButton(
                            onClick = onSelectLocalMode,
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("استخدام حساب محلي على هذا الهاتف")
                        }
                    } else if (canUseOnlineMode && !isOnlineMode) {
                        androidx.compose.material3.TextButton(
                            onClick = onSelectOnlineMode,
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("العودة إلى تسجيل الدخول عبر الإنترنت")
                        }
                    }

                    androidx.compose.material3.TextButton(
                        onClick = {
                            isCreatingAccount = !isCreatingAccount
                            validationError = null
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (isCreatingAccount) "لديك حساب؟ تسجيل الدخول" else "إنشاء حساب جديد")
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "© 2026 BTUTH. All Rights Reserved.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

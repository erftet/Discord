package com.example.data

import android.content.Context
import android.util.Patterns
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class LocalAccount(
    val email: String,
    val displayName: String,
    val username: String,
)

class LocalAccountStore(context: Context) {
    private val preferences = context.getSharedPreferences("local_accounts", Context.MODE_PRIVATE)

    fun currentAccount(): LocalAccount? {
        val accountKey = preferences.getString(KEY_ACTIVE_ACCOUNT, null) ?: return null
        return readAccount(accountKey)
    }

    fun createAccount(
        email: String,
        password: String,
        displayName: String,
        username: String,
    ): LocalAccount {
        val normalizedEmail = normalizeEmail(email)
        validateEmail(normalizedEmail)
        validatePassword(password)
        val cleanName = displayName.trim()
        require(cleanName.isNotEmpty()) { "أدخل اسمك." }
        val cleanUsername = username.trim().lowercase(Locale.ROOT)
        require(USERNAME_PATTERN.matches(cleanUsername)) {
            "اسم المستخدم يجب أن يتكون من 3 إلى 20 حرفاً أو رقماً."
        }

        val key = accountKey(normalizedEmail)
        check(readAccount(key) == null) { "يوجد حساب بهذا البريد على هذا الجهاز. سجّل الدخول بدلاً من ذلك." }
        check(preferences.all.keys
            .filter { it.startsWith(ACCOUNT_PREFIX) }
            .mapNotNull(::readAccount)
            .none { it.username.equals(cleanUsername, ignoreCase = true) }
        ) { "اسم المستخدم مستخدم بالفعل على هذا الجهاز." }

        val salt = PasswordHasher.newSalt()
        val accountJson = JSONObject()
            .put("email", normalizedEmail)
            .put("displayName", cleanName)
            .put("username", cleanUsername)
            .put("salt", PasswordHasher.encode(salt))
            .put("passwordHash", PasswordHasher.hash(password, salt))
            .toString()
        check(preferences.edit()
            .putString(key, accountJson)
            .putString(KEY_ACTIVE_ACCOUNT, key)
            .commit()
        ) { "تعذر حفظ الحساب على هذا الجهاز." }
        return LocalAccount(normalizedEmail, cleanName, cleanUsername)
    }

    fun signIn(email: String, password: String): LocalAccount {
        val normalizedEmail = normalizeEmail(email)
        validateEmail(normalizedEmail)
        val key = accountKey(normalizedEmail)
        val stored = preferences.getString(key, null)
            ?: throw IllegalArgumentException("لا يوجد حساب بهذا البريد على هذا الجهاز.")
        val account = JSONObject(stored)
        val salt = PasswordHasher.decode(account.getString("salt"))
        val expectedHash = account.getString("passwordHash")
        val actualHash = PasswordHasher.hash(password, salt)
        if (!MessageDigest.isEqual(expectedHash.toByteArray(Charsets.US_ASCII), actualHash.toByteArray(Charsets.US_ASCII))) {
            throw IllegalArgumentException("كلمة المرور غير صحيحة.")
        }
        check(preferences.edit().putString(KEY_ACTIVE_ACCOUNT, key).commit()) {
            "تعذر حفظ جلسة الدخول على هذا الجهاز."
        }
        return account.toLocalAccount()
    }

    fun signOut() {
        check(preferences.edit().remove(KEY_ACTIVE_ACCOUNT).commit()) {
            "تعذر تسجيل الخروج من هذا الجهاز."
        }
    }

    private fun readAccount(key: String): LocalAccount? {
        val stored = preferences.getString(key, null) ?: return null
        return runCatching { JSONObject(stored).toLocalAccount() }.getOrNull()
    }

    private fun JSONObject.toLocalAccount() = LocalAccount(
        email = getString("email"),
        displayName = getString("displayName"),
        username = getString("username"),
    )

    private fun normalizeEmail(email: String) = email.trim().lowercase(Locale.ROOT)

    private fun validateEmail(email: String) {
        require(Patterns.EMAIL_ADDRESS.matcher(email).matches()) { "أدخل بريداً إلكترونياً صحيحاً." }
    }

    private fun validatePassword(password: String) {
        require(password.length >= 8) { "كلمة المرور يجب أن تتكون من 8 أحرف على الأقل." }
    }

    private fun accountKey(email: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(email.toByteArray(Charsets.UTF_8))
        return ACCOUNT_PREFIX + digest.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    private companion object {
        const val KEY_ACTIVE_ACCOUNT = "active_account"
        const val ACCOUNT_PREFIX = "account_"
        val USERNAME_PATTERN = Regex("[a-z0-9._]{3,20}")
    }
}

internal object PasswordHasher {
    private const val ITERATIONS = 210_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_LENGTH_BYTES = 16
    private val secureRandom = SecureRandom()

    fun newSalt(): ByteArray = ByteArray(SALT_LENGTH_BYTES).also(secureRandom::nextBytes)

    fun hash(password: String, salt: ByteArray): String {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
            encode(key)
        } finally {
            spec.clearPassword()
        }
    }

    fun encode(bytes: ByteArray): String = bytes.joinToString("") {
        "%02x".format(it.toInt() and 0xff)
    }

    fun decode(value: String): ByteArray {
        require(value.length % 2 == 0 && value.all { it.digitToIntOrNull(16) != null }) {
            "بيانات الحساب المحلي غير صالحة."
        }
        return ByteArray(value.length / 2) { index ->
            value.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
    }
}

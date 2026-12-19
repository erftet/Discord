package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.Locale

data class AppUpdate(
    val versionName: String,
    val versionCode: Int,
    val downloadUrl: String,
    val sha256: String?,
)

class AppUpdateManager(private val context: Context) {
    private val client = OkHttpClient.Builder().build()

    suspend fun check(): AppUpdate? = withContext(Dispatchers.IO) {
        val jsonUrl = BuildConfig.BTUTH_UPDATE_JSON_URL.trim()
        if (jsonUrl.isEmpty()) {
            throw IllegalStateException("لم يتم ضبط رابط تحديث التطبيق.")
        }
        val response = client.newCall(
            Request.Builder().url(jsonUrl).header("Accept", "application/json").build(),
        ).execute()
        response.use {
            if (!it.isSuccessful) throw IllegalStateException("تعذر التحقق من التحديث (HTTP ${it.code}).")
            val json = JSONObject(it.body?.string().orEmpty())
            val update = AppUpdate(
                versionName = json.optString("versionName").trim(),
                versionCode = json.optInt("versionCode", 0),
                downloadUrl = json.optString("downloadUrl").trim(),
                sha256 = json.optString("sha256").trim().ifEmpty { null },
            )
            if (update.versionName.isEmpty() || update.versionCode <= 0 || update.downloadUrl.isEmpty()) {
                throw IllegalStateException("بيانات التحديث غير مكتملة.")
            }
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val currentCode = if (android.os.Build.VERSION.SDK_INT >= 28) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }
            if (update.versionCode <= currentCode) null else update
        }
    }

    suspend fun downloadAndOpen(update: AppUpdate) = withContext(Dispatchers.IO) {
        val response = client.newCall(Request.Builder().url(update.downloadUrl).build()).execute()
        response.use {
            if (!it.isSuccessful) throw IllegalStateException("تعذر تنزيل التحديث (HTTP ${it.code}).")
            val body = it.body ?: throw IllegalStateException("الرد لا يحتوي ملف APK.")
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apk = File(dir, "BTUTH-Connect-${update.versionName}.apk")
            apk.delete()
            val digest = if (update.sha256 != null) MessageDigest.getInstance("SHA-256") else null
            apk.outputStream().use { output ->
                body.byteStream().use { input ->
                    val buffer = ByteArray(128 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        if (digest != null) digest.update(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            update.sha256?.let { expected ->
                val actual = digest?.digest()?.joinToString("") {
                    "%02x".format(Locale.ROOT, it.toInt() and 0xff)
                }
                if (!actual.equals(expected.lowercase(Locale.ROOT), ignoreCase = true)) {
                    apk.delete()
                    throw IllegalStateException("فشل التحقق من سلامة ملف التحديث.")
                }
            }
            return@withContext apk
        }
    }

    fun openInstaller(apk: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apk,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        context.startActivity(intent)
    }

    suspend fun installFromUri(uri: Uri) = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apk = File(dir, "BTUTH-Connect-received.apk")
        apk.delete()
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("تعذر قراءة ملف التحديث المرسل.")
        input.use { source ->
            apk.outputStream().use { target ->
                source.copyTo(target)
                target.flush()
            }
        }
        val archiveInfo = context.packageManager.getPackageArchiveInfo(
            apk.absolutePath,
            android.content.pm.PackageManager.GET_META_DATA,
        ) ?: throw IllegalStateException("الملف المحدد ليس APK صالحاً.")
        if (archiveInfo.packageName != context.packageName) {
            apk.delete()
            throw IllegalStateException("ملف التحديث يخص تطبيقاً آخر، وليس BTUTH Connect.")
        }
        val installedCode = if (android.os.Build.VERSION.SDK_INT >= 28) {
            context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionCode.toLong()
        }
        val incomingCode = if (android.os.Build.VERSION.SDK_INT >= 28) {
            archiveInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archiveInfo.versionCode.toLong()
        }
        if (incomingCode < installedCode) {
            apk.delete()
            throw IllegalStateException("هذا الإصدار أقدم من الإصدار المثبت حاليًا.")
        }
        return@withContext apk
    }
}

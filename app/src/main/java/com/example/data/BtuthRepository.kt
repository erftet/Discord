package com.example.data

import android.content.Context
import com.example.model.AvatarTone
import com.example.model.BtuthContact
import com.example.model.CallRecord
import com.example.model.CallType
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.FriendRequest
import com.example.model.MessageKind
import com.example.model.ScreenShareQuality

class BtuthPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("btuth_connect_prefs", Context.MODE_PRIVATE)

    fun isDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, false)
    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
    }

    fun isNotificationsEnabled(): Boolean = prefs.getBoolean(KEY_NOTIFICATIONS, true)
    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS, enabled).apply()
    }

    fun getScreenShareQuality(): ScreenShareQuality {
        val raw = prefs.getString(KEY_QUALITY, ScreenShareQuality.FHD_60.name)
        return ScreenShareQuality.entries.find { it.name == raw } ?: ScreenShareQuality.FHD_60
    }

    fun setScreenShareQuality(quality: ScreenShareQuality) {
        prefs.edit().putString(KEY_QUALITY, quality.name).apply()
    }

    private companion object {
        const val KEY_DARK_THEME = "dark_theme"
        const val KEY_NOTIFICATIONS = "notifications_enabled"
        const val KEY_QUALITY = "screen_share_quality"
    }
}

object BtuthSeedData {
    fun contacts(): List<BtuthContact> = listOf(
        BtuthContact(
            id = "ahmed",
            name = "أحمد المنصور",
            shortName = "أحمد",
            initials = "أ م",
            handle = "@ahmed_m",
            isOnline = true,
            isTyping = true,
            tone = AvatarTone.SECONDARY,
        ),
        BtuthContact(
            id = "sara",
            name = "سارة العتيبي",
            shortName = "سارة",
            initials = "س ع",
            handle = "@sara_otaibi",
            isOnline = true,
            tone = AvatarTone.PRIMARY,
        ),
        BtuthContact(
            id = "khalid",
            name = "خالد الدوسري",
            shortName = "خالد",
            initials = "خ د",
            handle = "@khalid_d",
            isOnline = true,
            tone = AvatarTone.TERTIARY,
        ),
        BtuthContact(
            id = "noura",
            name = "نورة القحطاني",
            shortName = "نورة",
            initials = "ن ق",
            handle = "@noura_q",
            isOnline = false,
            tone = AvatarTone.NEUTRAL,
        ),
        BtuthContact(
            id = "faisal",
            name = "فيصل الحربي",
            shortName = "فيصل",
            initials = "ف ح",
            handle = "@faisal_h",
            isOnline = true,
            tone = AvatarTone.SECONDARY,
        ),
        BtuthContact(
            id = "lina",
            name = "لينا السالم",
            shortName = "لينا",
            initials = "ل س",
            handle = "@lina_s",
            isOnline = true,
            tone = AvatarTone.PRIMARY,
        ),
        BtuthContact(
            id = "omar",
            name = "عمر الشمري",
            shortName = "عمر",
            initials = "ع ش",
            handle = "@omar_sh",
            isOnline = true,
            tone = AvatarTone.TERTIARY,
        ),
        BtuthContact(
            id = "reem",
            name = "ريم الزهراني",
            shortName = "ريم",
            initials = "ر ز",
            handle = "@reem_z",
            isOnline = true,
            tone = AvatarTone.SECONDARY,
        ),
    )

    fun threads(): List<ChatThread> = listOf(
        ChatThread(
            contactId = "ahmed",
            unreadCount = 3,
            lastTimestampOverride = "12:41",
            messages = listOf(
                ChatMessage(
                    id = "m1",
                    text = "مرحباً! هل نبدأ مشاركة الشاشة بدقة 1080p الآن؟",
                    timestamp = "12:39",
                    isOutgoing = false,
                    isRead = true,
                ),
                ChatMessage(
                    id = "m2",
                    text = "نعم، الصوت والصورة واضحان جداً.",
                    timestamp = "12:40",
                    isOutgoing = true,
                    isRead = true,
                ),
            ),
        ),
        ChatThread(
            contactId = "sara",
            unreadCount = 0,
            lastTimestampOverride = "11:50",
            messages = listOf(
                ChatMessage(
                    id = "m3",
                    text = "أرسلت لك ملف العرض التقديمي للمراجعة",
                    timestamp = "11:50",
                    isOutgoing = true,
                    isRead = true,
                    kind = MessageKind.DOCUMENT,
                ),
            ),
        ),
        ChatThread(
            contactId = "khalid",
            unreadCount = 1,
            lastTimestampOverride = "أمس",
            messages = listOf(
                ChatMessage(
                    id = "m4",
                    text = "رسالة صوتية (0:24)",
                    timestamp = "أمس",
                    isOutgoing = false,
                    isRead = false,
                    kind = MessageKind.VOICE,
                    voiceDurationSeconds = 24,
                ),
            ),
        ),
    )

    fun calls(): List<CallRecord> = listOf(
        CallRecord(
            id = "c1",
            contactId = "ahmed",
            contactName = "أحمد المنصور",
            initials = "أ م",
            tone = AvatarTone.SECONDARY,
            type = CallType.VIDEO,
            metaText = "مكالمة فيديو • 08:14",
        ),
        CallRecord(
            id = "c2",
            contactId = "khalid",
            contactName = "خالد الدوسري",
            initials = "خ د",
            tone = AvatarTone.ERROR,
            type = CallType.MISSED,
            metaText = "مكالمة فائتة • 10:15",
        ),
    )

    fun friendRequests(): List<FriendRequest> = listOf(
        FriendRequest(
            id = "fr1",
            name = "مازن الراشد",
            shortName = "مازن",
            initials = "م ر",
            handle = "@mazen_r",
            tone = AvatarTone.SECONDARY,
        ),
    )
}

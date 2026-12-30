package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MemberRole {
    OWNER, MOD, MEMBER;

    companion object {
        fun fromRaw(raw: String?): MemberRole = entries.firstOrNull { it.name == raw } ?: MEMBER
    }
}

enum class RoomPrivacy {
    PUBLIC, PRIVATE;

    companion object {
        fun fromRaw(raw: String?): RoomPrivacy = entries.firstOrNull { it.name == raw } ?: PUBLIC
    }
}

enum class MessageKind {
    TEXT, VOICE, IMAGE, FILE, SYSTEM;

    companion object {
        fun fromRaw(raw: String?): MessageKind = entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

enum class AlertKind {
    MESSAGE, ROOM, ADMIN, INVITE, SYSTEM;

    companion object {
        fun fromRaw(raw: String?): AlertKind = entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarPreset: Long = 0L,
    val avatarThumbBase64: String = "",
    val accentTheme: String = "CRIMSON",
    val role: String = "MEMBER",
    val onlineStatus: String = "ONLINE",
    val inviteCodeUsed: String = "",
    val banned: Boolean = false,
    val vaultReady: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserSecret(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val dob: String = "",
    val darkMode: Boolean = true,
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InviteCode(
    @DocumentId val id: String = "",
    val code: String = "",
    val label: String = "",
    val active: Boolean = true,
    val redeemedByUid: String = "",
    val redeemedByName: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val privacy: String = "PUBLIC",
    val creatorUid: String = "",
    val creatorName: String = "",
    val roomKeySeed: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: List<String> = emptyList(),
    val moderatorUids: List<String> = emptyList(),
    val bannedUids: List<String> = emptyList(),
    val announcement: String = "",
    val slowModeSec: Long = 0L,
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    val accentTheme: String = "CRIMSON",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class EncryptedMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val roomPrivacy: String = "PUBLIC",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = "MEMBER",
    val senderAccent: String = "CRIMSON",
    val msgType: String = "TEXT",
    val cipherText: String = "",
    val iv: String = "",
    val cipherTag: String = "",
    val mediaName: String = "",
    val mediaMime: String = "",
    val mediaSizeBytes: Long = 0L,
    val voiceDurationMs: Long = 0L,
    val waveformBars: List<Long> = emptyList(),
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class DecryptedMessage(
    val raw: EncryptedMessage,
    val plainText: String?,
    val decryptedBytes: ByteArray?,
    val locked: Boolean,
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val targetUid: String = "",
    val title: String = "",
    val body: String = "",
    val kind: String = "MESSAGE",
    val roomId: String = "",
    val read: Boolean = false,
    val senderUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VaultConfig(
    @DocumentId val id: String = "",
    val ownerName: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class GeminiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val hasImage: Boolean = false,
    val streaming: Boolean = false,
    val error: Boolean = false,
)

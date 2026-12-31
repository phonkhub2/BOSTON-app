package com.example.data

import com.example.core.CryptoVault
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

const val OWNER_EMAIL = "sunil.msc1974@gmail.com"

class BostonRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, expectedUid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: (error as? Exception)
            if (root != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(root, op, path)
            }
            throw error
        }

    fun isCurrentEmailVerifiedOwner(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(OWNER_EMAIL, ignoreCase = true)
    }

    suspend fun ensureNetworkEnabled() {
        try {
            db.enableNetwork().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal: Firestore SDK will keep retrying automatically
        }
    }

    // --- Profiles ---

    fun observeMyProfile(uid: String): Flow<UserProfile?> =
        db.collection("profiles").document(uid)
            .snapshots()
            .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.GET, "profiles/$uid", uid)

    fun observeAllProfiles(uid: String): Flow<List<UserProfile>> =
        db.collection("profiles")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayName.lowercase() }
            }
            .logAndRethrow(OperationType.LIST, "profiles", uid)

    fun observeMySecret(uid: String): Flow<UserSecret?> =
        db.collection("secrets").document(uid)
            .snapshots()
            .map { snap -> snap.toObject(UserSecret::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.GET, "secrets/$uid", uid)

    suspend fun completeMemberOnboarding(
        displayName: String,
        inviteCode: String,
        password: String,
        dob: String,
        accentTheme: String,
        avatarPreset: Long,
        bio: String,
    ): Result<Unit> = runCatchingFirestore(OperationType.CREATE, "profiles") {
        val uid = requireUserId()
        val email = auth.currentUser?.email.orEmpty()
        val cleanName = displayName.trim().take(40)
        val cleanDob = dob.trim().take(16)
        require(cleanName.length >= 2) { "Username must be at least 2 characters." }
        require(cleanDob.length == 10 && Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(cleanDob)) {
            "Select a valid Date of Birth (YYYY-MM-DD)."
        }
        require(password.length >= 4) { "Password must be at least 4 characters." }

        val cleanCode = inviteCode.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        require(cleanCode.length >= 4) { "Enter a valid invite code (e.g. BOSTON_1234)." }

        val inviteRef = db.collection("invites").document(cleanCode)
        val inviteSnap = inviteRef.get().await()
        if (!inviteSnap.exists()) {
            throw IllegalArgumentException("Invite code $cleanCode not found.")
        }
        val invite = inviteSnap.toObject(InviteCode::class.java)
            ?: throw IllegalArgumentException("Invite code invalid.")
        if (!invite.active || invite.redeemedByUid.isNotBlank()) {
            throw IllegalArgumentException("Invite code $cleanCode has already been used or revoked.")
        }

        val pwRecord = CryptoVault.hashPassword(password)
        val batch = db.batch()
        batch.update(
            inviteRef,
            mapOf(
                "active" to false,
                "redeemedByUid" to uid,
                "redeemedByName" to cleanName,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.set(
            db.collection("profiles").document(uid),
            mapOf(
                "uid" to uid,
                "displayName" to cleanName,
                "bio" to bio.trim().take(200),
                "avatarPreset" to avatarPreset.coerceIn(0L, 5L),
                "accentTheme" to accentTheme,
                "role" to "MEMBER",
                "onlineStatus" to "ONLINE",
                "inviteCodeUsed" to cleanCode,
                "banned" to false,
                "vaultReady" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.set(
            db.collection("secrets").document(uid),
            mapOf(
                "uid" to uid,
                "email" to email,
                "passwordHash" to pwRecord.hash,
                "passwordSalt" to pwRecord.salt,
                "dob" to cleanDob,
                "darkMode" to true,
                "notificationsEnabled" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.commit().await()
    }

    suspend fun completeOwnerSetup(
        ownerPasskeyName: String,
        password: String,
        dob: String,
        accentTheme: String,
    ): Result<Unit> = runCatchingFirestore(OperationType.CREATE, "vault_config/owner") {
        val uid = requireUserId()
        if (!isCurrentEmailVerifiedOwner()) {
            throw IllegalStateException("Only the verified owner Google account can claim owner privileges.")
        }
        val cleanName = ownerPasskeyName.trim().take(40)
        val cleanDob = dob.trim().take(16)
        require(cleanName.length >= 2) { "Owner username must be at least 2 characters." }
        require(cleanDob.length == 10 && Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(cleanDob)) {
            "Select a valid Date of Birth (YYYY-MM-DD)."
        }
        require(password.length >= 4) { "Password must be at least 4 characters." }

        val email = auth.currentUser?.email.orEmpty()
        val pwRecord = CryptoVault.hashPassword(password)
        val batch = db.batch()
        batch.set(
            db.collection("admins").document(uid),
            mapOf(
                "uid" to uid,
                "label" to cleanName,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.set(
            db.collection("vault_config").document("owner"),
            mapOf(
                "ownerName" to cleanName,
                "passwordHash" to pwRecord.hash,
                "passwordSalt" to pwRecord.salt,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.set(
            db.collection("profiles").document(uid),
            mapOf(
                "uid" to uid,
                "displayName" to cleanName,
                "bio" to "Vault Host & Creator",
                "avatarPreset" to 0L,
                "accentTheme" to accentTheme,
                "role" to "OWNER",
                "onlineStatus" to "HOST LIVE",
                "inviteCodeUsed" to "OWNER_KEY",
                "banned" to false,
                "vaultReady" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.set(
            db.collection("secrets").document(uid),
            mapOf(
                "uid" to uid,
                "email" to email,
                "passwordHash" to pwRecord.hash,
                "passwordSalt" to pwRecord.salt,
                "dob" to cleanDob,
                "darkMode" to true,
                "notificationsEnabled" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.commit().await()
    }

    suspend fun updateMyProfile(
        bio: String,
        avatarPreset: Long,
        accentTheme: String,
        onlineStatus: String,
        avatarThumbBase64: String? = null,
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "profiles") {
        val uid = requireUserId()
        val map = mutableMapOf<String, Any>(
            "bio" to bio.trim().take(200),
            "avatarPreset" to avatarPreset.coerceIn(0L, 5L),
            "accentTheme" to accentTheme,
            "onlineStatus" to onlineStatus.trim().take(40),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (avatarThumbBase64 != null) {
            map["avatarThumbBase64"] = avatarThumbBase64.take(195_000)
        }
        db.collection("profiles").document(uid).update(map).await()
    }

    suspend fun updateMyPassword(newPassword: String): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "secrets") {
            val uid = requireUserId()
            require(newPassword.length >= 4) { "Password must be at least 4 characters." }
            val rec = CryptoVault.hashPassword(newPassword)
            db.collection("secrets").document(uid).update(
                mapOf(
                    "passwordHash" to rec.hash,
                    "passwordSalt" to rec.salt,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun updateMyPreferences(darkMode: Boolean, notificationsEnabled: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "secrets") {
            val uid = requireUserId()
            db.collection("secrets").document(uid).update(
                mapOf(
                    "darkMode" to darkMode,
                    "notificationsEnabled" to notificationsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    // --- Owner God Mode ---

    suspend fun ownerUpdateProfile(
        targetUid: String,
        displayName: String,
        bio: String,
        accentTheme: String,
        role: String,
        banned: Boolean,
        onlineStatus: String,
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "profiles/$targetUid") {
        requireUserId()
        val cleanName = displayName.trim().take(40)
        require(cleanName.length >= 2) { "Name must be at least 2 characters." }
        db.collection("profiles").document(targetUid).update(
            mapOf(
                "displayName" to cleanName,
                "bio" to bio.trim().take(200),
                "accentTheme" to accentTheme,
                "role" to role,
                "banned" to banned,
                "onlineStatus" to onlineStatus.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun ownerDeleteProfile(targetUid: String): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "profiles/$targetUid") {
            requireUserId()
            db.collection("profiles").document(targetUid).delete().await()
        }

    fun observeInvites(uid: String): Flow<List<InviteCode>> =
        db.collection("invites")
            .snapshots()
            .map { snap ->
                snap.toObjects(InviteCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "invites", uid)

    suspend fun generateInvites(prefix: String, label: String, count: Int): Result<List<String>> =
        runCatchingFirestore(OperationType.CREATE, "invites") {
            val uid = requireUserId()
            val safeCount = count.coerceIn(1, 25)
            val generated = mutableListOf<String>()
            val batch = db.batch()
            val cleanLabel = label.trim().ifBlank { "Squad Passkey" }.take(80)
            repeat(safeCount) {
                var code = CryptoVault.generateInviteCode(prefix)
                while (generated.contains(code)) code = CryptoVault.generateInviteCode(prefix)
                generated.add(code)
                val ref = db.collection("invites").document(code)
                batch.set(
                    ref,
                    mapOf(
                        "code" to code,
                        "label" to cleanLabel,
                        "active" to true,
                        "redeemedByUid" to "",
                        "redeemedByName" to "",
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            generated
        }

    suspend fun setInviteActive(codeId: String, active: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "invites/$codeId") {
            requireUserId()
            db.collection("invites").document(codeId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun deleteInvite(codeId: String): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "invites/$codeId") {
            requireUserId()
            db.collection("invites").document(codeId).delete().await()
        }

    // --- Rooms ---

    fun observeRooms(uid: String): Flow<List<ChatRoom>> =
        db.collection("rooms")
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "rooms", uid)

    suspend fun createRoom(
        name: String,
        description: String,
        privacy: RoomPrivacy,
        password: String,
        creatorName: String,
        accentTheme: String,
    ): Result<String> = runCatchingFirestore(OperationType.CREATE, "rooms") {
        val uid = requireUserId()
        val cleanName = name.trim().take(50)
        require(cleanName.length >= 2) { "Room name must be at least 2 characters." }
        if (privacy == RoomPrivacy.PRIVATE) {
            require(password.length >= 4) { "Private room password must be at least 4 characters." }
        }
        val roomId = "room_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val keySeed = CryptoVault.generateRoomSeed()
        val map = mutableMapOf<String, Any>(
            "name" to cleanName,
            "description" to description.trim().take(240),
            "privacy" to privacy.name,
            "creatorUid" to uid,
            "creatorName" to creatorName.trim().take(40).ifBlank { "Member" },
            "participantUids" to listOf(uid),
            "participantNames" to listOf(creatorName.trim().take(40).ifBlank { "Member" }),
            "moderatorUids" to listOf(uid),
            "bannedUids" to emptyList<String>(),
            "announcement" to "",
            "slowModeSec" to 0L,
            "lastMessagePreview" to "E2EE room created",
            "messageCount" to 0L,
            "accentTheme" to accentTheme,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (privacy == RoomPrivacy.PRIVATE) {
            val pw = CryptoVault.hashPassword(password)
            map["passwordHash"] = pw.hash
            map["passwordSalt"] = pw.salt
            // Encrypted seed unlocked by room password (no plaintext password stored!)
            map["roomKeySeed"] = ""
        } else {
            map["roomKeySeed"] = keySeed
            map["passwordHash"] = ""
            map["passwordSalt"] = ""
        }
        db.collection("rooms").document(roomId).set(map).await()
        roomId
    }

    suspend fun joinRoom(
        room: ChatRoom,
        displayName: String,
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "rooms/${room.id}") {
        val uid = requireUserId()
        if (uid in room.bannedUids && !isCurrentEmailVerifiedOwner()) {
            throw IllegalStateException("You are banned from this room.")
        }
        val newUids = (room.participantUids + uid).distinct().take(100)
        val cleanName = displayName.trim().take(40).ifBlank { "Member" }
        val newNames = (room.participantNames + cleanName).distinct().take(100)
        db.collection("rooms").document(room.id).update(
            mapOf(
                "participantUids" to newUids,
                "participantNames" to newNames,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        // Grant new member access to recent messages so E2EE history syncs cleanly
        val recentMsgs = db.collection("rooms").document(room.id)
            .collection("messages")
            .limit(40)
            .get()
            .await()
        if (!recentMsgs.isEmpty) {
            val batch = db.batch()
            recentMsgs.documents.forEach { doc ->
                batch.update(doc.reference, "memberUids", FieldValue.arrayUnion(uid))
            }
            try {
                batch.commit().await()
            } catch (_: Exception) {
                // Non-fatal if user joined mid-rotation
            }
        }
    }

    suspend fun updateRoomAdminSettings(
        roomId: String,
        announcement: String,
        slowModeSec: Long,
        newPassword: String? = null,
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "rooms/$roomId") {
        requireUserId()
        val updates = mutableMapOf<String, Any>(
            "announcement" to announcement.trim().take(280),
            "slowModeSec" to slowModeSec.coerceIn(0L, 300L),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!newPassword.isNullOrBlank()) {
            require(newPassword.length >= 4) { "Room password must be at least 4 characters." }
            val pw = CryptoVault.hashPassword(newPassword)
            updates["passwordHash"] = pw.hash
            updates["passwordSalt"] = pw.salt
        }
        db.collection("rooms").document(roomId).update(updates).await()
    }

    suspend fun updateRoomMemberRole(
        room: ChatRoom,
        targetUid: String,
        targetName: String,
        action: String, // PROMOTE, DEMOTE, KICK, BAN, UNBAN
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "rooms/${room.id}") {
        requireUserId()
        var uids = room.participantUids.toMutableList()
        var names = room.participantNames.toMutableList()
        var mods = room.moderatorUids.toMutableList()
        var banned = room.bannedUids.toMutableList()
        when (action) {
            "PROMOTE" -> if (!mods.contains(targetUid)) mods.add(targetUid)
            "DEMOTE" -> mods.remove(targetUid)
            "KICK" -> {
                uids.remove(targetUid)
                names.remove(targetName)
                mods.remove(targetUid)
            }
            "BAN" -> {
                uids.remove(targetUid)
                names.remove(targetName)
                mods.remove(targetUid)
                if (!banned.contains(targetUid)) banned.add(targetUid)
            }
            "UNBAN" -> banned.remove(targetUid)
        }
        db.collection("rooms").document(room.id).update(
            mapOf(
                "participantUids" to uids.take(100),
                "participantNames" to names.take(100),
                "moderatorUids" to mods.take(50),
                "bannedUids" to banned.take(100),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun deleteRoom(roomId: String): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "rooms/$roomId") {
            requireUserId()
            db.collection("rooms").document(roomId).delete().await()
        }

    // --- Messages ---

    fun observeRoomMessages(
        room: ChatRoom,
        currentUid: String,
        isOwner: Boolean,
    ): Flow<List<EncryptedMessage>> {
        val base = db.collection("rooms").document(room.id).collection("messages")
        val query = when {
            isOwner -> base
            room.privacy == RoomPrivacy.PUBLIC.name -> base.whereEqualTo("roomPrivacy", "PUBLIC")
            else -> base.whereArrayContains("memberUids", currentUid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(EncryptedMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "rooms/${room.id}/messages", currentUid)
    }

    suspend fun sendEncryptedMessage(
        room: ChatRoom,
        senderProfile: UserProfile,
        msgType: MessageKind,
        cipherText: String,
        iv: String,
        cipherTag: String,
        previewLabel: String,
        mediaName: String = "",
        mediaMime: String = "",
        mediaSizeBytes: Long = 0L,
        voiceDurationMs: Long = 0L,
        waveformBars: List<Int> = emptyList(),
    ): Result<Unit> = runCatchingFirestore(OperationType.CREATE, "rooms/${room.id}/messages") {
        val uid = requireUserId()
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val members = (room.participantUids + uid).distinct().take(100)
        val payload = mapOf(
            "roomId" to room.id,
            "roomPrivacy" to room.privacy,
            "senderUid" to uid,
            "senderName" to senderProfile.displayName.ifBlank { "Member" }.take(40),
            "senderRole" to senderProfile.role.ifBlank { "MEMBER" },
            "senderAccent" to senderProfile.accentTheme.ifBlank { "CRIMSON" },
            "msgType" to msgType.name,
            "cipherText" to cipherText,
            "iv" to iv,
            "cipherTag" to cipherTag.take(64),
            "mediaName" to mediaName.take(160),
            "mediaMime" to mediaMime.take(100),
            "mediaSizeBytes" to mediaSizeBytes.coerceIn(0L, 20_000_000L),
            "voiceDurationMs" to voiceDurationMs.coerceIn(0L, 120_000L),
            "waveformBars" to waveformBars.take(64),
            "memberUids" to members,
            "createdAt" to FieldValue.serverTimestamp(),
        )
        val batch = db.batch()
        batch.set(
            db.collection("rooms").document(room.id).collection("messages").document(msgId),
            payload
        )
        batch.update(
            db.collection("rooms").document(room.id),
            mapOf(
                "lastMessagePreview" to previewLabel.take(150),
                "messageCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
        // Fan out lightweight real-time notifications to up to 10 other room participants
        members.filter { it != uid }.take(10).forEach { targetUid ->
            val notifId = "n_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            batch.set(
                db.collection("notifications").document(targetUid).collection("items").document(notifId),
                mapOf(
                    "targetUid" to targetUid,
                    "title" to room.name.take(90),
                    "body" to "${senderProfile.displayName}: $previewLabel".take(280),
                    "kind" to AlertKind.MESSAGE.name,
                    "roomId" to room.id,
                    "read" to false,
                    "senderUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
        }
        batch.commit().await()
    }

    suspend fun deleteMessage(roomId: String, messageId: String): Result<Unit> =
        runCatchingFirestore(OperationType.DELETE, "rooms/$roomId/messages/$messageId") {
            requireUserId()
            db.collection("rooms").document(roomId).collection("messages").document(messageId).delete().await()
        }

    // --- Notifications ---

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> =
        db.collection("notifications").document(uid).collection("items")
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "notifications/$uid/items", uid)

    suspend fun markNotificationRead(uid: String, notifId: String): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "notifications/$uid/items/$notifId") {
            requireUserId()
            db.collection("notifications").document(uid).collection("items").document(notifId)
                .update("read", true).await()
        }

    suspend fun markAllNotificationsRead(uid: String, items: List<NotificationItem>): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "notifications/$uid/items") {
            requireUserId()
            val unread = items.filter { !it.read && it.id.isNotBlank() }.take(40)
            if (unread.isEmpty()) return@runCatchingFirestore
            val batch = db.batch()
            unread.forEach { n ->
                batch.update(
                    db.collection("notifications").document(uid).collection("items").document(n.id),
                    "read",
                    true
                )
            }
            batch.commit().await()
        }

    private suspend fun <T> runCatchingFirestore(
        op: OperationType,
        path: String,
        block: suspend () -> T,
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}

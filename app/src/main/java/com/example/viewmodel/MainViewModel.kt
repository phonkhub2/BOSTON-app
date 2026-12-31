package com.example.viewmodel

import android.content.Context
import android.util.Base64
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.CryptoVault
import com.example.core.LocalPrefs
import com.example.core.NotificationHelper
import com.example.core.PreferencesStore
import com.example.data.BostonRepository
import com.example.data.ChatRoom
import com.example.data.DecryptedMessage
import com.example.data.EncryptedMessage
import com.example.data.InviteCode
import com.example.data.MemberRole
import com.example.data.MessageKind
import com.example.data.NotificationItem
import com.example.data.RoomPrivacy
import com.example.data.UserProfile
import com.example.data.UserSecret
import com.example.ui.theme.AccentTheme
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"

class MainViewModel(
    private val repository: BostonRepository,
    private val prefsStore: PreferencesStore,
    private val currentUserId: String,
) : ViewModel() {

    val localPrefs: StateFlow<LocalPrefs> = prefsStore.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LocalPrefs()
    )

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    private val _profileLoaded = MutableStateFlow(false)
    val profileLoaded: StateFlow<Boolean> = _profileLoaded.asStateFlow()

    private val _secret = MutableStateFlow<UserSecret?>(null)
    val secret: StateFlow<UserSecret?> = _secret.asStateFlow()

    private val _allProfiles = MutableStateFlow<List<UserProfile>>(emptyList())
    val allProfiles: StateFlow<List<UserProfile>> = _allProfiles.asStateFlow()

    private val _rooms = MutableStateFlow<List<ChatRoom>>(emptyList())
    val rooms: StateFlow<List<ChatRoom>> = _rooms.asStateFlow()

    private val _invites = MutableStateFlow<List<InviteCode>>(emptyList())
    val invites: StateFlow<List<InviteCode>> = _invites.asStateFlow()

    private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    private val _messages = MutableStateFlow<List<DecryptedMessage>>(emptyList())
    val messages: StateFlow<List<DecryptedMessage>> = _messages.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _isErrorBanner = MutableStateFlow(false)
    val isErrorBanner: StateFlow<Boolean> = _isErrorBanner.asStateFlow()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _liveConnected = MutableStateFlow(true)
    val liveConnected: StateFlow<Boolean> = _liveConnected.asStateFlow()

    // In-memory unlocked room keys (private room passphrase entered this session)
    private val unlockedRoomSecrets = mutableMapOf<String, String>()
    private var profileJob: Job? = null
    private var secretJob: Job? = null
    private var allProfilesJob: Job? = null
    private var roomsJob: Job? = null
    private var notificationsJob: Job? = null
    private var invitesJob: Job? = null
    private var messageJob: Job? = null
    private var lastObservedMessagesAsOwner: Boolean? = null
    private var pendingOpenRoomId: String? = null
    private val seenNotifIds = mutableSetOf<String>()

    val isEmailVerifiedOwner: Boolean
        get() = repository.isCurrentEmailVerifiedOwner()

    val isOwner: Boolean
        get() = isEmailVerifiedOwner || (_profile.value?.role == MemberRole.OWNER.name)

    init {
        startObservers()
    }

    private fun findFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun <T> observeLive(
        label: String,
        flowProvider: () -> Flow<T>,
        onValue: suspend (T) -> Unit,
    ): Job = viewModelScope.launch {
        var attempt = 0
        while (true) {
            try {
                flowProvider().collect { value ->
                    attempt = 0
                    _liveConnected.value = true
                    onValue(value)
                }
                // Firestore snapshots() shouldn't terminate unless cancelled; exit if it ended cleanly.
                break
            } catch (e: CancellationException) {
                val fs = findFirestoreException(e)
                if (fs == null) throw e // pure coroutine cancellation (sign-out / ViewModel cleared)
                _liveConnected.value = false
                Log.w(TAG, "Stream [$label] interrupted (${fs.code}): ${fs.message} — retrying", fs)
            } catch (e: Exception) {
                _liveConnected.value = false
                Log.w(TAG, "Stream [$label] failed: ${e.message} — retrying", e)
            }
            attempt++
            val backoffMs = (1_500L * attempt.coerceAtMost(4)).coerceAtMost(6_000L)
            delay(backoffMs)
        }
    }

    private fun startObservers() {
        if (profileJob?.isActive != true) {
            profileJob = observeLive(
                label = "profile",
                flowProvider = { repository.observeMyProfile(currentUserId) },
            ) { prof ->
                val wasOwner = isOwner
                _profile.value = prof
                _profileLoaded.value = true
                if (prof != null) {
                    val accent = AccentTheme.fromRaw(prof.accentTheme)
                    prefsStore.setAccentTheme(accent)
                    if (prof.role == MemberRole.OWNER.name || isEmailVerifiedOwner) {
                        startInvitesObserver()
                    }
                } else if (isEmailVerifiedOwner) {
                    startInvitesObserver()
                }
                // If owner role just arrived while a room is open, re-attach messages with full owner query
                val activeId = _activeRoomId.value
                if (!wasOwner && isOwner && activeId != null) {
                    _rooms.value.firstOrNull { it.id == activeId }?.let { openRoom(it) }
                }
            }
        }
        if (secretJob?.isActive != true) {
            secretJob = observeLive(
                label = "secret",
                flowProvider = { repository.observeMySecret(currentUserId) },
            ) { sec ->
                _secret.value = sec
                if (sec != null) {
                    prefsStore.setDarkMode(sec.darkMode)
                    prefsStore.setNotificationsEnabled(sec.notificationsEnabled)
                }
            }
        }
        if (allProfilesJob?.isActive != true) {
            allProfilesJob = observeLive(
                label = "allProfiles",
                flowProvider = { repository.observeAllProfiles(currentUserId) },
            ) { _allProfiles.value = it }
        }
        if (roomsJob?.isActive != true) {
            roomsJob = observeLive(
                label = "rooms",
                flowProvider = { repository.observeRooms(currentUserId) },
            ) { list ->
                _rooms.value = list
                val pendingId = pendingOpenRoomId
                if (pendingId != null) {
                    val matched = list.firstOrNull { it.id == pendingId }
                    if (matched != null) {
                        pendingOpenRoomId = null
                        openRoom(matched)
                    }
                } else {
                    val active = _activeRoomId.value
                    if (active != null && list.none { it.id == active }) {
                        _activeRoomId.value = null
                        messageJob?.cancel()
                        messageJob = null
                        lastObservedMessagesAsOwner = null
                        _messages.value = emptyList()
                    }
                }
            }
        }
        if (notificationsJob?.isActive != true) {
            notificationsJob = observeLive(
                label = "notifications",
                flowProvider = { repository.observeNotifications(currentUserId) },
            ) { items ->
                _notifications.value = items
            }
        }
    }

    private fun startInvitesObserver() {
        if (invitesJob?.isActive == true) return
        invitesJob = observeLive(
            label = "invites",
            flowProvider = { repository.observeInvites(currentUserId) },
        ) { _invites.value = it }
    }

    fun onAppResumed() {
        viewModelScope.launch {
            repository.ensureNetworkEnabled()
            startObservers()
            if (isOwner) startInvitesObserver()
            val activeId = _activeRoomId.value
            if (activeId != null && (messageJob?.isActive != true || lastObservedMessagesAsOwner != isOwner)) {
                _rooms.value.firstOrNull { it.id == activeId }?.let { openRoom(it) }
            }
        }
    }

    fun forceReconnectLiveSync() {
        viewModelScope.launch {
            _liveConnected.value = false
            repository.ensureNetworkEnabled()
            profileJob?.cancel(); profileJob = null
            secretJob?.cancel(); secretJob = null
            allProfilesJob?.cancel(); allProfilesJob = null
            roomsJob?.cancel(); roomsJob = null
            notificationsJob?.cancel(); notificationsJob = null
            invitesJob?.cancel(); invitesJob = null
            startObservers()
            if (isOwner) startInvitesObserver()
            val activeId = _activeRoomId.value
            if (activeId != null) {
                _rooms.value.firstOrNull { it.id == activeId }?.let { openRoom(it) }
            }
        }
    }

    fun triggerLocalNotificationsIfNew(context: Context, items: List<NotificationItem>) {
        if (!localPrefs.value.notificationsEnabled) return
        if (seenNotifIds.isEmpty()) {
            // Seed existing notifications so cold start doesn't flood alerts
            seenNotifIds.addAll(items.map { it.id })
            return
        }
        items.filter { !it.read && it.id.isNotBlank() && seenNotifIds.add(it.id) }.take(3).forEach { n ->
            NotificationHelper.showAlert(
                context = context,
                id = n.id.hashCode(),
                title = n.title,
                body = n.body,
            )
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    private fun showInfo(msg: String) {
        _isErrorBanner.value = false
        _bannerMessage.value = msg
    }

    private fun showError(msg: String) {
        _isErrorBanner.value = true
        _bannerMessage.value = msg
    }

    // --- Onboarding & Vault Unlock ---

    fun completeMemberOnboarding(
        displayName: String,
        inviteCode: String,
        password: String,
        dob: String,
        accentTheme: AccentTheme,
        avatarPreset: Long,
        bio: String,
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.completeMemberOnboarding(
                displayName = displayName,
                inviteCode = inviteCode,
                password = password,
                dob = dob,
                accentTheme = accentTheme.name,
                avatarPreset = avatarPreset,
                bio = bio,
            )
            _busy.value = false
            res.onSuccess {
                _vaultUnlocked.value = true
                showInfo("Vault unlocked. Welcome to Boston Phonk!")
            }.onFailure {
                showError(it.message ?: "Onboarding failed.")
            }
        }
    }

    fun completeOwnerSetup(ownerName: String, password: String, dob: String, accentTheme: AccentTheme) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.completeOwnerSetup(ownerName, password, dob, accentTheme.name)
            _busy.value = false
            res.onSuccess {
                _vaultUnlocked.value = true
                startInvitesObserver()
                showInfo("Owner command initialized!")
            }.onFailure {
                showError(it.message ?: "Owner setup failed.")
            }
        }
    }

    fun unlockVault(username: String, password: String): Boolean {
        val prof = _profile.value ?: return false
        val sec = _secret.value ?: return false
        val cleanUser = username.trim()
        if (cleanUser.isBlank() || !cleanUser.equals(prof.displayName.trim(), ignoreCase = true)) {
            showError("Username does not match this account.")
            return false
        }
        val ok = if (sec.passwordHash.isBlank()) true else {
            CryptoVault.verifyPassword(password, sec.passwordHash, sec.passwordSalt)
        }
        if (ok) {
            _vaultUnlocked.value = true
            clearBanner()
        } else {
            showError("Incorrect vault password.")
        }
        return ok
    }

    fun lockVault() {
        _vaultUnlocked.value = false
    }

    // --- Theme & Profile ---

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setDarkMode(enabled)
            if (_secret.value != null) {
                repository.updateMyPreferences(enabled, localPrefs.value.notificationsEnabled)
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setNotificationsEnabled(enabled)
            if (_secret.value != null) {
                repository.updateMyPreferences(localPrefs.value.darkMode, enabled)
            }
        }
    }

    fun setBassVisualizerEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setBassVisualizerEnabled(enabled) }
    }

    fun updateMyProfile(
        bio: String,
        avatarPreset: Long,
        accentTheme: AccentTheme,
        onlineStatus: String,
        avatarThumbBase64: String? = null,
    ) {
        viewModelScope.launch {
            _busy.value = true
            prefsStore.setAccentTheme(accentTheme)
            val res = repository.updateMyProfile(bio, avatarPreset, accentTheme.name, onlineStatus, avatarThumbBase64)
            _busy.value = false
            res.onSuccess { showInfo("Profile saved.") }
                .onFailure { showError(it.message ?: "Could not save profile.") }
        }
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        viewModelScope.launch {
            val sec = _secret.value
            if (sec != null && sec.passwordHash.isNotBlank()) {
                val ok = CryptoVault.verifyPassword(currentPassword, sec.passwordHash, sec.passwordSalt)
                if (!ok) {
                    showError("Current password does not match.")
                    return@launch
                }
            }
            if (newPassword.length < 4) {
                showError("New password must be at least 4 characters.")
                return@launch
            }
            _busy.value = true
            val res = repository.updateMyPassword(newPassword)
            _busy.value = false
            res.onSuccess { showInfo("Vault password updated. Name stays locked.") }
                .onFailure { showError(it.message ?: "Password update failed.") }
        }
    }

    // --- Rooms & E2EE Key Handling ---

    fun isRoomUnlocked(room: ChatRoom): Boolean {
        if (room.privacy == RoomPrivacy.PUBLIC.name) return true
        if (unlockedRoomSecrets.containsKey(room.id)) return true
        return false
    }

    fun roomSecretFor(room: ChatRoom): String {
        return if (room.privacy == RoomPrivacy.PUBLIC.name) {
            room.roomKeySeed.ifBlank { "BOSTON_PUBLIC_${room.id}" }
        } else {
            unlockedRoomSecrets[room.id].orEmpty()
        }
    }

    fun createRoom(name: String, description: String, privacy: RoomPrivacy, password: String, accentTheme: AccentTheme) {
        val prof = _profile.value ?: return
        viewModelScope.launch {
            _busy.value = true
            val res = repository.createRoom(name, description, privacy, password, prof.displayName, accentTheme.name)
            _busy.value = false
            res.onSuccess { newRoomId ->
                if (privacy == RoomPrivacy.PRIVATE && password.isNotBlank()) {
                    unlockedRoomSecrets[newRoomId] = password
                }
                openRoomById(newRoomId)
                showInfo("Room \"$name\" live with AES-256 E2EE!")
            }.onFailure { showError(it.message ?: "Failed to create room.") }
        }
    }

    fun verifyAndJoinPrivateRoom(room: ChatRoom, password: String, onJoined: () -> Unit) {
        val prof = _profile.value ?: return
        viewModelScope.launch {
            val verified = CryptoVault.verifyPassword(password, room.passwordHash, room.passwordSalt)
            if (!verified && !isOwner) {
                showError("Wrong room password. Access denied.")
                return@launch
            }
            if (password.isNotBlank()) {
                unlockedRoomSecrets[room.id] = password
            }
            val res = repository.joinRoom(room, prof.displayName)
            res.onSuccess {
                openRoom(room)
                onJoined()
            }.onFailure { showError(it.message ?: "Unable to join room.") }
        }
    }

    fun joinPublicOrOwnerRoom(room: ChatRoom) {
        val prof = _profile.value ?: return
        viewModelScope.launch {
            if (currentUserId !in room.participantUids) {
                repository.joinRoom(room, prof.displayName)
            }
            openRoom(room)
        }
    }

    fun openRoomById(roomId: String) {
        val room = _rooms.value.firstOrNull { it.id == roomId }
        if (room != null) {
            pendingOpenRoomId = null
            openRoom(room)
        } else {
            pendingOpenRoomId = roomId
            _activeRoomId.value = roomId
        }
    }

    fun openRoom(room: ChatRoom) {
        pendingOpenRoomId = null
        val freshRoom = _rooms.value.firstOrNull { it.id == room.id } ?: room
        _activeRoomId.value = freshRoom.id
        messageJob?.cancel()
        val useOwnerQuery = isOwner
        lastObservedMessagesAsOwner = useOwnerQuery
        messageJob = observeLive(
            label = "messages:${freshRoom.id}",
            flowProvider = { repository.observeRoomMessages(freshRoom, currentUserId, useOwnerQuery) },
        ) { rawList ->
            val currentRoom = _rooms.value.firstOrNull { it.id == freshRoom.id } ?: freshRoom
            val secretKey = roomSecretFor(currentRoom)
            _messages.value = rawList.map { msg -> decryptMessage(msg, secretKey, currentRoom) }
        }
    }

    fun closeActiveRoom() {
        pendingOpenRoomId = null
        _activeRoomId.value = null
        messageJob?.cancel()
        messageJob = null
        lastObservedMessagesAsOwner = null
        _messages.value = emptyList()
    }

    private fun decryptMessage(msg: EncryptedMessage, secretKey: String, room: ChatRoom): DecryptedMessage {
        if (room.privacy == RoomPrivacy.PRIVATE.name && secretKey.isBlank()) {
            return DecryptedMessage(raw = msg, plainText = null, decryptedBytes = null, locked = true)
        }
        return when (MessageKind.fromRaw(msg.msgType)) {
            MessageKind.TEXT, MessageKind.SYSTEM -> {
                val plain = CryptoVault.decryptText(msg.cipherText, msg.iv, secretKey, room.id)
                DecryptedMessage(
                    raw = msg,
                    plainText = plain,
                    decryptedBytes = null,
                    locked = plain == null,
                )
            }
            MessageKind.VOICE, MessageKind.IMAGE, MessageKind.FILE -> {
                val bytes = CryptoVault.decryptBytes(msg.cipherText, msg.iv, secretKey, room.id)
                DecryptedMessage(
                    raw = msg,
                    plainText = msg.mediaName.ifBlank { msg.msgType },
                    decryptedBytes = bytes,
                    locked = bytes == null,
                )
            }
        }
    }

    fun sendTextMessage(room: ChatRoom, text: String) {
        val prof = _profile.value ?: return
        val freshRoom = _rooms.value.firstOrNull { it.id == room.id } ?: room
        val clean = text.trim()
        if (clean.isEmpty()) return
        val secretKey = roomSecretFor(freshRoom)
        if (freshRoom.privacy == RoomPrivacy.PRIVATE.name && secretKey.isBlank()) {
            showError("Unlock this private room with its password before sending encrypted messages.")
            return
        }
        viewModelScope.launch {
            val enc = CryptoVault.encryptText(clean, secretKey, freshRoom.id)
            val preview = clean.take(40)
            val res = repository.sendEncryptedMessage(
                room = freshRoom,
                senderProfile = prof,
                msgType = MessageKind.TEXT,
                cipherText = enc.cipherText,
                iv = enc.iv,
                cipherTag = enc.cipherTag,
                previewLabel = "Encrypted message",
            )
            res.onFailure { showError(it.message ?: "Failed to send message.") }
            if (res.isSuccess && freshRoom.privacy == RoomPrivacy.PUBLIC.name) {
                Log.d(TAG, "Sent E2EE message (${preview.length} chars)")
            }
        }
    }

    fun sendVoiceNote(room: ChatRoom, bytes: ByteArray, durationMs: Long, waveformBars: List<Int>) {
        val prof = _profile.value ?: return
        val freshRoom = _rooms.value.firstOrNull { it.id == room.id } ?: room
        if (bytes.size > 450_000) {
            showError("Voice note too large (max ~25s).")
            return
        }
        val secretKey = roomSecretFor(freshRoom)
        if (freshRoom.privacy == RoomPrivacy.PRIVATE.name && secretKey.isBlank()) {
            showError("Unlock this private room with its password first.")
            return
        }
        viewModelScope.launch {
            val enc = CryptoVault.encryptBytes(bytes, secretKey, freshRoom.id)
            val res = repository.sendEncryptedMessage(
                room = freshRoom,
                senderProfile = prof,
                msgType = MessageKind.VOICE,
                cipherText = enc.cipherText,
                iv = enc.iv,
                cipherTag = enc.cipherTag,
                previewLabel = "Voice note (${(durationMs / 1000).coerceAtLeast(1)}s)",
                mediaName = "voice_${System.currentTimeMillis()}.m4a",
                mediaMime = "audio/mp4",
                mediaSizeBytes = bytes.size.toLong(),
                voiceDurationMs = durationMs,
                waveformBars = waveformBars,
            )
            res.onFailure { showError(it.message ?: "Voice note failed.") }
        }
    }

    fun sendFileOrImage(
        room: ChatRoom,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        kind: MessageKind,
    ) {
        val prof = _profile.value ?: return
        val freshRoom = _rooms.value.firstOrNull { it.id == room.id } ?: room
        if (bytes.size > 450_000) {
            showError("File must be under 450 KB for inline E2EE sync.")
            return
        }
        val secretKey = roomSecretFor(freshRoom)
        if (freshRoom.privacy == RoomPrivacy.PRIVATE.name && secretKey.isBlank()) {
            showError("Unlock this private room with its password first.")
            return
        }
        viewModelScope.launch {
            val enc = CryptoVault.encryptBytes(bytes, secretKey, freshRoom.id)
            val res = repository.sendEncryptedMessage(
                room = freshRoom,
                senderProfile = prof,
                msgType = kind,
                cipherText = enc.cipherText,
                iv = enc.iv,
                cipherTag = enc.cipherTag,
                previewLabel = if (kind == MessageKind.IMAGE) "Encrypted photo" else "File: $fileName",
                mediaName = fileName,
                mediaMime = mimeType,
                mediaSizeBytes = bytes.size.toLong(),
            )
            res.onSuccess { showInfo("Encrypted ${fileName.take(24)} sent!") }
                .onFailure { showError(it.message ?: "File share failed.") }
        }
    }

    fun deleteMessage(roomId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(roomId, messageId)
                .onSuccess {
                    _messages.value = _messages.value.filterNot { it.raw.id == messageId }
                }
                .onFailure { showError(it.message ?: "Failed to delete message.") }
        }
    }

    fun updateRoomAdmin(roomId: String, announcement: String, slowModeSec: Long, newPassword: String?) {
        viewModelScope.launch {
            val res = repository.updateRoomAdminSettings(roomId, announcement, slowModeSec, newPassword)
            res.onSuccess {
                if (!newPassword.isNullOrBlank()) {
                    unlockedRoomSecrets[roomId] = newPassword
                }
                _rooms.value = _rooms.value.map { r ->
                    if (r.id == roomId) r.copy(announcement = announcement.trim(), slowModeSec = slowModeSec.coerceIn(0L, 300L)) else r
                }
                showInfo("Room settings updated.")
            }.onFailure { showError(it.message ?: "Update failed.") }
        }
    }

    fun manageRoomMember(room: ChatRoom, targetUid: String, targetName: String, action: String) {
        viewModelScope.launch {
            repository.updateRoomMemberRole(room, targetUid, targetName, action)
                .onSuccess { showInfo("$action applied to $targetName.") }
                .onFailure { showError(it.message ?: "Action failed.") }
        }
    }

    fun deleteRoom(roomId: String) {
        viewModelScope.launch {
            repository.deleteRoom(roomId)
                .onSuccess {
                    _rooms.value = _rooms.value.filterNot { it.id == roomId }
                    if (_activeRoomId.value == roomId) closeActiveRoom()
                    showInfo("Room deleted.")
                }
                .onFailure { showError(it.message ?: "Delete failed.") }
        }
    }

    // --- Invites & Owner ---

    fun generateInvites(prefix: String, label: String, count: Int) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.generateInvites(prefix, label, count)
            _busy.value = false
            res.onSuccess { list ->
                showInfo("Generated ${list.size} passkey(s): ${list.firstOrNull().orEmpty()}")
            }.onFailure { showError(it.message ?: "Invite generation failed.") }
        }
    }

    fun toggleInvite(codeId: String, active: Boolean) {
        viewModelScope.launch {
            repository.setInviteActive(codeId, active)
                .onSuccess {
                    _invites.value = _invites.value.map { inv ->
                        if (inv.id == codeId) inv.copy(active = active) else inv
                    }
                }
                .onFailure { showError(it.message ?: "Failed to update invite.") }
        }
    }

    fun deleteInvite(codeId: String) {
        viewModelScope.launch {
            repository.deleteInvite(codeId)
                .onSuccess {
                    _invites.value = _invites.value.filterNot { it.id == codeId }
                    showInfo("Invite code deleted.")
                }
                .onFailure { showError(it.message ?: "Failed to delete invite.") }
        }
    }

    fun ownerEditMember(
        targetUid: String,
        displayName: String,
        bio: String,
        accentTheme: AccentTheme,
        role: String,
        banned: Boolean,
        onlineStatus: String,
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.ownerUpdateProfile(targetUid, displayName, bio, accentTheme.name, role, banned, onlineStatus)
            _busy.value = false
            res.onSuccess {
                _allProfiles.value = _allProfiles.value.map { p ->
                    if (p.uid == targetUid) {
                        p.copy(
                            displayName = displayName.trim().take(40),
                            bio = bio.trim().take(200),
                            accentTheme = accentTheme.name,
                            role = role,
                            banned = banned,
                            onlineStatus = onlineStatus.trim().take(40),
                        )
                    } else p
                }
                showInfo("Updated $displayName.")
            }.onFailure { showError(it.message ?: "Member update failed.") }
        }
    }

    fun ownerDeleteMember(targetUid: String) {
        viewModelScope.launch {
            repository.ownerDeleteProfile(targetUid)
                .onSuccess {
                    _allProfiles.value = _allProfiles.value.filterNot { it.uid == targetUid }
                    showInfo("Member profile removed.")
                }
                .onFailure { showError(it.message ?: "Delete failed.") }
        }
    }

    // --- Notifications ---

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch { repository.markNotificationRead(currentUserId, notifId) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead(currentUserId, _notifications.value) }
    }

    fun encodeAvatarBytes(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
}

package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.core.VoicePlayerHelper
import com.example.core.VoiceRecorderHelper
import com.example.data.ChatRoom
import com.example.data.DecryptedMessage
import com.example.data.MessageKind
import com.example.data.RoomPrivacy
import com.example.ui.components.BassEqualizerBars
import com.example.ui.components.EncryptionTag
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.RoleChip
import com.example.ui.components.VoiceWaveformBubbleContent
import com.example.ui.theme.AccentTheme
import com.example.ui.theme.LocalPhonkExtras
import kotlinx.coroutines.delay

@Composable
fun RoomsDirectoryPane(
    rooms: List<ChatRoom>,
    currentUid: String,
    activeRoomId: String?,
    isOwner: Boolean,
    bassEnabled: Boolean,
    onRoomClick: (ChatRoom) -> Unit,
    onCreateRoomClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") } // ALL, PUBLIC, PRIVATE, JOINED
    val extras = LocalPhonkExtras.current
    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_phonk_hero_1798376723396) else null
    val previewEmpty = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_rooms_1798376723604) else null

    val filtered = remember(rooms, query, filter, currentUid) {
        rooms.filter { r ->
            val matchFilter = when (filter) {
                "PUBLIC" -> r.privacy == RoomPrivacy.PUBLIC.name
                "PRIVATE" -> r.privacy == RoomPrivacy.PRIVATE.name
                "JOINED" -> currentUid in r.participantUids
                else -> true
            }
            val q = query.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                r.name.lowercase().contains(q) ||
                r.participantNames.any { it.lowercase().contains(q) }
            matchFilter && matchQuery
        }
    }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_phonk_hero_1798376723396,
                        contentDescription = "Boston Phonk rooms banner",
                        placeholder = previewHero,
                        error = previewHero,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xD907050C), Color(0x8007050C), Color(0x4007050C))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "PHONK CHANNELS",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Text(
                                text = "${rooms.size} live encrypted rooms",
                                style = MaterialTheme.typography.labelMedium,
                                color = extras.glowCyan,
                            )
                        }
                        if (bassEnabled) {
                            BassEqualizerBars(
                                modifier = Modifier.size(width = 76.dp, height = 38.dp),
                                barCount = 12,
                                primaryColor = extras.glowPrimary,
                                secondaryColor = extras.glowCyan,
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search rooms or member names...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("room_search_input"),
                )
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    listOf("ALL", "PUBLIC", "PRIVATE", "JOINED").forEach { tag ->
                        FilterChip(
                            selected = filter == tag,
                            onClick = { filter = tag },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_empty_rooms_1798376723604,
                            contentDescription = "No rooms found",
                            placeholder = previewEmpty,
                            error = previewEmpty,
                            modifier = Modifier
                                .size(150.dp)
                                .clip(RoundedCornerShape(18.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Text(
                            text = "No rooms yet — drop the first bass channel.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { room ->
                    val isPrivate = room.privacy == RoomPrivacy.PRIVATE.name
                    val joined = currentUid in room.participantUids
                    val accent = AccentTheme.fromRaw(room.accentTheme).primary
                    val isSelected = room.id == activeRoomId

                    NeonGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("room_card_${room.id}"),
                        accentColor = if (isSelected) extras.glowCyan else accent,
                        onClick = { onRoomClick(room) },
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isPrivate) Icons.Rounded.Lock else Icons.Rounded.Public,
                                        contentDescription = if (isPrivate) "Private room" else "Public room",
                                        tint = accent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = room.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "by ${room.creatorName} · ${if (isPrivate) "Password Protected" else "Public E2EE"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (joined) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = extras.glowCyan.copy(alpha = 0.16f),
                                    ) {
                                        Text(
                                            text = "IN",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extras.glowCyan,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                } else if (isOwner && isPrivate) {
                                    Icon(
                                        Icons.Rounded.AdminPanelSettings,
                                        contentDescription = "Owner override available",
                                        tint = extras.glowPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            // Show joining member names even on PRIVATE rooms (per user prompt!)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.People,
                                    contentDescription = "Participants",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (room.participantNames.isEmpty()) "0 joined"
                                    else room.participantNames.joinToString(", "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (room.lastMessagePreview.isNotBlank()) {
                                Text(
                                    text = room.lastMessagePreview,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateRoomClick,
            containerColor = extras.glowPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("create_room_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create new room")
        }
    }
}

@Composable
fun LiveChatPane(
    room: ChatRoom,
    messages: List<DecryptedMessage>,
    currentUid: String,
    isOwner: Boolean,
    bassEnabled: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onSendText: (String) -> Unit,
    onSendVoice: (bytes: ByteArray, durationMs: Long, waveformBars: List<Int>) -> Unit,
    onSendMedia: (bytes: ByteArray, fileName: String, mimeType: String, kind: MessageKind) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onRequestUnlockPassword: () -> Unit,
    liveConnected: Boolean = true,
    onReconnect: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extras = LocalPhonkExtras.current
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var inspectMsg by remember { mutableStateOf<DecryptedMessage?>(null) }

    val recorder = remember { VoiceRecorderHelper(context) }
    val player = remember { VoicePlayerHelper(context) }
    var isRecording by remember { mutableStateOf(false) }
    var playingMsgId by remember { mutableStateOf<String?>(null) }
    var playProgress by remember { mutableFloatStateOf(0f) }
    var recAmplitude by remember { mutableFloatStateOf(0f) }
    var mediaError by remember { mutableStateOf<String?>(null) }

    val canModerate = isOwner || currentUid == room.creatorUid || currentUid in room.moderatorUids

    DisposableEffect(Unit) {
        onDispose {
            recorder.stopAndDiscard()
            player.stop()
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            recAmplitude = recorder.sampleAmplitude() / 100f
            delay(140)
        }
    }

    LaunchedEffect(playingMsgId) {
        while (playingMsgId != null) {
            playProgress = player.progress()
            delay(120)
        }
    }

    LaunchedEffect(messages.lastOrNull()?.raw?.id, messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (recorder.startRecording()) isRecording = true
            else mediaError = "Could not start microphone."
        } else {
            mediaError = "Microphone permission needed for voice notes."
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                if (bytes != null) {
                    onSendMedia(bytes, "photo_${System.currentTimeMillis()}.jpg", mime, MessageKind.IMAGE)
                }
            } catch (_: Exception) {
                mediaError = "Failed to read selected photo."
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                var fileName = "shared_file"
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && c.moveToFirst()) fileName = c.getString(idx) ?: fileName
                }
                if (bytes != null) {
                    onSendMedia(bytes, fileName, mime, MessageKind.FILE)
                }
            } catch (_: Exception) {
                mediaError = "Failed to read selected file."
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, extras.glowPrimary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (showBackButton) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to rooms")
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = room.name,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = if (room.privacy == RoomPrivacy.PRIVATE.name) Icons.Rounded.Lock else Icons.Rounded.Public,
                            contentDescription = null,
                            tint = extras.glowCyan,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val dotColor = if (liveConnected) extras.glowCyan else MaterialTheme.colorScheme.tertiary
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onReconnect)
                                .padding(vertical = 2.dp, horizontal = 2.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Text(
                                text = if (liveConnected) "LIVE" else "SYNC…",
                                style = MaterialTheme.typography.labelSmall,
                                color = dotColor,
                            )
                        }
                        Text(
                            text = "· ${room.participantNames.size} members · AES-256",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (bassEnabled) {
                    BassEqualizerBars(
                        modifier = Modifier.size(width = 40.dp, height = 22.dp),
                        barCount = 7,
                        primaryColor = extras.glowPrimary,
                        secondaryColor = extras.glowCyan,
                    )
                }
                if (canModerate) {
                    IconButton(
                        onClick = onOpenAdminPanel,
                        modifier = Modifier.testTag("room_admin_button"),
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = "Room admin dashboard", tint = extras.glowPrimary)
                    }
                }
            }
        }

        // Announcement Banner
        AnimatedVisibility(visible = room.announcement.isNotBlank()) {
            Surface(
                color = extras.glowPrimary.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Campaign, null, tint = extras.glowPrimary, modifier = Modifier.size(18.dp))
                    Text(
                        text = room.announcement,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Error Banner
        AnimatedVisibility(visible = !mediaError.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { mediaError = null },
            ) {
                Text(
                    text = mediaError.orEmpty() + " (tap to dismiss)",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Lock, null, tint = extras.glowCyan, modifier = Modifier.size(32.dp))
                            Text(
                                text = "End-to-end encrypted channel ready.",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Messages, voice notes & files are encrypted before leaving this device.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(messages, key = { it.raw.id }) { dm ->
                    val mine = dm.raw.senderUid == currentUid
                    EncryptedMessageBubble(
                        dm = dm,
                        mine = mine,
                        canDelete = mine || canModerate,
                        isPlaying = playingMsgId == dm.raw.id,
                        playProgress = if (playingMsgId == dm.raw.id) playProgress else 0f,
                        onToggleVoicePlay = {
                            if (playingMsgId == dm.raw.id) {
                                player.stop()
                                playingMsgId = null
                            } else {
                                val bytes = dm.decryptedBytes
                                if (bytes != null) {
                                    playingMsgId = dm.raw.id
                                    player.playBytes(
                                        messageId = dm.raw.id,
                                        bytes = bytes,
                                        onComplete = { playingMsgId = null },
                                        onError = { err ->
                                            playingMsgId = null
                                            mediaError = err
                                        }
                                    )
                                }
                            }
                        },
                        onShareFile = {
                            val bytes = dm.decryptedBytes ?: return@EncryptedMessageBubble
                            try {
                                val file = java.io.File(context.cacheDir, dm.raw.mediaName.ifBlank { "shared_file" })
                                file.writeBytes(bytes)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = dm.raw.mediaMime.ifBlank { "*/*" }
                                    putExtra(Intent.EXTRA_TEXT, "Decrypted file: ${file.name} (${bytes.size / 1024} KB)")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share File"))
                            } catch (_: Exception) {
                                mediaError = "File saved to cache (${bytes.size / 1024} KB)."
                            }
                        },
                        onInspectCipher = { inspectMsg = dm },
                        onDelete = { onDeleteMessage(dm.raw.id) },
                        onUnlockPrompt = onRequestUnlockPassword,
                    )
                }
            }
        }

        // Composer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (isRecording) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BassEqualizerBars(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp),
                        barCount = 18,
                        active = true,
                        primaryColor = extras.glowPrimary,
                        secondaryColor = extras.glowCyan,
                    )
                    Text(
                        text = "REC ${(recAmplitude * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.glowPrimary,
                    )
                    IconButton(
                        onClick = {
                            isRecording = false
                            val result = recorder.stopAndCollect()
                            if (result != null) {
                                onSendVoice(result.bytes, result.durationMs, result.waveformBars)
                            }
                        },
                        modifier = Modifier
                            .background(extras.glowPrimary, CircleShape)
                            .testTag("stop_voice_record_button"),
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop and send voice note", tint = Color.White)
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("chat_photo_button"),
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = "Share photo")
                    }
                    IconButton(
                        onClick = {
                            filePicker.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier.testTag("chat_file_button"),
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = "Share file")
                    }
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Encrypted message...") },
                        maxLines = 4,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input"),
                    )
                    if (inputText.isBlank()) {
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    if (recorder.startRecording()) isRecording = true
                                    else mediaError = "Unable to start mic recorder."
                                } else {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .background(extras.glowSecondary, CircleShape)
                                .testTag("chat_voice_record_button"),
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Record voice note", tint = Color.White)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val txt = inputText
                                inputText = ""
                                onSendText(txt)
                            },
                            modifier = Modifier
                                .background(extras.glowPrimary, CircleShape)
                                .testTag("chat_send_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send encrypted message", tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    inspectMsg?.let { msg ->
        CipherInspectorDialog(msg = msg, onDismiss = { inspectMsg = null })
    }
}

@Composable
private fun EncryptedMessageBubble(
    dm: DecryptedMessage,
    mine: Boolean,
    canDelete: Boolean,
    isPlaying: Boolean,
    playProgress: Float,
    onToggleVoicePlay: () -> Unit,
    onShareFile: () -> Unit,
    onInspectCipher: () -> Unit,
    onDelete: () -> Unit,
    onUnlockPrompt: () -> Unit,
) {
    val extras = LocalPhonkExtras.current
    val kind = MessageKind.fromRaw(dm.raw.msgType)
    val bgColor = if (mine) extras.glowPrimary.copy(alpha = 0.88f) else MaterialTheme.colorScheme.surfaceContainerHigh
    val fgColor = if (mine) Color.White else MaterialTheme.colorScheme.onSurface
    val accentBorder = AccentTheme.fromRaw(dm.raw.senderAccent).primary

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        if (!mine) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(start = 4.dp, bottom = 3.dp),
            ) {
                Text(
                    text = dm.raw.senderName,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentBorder,
                )
                if (dm.raw.senderRole != "MEMBER") RoleChip(role = dm.raw.senderRole)
            }
        }
        Surface(
            color = bgColor,
            border = if (mine) null else BorderStroke(1.dp, accentBorder.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (mine) 18.dp else 4.dp,
                bottomEnd = if (mine) 4.dp else 18.dp,
            ),
            modifier = Modifier.widthIn(max = 460.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (dm.locked) {
                    Row(
                        modifier = Modifier.clickable(onClick = onUnlockPrompt),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = extras.glowCyan, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Encrypted — tap to enter room password",
                            style = MaterialTheme.typography.bodyMedium,
                            color = fgColor,
                        )
                    }
                } else {
                    when (kind) {
                        MessageKind.TEXT, MessageKind.SYSTEM -> {
                            Text(
                                text = dm.plainText.orEmpty(),
                                style = MaterialTheme.typography.bodyLarge,
                                color = fgColor,
                            )
                        }
                        MessageKind.VOICE -> {
                            VoiceWaveformBubbleContent(
                                bars = dm.raw.waveformBars,
                                durationMs = dm.raw.voiceDurationMs,
                                isPlaying = isPlaying,
                                progress = playProgress,
                                tintColor = if (mine) Color.White else extras.glowCyan,
                                onTogglePlay = onToggleVoicePlay,
                                modifier = Modifier.widthIn(min = 190.dp, max = 280.dp),
                            )
                        }
                        MessageKind.IMAGE -> {
                            val bmp = remember(dm.decryptedBytes) {
                                dm.decryptedBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
                            }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = dm.raw.mediaName.ifBlank { "Shared encrypted photo" },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(4f / 3f)
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                            } else {
                                Text(dm.raw.mediaName.ifBlank { "Image" }, color = fgColor)
                            }
                        }
                        MessageKind.FILE -> {
                            Row(
                                modifier = Modifier
                                    .clickable(onClick = onShareFile)
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Description, null, tint = if (mine) Color.White else extras.glowCyan)
                                Column {
                                    Text(
                                        text = dm.raw.mediaName.ifBlank { "Encrypted file" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = fgColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${(dm.raw.mediaSizeBytes / 1024L).coerceAtLeast(1L)} KB · Tap to share",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fgColor.copy(alpha = 0.8f),
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EncryptionTag(
                        tagText = dm.raw.cipherTag.ifBlank { "AES256" },
                        onClick = onInspectCipher,
                    )
                    if (canDelete) {
                        Spacer(Modifier.width(4.dp))
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete message",
                                tint = fgColor.copy(alpha = 0.75f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

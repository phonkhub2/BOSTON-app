package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.LocalPrefs
import com.example.data.ChatRoom
import com.example.data.InviteCode
import com.example.data.NotificationItem
import com.example.data.RoomPrivacy
import com.example.data.UserProfile
import com.example.ui.components.BassEqualizerBars
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.PhonkAvatar
import com.example.ui.components.RoleChip
import com.example.ui.theme.AccentTheme
import com.example.ui.theme.LocalPhonkExtras
import java.io.ByteArrayOutputStream

@Composable
fun AlertsScreen(
    items: List<NotificationItem>,
    onAlertClick: (NotificationItem) -> Unit,
    onMarkAllRead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalPhonkExtras.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("LIVE ALERTS", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${items.count { !it.read }} unread notifications",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.glowCyan,
                )
            }
            TextButton(
                onClick = onMarkAllRead,
                modifier = Modifier.testTag("mark_all_alerts_read_button"),
            ) {
                Icon(Icons.Rounded.DoneAll, null, Modifier.size(18.dp))
                Spacer(Modifier.size(4.dp))
                Text("Mark all")
            }
        }
        if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Notifications, null, tint = extras.glowSecondary, modifier = Modifier.size(44.dp))
                    Text("All quiet on the channel.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items, key = { it.id }) { n ->
                    NeonGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = if (!n.read) extras.glowPrimary else MaterialTheme.colorScheme.outline,
                        onClick = { onAlertClick(n) },
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = if (!n.read) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = if (!n.read) extras.glowPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(n.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(n.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    profile: UserProfile,
    localPrefs: LocalPrefs,
    busy: Boolean,
    onSaveProfile: (bio: String, preset: Long, accent: AccentTheme, status: String, avatarThumbB64: String?) -> Unit,
    onChangePassword: (current: String, newPw: String) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleBass: (Boolean) -> Unit,
    onLockVault: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extras = LocalPhonkExtras.current
    var bio by remember(profile.uid, profile.bio) { mutableStateOf(profile.bio) }
    var onlineStatus by remember(profile.uid, profile.onlineStatus) { mutableStateOf(profile.onlineStatus) }
    var preset by remember(profile.uid, profile.avatarPreset) { mutableLongStateOf(profile.avatarPreset) }
    var accent by remember(profile.uid, profile.accentTheme) { mutableStateOf(AccentTheme.fromRaw(profile.accentTheme)) }
    var pickedAvatarB64 by remember { mutableStateOf<String?>(null) }
    var showPasswordDialog by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream)
                    if (bmp != null) {
                        val scaled = Bitmap.createScaledBitmap(bmp, 144, 144, true)
                        val out = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
                        pickedAvatarB64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = accent.primary,
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PhonkAvatar(
                        name = profile.displayName,
                        presetIndex = preset,
                        accentTheme = accent.name,
                        thumbBase64 = pickedAvatarB64 ?: profile.avatarThumbBase64,
                        size = 86.dp,
                        showOnlineDot = true,
                        modifier = Modifier.clickable {
                            avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    )
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RoleChip(role = profile.role)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Lock, null, Modifier.size(12.dp), tint = extras.glowCyan)
                                Text("NAME LOCKED", style = MaterialTheme.typography.labelSmall, color = extras.glowCyan)
                            }
                        }
                    }
                    TextButton(onClick = {
                        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Text("Change Avatar Photo")
                    }
                }
            }
        }

        item {
            NeonGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = MaterialTheme.colorScheme.outline) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("CUSTOMIZE PROFILE", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = onlineStatus,
                        onValueChange = { onlineStatus = it },
                        label = { Text("Status Badge (e.g. ONLINE, DRIFTING)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Bio / Vibe") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("EMBLEM PRESET", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (0L..5L).forEach { idx ->
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        preset = idx
                                        pickedAvatarB64 = ""
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                PhonkAvatar(
                                    name = "A$idx",
                                    presetIndex = idx,
                                    accentTheme = accent.name,
                                    size = if (preset == idx) 42.dp else 32.dp,
                                )
                            }
                        }
                    }
                    Text("NEON ACCENT", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccentTheme.entries.forEach { a ->
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { accent = a },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (accent == a) 34.dp else 22.dp)
                                        .clip(CircleShape)
                                        .background(a.primary),
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { onSaveProfile(bio, preset, accent, onlineStatus, pickedAvatarB64) },
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_profile_button"),
                    ) {
                        Text("SAVE PROFILE")
                    }
                }
            }
        }

        item {
            NeonGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = MaterialTheme.colorScheme.outline) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("APP EXPERIENCE", style = MaterialTheme.typography.titleLarge)
                    ToggleRow("Dark Phonk Mode", Icons.Rounded.DarkMode, localPrefs.darkMode, onToggleDarkMode)
                    ToggleRow("Heavy Bass Visualizer", Icons.Rounded.GraphicEq, localPrefs.bassVisualizerEnabled, onToggleBass)
                    ToggleRow("Real-time Notifications", Icons.Rounded.Notifications, localPrefs.notificationsEnabled, onToggleNotifications)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showPasswordDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("change_password_button"),
                ) {
                    Icon(Icons.Rounded.Key, null)
                    Spacer(Modifier.size(8.dp))
                    Text("CHANGE VAULT PASSWORD")
                }
                OutlinedButton(
                    onClick = onLockVault,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Icon(Icons.Rounded.Lock, null)
                    Spacer(Modifier.size(8.dp))
                    Text("LOCK VAULT")
                }
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null)
                    Spacer(Modifier.size(8.dp))
                    Text("SIGN OUT")
                }
            }
        }
    }

    if (showPasswordDialog) {
        var cur by remember { mutableStateOf("") }
        var next by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Change Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "You can update your vault password anytime. Your squad name stays locked.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = cur,
                        onValueChange = { cur = it },
                        label = { Text("Current Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = next,
                        onValueChange = { next = it },
                        label = { Text("New Password (min 4 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onChangePassword(cur, next)
                        showPasswordDialog = false
                    },
                    enabled = next.length >= 4,
                ) { Text("UPDATE") }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, null, tint = LocalPhonkExtras.current.glowCyan)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun OwnerCommandScreen(
    invites: List<InviteCode>,
    allProfiles: List<UserProfile>,
    rooms: List<ChatRoom>,
    busy: Boolean,
    onGenerateInvites: (prefix: String, label: String, count: Int) -> Unit,
    onToggleInvite: (String, Boolean) -> Unit,
    onDeleteInvite: (String) -> Unit,
    onJumpToRoom: (ChatRoom) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onEditMember: (uid: String, name: String, bio: String, accent: AccentTheme, role: String, banned: Boolean, status: String) -> Unit,
    onDeleteMember: (String) -> Unit,
    liveConnected: Boolean = true,
    onReconnect: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extras = LocalPhonkExtras.current
    var tab by remember { mutableStateOf("CODES") } // CODES, MEMBERS, ROOMS
    var prefix by remember { mutableStateOf("BOSTON") }
    var label by remember { mutableStateOf("VIP Squad") }
    var batchCount by remember { mutableIntStateOf(1) }
    var editingProfile by remember { mutableStateOf<UserProfile?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, extras.glowPrimary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AdminPanelSettings, null, tint = extras.glowPrimary)
                        Text("OWNER COMMAND", style = MaterialTheme.typography.headlineMedium, color = extras.glowPrimary)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onReconnect)
                            .padding(vertical = 2.dp),
                    ) {
                        val dotColor = if (liveConnected) extras.glowCyan else MaterialTheme.colorScheme.tertiary
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = "${if (liveConnected) "LIVE" else "SYNC…"} · ${invites.size} codes · ${allProfiles.size} members · ${rooms.size} rooms",
                            style = MaterialTheme.typography.labelSmall,
                            color = dotColor,
                        )
                    }
                }
                BassEqualizerBars(modifier = Modifier.size(width = 56.dp, height = 26.dp), barCount = 9)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("CODES", "MEMBERS", "ROOMS").forEach { t ->
                FilterChip(
                    selected = tab == t,
                    onClick = { tab = t },
                    label = { Text(t) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (tab) {
                "CODES" -> {
                    item {
                        NeonGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = extras.glowPrimary) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("UNLIMITED PASSKEY GENERATOR", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = prefix,
                                        onValueChange = { prefix = it.uppercase() },
                                        label = { Text("Prefix") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = label,
                                        onValueChange = { label = it },
                                        label = { Text("Label") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.4f),
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Batch:", style = MaterialTheme.typography.labelMedium)
                                    listOf(1, 3, 5, 10).forEach { n ->
                                        FilterChip(
                                            selected = batchCount == n,
                                            onClick = { batchCount = n },
                                            label = { Text("x$n") },
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onGenerateInvites(prefix, label, batchCount) },
                                    enabled = !busy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("generate_invite_button"),
                                ) {
                                    Icon(Icons.Rounded.Key, null)
                                    Spacer(Modifier.size(6.dp))
                                    Text("GENERATE $batchCount CODE(S)")
                                }
                            }
                        }
                    }
                    items(invites, key = { it.id }) { inv ->
                        val available = inv.active && inv.redeemedByUid.isBlank()
                        NeonGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            accentColor = if (available) extras.glowCyan else MaterialTheme.colorScheme.outline,
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        inv.code,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = if (available) extras.glowCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        if (inv.redeemedByName.isNotBlank()) "Claimed by ${inv.redeemedByName}"
                                        else if (inv.active) "Active · ${inv.label}" else "Revoked",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Boston Code", inv.code))
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, "Copy code")
                                }
                                IconButton(onClick = {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Join Boston Phonk with my invite code: ${inv.code}")
                                    }
                                    context.startActivity(Intent.createChooser(send, "Share Invite Code"))
                                }) {
                                    Icon(Icons.Rounded.Share, "Share code")
                                }
                                if (inv.redeemedByUid.isBlank()) {
                                    IconButton(onClick = { onToggleInvite(inv.id, !inv.active) }) {
                                        Icon(Icons.Rounded.Block, "Toggle code", tint = if (inv.active) extras.glowPrimary else extras.glowCyan)
                                    }
                                }
                                IconButton(onClick = { onDeleteInvite(inv.id) }) {
                                    Icon(Icons.Rounded.Delete, "Delete code", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                "MEMBERS" -> {
                    items(allProfiles, key = { it.uid }) { member ->
                        NeonGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            accentColor = if (member.banned) MaterialTheme.colorScheme.error else AccentTheme.fromRaw(member.accentTheme).primary,
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PhonkAvatar(
                                    name = member.displayName,
                                    presetIndex = member.avatarPreset,
                                    accentTheme = member.accentTheme,
                                    thumbBase64 = member.avatarThumbBase64,
                                    size = 44.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(member.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        RoleChip(role = member.role)
                                        if (member.banned) {
                                            Text("BANNED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    Text(
                                        member.bio.ifBlank { "Code: ${member.inviteCodeUsed}" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { editingProfile = member }) {
                                    Icon(Icons.Rounded.Edit, "Edit member profile", tint = extras.glowCyan)
                                }
                            }
                        }
                    }
                }
                "ROOMS" -> {
                    items(rooms, key = { it.id }) { room ->
                        NeonGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            accentColor = AccentTheme.fromRaw(room.accentTheme).primary,
                            onClick = { onJumpToRoom(room) },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    if (room.privacy == RoomPrivacy.PRIVATE.name) Icons.Rounded.Lock else Icons.Rounded.Shield,
                                    null,
                                    tint = extras.glowPrimary,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(room.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${room.privacy} · ${room.participantNames.size} members · ${room.messageCount} msgs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onDeleteRoom(room.id) }) {
                                    Icon(Icons.Rounded.Delete, "Delete room", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingProfile?.let { target ->
        var editName by remember(target.uid) { mutableStateOf(target.displayName) }
        var editBio by remember(target.uid) { mutableStateOf(target.bio) }
        var editStatus by remember(target.uid) { mutableStateOf(target.onlineStatus) }
        var editRole by remember(target.uid) { mutableStateOf(target.role) }
        var editBanned by remember(target.uid) { mutableStateOf(target.banned) }
        var editAccent by remember(target.uid) { mutableStateOf(AccentTheme.fromRaw(target.accentTheme)) }

        AlertDialog(
            onDismissRequest = { editingProfile = null },
            title = { Text("Owner Edit: ${target.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Display Name (Owner Override)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editBio, onValueChange = { editBio = it }, label = { Text("Bio") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editStatus, onValueChange = { editStatus = it }, label = { Text("Online Status") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("MEMBER", "MOD", "OWNER").forEach { r ->
                            FilterChip(selected = editRole == r, onClick = { editRole = r }, label = { Text(r) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Banned / Suspended")
                        Switch(checked = editBanned, onCheckedChange = { editBanned = it })
                    }
                    OutlinedButton(
                        onClick = {
                            onDeleteMember(target.uid)
                            editingProfile = null
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Delete, null)
                        Spacer(Modifier.size(6.dp))
                        Text("DELETE PROFILE")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onEditMember(target.uid, editName, editBio, editAccent, editRole, editBanned, editStatus)
                    editingProfile = null
                }) { Text("SAVE") }
            },
            dismissButton = {
                TextButton(onClick = { editingProfile = null }) { Text("Cancel") }
            },
        )
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.CryptoVault
import com.example.data.ChatRoom
import com.example.data.DecryptedMessage
import com.example.data.RoomPrivacy
import com.example.ui.components.RoleChip
import com.example.ui.theme.AccentTheme
import com.example.ui.theme.LocalPhonkExtras

@Composable
fun CreateRoomDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, desc: String, privacy: RoomPrivacy, password: String, accent: AccentTheme) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var privacy by remember { mutableStateOf(RoomPrivacy.PUBLIC) }
    var password by remember { mutableStateOf("") }
    var accent by remember { mutableStateOf(AccentTheme.CRIMSON) }
    val extras = LocalPhonkExtras.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Create Phonk Room", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Room Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_room_name_input"),
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Topic / Vibe (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilterChip(
                        selected = privacy == RoomPrivacy.PUBLIC,
                        onClick = { privacy = RoomPrivacy.PUBLIC },
                        label = { Text("PUBLIC") },
                        leadingIcon = { Icon(Icons.Rounded.Public, null, Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = privacy == RoomPrivacy.PRIVATE,
                        onClick = { privacy = RoomPrivacy.PRIVATE },
                        label = { Text("PRIVATE") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, null, Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (privacy == RoomPrivacy.PRIVATE) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Room Password (E2EE Key)") },
                        leadingIcon = { Icon(Icons.Rounded.Key, null) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_room_password_input"),
                    )
                }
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
                                    .size(if (accent == a) 28.dp else 20.dp)
                                    .clip(CircleShape)
                                    .background(a.primary),
                            )
                        }
                    }
                }
                Text(
                    text = if (privacy == RoomPrivacy.PRIVATE) {
                        "Everyone sees this room & who joined, but only password holders decrypt & enter."
                    } else {
                        "Open to all verified Boston squad members with AES-256-GCM encryption."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = extras.glowCyan,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, desc, privacy, password, accent) },
                enabled = name.trim().length >= 2 && (privacy == RoomPrivacy.PUBLIC || password.length >= 4),
                modifier = Modifier.testTag("confirm_create_room_button"),
            ) {
                Text("CREATE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun PrivateRoomJoinDialog(
    room: ChatRoom,
    isOwner: Boolean,
    onDismiss: () -> Unit,
    onJoinWithPassword: (String) -> Unit,
    onOwnerOverrideJoin: () -> Unit,
) {
    var password by remember { mutableStateOf("") }
    val extras = LocalPhonkExtras.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Lock, null, tint = extras.glowPrimary)
                Text(room.name, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Members inside (${room.participantNames.size}): ${room.participantNames.joinToString(", ").ifBlank { "None yet" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Enter Room Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_room_password_input"),
                )
                if (isOwner) {
                    OutlinedButton(
                        onClick = onOwnerOverrideJoin,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_override_join_button"),
                        border = BorderStroke(1.dp, extras.glowPrimary),
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, null, tint = extras.glowPrimary)
                        Spacer(Modifier.size(8.dp))
                        Text("OWNER ENTER (NO PASSWORD)", color = extras.glowPrimary)
                    }
                    Text(
                        text = "Tip: Owner can enter any chat room. To decrypt existing private messages, also enter the room's password.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoinWithPassword(password) },
                enabled = password.length >= 4,
                modifier = Modifier.testTag("confirm_join_private_button"),
            ) {
                Text("UNLOCK & JOIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun CipherInspectorDialog(
    msg: DecryptedMessage,
    onDismiss: () -> Unit,
) {
    val extras = LocalPhonkExtras.current
    val fp = remember(msg.raw.cipherText, msg.raw.iv) {
        CryptoVault.fingerprintHex("${msg.raw.iv}:${msg.raw.cipherText.take(64)}")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("E2EE Cipher Inspector", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Algorithm: AES-256-GCM", style = MaterialTheme.typography.labelMedium, color = extras.glowCyan)
                Text("Sender: ${msg.raw.senderName}", style = MaterialTheme.typography.bodyMedium)
                Text("IV (Base64): ${msg.raw.iv}", style = MaterialTheme.typography.labelSmall)
                Text("Fingerprint: $fp", style = MaterialTheme.typography.labelSmall, color = extras.glowPrimary)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = msg.raw.cipherText.take(180) + if (msg.raw.cipherText.length > 180) "…" else "",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun RoomAdminDashboardDialog(
    room: ChatRoom,
    isOwner: Boolean,
    onDismiss: () -> Unit,
    onUpdateSettings: (announcement: String, slowModeSec: Long, newPassword: String?) -> Unit,
    onManageMember: (targetUid: String, targetName: String, action: String) -> Unit,
    onDeleteRoom: () -> Unit,
) {
    var announcement by remember(room.id) { mutableStateOf(room.announcement) }
    var slowMode by remember(room.id) { mutableFloatStateOf(room.slowModeSec.toFloat()) }
    var newPassword by remember { mutableStateOf("") }
    val extras = LocalPhonkExtras.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AdminPanelSettings, null, tint = extras.glowPrimary)
                Text("Room Admin Panel", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    OutlinedTextField(
                        value = announcement,
                        onValueChange = { announcement = it },
                        label = { Text("Pinned Announcement") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Text(
                        text = "Slow mode: ${slowMode.toInt()}s",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Slider(
                        value = slowMode,
                        onValueChange = { slowMode = it },
                        valueRange = 0f..60f,
                    )
                }
                if (room.privacy == RoomPrivacy.PRIVATE.name) {
                    item {
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            label = { Text("Rotate Room Password (optional)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                item {
                    Button(
                        onClick = {
                            onUpdateSettings(
                                announcement,
                                slowMode.toLong(),
                                newPassword.takeIf { it.length >= 4 }
                            )
                            newPassword = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("SAVE ROOM SETTINGS")
                    }
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "PARTICIPANTS (${room.participantUids.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.glowCyan,
                    )
                }
                items(room.participantUids.indices.toList()) { idx ->
                    val uid = room.participantUids[idx]
                    val name = room.participantNames.getOrNull(idx) ?: uid.take(8)
                    val isCreator = uid == room.creatorUid
                    val isMod = uid in room.moderatorUids
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            RoleChip(role = if (isCreator) "OWNER" else if (isMod) "MOD" else "MEMBER")
                        }
                        if (!isCreator) {
                            IconButton(
                                onClick = {
                                    onManageMember(uid, name, if (isMod) "DEMOTE" else "PROMOTE")
                                },
                            ) {
                                Icon(
                                    Icons.Rounded.Shield,
                                    contentDescription = if (isMod) "Demote moderator" else "Promote to moderator",
                                    tint = if (isMod) extras.glowCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onManageMember(uid, name, "KICK") }) {
                                Icon(Icons.Rounded.PersonRemove, contentDescription = "Kick member")
                            }
                            IconButton(onClick = { onManageMember(uid, name, "BAN") }) {
                                Icon(Icons.Rounded.Block, contentDescription = "Ban member", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                if (room.bannedUids.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "BANNED (${room.bannedUids.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    items(room.bannedUids) { buid ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(buid.take(14), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                            TextButton(onClick = { onManageMember(buid, buid, "UNBAN") }) {
                                Text("Unban")
                            }
                        }
                    }
                }
                if (isOwner || true) {
                    item {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onDeleteRoom,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Delete, null)
                            Spacer(Modifier.size(8.dp))
                            Text("DELETE ROOM")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}

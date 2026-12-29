package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GeminiChatMessage
import com.example.ui.components.BassEqualizerBars
import com.example.ui.components.SubwooferPulseRing
import com.example.ui.theme.LocalPhonkExtras
import com.example.viewmodel.GeminiViewModel

@Composable
fun GeminiChatScreen(
    geminiViewModel: GeminiViewModel,
    bassEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val messages by geminiViewModel.messages.collectAsState()
    val isGenerating by geminiViewModel.isGenerating.collectAsState()
    var inputText by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val listState = rememberLazyListState()
    val extras = LocalPhonkExtras.current
    val previewAvatar = if (LocalInspectionMode.current) painterResource(R.drawable.img_gemini_avatar_1798376723492) else null

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    attachedBitmap = BitmapFactory.decodeStream(stream)
                }
            } catch (_: Exception) {
                attachedBitmap = null
            }
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val quickPrompts = remember {
        listOf(
            "Write a dark phonk hook",
            "Draft chill room rules",
            "Explain AES-256-GCM simply",
            "Suggest 5 squad names",
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // PhonkAI Header
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, extras.glowCyan.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isGenerating && bassEnabled) {
                    SubwooferPulseRing(
                        modifier = Modifier.size(52.dp),
                        color = extras.glowCyan,
                        secondaryColor = extras.glowPrimary,
                    ) {
                        AsyncImage(
                            model = R.drawable.img_gemini_avatar_1798376723492,
                            contentDescription = "PhonkAI Gemini avatar",
                            placeholder = previewAvatar,
                            error = previewAvatar,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape),
                        )
                    }
                } else {
                    AsyncImage(
                        model = R.drawable.img_gemini_avatar_1798376723492,
                        contentDescription = "PhonkAI Gemini avatar",
                        placeholder = previewAvatar,
                        error = previewAvatar,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PHONK AI · GEMINI",
                        style = MaterialTheme.typography.titleLarge,
                        color = extras.glowCyan,
                    )
                    Text(
                        text = if (isGenerating) "Streaming bass-tuned response..." else "Live multimodal chatbot",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (bassEnabled) {
                    BassEqualizerBars(
                        modifier = Modifier
                            .size(width = 48.dp, height = 24.dp),
                        barCount = 8,
                        active = isGenerating,
                        primaryColor = extras.glowCyan,
                        secondaryColor = extras.glowSecondary,
                    )
                }

                IconButton(
                    onClick = { geminiViewModel.clearChat() },
                    modifier = Modifier.testTag("gemini_clear_button"),
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear AI chat")
                }
            }
        }

        // Suggestions
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(quickPrompts) { prompt ->
                AssistChip(
                    onClick = {
                        geminiViewModel.sendPrompt(prompt)
                    },
                    label = { Text(prompt, style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = extras.glowCyan,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            }
        }

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                GeminiBubble(message = msg)
            }
        }

        // Attached image preview
        AnimatedVisibility(visible = attachedBitmap != null) {
            attachedBitmap?.let { bmp ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Attached image preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Text(
                        text = "Image attached for Gemini vision",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { attachedBitmap = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove attached image")
                    }
                }
            }
        }

        // Composer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.testTag("gemini_attach_image_button"),
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = "Attach image for Gemini")
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask PhonkAI anything...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gemini_prompt_input"),
                )

                IconButton(
                    onClick = {
                        val txt = inputText
                        val img = attachedBitmap
                        inputText = ""
                        attachedBitmap = null
                        geminiViewModel.sendPrompt(txt, img)
                    },
                    enabled = !isGenerating && (inputText.isNotBlank() || attachedBitmap != null),
                    modifier = Modifier
                        .background(
                            if (!isGenerating && (inputText.isNotBlank() || attachedBitmap != null)) extras.glowCyan else MaterialTheme.colorScheme.surfaceVariant,
                            CircleShape
                        )
                        .testTag("gemini_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send to Gemini",
                        tint = if (!isGenerating && (inputText.isNotBlank() || attachedBitmap != null)) Color(0xFF07050C) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun GeminiBubble(message: GeminiChatMessage) {
    val extras = LocalPhonkExtras.current
    val align = if (message.fromUser) Alignment.End else Alignment.Start
    val containerColor = when {
        message.error -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
        message.fromUser -> extras.glowPrimary.copy(alpha = 0.92f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val textColor = when {
        message.error -> MaterialTheme.colorScheme.error
        message.fromUser -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = if (message.fromUser) null else BorderStroke(
        1.dp,
        if (message.error) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else extras.glowCyan.copy(alpha = 0.35f)
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = align,
    ) {
        Surface(
            color = containerColor,
            border = border,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.fromUser) 18.dp else 4.dp,
                bottomEnd = if (message.fromUser) 4.dp else 18.dp,
            ),
            modifier = Modifier.widthIn(max = 520.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (message.hasImage) {
                    Text(
                        text = "[Image attached]",
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.8f),
                    )
                    Spacer(Modifier.height(4.dp))
                }
                if (message.streaming && message.text.isEmpty()) {
                    BassEqualizerBars(
                        modifier = Modifier.size(width = 64.dp, height = 22.dp),
                        barCount = 10,
                        primaryColor = extras.glowCyan,
                        secondaryColor = extras.glowPrimary,
                    )
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor,
                    )
                }
            }
        }
    }
}

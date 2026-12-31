package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.appCheckProviderStatus
import com.example.data.GeminiChatMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.UUID

private const val GEMINI_TAG = "GeminiViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiViewModel : ViewModel() {
    private val systemText = """
        You are PhonkAI, the built-in assistant inside Boston Phonk — a neon-obsidian encrypted group chat app.
        Keep answers punchy, clear, helpful, and concise. You help users draft room rules, write phonk lyrics/freestyles,
        explain end-to-end encryption (AES-256-GCM), brainstorm squad names, summarize pasted messages, or analyze images.
    """.trimIndent()

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemText) }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen rejects MINIMAL with HTTP 400; use LOW
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val history = mutableListOf<Content>()

    private val _messages = MutableStateFlow(
        listOf(
            GeminiChatMessage(
                id = "welcome_gemini",
                fromUser = false,
                text = "PhonkAI online. Drop a prompt, lyric idea, room rule request, or attach an image to analyze."
            )
        )
    )
    val messages: StateFlow<List<GeminiChatMessage>> = _messages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(GEMINI_TAG, "Primary model timed out; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(GEMINI_TAG, "Primary model hit transient failure; switching to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun sendPrompt(userText: String, attachedImage: Bitmap? = null) {
        val clean = userText.trim()
        if (clean.isEmpty() && attachedImage == null) return
        if (_isGenerating.value) return

        val promptLabel = clean.ifBlank { "Analyze this image." }
        val userMsg = GeminiChatMessage(
            id = "u_${UUID.randomUUID()}",
            fromUser = true,
            text = promptLabel,
            hasImage = attachedImage != null,
        )
        val botId = "b_${UUID.randomUUID()}"
        val placeholder = GeminiChatMessage(
            id = botId,
            fromUser = false,
            text = "",
            streaming = true,
        )
        _messages.value = _messages.value + userMsg + placeholder
        _isGenerating.value = true

        viewModelScope.launch {
            try {
                val inputContent = content("user") {
                    if (attachedImage != null) image(attachedImage)
                    text(promptLabel)
                }
                val reply = runWithFallback { model ->
                    val chat = model.startChat(history = history.toList())
                    val acc = StringBuilder()
                    chat.sendMessageStream(inputContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            acc.append(delta)
                            updateBotMessage(botId, acc.toString(), streaming = true, error = false)
                        }
                    }
                    acc.toString()
                }
                if (reply.isNotBlank()) {
                    history.add(inputContent)
                    history.add(content("model") { text(reply) })
                    updateBotMessage(botId, reply, streaming = false, error = false)
                } else {
                    updateBotMessage(botId, "Gemini returned an empty response. Try again.", streaming = false, error = true)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(GEMINI_TAG, "Gemini request timed out after fallback", e)
                updateBotMessage(botId, "Request timed out. Please try again.", streaming = false, error = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(GEMINI_TAG, "Gemini generation failed (provider=$appCheckProviderStatus)", e)
                val baseMsg = e.localizedMessage ?: "Failed to reach Gemini."
                val finalMsg = if (baseMsg.contains("app check", ignoreCase = true)) {
                    val tokenDiag = probeAppCheckFailure()
                    "$baseMsg\n[provider=$appCheckProviderStatus · $tokenDiag]"
                } else {
                    baseMsg
                }
                updateBotMessage(botId, finalMsg, streaming = false, error = true)
            } finally {
                _isGenerating.value = false
            }
        }
    }

    private suspend fun probeAppCheckFailure(): String = try {
        val result = FirebaseAppCheck.getInstance().getAppCheckToken(false).await()
        if (result.token.isNotBlank()) "token_issued_but_rejected" else "empty_token"
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val reason = e.message.orEmpty().take(120).ifBlank { e.javaClass.simpleName }
        "fetch_failed: $reason"
    }

    private fun updateBotMessage(id: String, text: String, streaming: Boolean, error: Boolean) {
        _messages.value = _messages.value.map { msg ->
            if (msg.id == id) msg.copy(text = text, streaming = streaming, error = error) else msg
        }
    }

    fun clearChat() {
        if (_isGenerating.value) return
        history.clear()
        _messages.value = listOf(
            GeminiChatMessage(
                id = "welcome_${UUID.randomUUID()}",
                fromUser = false,
                text = "Fresh channel opened. What are we cooking up?"
            )
        )
    }
}

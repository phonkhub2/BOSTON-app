package com.example.core

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File
import kotlin.math.min

data class VoiceRecordingResult(
    val bytes: ByteArray,
    val durationMs: Long,
    val waveformBars: List<Int>,
)

class VoiceRecorderHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L
    private val amplitudeSamples = mutableListOf<Int>()

    val isRecording: Boolean
        get() = recorder != null

    fun startRecording(): Boolean {
        return try {
            stopAndDiscard()
            val file = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            outputFile = file
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(16000)
                setAudioEncodingBitRate(24000)
                setMaxDuration(25_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = rec
            startTimeMs = System.currentTimeMillis()
            amplitudeSamples.clear()
            true
        } catch (e: Exception) {
            Log.e("VoiceRecorder", "Failed to start recording", e)
            stopAndDiscard()
            false
        }
    }

    fun sampleAmplitude(): Int {
        val amp = try {
            recorder?.maxAmplitude ?: 0
        } catch (_: Exception) {
            0
        }
        val normalized = min(100, ((amp / 32767f) * 140f).toInt().coerceAtLeast(10))
        if (amplitudeSamples.size < 48) {
            amplitudeSamples.add(normalized)
        } else {
            amplitudeSamples.removeAt(0)
            amplitudeSamples.add(normalized)
        }
        return normalized
    }

    fun stopAndCollect(): VoiceRecordingResult? {
        val rec = recorder ?: return null
        val file = outputFile
        val duration = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(500L)
        recorder = null
        return try {
            rec.stop()
            rec.release()
            val bytes = file?.takeIf { it.exists() }?.readBytes()
            file?.delete()
            outputFile = null
            if (bytes == null || bytes.isEmpty()) return null
            val bars = if (amplitudeSamples.isEmpty()) {
                List(24) { idx -> 25 + ((idx * 17) % 60) }
            } else {
                amplitudeSamples.takeLast(32)
            }
            VoiceRecordingResult(bytes = bytes, durationMs = duration, waveformBars = bars)
        } catch (e: Exception) {
            Log.e("VoiceRecorder", "Failed to stop recording", e)
            try { rec.release() } catch (_: Exception) {}
            file?.delete()
            outputFile = null
            null
        }
    }

    fun stopAndDiscard() {
        try {
            recorder?.stop()
        } catch (_: Exception) {}
        try {
            recorder?.release()
        } catch (_: Exception) {}
        recorder = null
        outputFile?.delete()
        outputFile = null
        amplitudeSamples.clear()
    }
}

class VoicePlayerHelper(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var tempFile: File? = null
    private var activeMessageId: String? = null

    fun playBytes(
        messageId: String,
        bytes: ByteArray,
        onComplete: () -> Unit,
        onError: (String) -> Unit,
    ) {
        stop()
        try {
            val file = File(context.cacheDir, "play_${messageId}_${System.currentTimeMillis()}.m4a")
            file.writeBytes(bytes)
            tempFile = file
            activeMessageId = messageId

            val player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stop()
                    onComplete()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onError("Unable to play voice note.")
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            Log.e("VoicePlayer", "Playback failed", e)
            stop()
            onError(e.localizedMessage ?: "Playback failed")
        }
    }

    fun progress(): Float {
        val player = mediaPlayer ?: return 0f
        return try {
            if (player.duration <= 0) 0f else (player.currentPosition.toFloat() / player.duration.toFloat()).coerceIn(0f, 1f)
        } catch (_: Exception) {
            0f
        }
    }

    fun isPlaying(messageId: String): Boolean {
        return activeMessageId == messageId && (try { mediaPlayer?.isPlaying == true } catch (_: Exception) { false })
    }

    fun stop() {
        try {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        activeMessageId = null
        tempFile?.delete()
        tempFile = null
    }
}

package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

private const val TAG = "JarvisAudioPlayer"

class JarvisAudioPlayer(private val context: Context) {

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    @Volatile
    private var activeAudioTrack: AudioTrack? = null

    @Volatile
    private var activeMediaPlayer: MediaPlayer? = null

    suspend fun playAudioBytes(audioBytes: ByteArray, mimeType: String) {
        stop()
        if (audioBytes.isEmpty()) return

        _isSpeaking.value = true
        try {
            withContext(Dispatchers.IO) {
                val lowerMime = mimeType.lowercase()
                when {
                    lowerMime.contains("pcm") || lowerMime.contains("l16") -> {
                        val sampleRate = parseSampleRate(lowerMime) ?: 24_000
                        playPcm16Mono(audioBytes, sampleRate)
                    }
                    isWavHeader(audioBytes) -> {
                        val wavInfo = parseWav(audioBytes)
                        if (wavInfo != null) {
                            playPcm16(wavInfo.pcmBytes, wavInfo.sampleRate, wavInfo.channels)
                        } else {
                            playViaMediaPlayer(audioBytes, "wav")
                        }
                    }
                    else -> {
                        val ext = when {
                            lowerMime.contains("mp3") || lowerMime.contains("mpeg") -> "mp3"
                            lowerMime.contains("ogg") -> "ogg"
                            lowerMime.contains("aac") -> "aac"
                            else -> "wav"
                        }
                        playViaMediaPlayer(audioBytes, ext)
                    }
                }
            }
        } catch (e: CancellationException) {
            stop()
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Audio playback failed for mime=$mimeType", e)
            throw e
        } finally {
            _amplitude.value = 0f
            _isSpeaking.value = false
        }
    }

    fun stop() {
        try {
            activeAudioTrack?.let { track ->
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
                track.flush()
                track.release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping AudioTrack", e)
        } finally {
            activeAudioTrack = null
        }

        try {
            activeMediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping MediaPlayer", e)
        } finally {
            activeMediaPlayer = null
        }

        _amplitude.value = 0f
        _isSpeaking.value = false
    }

    private suspend fun playPcm16Mono(pcmData: ByteArray, sampleRate: Int) {
        playPcm16(pcmData, sampleRate, AudioFormat.CHANNEL_OUT_MONO)
    }

    private suspend fun playPcm16(pcmData: ByteArray, sampleRate: Int, channelConfig: Int) = coroutineScope {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            channelConfig,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(channelConfig)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeAudioTrack = audioTrack
        audioTrack.play()

        val chunkSize = 2048
        var offset = 0
        try {
            while (offset < pcmData.size && isActive) {
                val len = minOf(chunkSize, pcmData.size - offset)
                _amplitude.value = computeRmsAmplitude(pcmData, offset, len)
                val written = audioTrack.write(pcmData, offset, len)
                if (written < 0) break
                offset += written
            }
        } finally {
            _amplitude.value = 0f
            try {
                audioTrack.stop()
            } catch (_: Exception) {
            }
            audioTrack.release()
            if (activeAudioTrack === audioTrack) activeAudioTrack = null
        }
    }

    private suspend fun playViaMediaPlayer(bytes: ByteArray, ext: String) = coroutineScope {
        val tempFile = File.createTempFile("jarvis_tts_", ".$ext", context.cacheDir)
        try {
            tempFile.writeBytes(bytes)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(tempFile.absolutePath)
                prepare()
                start()
            }
            activeMediaPlayer = player
            while (player.isPlaying && isActive) {
                _amplitude.value = 0.55f
                kotlinx.coroutines.delay(80L)
            }
        } finally {
            _amplitude.value = 0f
            activeMediaPlayer?.release()
            activeMediaPlayer = null
            tempFile.delete()
        }
    }

    private fun computeRmsAmplitude(data: ByteArray, offset: Int, length: Int): Float {
        if (length < 2) return 0f
        var sumSq = 0.0
        var count = 0
        var i = offset
        while (i + 1 < offset + length) {
            val lo = data[i].toInt() and 0xFF
            val hi = data[i + 1].toInt()
            val sample = (hi shl 8) or lo
            sumSq += sample.toDouble() * sample.toDouble()
            count++
            i += 2
        }
        if (count == 0) return 0f
        val rms = sqrt(sumSq / count)
        return (rms / 12000.0).toFloat().coerceIn(0.08f, 1f)
    }

    private fun parseSampleRate(mime: String): Int? {
        val regex = Regex("rate=(\\d+)")
        return regex.find(mime)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun isWavHeader(bytes: ByteArray): Boolean =
        bytes.size > 44 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()

    private data class WavInfo(val pcmBytes: ByteArray, val sampleRate: Int, val channels: Int)

    private fun parseWav(bytes: ByteArray): WavInfo? {
        return try {
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val channels = buf.getShort(22).toInt()
            val sampleRate = buf.getInt(24)
            val channelMask = if (channels == 2) AudioFormat.CHANNEL_OUT_STEREO else AudioFormat.CHANNEL_OUT_MONO
            var pos = 12
            while (pos + 8 <= bytes.size) {
                val chunkId = String(bytes, pos, 4)
                val chunkSize = buf.getInt(pos + 4)
                if (chunkId == "data" && pos + 8 + chunkSize <= bytes.size) {
                    val pcm = bytes.copyOfRange(pos + 8, pos + 8 + chunkSize)
                    return WavInfo(pcm, sampleRate, channelMask)
                }
                pos += 8 + chunkSize.coerceAtLeast(0)
            }
            null
        } catch (_: Exception) {
            null
        }
    }
}

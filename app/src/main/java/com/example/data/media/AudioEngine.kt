package com.example.data.media

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaPlayer
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

data class AudioEditParams(
    val trimStartFraction: Float = 0f,
    val trimEndFraction: Float = 1f,
    val gain: Float = 1f,         // 0.2..2.0
    val fadeInSec: Float = 0.3f,
    val fadeOutSec: Float = 0.5f,
)

class AudioEngine {
    private var audioRecord: AudioRecord? = null
    private var mediaPlayer: MediaPlayer? = null
    @Volatile private var recordingActive = false

    @SuppressLint("MissingPermission")
    suspend fun recordToWav(
        outputFile: File,
        sampleRate: Int = 24_000,
        onLevel: (Float, Long) -> Unit,
    ): Result<Int> = withContext(Dispatchers.IO) {
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding)
            .coerceAtLeast(4096)
        val recorder = try {
            AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, channelConfig, encoding, minBuf * 2)
        } catch (e: Exception) {
            return@withContext Result.failure(e)
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return@withContext Result.failure(IllegalStateException("Microphone could not initialize."))
        }
        audioRecord = recorder
        recordingActive = true
        val pcmBuffer = ByteArrayOutputStream()
        val readBuf = ByteArray(minBuf)
        val startMs = System.currentTimeMillis()
        try {
            recorder.startRecording()
            while (isActive && recordingActive) {
                val read = recorder.read(readBuf, 0, readBuf.size)
                if (read > 0) {
                    pcmBuffer.write(readBuf, 0, read)
                    // Compute RMS amplitude 0..1
                    var sumSq = 0.0
                    var i = 0
                    while (i + 1 < read) {
                        val s = ((readBuf[i + 1].toInt() shl 8) or (readBuf[i].toInt() and 0xFF)).toShort()
                        sumSq += s * s.toDouble()
                        i += 2
                    }
                    val count = (read / 2).coerceAtLeast(1)
                    val rms = (sqrt(sumSq / count) / 22000.0).toFloat().coerceIn(0.03f, 1f)
                    onLevel(rms, System.currentTimeMillis() - startMs)
                }
            }
        } catch (e: Exception) {
            return@withContext Result.failure(e)
        } finally {
            recordingActive = false
            try { recorder.stop() } catch (_: Exception) {}
            recorder.release()
            audioRecord = null
        }
        val pcmBytes = pcmBuffer.toByteArray()
        writeWavFile(outputFile, pcmBytes, sampleRate, 1)
        val durationMs = ((pcmBytes.size / 2.0) / sampleRate * 1000.0).toInt().coerceAtLeast(0)
        Result.success(durationMs)
    }

    fun stopRecording() {
        recordingActive = false
    }

    fun play(
        file: File,
        startMs: Int = 0,
        volume: Float = 1f,
        onCompleted: () -> Unit = {},
    ) {
        stopPlayback()
        if (!file.exists()) return
        mediaPlayer = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            prepare()
            setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
            if (startMs > 0 && startMs < duration) seekTo(startMs)
            setOnCompletionListener { onCompleted() }
            start()
        }
    }

    fun currentPositionMs(): Int = try {
        mediaPlayer?.currentPosition ?: 0
    } catch (_: Exception) { 0 }

    fun isPlaying(): Boolean = try {
        mediaPlayer?.isPlaying == true
    } catch (_: Exception) { false }

    fun stopPlayback() {
        mediaPlayer?.let {
            try { if (it.isPlaying) it.stop() } catch (_: Exception) {}
            try { it.release() } catch (_: Exception) {}
        }
        mediaPlayer = null
    }

    suspend fun extractWaveform(file: File, bars: Int = 64): List<Float> = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() < 48) return@withContext List(bars) { 0.12f }
        try {
            val bytes = readWavOrFallbackPcm(file)
            val samples = bytes.pcm
            if (samples.size < 4) return@withContext List(bars) { 0.12f }
            val totalShorts = samples.size / 2
            val step = (totalShorts / bars).coerceAtLeast(1)
            val peaks = (0 until bars).map { b ->
                val start = b * step
                val end = min(totalShorts, start + step)
                var maxAbs = 0
                var idx = start
                while (idx < end) {
                    val off = idx * 2
                    if (off + 1 < samples.size) {
                        val s = ((samples[off + 1].toInt() shl 8) or (samples[off].toInt() and 0xFF)).toShort()
                        val a = abs(s.toInt())
                        if (a > maxAbs) maxAbs = a
                    }
                    idx++
                }
                (maxAbs / 32768f).coerceIn(0.06f, 1f)
            }
            val peakMax = peaks.maxOrNull()?.takeIf { it > 0.05f } ?: 1f
            peaks.map { (it / peakMax).coerceIn(0.08f, 1f) }
        } catch (_: Exception) {
            List(bars) { 0.18f }
        }
    }

    suspend fun renderEditedWav(
        inputFile: File,
        outputFile: File,
        params: AudioEditParams,
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val decoded = readWavOrFallbackPcm(inputFile)
            val sr = decoded.sampleRate
            val ch = decoded.channels
            val frameBytes = ch * 2
            val totalFrames = decoded.pcm.size / frameBytes
            val startFrame = (totalFrames * params.trimStartFraction.coerceIn(0f, 0.95f)).toInt()
            val endFrame = (totalFrames * params.trimEndFraction.coerceIn(params.trimStartFraction + 0.02f, 1f)).toInt()
                .coerceAtMost(totalFrames)
            val outFrames = (endFrame - startFrame).coerceAtLeast(1)
            val outBytes = ByteArray(outFrames * frameBytes)
            val fadeInFrames = (params.fadeInSec * sr).toInt().coerceAtLeast(0)
            val fadeOutFrames = (params.fadeOutSec * sr).toInt().coerceAtLeast(0)

            for (f in 0 until outFrames) {
                val envIn = if (fadeInFrames > 0 && f < fadeInFrames) f.toFloat() / fadeInFrames else 1f
                val rem = outFrames - 1 - f
                val envOut = if (fadeOutFrames > 0 && rem < fadeOutFrames) rem.toFloat() / fadeOutFrames else 1f
                val mult = params.gain * envIn * envOut
                for (c in 0 until ch) {
                    val srcIdx = (startFrame + f) * frameBytes + c * 2
                    val dstIdx = f * frameBytes + c * 2
                    val sample = ((decoded.pcm[srcIdx + 1].toInt() shl 8) or (decoded.pcm[srcIdx].toInt() and 0xFF)).toShort()
                    val scaled = (sample * mult).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    outBytes[dstIdx] = (scaled and 0xFF).toByte()
                    outBytes[dstIdx + 1] = ((scaled shr 8) and 0xFF).toByte()
                }
            }
            writeWavFile(outputFile, outBytes, sr, ch)
            val durationMs = ((outFrames.toDouble() / sr) * 1000.0).toInt().coerceAtLeast(1)
            Result.success(durationMs)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private data class DecodedPcm(val pcm: ByteArray, val sampleRate: Int, val channels: Int)

    private fun readWavOrFallbackPcm(file: File): DecodedPcm {
        val raw = FileInputStream(file).use { it.readBytes() }
        if (raw.size > 44 &&
            raw[0] == 'R'.code.toByte() && raw[1] == 'I'.code.toByte() &&
            raw[2] == 'F'.code.toByte() && raw[3] == 'F'.code.toByte()
        ) {
            val channels = ByteBuffer.wrap(raw, 22, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt().coerceIn(1, 2)
            val sr = ByteBuffer.wrap(raw, 24, 4).order(ByteOrder.LITTLE_ENDIAN).int.coerceIn(8000, 96000)
            // Find 'data' chunk robustly
            var offset = 12
            while (offset + 8 <= raw.size) {
                val id = String(raw, offset, 4)
                val size = ByteBuffer.wrap(raw, offset + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
                if (id == "data" && size >= 0) {
                    val start = offset + 8
                    val end = (start + size).coerceAtMost(raw.size)
                    return DecodedPcm(raw.copyOfRange(start, end), sr, channels)
                }
                offset += 8 + size.coerceAtLeast(0)
            }
            return DecodedPcm(raw.copyOfRange(44, raw.size), sr, channels)
        }
        return decodeCompressedAudioToPcm(file)
    }

    private fun decodeCompressedAudioToPcm(file: File): DecodedPcm {
        val extractor = MediaExtractor()
        extractor.setDataSource(file.absolutePath)
        var trackIndex = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val f = extractor.getTrackFormat(i)
            val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) {
                trackIndex = i
                format = f
                break
            }
        }
        if (trackIndex < 0 || format == null) {
            extractor.release()
            throw IllegalStateException("No audio track found in selected file.")
        }
        extractor.selectTrack(trackIndex)
        val mime = format.getString(MediaFormat.KEY_MIME)!!
        val sr = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44_100
        val ch = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1
        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()
        val out = ByteArrayOutputStream()
        val info = MediaCodec.BufferInfo()
        var eos = false
        var outEos = false
        val maxBytes = sr * ch * 2 * 180 // cap 3 minutes
        while (!outEos && out.size() < maxBytes) {
            if (!eos) {
                val inIdx = codec.dequeueInputBuffer(10_000)
                if (inIdx >= 0) {
                    val buf = codec.getInputBuffer(inIdx)!!
                    val read = extractor.readSampleData(buf, 0)
                    if (read < 0) {
                        codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        eos = true
                    } else {
                        codec.queueInputBuffer(inIdx, 0, read, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }
            val outIdx = codec.dequeueOutputBuffer(info, 10_000)
            if (outIdx >= 0) {
                val buf = codec.getOutputBuffer(outIdx)!!
                val chunk = ByteArray(info.size)
                buf.position(info.offset)
                buf.limit(info.offset + info.size)
                buf.get(chunk)
                out.write(chunk)
                codec.releaseOutputBuffer(outIdx, false)
                if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outEos = true
            }
        }
        codec.stop()
        codec.release()
        extractor.release()
        return DecodedPcm(out.toByteArray(), sr, ch.coerceIn(1, 2))
    }

    private fun writeWavFile(file: File, pcm: ByteArray, sampleRate: Int, channels: Int) {
        val byteRate = sampleRate * channels * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + pcm.size)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * 2).toShort())
            putShort(16)
            put("data".toByteArray())
            putInt(pcm.size)
        }.array()
        FileOutputStream(file).use {
            it.write(header)
            it.write(pcm)
        }
    }

    fun release() {
        stopRecording()
        stopPlayback()
    }
}

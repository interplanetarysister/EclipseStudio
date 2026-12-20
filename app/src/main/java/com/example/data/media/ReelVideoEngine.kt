package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.min

enum class KenBurnsMotion(val label: String) {
    ZOOM_IN("Zoom In"),
    ZOOM_OUT("Zoom Out"),
    PAN_LEFT("Pan Left"),
    PAN_RIGHT("Pan Right"),
}

data class ReelScene(
    val id: String,
    val title: String,
    val caption: String,
    val durationSec: Float = 3.5f,
    val motion: KenBurnsMotion = KenBurnsMotion.ZOOM_IN,
    val bitmap: Bitmap? = null,
    val imageFileName: String = "",
    val fallbackDrawableKey: String = "img_eclipse_hero",
)

class ReelVideoEngine(private val context: Context) {

    /**
     * Compiles real H.264 MP4 reel from scene bitmaps, Ken Burns camera motion, caption overlays,
     * and an optional progress outro card. If an audio track is supplied, Media3 Transformer muxes it.
     */
    suspend fun compileReelToMp4(
        scenes: List<ReelScene>,
        outFile: File,
        videoWidth: Int,
        videoHeight: Int,
        showOutroProgress: Boolean,
        campaignTitle: String,
        progressPercent: Int,
        ctaText: String,
        audioFile: File? = null,
        onProgress: (Float) -> Unit = {},
    ): Result<Int> = withContext(Dispatchers.Default) {
        try {
            require(scenes.isNotEmpty()) { "Add at least one scene before rendering a reel." }
            val w = (videoWidth / 16 * 16).coerceIn(320, 1080)
            val h = (videoHeight / 16 * 16).coerceIn(320, 1920)
            val fps = 24
            val silentTarget = if (audioFile != null && audioFile.exists()) {
                File(outFile.parentFile, "tmp_silent_${System.currentTimeMillis()}.mp4")
            } else outFile

            val mime = MediaFormat.MIMETYPE_VIDEO_AVC
            val format = MediaFormat.createVideoFormat(mime, w, h).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, if (w * h > 800_000) 4_000_000 else 2_500_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            }
            val encoder = MediaCodec.createEncoderByType(mime)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()
            val muxer = MediaMuxer(silentTarget.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var muxerStarted = false
            val bufferInfo = MediaCodec.BufferInfo()

            fun drain(endOfStream: Boolean) {
                if (endOfStream) encoder.signalEndOfInputStream()
                while (true) {
                    val outIdx = encoder.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000 else 0)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endOfStream) return
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outIdx >= 0 -> {
                            val data = encoder.getOutputBuffer(outIdx)!!
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                bufferInfo.size = 0
                            }
                            if (bufferInfo.size != 0 && muxerStarted) {
                                data.position(bufferInfo.offset)
                                data.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, data, bufferInfo)
                            }
                            encoder.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return
                        }
                    }
                }
            }

            val outroSec = if (showOutroProgress) 2.5f else 0f
            val totalFrames = ((scenes.sumOf { it.durationSec.toDouble() } + outroSec) * fps).toInt().coerceAtLeast(fps)
            var writtenFrames = 0

            scenes.forEach { scene ->
                val sceneFrames = (scene.durationSec * fps).toInt().coerceAtLeast(12)
                for (f in 0 until sceneFrames) {
                    val t = f.toFloat() / (sceneFrames - 1).coerceAtLeast(1)
                    val canvas = inputSurface.lockCanvas(null)
                    drawReelSceneFrame(canvas, w, h, scene, t)
                    inputSurface.unlockCanvasAndPost(canvas)
                    drain(false)
                    writtenFrames++
                    if (writtenFrames % 4 == 0) {
                        onProgress((writtenFrames.toFloat() / totalFrames) * (if (audioFile != null) 0.8f else 0.98f))
                    }
                }
            }

            if (showOutroProgress) {
                val outroFrames = (outroSec * fps).toInt().coerceAtLeast(12)
                for (f in 0 until outroFrames) {
                    val t = f.toFloat() / (outroFrames - 1).coerceAtLeast(1)
                    val canvas = inputSurface.lockCanvas(null)
                    drawOutroFrame(canvas, w, h, campaignTitle, progressPercent, ctaText, t)
                    inputSurface.unlockCanvasAndPost(canvas)
                    drain(false)
                    writtenFrames++
                }
            }

            drain(true)
            encoder.stop()
            encoder.release()
            inputSurface.release()
            if (muxerStarted) {
                muxer.stop()
            }
            muxer.release()

            val totalMs = ((writtenFrames.toDouble() / fps) * 1000.0).toInt()
            if (audioFile != null && audioFile.exists() && silentTarget != outFile) {
                onProgress(0.85f)
                val muxResult = muxVideoAndAudio(silentTarget, audioFile, outFile)
                silentTarget.delete()
                if (muxResult.isFailure) return@withContext Result.failure(muxResult.exceptionOrNull()!!)
            }
            onProgress(1f)
            Result.success(totalMs)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun drawReelSceneFrame(canvas: Canvas, w: Int, h: Int, scene: ReelScene, t: Float) {
        canvas.drawColor(Color.parseColor("#05070F"))
        val bmp = scene.bitmap
        if (bmp != null) {
            val scale = when (scene.motion) {
                KenBurnsMotion.ZOOM_IN -> 1.02f + 0.14f * t
                KenBurnsMotion.ZOOM_OUT -> 1.16f - 0.14f * t
                KenBurnsMotion.PAN_LEFT, KenBurnsMotion.PAN_RIGHT -> 1.14f
            }
            val srcRatio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
            val dstRatio = w.toFloat() / h.coerceAtLeast(1)
            val baseW = if (srcRatio > dstRatio) h * srcRatio else w.toFloat()
            val baseH = if (srcRatio > dstRatio) h.toFloat() else w / srcRatio
            val dw = baseW * scale
            val dh = baseH * scale
            val panShift = (dw - w) * 0.35f
            val offsetX = when (scene.motion) {
                KenBurnsMotion.PAN_LEFT -> panShift * (0.5f - t)
                KenBurnsMotion.PAN_RIGHT -> panShift * (t - 0.5f)
                else -> 0f
            }
            val rect = RectF((w - dw) / 2f + offsetX, (h - dh) / 2f, (w + dw) / 2f + offsetX, (h + dh) / 2f)
            canvas.drawBitmap(bmp, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        val grad = Paint().apply {
            shader = LinearGradient(
                0f, h * 0.45f, 0f, h.toFloat(),
                Color.TRANSPARENT, Color.argb(230, 5, 7, 15), Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), grad)

        val pad = w * 0.08f
        val textW = (w - pad * 2).toInt().coerceAtLeast(120)
        val alpha = (min(1f, t * 4f) * 255).toInt().coerceIn(80, 255)
        if (scene.caption.isNotBlank()) {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(alpha, 242, 245, 252)
                textSize = w * 0.056f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val layout = StaticLayout.Builder.obtain(scene.caption.trim(), 0, scene.caption.trim().length, paint, textW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(4).build()
            canvas.save()
            canvas.translate(pad, h * 0.68f - layout.height / 2f)
            layout.draw(canvas)
            canvas.restore()
        }
    }

    private fun drawOutroFrame(
        canvas: Canvas,
        w: Int,
        h: Int,
        title: String,
        progressPct: Int,
        ctaText: String,
        t: Float,
    ) {
        canvas.drawColor(Color.parseColor("#05070F"))
        val cx = w / 2f
        val cy = h * 0.40f
        val r = min(w, h) * 0.20f
        val ringBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = r * 0.14f
            color = Color.parseColor("#1A233D")
        }
        val ringFg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = r * 0.14f
            color = Color.parseColor("#FFB347")
        }
        canvas.drawCircle(cx, cy, r, ringBg)
        val sweep = (progressPct / 100f * 360f) * min(1f, t * 1.6f)
        canvas.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -90f, sweep, false, ringFg)

        val pctPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F2F5FC")
            textSize = r * 0.56f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("$progressPct%", cx, cy + pctPaint.textSize * 0.35f, pctPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F2F5FC")
            textSize = w * 0.056f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val pad = w * 0.08f
        val tw = (w - pad * 2).toInt()
        val safeTitle = title.ifBlank { "Support Our Campaign" }
        val layout = StaticLayout.Builder.obtain(safeTitle, 0, safeTitle.length, titlePaint, tw)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(2).build()
        canvas.save()
        canvas.translate(pad, h * 0.62f)
        layout.draw(canvas)
        canvas.restore()

        val cta = ctaText.ifBlank { "Donate via link in bio" }.take(44)
        val ctaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1C1000")
            textSize = w * 0.036f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val ph = w * 0.095f
        val pw = min(w * 0.80f, ctaPaint.measureText(cta) + w * 0.12f)
        val pill = RectF(cx - pw / 2f, h * 0.76f, cx + pw / 2f, h * 0.76f + ph)
        canvas.drawRoundRect(pill, ph / 2f, ph / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFB347") })
        canvas.drawText(cta, cx, pill.centerY() - (ctaPaint.descent() + ctaPaint.ascent()) / 2f, ctaPaint)
    }

    @OptIn(UnstableApi::class)
    private suspend fun muxVideoAndAudio(
        videoFile: File,
        audioFile: File,
        outFile: File,
    ): Result<Unit> = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            val videoItem = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(videoFile))).build()
            val audioItem = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(audioFile))).build()
            val composition = Composition.Builder(
                listOf(
                    EditedMediaItemSequence(videoItem),
                    EditedMediaItemSequence(audioItem),
                ),
            ).build()
            val transformer = Transformer.Builder(context)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cont.isActive) cont.resume(Result.success(Unit))
                    }
                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        if (cont.isActive) cont.resume(Result.failure(exportException))
                    }
                })
                .build()
            transformer.start(composition, outFile.absolutePath)
            cont.invokeOnCancellation { transformer.cancel() }
        }
    }

    @OptIn(UnstableApi::class)
    suspend fun trimAndExportVideo(
        inputUri: Uri,
        outputFile: File,
        startMs: Long,
        endMs: Long,
        speed: Float,
        muteAudio: Boolean,
        targetHeight: Int?,
    ): Result<Int> = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            val clipConfig = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(startMs.coerceAtLeast(0L))
                .apply { if (endMs > startMs) setEndPositionMs(endMs) }
                .build()
            val mediaItem = MediaItem.Builder()
                .setUri(inputUri)
                .setClippingConfiguration(clipConfig)
                .build()

            val videoEffects = mutableListOf<Effect>()
            if (targetHeight != null && targetHeight in 480..1920) {
                videoEffects.add(Presentation.createForHeight(targetHeight))
            }
            val audioProcessors = mutableListOf<androidx.media3.common.audio.AudioProcessor>()
            if (speed != 1f && !muteAudio) {
                val sonic = SonicAudioProcessor().apply { setSpeed(speed.coerceIn(0.5f, 2.0f)) }
                audioProcessors.add(sonic)
            }
            val edited = EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(muteAudio)
                .setEffects(Effects(audioProcessors, videoEffects))
                .build()

            val transformer = Transformer.Builder(context)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        val dur = exportResult.durationMs.toInt().coerceAtLeast(0)
                        if (cont.isActive) cont.resume(Result.success(dur))
                    }
                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        if (cont.isActive) cont.resume(Result.failure(exportException))
                    }
                })
                .build()
            transformer.start(edited, outputFile.absolutePath)
            cont.invokeOnCancellation { transformer.cancel() }
        }
    }
}

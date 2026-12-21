package com.example.data.media

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.model.PlatformPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class AstralFilter(val label: String) {
    NATURAL("Natural"),
    TOTALITY("Totality"),
    CORONA_GOLD("Corona"),
    NEBULA_CYAN("Nebula"),
    SOLSTICE("Solstice"),
    MONO_ECLIPSE("Monolith"),
}

data class ImageEditSpec(
    val filter: AstralFilter = AstralFilter.NATURAL,
    val brightness: Float = 0f,     // -0.4..0.4
    val contrast: Float = 1f,       // 0.6..1.5
    val saturation: Float = 1f,     // 0..1.8
    val warmth: Float = 0f,         // -0.4..0.4
    val vignette: Float = 0.25f,    // 0..0.85
    val headlineText: String = "",
    val ctaText: String = "",
    val showProgressBadge: Boolean = false,
    val progressPercent: Int = 0,
    val raisedLabel: String = "",
    val textAtTop: Boolean = false,
)

class MediaStorageManager(private val context: Context) {
    private val appContext = context.applicationContext
    val mediaDir: File = File(appContext.filesDir, "eclipse_media").apply { mkdirs() }

    // localFileName comes from Firestore; only a plain basename may
    // resolve inside eclipse_media (see MediaFileSafety).
    fun fileFor(fileName: String): File = MediaFileSafety.containedFile(mediaDir, fileName)

    fun newFile(prefix: String, extension: String): File =
        File(mediaDir, MediaFileSafety.safeGeneratedName(prefix, extension, System.currentTimeMillis()))

    fun loadBitmap(fileName: String): Bitmap? {
        if (fileName.isBlank()) return null
        val file = fileFor(fileName)
        return if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
    }

    suspend fun loadBitmapFromUri(uri: Uri, maxDim: Int = 1600): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sample = 1
            val longest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (longest / sample > maxDim) sample *= 2
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            appContext.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun copyUriToPrivateFile(uri: Uri, prefix: String, ext: String): File = withContext(Dispatchers.IO) {
        val out = newFile(prefix, ext)
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(out).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Unable to read selected file.")
        out
    }

    suspend fun saveBitmap(bitmap: Bitmap, prefix: String = "img"): File = withContext(Dispatchers.IO) {
        val out = newFile(prefix, "png")
        FileOutputStream(out).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        }
        out
    }

    suspend fun saveBytes(bytes: ByteArray, prefix: String, ext: String): File = withContext(Dispatchers.IO) {
        val out = newFile(prefix, ext)
        FileOutputStream(out).use { it.write(bytes) }
        out
    }

    fun buildColorMatrix(spec: ImageEditSpec): ColorMatrix {
        val result = ColorMatrix()

        // Filter baseline
        when (spec.filter) {
            AstralFilter.NATURAL -> Unit
            AstralFilter.TOTALITY -> result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.08f, 0f, 0f, 0f, -12f,
                        0f, 1.02f, 0f, 0f, -10f,
                        0f, 0f, 1.18f, 0f, 12f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            AstralFilter.CORONA_GOLD -> result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.22f, 0.04f, 0f, 0f, 14f,
                        0.02f, 1.08f, 0f, 0f, 6f,
                        0f, 0f, 0.86f, 0f, -12f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            AstralFilter.NEBULA_CYAN -> result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        0.90f, 0f, 0.06f, 0f, -8f,
                        0f, 1.08f, 0.08f, 0f, 4f,
                        0.02f, 0.10f, 1.24f, 0f, 16f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            AstralFilter.SOLSTICE -> result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.18f, 0.08f, 0f, 0f, 10f,
                        0f, 0.96f, 0.06f, 0f, -2f,
                        0.04f, 0f, 1.10f, 0f, 10f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
            AstralFilter.MONO_ECLIPSE -> {
                val mono = ColorMatrix().apply { setSaturation(0f) }
                result.postConcat(mono)
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.18f, 0f, 0f, 0f, -18f,
                            0f, 1.18f, 0f, 0f, -18f,
                            0f, 0f, 1.22f, 0f, -12f,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    ),
                )
            }
        }

        // Saturation
        val sat = ColorMatrix().apply { setSaturation(spec.saturation) }
        result.postConcat(sat)

        // Contrast + brightness + warmth
        val c = spec.contrast
        val b = spec.brightness * 255f
        val t = (1f - c) * 128f + b
        val w = spec.warmth * 35f
        result.postConcat(
            ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, t + w,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c, 0f, t - w,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
        return result
    }

    fun renderFlattenedImage(
        source: Bitmap,
        spec: ImageEditSpec,
        targetWidth: Int,
        targetHeight: Int,
    ): Bitmap {
        val out = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.parseColor("#05070F"))

        // Center-crop source to target aspect
        val srcRatio = source.width.toFloat() / source.height.coerceAtLeast(1)
        val dstRatio = targetWidth.toFloat() / targetHeight.coerceAtLeast(1)
        val drawRect = if (srcRatio > dstRatio) {
            val scaledW = targetHeight * srcRatio
            val left = (targetWidth - scaledW) / 2f
            RectF(left, 0f, left + scaledW, targetHeight.toFloat())
        } else {
            val scaledH = targetWidth / srcRatio
            val top = (targetHeight - scaledH) / 2f
            RectF(0f, top, targetWidth.toFloat(), top + scaledH)
        }

        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildColorMatrix(spec))
        }
        canvas.drawBitmap(source, null, drawRect, imgPaint)

        // Vignette
        if (spec.vignette > 0.01f) {
            val vigRadius = maxOf(targetWidth, targetHeight) * 0.78f
            val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    targetWidth / 2f,
                    targetHeight / 2f,
                    vigRadius,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb((spec.vignette * 190).toInt().coerceIn(0, 220), 5, 7, 15),
                    ),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, targetWidth.toFloat(), targetHeight.toFloat(), vigPaint)
        }

        val pad = targetWidth * 0.07f
        val hasText = spec.headlineText.isNotBlank() || spec.ctaText.isNotBlank()

        if (hasText) {
            val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = if (spec.textAtTop) {
                    LinearGradient(
                        0f, 0f, 0f, targetHeight * 0.55f,
                        Color.argb(215, 5, 7, 15), Color.TRANSPARENT, Shader.TileMode.CLAMP,
                    )
                } else {
                    LinearGradient(
                        0f, targetHeight * 0.42f, 0f, targetHeight.toFloat(),
                        Color.TRANSPARENT, Color.argb(228, 5, 7, 15), Shader.TileMode.CLAMP,
                    )
                }
            }
            canvas.drawRect(0f, 0f, targetWidth.toFloat(), targetHeight.toFloat(), shadePaint)
        }

        // Progress Pill Badge
        if (spec.showProgressBadge) {
            val badgeText = if (spec.raisedLabel.isNotBlank()) {
                "${spec.progressPercent}% FUNDED • ${spec.raisedLabel}"
            } else {
                "${spec.progressPercent}% FUNDED"
            }
            val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFB347")
                textSize = targetWidth * 0.032f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            val textW = badgePaint.measureText(badgeText)
            val pillH = targetWidth * 0.076f
            val pillRect = RectF(
                pad,
                if (spec.textAtTop) targetHeight - pad - pillH else pad,
                pad + textW + targetWidth * 0.07f,
                (if (spec.textAtTop) targetHeight - pad - pillH else pad) + pillH,
            )
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(200, 12, 17, 32) }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.argb(180, 255, 179, 71)
            }
            canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, bgPaint)
            canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, strokePaint)
            val baseline = pillRect.centerY() - (badgePaint.descent() + badgePaint.ascent()) / 2f
            canvas.drawText(badgeText, pillRect.left + targetWidth * 0.035f, baseline, badgePaint)
        }

        // Headline + CTA
        val textWidth = (targetWidth - pad * 2).toInt().coerceAtLeast(100)
        var cursorY = if (spec.textAtTop) pad * 1.1f else targetHeight * 0.66f
        if (spec.headlineText.isNotBlank()) {
            val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F2F5FC")
                textSize = targetWidth * 0.064f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                setShadowLayer(16f, 0f, 4f, Color.argb(180, 0, 0, 0))
            }
            val layout = StaticLayout.Builder.obtain(
                spec.headlineText.trim(), 0, spec.headlineText.trim().length, hPaint, textWidth,
            ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(4).build()
            if (!spec.textAtTop) {
                cursorY = targetHeight - pad - layout.height - (if (spec.ctaText.isNotBlank()) targetWidth * 0.11f else 0f)
            }
            canvas.save()
            canvas.translate(pad, cursorY.coerceAtLeast(pad))
            layout.draw(canvas)
            canvas.restore()
            cursorY = cursorY.coerceAtLeast(pad) + layout.height + targetWidth * 0.032f
        }
        if (spec.ctaText.isNotBlank()) {
            val ctaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1C1000")
                textSize = targetWidth * 0.034f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val label = spec.ctaText.trim().take(48)
            val tw = ctaPaint.measureText(label)
            val ph = targetWidth * 0.082f
            val yTop = cursorY.coerceAtMost(targetHeight - pad - ph)
            val ctaRect = RectF(pad, yTop, (pad + tw + targetWidth * 0.08f).coerceAtMost(targetWidth - pad), yTop + ph)
            canvas.drawRoundRect(ctaRect, ph / 2f, ph / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFB347") })
            val base = ctaRect.centerY() - (ctaPaint.descent() + ctaPaint.ascent()) / 2f
            canvas.drawText(label, ctaRect.left + targetWidth * 0.04f, base, ctaPaint)
        }

        return out
    }

    suspend fun exportToMediaStore(
        fileName: String,
        displayName: String,
        mimeType: String,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val source = fileFor(fileName)
            require(source.exists()) { "Media file not found on device." }
            val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
            val resolver = appContext.contentResolver
            val (collection, relPath) = when {
                mimeType.startsWith("image/") -> {
                    val col = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    } else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    col to "${Environment.DIRECTORY_PICTURES}/EclipseStudio"
                }
                mimeType.startsWith("video/") -> {
                    val col = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    } else MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    col to "${Environment.DIRECTORY_MOVIES}/EclipseStudio"
                }
                else -> {
                    val col = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    } else MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    col to "${Environment.DIRECTORY_MUSIC}/EclipseStudio"
                }
            }

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(collection, values)
                ?: throw IllegalStateException("Could not create MediaStore entry.")
            resolver.openOutputStream(uri)?.use { out ->
                source.inputStream().use { it.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val cb = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareAsset(
        activityContext: Context,
        text: String,
        localFileName: String,
        mimeType: String,
        preset: PlatformPreset?,
    ) {
        if (text.isNotBlank()) {
            copyToClipboard("Eclipse Studio Caption", text)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            if (localFileName.isNotBlank() && fileFor(localFileName).exists()) {
                val uri = FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    fileFor(localFileName),
                )
                type = mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            if (text.isNotBlank()) {
                putExtra(Intent.EXTRA_TEXT, text)
            }
        }

        // Try targeted social app package if installed; otherwise open chooser
        val pm = appContext.packageManager
        val matchedPkg = preset?.targetPackages?.firstOrNull { pkg ->
            try {
                pm.getPackageInfo(pkg, 0)
                intent.setPackage(pkg)
                intent.resolveActivity(pm) != null
            } catch (_: Exception) {
                false
            }
        }
        if (matchedPkg != null) {
            intent.setPackage(matchedPkg)
            activityContext.startActivity(intent)
        } else {
            intent.setPackage(null)
            activityContext.startActivity(Intent.createChooser(intent, "Share via Eclipse Studio"))
        }
    }
}

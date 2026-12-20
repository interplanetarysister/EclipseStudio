package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.Campaign
import com.example.data.model.CampaignCategory
import com.example.data.model.ExtractedCampaignDraft
import com.example.data.model.GeneratedPostPack
import com.example.data.model.PlatformPreset
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit

private const val TAG = "EclipseAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL = "gemini-nano-banana-2.1"
private const val TTS_MODEL = "gemini-3.1-flash-tts-preview"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

data class GeneratedAudioResult(
    val wavBytes: ByteArray,
    val sampleRate: Int,
    val durationMs: Int,
)

class EclipseAiService {
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val campaignSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Short, inspiring fundraising campaign title"),
                "organizer" to Schema.string(description = "Organizer or nonprofit name"),
                "category" to Schema.enumeration(
                    values = CampaignCategory.entries.map { it.name },
                    description = "Best matching fundraising category",
                ),
                "story" to Schema.string(description = "Clear 2-4 sentence summary of the campaign story"),
                "goalAmount" to Schema.double(description = "Funding goal amount in USD; 0 if unknown"),
                "raisedAmount" to Schema.double(description = "Amount raised so far in USD; 0 if unknown"),
                "deadline" to Schema.string(description = "Deadline label or date; empty string if unknown"),
                "donationUrl" to Schema.string(description = "Donation URL if present; empty string otherwise"),
                "talkingPoints" to Schema.array(
                    items = Schema.string(),
                    description = "Up to 5 concise impact talking points",
                ),
                "milestones" to Schema.array(
                    items = Schema.string(),
                    description = "Up to 4 funding milestones",
                ),
            ),
        )
    }

    private val postPackSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Short label for this post inside the content library"),
                "hook" to Schema.string(description = "Scroll-stopping opening line or headline"),
                "caption" to Schema.string(description = "Main social post body tailored to the platform"),
                "cta" to Schema.string(description = "Direct call-to-action line"),
                "hashtags" to Schema.array(
                    items = Schema.string(),
                    description = "Relevant hashtags prefixed with #",
                ),
                "scriptBeats" to Schema.array(
                    items = Schema.string(),
                    description = "4 to 6 short visual storyboard beats for a reel or carousel",
                ),
                "imagePrompt" to Schema.string(description = "Vivid art-direction prompt to generate matching visual artwork"),
                "voiceoverScript" to Schema.string(description = "Concise 15-30 second spoken narration script"),
            ),
        )
    }

    private fun campaignModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = campaignSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
        )

    private fun postPackModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = postPackSchema
                maxOutputTokens = 6144
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
        )

    private val primaryCampaignModel by lazy { campaignModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackCampaignModel by lazy { campaignModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }
    private val primaryPostModel by lazy { postPackModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackPostModel by lazy { postPackModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val ttsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = TTS_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
            },
        )
    }

    private fun buildImageModel(preset: PlatformPreset?): GenerativeModel {
        val ratio = when (preset?.aspectRatioLabel) {
            "9:16" -> AspectRatio.PORTRAIT_9x16
            "16:9", "1.91:1" -> AspectRatio.LANDSCAPE_16x9
            "4:5" -> AspectRatio.PORTRAIT_3x4
            else -> AspectRatio.SQUARE_1x1
        }
        return Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(ratio)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            },
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun fetchUrlMetadataBestEffort(rawUrl: String): String = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) return@withContext ""
        try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 EclipseStudio/1.0")
                .build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext ""
                val html = res.body?.string().orEmpty().take(48_000)
                val title = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .find(html)?.groupValues?.getOrNull(1)?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
                val ogDesc = Regex("property=[\"']og:description[\"']\\s+content=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()
                val metaDesc = Regex("name=[\"']description[\"']\\s+content=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()
                val ogTitle = Regex("property=[\"']og:title[\"']\\s+content=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.getOrNull(1).orEmpty()
                buildString {
                    if (ogTitle.isNotBlank()) appendLine("Page Title: $ogTitle")
                    else if (title.isNotBlank()) appendLine("Page Title: $title")
                    if (ogDesc.isNotBlank()) appendLine("Description: $ogDesc")
                    else if (metaDesc.isNotBlank()) appendLine("Description: $metaDesc")
                }.trim()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Best-effort URL metadata fetch skipped: ${e.message}")
            ""
        }
    }

    suspend fun extractCampaign(
        rawText: String,
        urlHint: String,
    ): ExtractedCampaignDraft {
        val fetchedSnippet = if (urlHint.isNotBlank()) fetchUrlMetadataBestEffort(urlHint) else ""
        val combined = buildString {
            if (urlHint.isNotBlank()) appendLine("Campaign URL: $urlHint")
            if (fetchedSnippet.isNotBlank()) appendLine("Fetched Metadata:\n$fetchedSnippet")
            if (rawText.isNotBlank()) appendLine("User Provided Details:\n$rawText")
        }.trim()
        require(combined.isNotBlank()) { "Please paste campaign details or a link first." }

        val prompt = """
            Extract structured fundraising campaign information from the input below.
            Never invent fake donation URLs or fake raised totals; use 0 if amounts are missing.
            Keep talkingPoints and milestones concise and inspiring.

            $combined
        """.trimIndent()

        val jsonText = runWithFallback(primaryCampaignModel, fallbackCampaignModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buf.append(it) }
            }
            buf.toString()
        }
        val json = JSONObject(jsonText)
        val tpArr = json.optJSONArray("talkingPoints")
        val msArr = json.optJSONArray("milestones")
        return ExtractedCampaignDraft(
            title = json.optString("title").trim().take(120),
            organizer = json.optString("organizer").trim().take(100),
            category = CampaignCategory.safeParse(json.optString("category")),
            story = json.optString("story").trim().take(4000),
            goalAmount = json.optDouble("goalAmount", 0.0).takeIf { !it.isNaN() }?.coerceAtLeast(0.0) ?: 0.0,
            raisedAmount = json.optDouble("raisedAmount", 0.0).takeIf { !it.isNaN() }?.coerceAtLeast(0.0) ?: 0.0,
            deadline = json.optString("deadline").trim().take(40),
            donationUrl = json.optString("donationUrl").trim().ifEmpty { urlHint.trim() }.take(500),
            talkingPoints = (0 until (tpArr?.length() ?: 0)).mapNotNull { tpArr?.optString(it)?.takeIf(String::isNotBlank) }.take(12),
            milestones = (0 until (msArr?.length() ?: 0)).mapNotNull { msArr?.optString(it)?.takeIf(String::isNotBlank) }.take(12),
        )
    }

    suspend fun generatePostPack(
        campaign: Campaign,
        preset: PlatformPreset?,
        angle: String,
        tone: String,
        extraNotes: String,
        onPartialCharCount: (Int) -> Unit = {},
    ): GeneratedPostPack {
        val presetGuidance = if (preset != null) {
            """
            Target Platform Preset: ${preset.name} (${preset.formatLabel}, ${preset.aspectRatioLabel})
            Maximum caption length: ${preset.charLimit} characters
            Target hashtags count: ${preset.recommendedHashtags}
            Recommended duration: ${if (preset.recommendedDurationSec > 0) "${preset.recommendedDurationSec}s" else "Static post"}
            Tone guidance: ${preset.toneHint}
            Hook guidance: ${preset.hookGuidance}
            """.trimIndent()
        } else {
            "Target Platform: Freeform multi-channel fundraising post (no preset limit)."
        }

        val prompt = """
            You are an expert fundraising campaign strategist and social media creative director.
            Create a compelling promotional social post pack for this fundraiser.

            Campaign: ${campaign.title}
            Organizer: ${campaign.organizer.ifBlank { "Community Organizer" }}
            Category: ${campaign.categoryEnum.label}
            Progress: ${"$"}${campaign.raisedAmount.toInt()} raised of ${"$"}${campaign.goalAmount.toInt()} (${campaign.progressPercent}%)
            Deadline: ${campaign.deadline.ifBlank { "Ongoing" }}
            Donation URL: ${campaign.donationUrl.ifBlank { "Link in bio" }}
            Story: ${campaign.story}
            Talking Points: ${campaign.talkingPoints.joinToString(" | ")}
            Milestones: ${campaign.milestones.joinToString(" | ")}

            $presetGuidance
            Campaign Angle: $angle
            Voice Tone: $tone
            Additional Notes: ${extraNotes.ifBlank { "None" }}

            Requirements:
            - Respect the platform character limit strictly for caption+cta if a preset is active.
            - Provide 4 to 6 visual storyboard beats in scriptBeats suitable for a short reel or carousel.
            - Provide a rich visual imagePrompt with zero overlaid text requested.
            - Provide a natural, heartfelt voiceoverScript ready for spoken TTS narration (40-85 words).
        """.trimIndent()

        val jsonText = runWithFallback(primaryPostModel, fallbackPostModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                    onPartialCharCount(buf.length)
                }
            }
            buf.toString()
        }
        val json = JSONObject(jsonText)
        val tagsArr = json.optJSONArray("hashtags")
        val beatsArr = json.optJSONArray("scriptBeats")
        return GeneratedPostPack(
            title = json.optString("title").trim().ifEmpty { "${campaign.title.take(40)} — $angle" },
            hook = json.optString("hook").trim(),
            caption = json.optString("caption").trim(),
            cta = json.optString("cta").trim(),
            hashtags = (0 until (tagsArr?.length() ?: 0)).mapNotNull { tagsArr?.optString(it)?.trim()?.takeIf(String::isNotEmpty) }.take(30),
            scriptBeats = (0 until (beatsArr?.length() ?: 0)).mapNotNull { beatsArr?.optString(it)?.trim()?.takeIf(String::isNotEmpty) }.take(20),
            imagePrompt = json.optString("imagePrompt").trim(),
            voiceoverScript = json.optString("voiceoverScript").trim(),
        )
    }

    suspend fun generateImage(prompt: String, preset: PlatformPreset?): Bitmap {
        require(prompt.isNotBlank()) { "Enter an image prompt to generate artwork." }
        val model = buildImageModel(preset)
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            model.generateContent(prompt)
        }
        return response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()?.image
            ?: throw IllegalStateException("The image model returned no image. Please refine your prompt and try again.")
    }

    suspend fun editImage(inputBitmap: Bitmap, instruction: String, preset: PlatformPreset?): Bitmap {
        require(instruction.isNotBlank()) { "Enter an edit instruction first." }
        val model = buildImageModel(preset)
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            model.generateContent(
                content {
                    image(inputBitmap)
                    text(instruction)
                },
            )
        }
        return response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()?.image
            ?: throw IllegalStateException("The image model returned no edited image.")
    }

    suspend fun generateVoiceover(script: String, voiceStyle: String): GeneratedAudioResult {
        require(script.isNotBlank()) { "Enter a voiceover script first." }
        val prompt = "Read the following fundraising voiceover naturally with a $voiceStyle delivery. Output only the spoken narration:\n\n$script"
        val response = withTimeout(45_000L) {
            ttsModel.generateContent(prompt)
        }
        val audioPart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<InlineDataPart>()
            ?.firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) }
            ?: throw IllegalStateException("The TTS model returned no audio track.")

        val rawBytes = audioPart.inlineData
        val mime = audioPart.mimeType.lowercase()
        return if (mime.contains("wav") || isWavHeader(rawBytes)) {
            val sr = readWavSampleRate(rawBytes)
            val dur = estimateWavDurationMs(rawBytes, sr)
            GeneratedAudioResult(rawBytes, sr, dur)
        } else {
            val rateMatch = Regex("rate=(\\d+)").find(mime)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 24_000
            val wav = wrapPcm16MonoToWav(rawBytes, rateMatch)
            val durationMs = ((rawBytes.size / 2.0) / rateMatch * 1000.0).toInt().coerceAtLeast(1)
            GeneratedAudioResult(wav, rateMatch, durationMs)
        }
    }

    private fun isWavHeader(bytes: ByteArray): Boolean =
        bytes.size > 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()

    private fun readWavSampleRate(wav: ByteArray): Int =
        if (wav.size >= 28) {
            ByteBuffer.wrap(wav, 24, 4).order(ByteOrder.LITTLE_ENDIAN).int.coerceIn(8000, 96000)
        } else 24_000

    private fun estimateWavDurationMs(wav: ByteArray, sampleRate: Int): Int {
        val dataBytes = (wav.size - 44).coerceAtLeast(0)
        val channels = if (wav.size >= 24) ByteBuffer.wrap(wav, 22, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt().coerceAtLeast(1) else 1
        val bytesPerSample = 2 * channels
        return ((dataBytes.toDouble() / bytesPerSample) / sampleRate * 1000.0).toInt().coerceAtLeast(1)
    }

    private fun wrapPcm16MonoToWav(pcm: ByteArray, sampleRate: Int): ByteArray {
        val totalDataLen = pcm.size + 36
        val byteRate = sampleRate * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(totalDataLen)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(byteRate)
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray())
            putInt(pcm.size)
        }.array()
        return ByteArrayOutputStream(44 + pcm.size).apply {
            write(header)
            write(pcm)
        }.toByteArray()
    }
}

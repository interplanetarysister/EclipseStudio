package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Donation URLs are stored only as empty or a public https URL with no
 * spaces/control characters and no embedded credentials — the same rule
 * firestore.rules enforces server-side. A pasted http:// link is upgraded
 * to https:// (donation platforms are https; see
 * docs/SECURITY_AND_RELEASE.md). Anything else (javascript:, data:,
 * scheme-relative, credentialed) is dropped to empty rather than stored.
 */
fun sanitizeDonationUrl(raw: String): String {
    val trimmed = raw.trim().take(500)
    if (trimmed.isEmpty()) return ""
    val upgraded = when {
        trimmed.startsWith("https://", ignoreCase = true) -> "https://" + trimmed.substring(8)
        trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.substring(7)
        else -> return ""
    }
    if (upgraded.any { it.isWhitespace() || it.isISOControl() }) return ""
    val authority = upgraded.removePrefix("https://").substringBefore('/').substringBefore('?').substringBefore('#')
    if (authority.isEmpty() || '@' in authority || '.' !in authority) return ""
    return upgraded
}

enum class CampaignCategory(val label: String) {
    MEDICAL("Medical & Care"),
    CLIMATE("Climate & Solar"),
    EDUCATION("Education & STEM"),
    ANIMALS("Animal Sanctuary"),
    COMMUNITY("Community"),
    ARTS("Arts & Culture"),
    EMERGENCY("Emergency Relief"),
    OTHER("Other Cause");

    companion object {
        fun safeParse(raw: String?): CampaignCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class AccentKey(val label: String) {
    CORONA("Corona Amber"),
    PULSAR("Pulsar Cyan"),
    NEBULA("Nebula Rose"),
    AURORA("Aurora Green");

    companion object {
        fun safeParse(raw: String?): AccentKey =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CORONA
    }
}

enum class AssetType(val label: String) {
    POST("Post"),
    IMAGE("Image"),
    VIDEO("Video"),
    AUDIO("Audio");

    companion object {
        fun safeParse(raw: String?): AssetType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: POST
    }
}

enum class AssetStatus(val label: String) {
    DRAFT("Draft"),
    READY("Ready"),
    SHARED("Shared");

    companion object {
        fun safeParse(raw: String?): AssetStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class Campaign(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val organizer: String = "",
    val category: String = CampaignCategory.OTHER.name,
    val story: String = "",
    val goalAmount: Double = 0.0,
    val raisedAmount: Double = 0.0,
    val deadline: String = "",
    val donationUrl: String = "",
    val talkingPoints: List<String> = emptyList(),
    val milestones: List<String> = emptyList(),
    val accentKey: String = AccentKey.CORONA.name,
    val coverDrawableKey: String = "",
    val starterTemplate: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val categoryEnum: CampaignCategory get() = CampaignCategory.safeParse(category)
    val accentEnum: AccentKey get() = AccentKey.safeParse(accentKey)
    val progressFraction: Float
        get() = if (goalAmount <= 0.0) 0f else (raisedAmount / goalAmount).toFloat().coerceIn(0f, 1f)
    val progressPercent: Int get() = (progressFraction * 100f).toInt().coerceIn(0, 100)

    fun toCreateMap(ownerUid: String): Map<String, Any> = buildMap {
        put("userId", ownerUid)
        put("title", title.trim().take(120).ifEmpty { "Untitled Campaign" })
        put("organizer", organizer.trim().take(100))
        put("category", categoryEnum.name)
        put("story", story.trim().take(4000))
        put("goalAmount", goalAmount.coerceIn(0.0, 100_000_000.0))
        put("raisedAmount", raisedAmount.coerceIn(0.0, 100_000_000.0))
        put("deadline", deadline.trim().take(40))
        put("donationUrl", sanitizeDonationUrl(donationUrl))
        put("talkingPoints", talkingPoints.map { it.trim().take(240) }.filter { it.isNotEmpty() }.take(12))
        put("milestones", milestones.map { it.trim().take(240) }.filter { it.isNotEmpty() }.take(12))
        put("accentKey", accentEnum.name)
        if (coverDrawableKey.isNotBlank()) {
            put("coverDrawableKey", coverDrawableKey.trim().take(64))
        }
        put("starterTemplate", starterTemplate)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("title", title.trim().take(120).ifEmpty { "Untitled Campaign" })
        put("organizer", organizer.trim().take(100))
        put("category", categoryEnum.name)
        put("story", story.trim().take(4000))
        put("goalAmount", goalAmount.coerceIn(0.0, 100_000_000.0))
        put("raisedAmount", raisedAmount.coerceIn(0.0, 100_000_000.0))
        put("deadline", deadline.trim().take(40))
        put("donationUrl", sanitizeDonationUrl(donationUrl))
        put("talkingPoints", talkingPoints.map { it.trim().take(240) }.filter { it.isNotEmpty() }.take(12))
        put("milestones", milestones.map { it.trim().take(240) }.filter { it.isNotEmpty() }.take(12))
        put("accentKey", accentEnum.name)
        if (coverDrawableKey.isNotBlank()) {
            put("coverDrawableKey", coverDrawableKey.trim().take(64))
        }
        put("starterTemplate", starterTemplate)
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class LibraryAsset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campaignId: String = "",
    val assetType: String = AssetType.POST.name,
    val platformPresetId: String = "",
    val title: String = "",
    val hook: String = "",
    val caption: String = "",
    val cta: String = "",
    val hashtags: List<String> = emptyList(),
    val scriptBeats: List<String> = emptyList(),
    val localFileName: String = "",
    val mimeType: String = "text/plain",
    val aspectRatioLabel: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val durationMs: Int = 0,
    val status: String = AssetStatus.DRAFT.name,
    val sharedPlatforms: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val typeEnum: AssetType get() = AssetType.safeParse(assetType)
    val statusEnum: AssetStatus get() = AssetStatus.safeParse(status)

    fun fullShareText(includeHashtags: Boolean = true): String = buildString {
        if (hook.isNotBlank()) {
            append(hook.trim())
            append("\n\n")
        }
        if (caption.isNotBlank()) {
            append(caption.trim())
        }
        if (cta.isNotBlank()) {
            if (isNotEmpty()) append("\n\n")
            append(cta.trim())
        }
        if (includeHashtags && hashtags.isNotEmpty()) {
            if (isNotEmpty()) append("\n\n")
            append(hashtags.joinToString(" ") { tag -> if (tag.startsWith("#")) tag else "#$tag" })
        }
    }

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "campaignId" to campaignId.take(128),
        "assetType" to typeEnum.name,
        "platformPresetId" to platformPresetId.take(64),
        "title" to title.trim().take(140).ifEmpty { "Untitled ${typeEnum.label}" },
        "hook" to hook.trim().take(400),
        "caption" to caption.trim().take(5000),
        "cta" to cta.trim().take(240),
        "hashtags" to hashtags.map { it.trim().take(60) }.filter { it.isNotEmpty() }.take(20),
        "scriptBeats" to scriptBeats.map { it.trim().take(300) }.filter { it.isNotEmpty() }.take(12),
        "localFileName" to localFileName.takeIf { it.matches(Regex("^[A-Za-z0-9][A-Za-z0-9._-]*$")) && ".." !in it }.orEmpty(),
        "mimeType" to mimeType.take(100),
        "aspectRatioLabel" to aspectRatioLabel.take(20),
        "width" to width.coerceIn(0, 8192),
        "height" to height.coerceIn(0, 8192),
        "durationMs" to durationMs.coerceIn(0, 3_600_000),
        "status" to statusEnum.name,
        "sharedPlatforms" to sharedPlatforms.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(8),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AsyncOpState<out T> {
    data object Idle : AsyncOpState<Nothing>
    data class Loading(val label: String = "Working…", val progress: Float? = null) : AsyncOpState<Nothing>
    data class Streaming(val partialText: String) : AsyncOpState<Nothing>
    data class Success<T>(val data: T) : AsyncOpState<T>
    data class Error(val message: String) : AsyncOpState<Nothing>
}

data class GeneratedPostPack(
    val title: String,
    val hook: String,
    val caption: String,
    val cta: String,
    val hashtags: List<String>,
    val scriptBeats: List<String>,
    val imagePrompt: String,
    val voiceoverScript: String,
)

data class ExtractedCampaignDraft(
    val title: String = "",
    val organizer: String = "",
    val category: CampaignCategory = CampaignCategory.OTHER,
    val story: String = "",
    val goalAmount: Double = 0.0,
    val raisedAmount: Double = 0.0,
    val deadline: String = "",
    val donationUrl: String = "",
    val talkingPoints: List<String> = emptyList(),
    val milestones: List<String> = emptyList(),
)

data class StudioHandoff(
    val targetTab: StudioTab = StudioTab.IMAGE,
    val campaignId: String = "",
    val presetId: String = "",
    val promptText: String = "",
    val overlayHook: String = "",
    val overlayCta: String = "",
    val voiceoverScript: String = "",
    val scriptBeats: List<String> = emptyList(),
    val attachAudioFileName: String? = null,
    val attachImageFileName: String? = null,
    val token: Long = System.nanoTime(),
)

enum class StudioTab(val label: String) {
    IMAGE("Image"),
    VIDEO("Video & Reel"),
    AUDIO("Audio"),
}

val StarterCampaignTemplates: List<Campaign> = listOf(
    Campaign(
        id = "tpl_solar",
        title = "Valley Community Solar Microgrid",
        organizer = "Helios Rural Trust",
        category = CampaignCategory.CLIMATE.name,
        story = "Three rural valley schools still face weekly grid blackouts that interrupt evening study and lab work. We are installing a resilient community-owned solar microgrid with battery storage to keep every classroom, clinic fridge, and study lamp powered 24/7.",
        goalAmount = 75000.0,
        raisedAmount = 42800.0,
        deadline = "Mar 31, 2027",
        donationUrl = "https://heliostrust.example/solar-valley",
        talkingPoints = listOf(
            "Brings uninterrupted power to 640 students and 2 clinics",
            "Replaces noisy diesel backup generators permanently",
            "Every $50 funds 1 solar module mounting kit",
        ),
        milestones = listOf(
            "$25k — Battery bank secured",
            "$50k — First school energized",
            "$75k — Full 3-school microgrid live",
        ),
        accentKey = AccentKey.CORONA.name,
        coverDrawableKey = "img_template_solar",
        starterTemplate = true,
    ),
    Campaign(
        id = "tpl_medical",
        title = "Twilight Mobile Care Kits",
        organizer = "Lantern Health Collective",
        category = CampaignCategory.MEDICAL.name,
        story = "Remote mountain villages are two hours from the nearest urgent care clinic. Our volunteer nurses deliver insulated evening-shift care kits stocked with diagnostics, antibiotics, maternal supplies, and solar lanterns so no family waits until dawn for treatment.",
        goalAmount = 40000.0,
        raisedAmount = 19600.0,
        deadline = "Feb 20, 2027",
        donationUrl = "https://lanterncare.example/mobile-kits",
        talkingPoints = listOf(
            "Each kit equips a volunteer nurse for 45 home visits",
            "Thermal packs protect essential medicine in cold nights",
            "100% transparent supply chain published monthly",
        ),
        milestones = listOf(
            "$15k — 20 diagnostic kits packed",
            "$30k — Cold-chain bike coolers deployed",
            "$40k — Winter coverage across 12 villages",
        ),
        accentKey = AccentKey.NEBULA.name,
        coverDrawableKey = "img_template_medical",
        starterTemplate = true,
    ),
    Campaign(
        id = "tpl_stem",
        title = "Starlight Youth Observatory & Robotics",
        organizer = "Meridian Science Club",
        category = CampaignCategory.EDUCATION.name,
        story = "Middle and high school students from underserved neighborhoods deserve hands-on access to telescopes, microcontrollers, and aerospace mentors. We are upgrading our community dome with a motorized telescope, 3D printers, and weekend coding fellowships.",
        goalAmount = 32000.0,
        raisedAmount = 21400.0,
        deadline = "Apr 15, 2027",
        donationUrl = "https://meridianscience.example/observatory",
        talkingPoints = listOf(
            "Free weekend labs for 120 local students each semester",
            "Includes 24 scholarship seats for first-gen coders",
            "Students track real exoplanet transit curves",
        ),
        milestones = listOf(
            "$12k — Optics & dome motor restored",
            "$22k — Robotics bench & sensors",
            "$32k — Full year of free youth fellowships",
        ),
        accentKey = AccentKey.PULSAR.name,
        coverDrawableKey = "img_template_stem",
        starterTemplate = true,
    ),
    Campaign(
        id = "tpl_sanctuary",
        title = "Safe Haven Night Shelter Expansion",
        organizer = "Aurora Wildlife Rescue",
        category = CampaignCategory.ANIMALS.name,
        story = "Increased wildfire displacement has tripled intake at our nocturnal wildlife rehab center. This campaign funds quiet insulated recovery dens, thermal vet cameras, and fresh native habitat enclosures for injured owls, foxes, and pollinators.",
        goalAmount = 28000.0,
        raisedAmount = 9450.0,
        deadline = "May 01, 2027",
        donationUrl = "https://aurorarescue.example/night-shelter",
        talkingPoints = listOf(
            "Over 400 native animals rehabilitated and released last year",
            "Low-light cameras reduce stress during critical recovery",
            "$35 covers one week of specialized nutrition & bedding",
        ),
        milestones = listOf(
            "$10k — Thermal vet cameras installed",
            "$20k — 6 quiet recovery dens framed",
            "$28k — Full sanctuary expansion open",
        ),
        accentKey = AccentKey.AURORA.name,
        coverDrawableKey = "img_eclipse_hero",
        starterTemplate = true,
    ),
)

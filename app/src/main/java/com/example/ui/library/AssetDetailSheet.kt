package com.example.ui.library

import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.media.MediaStorageManager
import com.example.data.model.AllPlatformPresets
import com.example.data.model.AssetStatus
import com.example.data.model.AssetType
import com.example.data.model.Campaign
import com.example.data.model.LibraryAsset
import com.example.data.model.PlatformPreset
import com.example.data.model.StudioHandoff
import com.example.data.model.StudioTab
import com.example.data.model.findPresetById
import com.example.ui.components.AstralSurfaceCard
import com.example.ui.components.CharacterMeter
import com.example.ui.components.PlatformPresetBar
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDurationMs
import com.example.ui.studio.InlineExoPlayer
import com.example.ui.theme.AuroraSuccess
import com.example.ui.theme.AuroraSuccessContainer
import com.example.ui.theme.CoronaAmber
import com.example.ui.theme.DeepOrbitSurface
import com.example.ui.theme.EclipseGoldContainer
import com.example.ui.theme.FlareError
import com.example.ui.theme.NebulaRose
import com.example.ui.theme.OrbitalBorder
import com.example.ui.theme.PenumbraSurface
import com.example.ui.theme.PulsarCyan
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetDetailModalSheet(
    asset: LibraryAsset,
    campaign: Campaign?,
    mediaStorage: MediaStorageManager,
    onDismiss: () -> Unit,
    onSaveChanges: (
        title: String,
        hook: String,
        caption: String,
        cta: String,
        hashtags: List<String>,
        presetId: String,
        status: AssetStatus,
    ) -> Unit,
    onMarkShared: (String) -> Unit,
    onRepurpose: (PlatformPreset) -> Unit,
    onSendToStudio: (StudioHandoff) -> Unit,
    onDelete: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepOrbitSurface,
        modifier = Modifier.testTag("asset_detail_sheet"),
    ) {
        AssetDetailContent(
            asset = asset,
            campaign = campaign,
            mediaStorage = mediaStorage,
            showCloseButton = true,
            onClose = onDismiss,
            onSaveChanges = onSaveChanges,
            onMarkShared = onMarkShared,
            onRepurpose = onRepurpose,
            onSendToStudio = onSendToStudio,
            onDelete = onDelete,
            onShowMessage = onShowMessage,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        )
    }
}

@Composable
fun AssetDetailContent(
    asset: LibraryAsset,
    campaign: Campaign?,
    mediaStorage: MediaStorageManager,
    showCloseButton: Boolean,
    onClose: () -> Unit,
    onSaveChanges: (
        title: String,
        hook: String,
        caption: String,
        cta: String,
        hashtags: List<String>,
        presetId: String,
        status: AssetStatus,
    ) -> Unit,
    onMarkShared: (String) -> Unit,
    onRepurpose: (PlatformPreset) -> Unit,
    onSendToStudio: (StudioHandoff) -> Unit,
    onDelete: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember(asset.id) { mutableStateOf(asset.title) }
    var hook by remember(asset.id) { mutableStateOf(asset.hook) }
    var caption by remember(asset.id) { mutableStateOf(asset.caption) }
    var cta by remember(asset.id) { mutableStateOf(asset.cta) }
    var hashtagsText by remember(asset.id) { mutableStateOf(asset.hashtags.joinToString(" ")) }
    var selectedPreset by remember(asset.id) { mutableStateOf(findPresetById(asset.platformPresetId)) }
    var status by remember(asset.id) { mutableStateOf(asset.statusEnum) }
    var isDownloading by remember(asset.id) { mutableStateOf(false) }
    var showSharedConfirmBanner by remember(asset.id) { mutableStateOf(false) }
    var showRepurposeDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val parsedHashtags = remember(hashtagsText) {
        hashtagsText.split(Regex("[\\s,]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { if (it.startsWith("#")) it else "#$it" }
            .take(20)
    }

    val previewShareText = remember(hook, caption, cta, parsedHashtags) {
        buildString {
            if (hook.isNotBlank()) {
                append(hook.trim())
                append("\n\n")
            }
            if (caption.isNotBlank()) append(caption.trim())
            if (cta.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append(cta.trim())
            }
            if (parsedHashtags.isNotEmpty()) {
                if (isNotEmpty()) append("\n\n")
                append(parsedHashtags.joinToString(" "))
            }
        }
    }

    val hasLocalFile = remember(asset.localFileName) {
        asset.localFileName.isNotBlank() && mediaStorage.fileFor(asset.localFileName).exists()
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = CircleShape,
                    color = PenumbraSurface,
                    border = BorderStroke(1.dp, typeAccentColor(asset.typeEnum).copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = typeIconFor(asset.typeEnum),
                            contentDescription = asset.typeEnum.label,
                            tint = typeAccentColor(asset.typeEnum),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = asset.typeEnum.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = typeAccentColor(asset.typeEnum),
                        )
                    }
                }
                StatusPill(status = status)
            }
            if (showCloseButton) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_asset_detail_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close asset details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (campaign != null) {
            Text(
                text = "Campaign: ${campaign.title}",
                style = MaterialTheme.typography.labelMedium,
                color = CoronaAmber,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Media preview block
        when (asset.typeEnum) {
            AssetType.IMAGE -> {
                val bmp = remember(asset.localFileName) {
                    if (hasLocalFile) mediaStorage.loadBitmap(asset.localFileName) else null
                }
                if (bmp != null) {
                    val ratio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.6f, 1.95f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(PenumbraSurface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = asset.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(ratio),
                        )
                    }
                } else {
                    MissingMediaCard(
                        icon = Icons.Outlined.Image,
                        label = "Image file stored on another device or cleared",
                    )
                }
            }

            AssetType.VIDEO -> {
                if (hasLocalFile) {
                    val fileUri = remember(asset.localFileName) {
                        Uri.fromFile(mediaStorage.fileFor(asset.localFileName))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(PenumbraSurface),
                    ) {
                        InlineExoPlayer(
                            uri = fileUri,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else {
                    MissingMediaCard(
                        icon = Icons.Outlined.MovieCreation,
                        label = "Video file not available on this device",
                    )
                }
            }

            AssetType.AUDIO -> {
                if (hasLocalFile) {
                    AudioAssetPlayerCard(
                        asset = asset,
                        mediaStorage = mediaStorage,
                    )
                } else {
                    MissingMediaCard(
                        icon = Icons.Outlined.AudioFile,
                        label = "Audio file not available on this device",
                    )
                }
            }

            AssetType.POST -> {
                AstralSurfaceCard(
                    containerColor = PenumbraSurface,
                    borderColor = CoronaAmber.copy(alpha = 0.25f),
                    cornerRadius = 16.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "LIVE SHARE PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoronaAmber,
                        )
                        Text(
                            text = previewShareText.ifBlank { "Add a hook, caption, or CTA below." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
        }

        // Metadata specs row
        val specParts = buildList {
            if (asset.aspectRatioLabel.isNotBlank()) add(asset.aspectRatioLabel)
            if (asset.width > 0 && asset.height > 0) add("${asset.width}×${asset.height}")
            if (asset.durationMs > 0) add(formatDurationMs(asset.durationMs))
            if (asset.sharedPlatforms.isNotEmpty()) add("Shared: ${asset.sharedPlatforms.joinToString(", ")}")
        }
        if (specParts.isNotEmpty()) {
            Text(
                text = specParts.joinToString("  •  "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Prompt banner to confirm sharing after native share sheet
        if (showSharedConfirmBanner) {
            AstralSurfaceCard(
                containerColor = AuroraSuccessContainer,
                borderColor = AuroraSuccess.copy(alpha = 0.5f),
                cornerRadius = 14.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Did you publish this post?",
                            style = MaterialTheme.typography.titleSmall,
                            color = AuroraSuccess,
                        )
                        Text(
                            text = "Caption copied to clipboard automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = {
                            val platformKey = selectedPreset?.family?.shortName ?: "SHARE"
                            status = AssetStatus.SHARED
                            onMarkShared(platformKey)
                            showSharedConfirmBanner = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuroraSuccess,
                            contentColor = DeepOrbitSurface,
                        ),
                        modifier = Modifier.testTag("confirm_mark_shared_button"),
                    ) {
                        Text("Mark Shared")
                    }
                }
            }
        }

        // Primary action grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = {
                    try {
                        mediaStorage.shareAsset(
                            activityContext = context,
                            text = previewShareText,
                            localFileName = asset.localFileName,
                            mimeType = asset.mimeType,
                            preset = selectedPreset,
                        )
                        showSharedConfirmBanner = true
                    } catch (e: Exception) {
                        onShowMessage(e.localizedMessage ?: "Could not open share sheet.")
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("share_asset_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (selectedPreset != null) "Post (${selectedPreset!!.family.shortName})" else "Share / Post",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (hasLocalFile) {
                OutlinedButton(
                    onClick = {
                        if (isDownloading) return@OutlinedButton
                        isDownloading = true
                        scope.launch {
                            val ext = asset.localFileName.substringAfterLast('.', "")
                            val base = title.ifBlank { "eclipse_asset" }
                            val displayName = if (ext.isNotBlank() && !base.endsWith(".$ext")) "$base.$ext" else base
                            val res = mediaStorage.exportToMediaStore(
                                fileName = asset.localFileName,
                                displayName = displayName,
                                mimeType = asset.mimeType,
                            )
                            isDownloading = false
                            res.onSuccess {
                                val folder = when {
                                    asset.mimeType.startsWith("image/") -> "Pictures/EclipseStudio"
                                    asset.mimeType.startsWith("video/") -> "Movies/EclipseStudio"
                                    else -> "Music/EclipseStudio"
                                }
                                onShowMessage("Downloaded to $folder.")
                            }.onFailure { e ->
                                onShowMessage(e.localizedMessage ?: "Download failed.")
                            }
                        }
                    },
                    enabled = !isDownloading,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("download_asset_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isDownloading) "Saving…" else "Download")
                }
            }
        }

        // Secondary quick actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    mediaStorage.copyToClipboard("Eclipse Studio Caption", previewShareText)
                    onShowMessage("Caption copied to clipboard.")
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("copy_caption_button"),
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy", maxLines = 1)
            }
            OutlinedButton(
                onClick = { showRepurposeDialog = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("repurpose_asset_button"),
            ) {
                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Repurpose", maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    val handoff = when (asset.typeEnum) {
                        AssetType.IMAGE -> StudioHandoff(
                            targetTab = StudioTab.IMAGE,
                            campaignId = asset.campaignId,
                            presetId = selectedPreset?.id.orEmpty(),
                            overlayHook = hook,
                            overlayCta = cta,
                            attachImageFileName = asset.localFileName.takeIf { hasLocalFile },
                        )
                        AssetType.AUDIO -> StudioHandoff(
                            targetTab = StudioTab.AUDIO,
                            campaignId = asset.campaignId,
                            presetId = selectedPreset?.id.orEmpty(),
                            voiceoverScript = caption,
                            attachAudioFileName = asset.localFileName.takeIf { hasLocalFile },
                        )
                        AssetType.VIDEO -> StudioHandoff(
                            targetTab = StudioTab.VIDEO,
                            campaignId = asset.campaignId,
                            presetId = selectedPreset?.id.orEmpty(),
                            overlayHook = hook,
                            overlayCta = cta,
                            scriptBeats = asset.scriptBeats.ifEmpty { listOf(hook, caption.take(120)).filter { it.isNotBlank() } },
                        )
                        AssetType.POST -> StudioHandoff(
                            targetTab = StudioTab.IMAGE,
                            campaignId = asset.campaignId,
                            presetId = selectedPreset?.id.orEmpty(),
                            promptText = hook.ifBlank { caption.take(180) },
                            overlayHook = hook,
                            overlayCta = cta,
                            voiceoverScript = caption,
                            scriptBeats = asset.scriptBeats,
                        )
                    }
                    onSendToStudio(handoff)
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("send_to_studio_button"),
            ) {
                Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Studio", maxLines = 1)
            }
        }

        // Platform preset picker + optimization checklist
        PlatformPresetBar(
            selectedPreset = selectedPreset,
            onSelectPreset = { selectedPreset = it },
        )

        selectedPreset?.let { preset ->
            CharacterMeter(
                currentCount = previewShareText.length,
                limit = preset.charLimit,
            )
            PlatformChecklistCard(
                asset = asset,
                preset = preset,
                shareTextLength = previewShareText.length,
                hasCta = cta.isNotBlank(),
                hashtagCount = parsedHashtags.size,
            )
        }

        // Editable copy fields
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Asset Title") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("asset_title_input"),
        )
        OutlinedTextField(
            value = hook,
            onValueChange = { hook = it },
            label = { Text("Hook / Headline") },
            maxLines = 3,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("asset_hook_input"),
        )
        OutlinedTextField(
            value = caption,
            onValueChange = { caption = it },
            label = { Text("Caption / Script") },
            minLines = 3,
            maxLines = 8,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("asset_caption_input"),
        )
        OutlinedTextField(
            value = cta,
            onValueChange = { cta = it },
            label = { Text("Call to Action / Link") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("asset_cta_input"),
        )
        OutlinedTextField(
            value = hashtagsText,
            onValueChange = { hashtagsText = it },
            label = { Text("Hashtags (space separated)") },
            maxLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("asset_hashtags_input"),
        )

        // Status toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Status:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AssetStatus.entries.forEach { option ->
                val active = status == option
                Surface(
                    onClick = { status = option },
                    shape = CircleShape,
                    color = if (active) EclipseGoldContainer else PenumbraSurface,
                    border = BorderStroke(1.dp, if (active) CoronaAmber else OrbitalBorder),
                    modifier = Modifier.height(48.dp),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) CoronaAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Save / Delete footer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = {
                    onSaveChanges(
                        title.trim(),
                        hook.trim(),
                        caption.trim(),
                        cta.trim(),
                        parsedHashtags,
                        selectedPreset?.id.orEmpty(),
                        status,
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PulsarCyan,
                    contentColor = DeepOrbitSurface,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("save_asset_changes_button"),
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Changes")
            }

            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = FlareError),
                border = BorderStroke(1.dp, FlareError.copy(alpha = 0.5f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("delete_asset_button"),
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete asset", modifier = Modifier.size(18.dp))
            }
        }
    }

    if (showRepurposeDialog) {
        AlertDialog(
            onDismissRequest = { showRepurposeDialog = false },
            containerColor = DeepOrbitSurface,
            title = { Text("Repurpose for Another Platform") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(AllPlatformPresets, key = { it.id }) { preset ->
                        AstralSurfaceCard(
                            onClick = {
                                showRepurposeDialog = false
                                onRepurpose(preset)
                            },
                            containerColor = PenumbraSurface,
                            borderColor = if (preset.id == selectedPreset?.id) CoronaAmber else OrbitalBorder,
                            cornerRadius = 12.dp,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(preset.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${preset.aspectRatioLabel} • ${preset.charLimit} chars",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    preset.family.shortName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PulsarCyan,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRepurposeDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = DeepOrbitSurface,
            title = { Text("Delete Asset?") },
            text = { Text("This removes \"${asset.title}\" from your synced Eclipse Studio library.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FlareError),
                    modifier = Modifier.testTag("confirm_delete_asset_button"),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun PlatformChecklistCard(
    asset: LibraryAsset,
    preset: PlatformPreset,
    shareTextLength: Int,
    hasCta: Boolean,
    hashtagCount: Int,
) {
    val aspectOk = asset.aspectRatioLabel.isBlank() || asset.aspectRatioLabel == preset.aspectRatioLabel
    val charsOk = shareTextLength in 1..preset.charLimit
    val durationOk = preset.maxDurationSec <= 0 || asset.durationMs <= 0 || (asset.durationMs / 1000) <= preset.maxDurationSec
    val tagsOk = hashtagCount <= (preset.recommendedHashtags + 2)

    AstralSurfaceCard(
        containerColor = PenumbraSurface,
        borderColor = PulsarCyan.copy(alpha = 0.25f),
        cornerRadius = 14.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.TaskAlt, contentDescription = null, tint = PulsarCyan, modifier = Modifier.size(16.dp))
                Text(
                    text = "${preset.name.uppercase()} CHECKLIST",
                    style = MaterialTheme.typography.labelSmall,
                    color = PulsarCyan,
                )
            }
            ChecklistRow("Aspect ratio matches ${preset.aspectRatioLabel}", aspectOk)
            ChecklistRow("Caption within ${preset.charLimit} chars ($shareTextLength)", charsOk)
            if (preset.maxDurationSec > 0) {
                ChecklistRow("Duration under ${preset.maxDurationSec}s", durationOk)
            }
            ChecklistRow("Donation CTA / link present", hasCta)
            ChecklistRow("Hashtag count optimal ($hashtagCount / ~${preset.recommendedHashtags})", tagsOk)
        }
    }
}

@Composable
private fun ChecklistRow(label: String, passed: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = if (passed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = if (passed) "Passed" else "Needs attention",
            tint = if (passed) AuroraSuccess else CoronaAmber,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (passed) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AudioAssetPlayerCard(
    asset: LibraryAsset,
    mediaStorage: MediaStorageManager,
) {
    var isPlaying by remember(asset.localFileName) { mutableStateOf(false) }
    var player by remember(asset.localFileName) { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(asset.localFileName) {
        onDispose {
            player?.let {
                try { if (it.isPlaying) it.stop() } catch (_: Exception) {}
                it.release()
            }
            player = null
        }
    }

    AstralSurfaceCard(
        containerColor = PenumbraSurface,
        borderColor = PulsarCyan.copy(alpha = 0.4f),
        cornerRadius = 16.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                onClick = {
                    val file = mediaStorage.fileFor(asset.localFileName)
                    if (!file.exists()) return@Surface
                    if (isPlaying) {
                        try { player?.pause() } catch (_: Exception) {}
                        isPlaying = false
                    } else {
                        try {
                            val mp = player ?: MediaPlayer().apply {
                                setDataSource(file.absolutePath)
                                prepare()
                                setOnCompletionListener { isPlaying = false }
                                player = this
                            }
                            mp.start()
                            isPlaying = true
                        } catch (_: Exception) {
                            isPlaying = false
                        }
                    }
                },
                shape = CircleShape,
                color = PulsarCyan,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("play_audio_asset_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (isPlaying) "Pause audio" else "Play audio",
                        tint = DeepOrbitSurface,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isPlaying) "Playing voiceover…" else "Ready to preview",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "${formatDurationMs(asset.durationMs)} • ${asset.mimeType}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Outlined.GraphicEq,
                contentDescription = null,
                tint = PulsarCyan,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun MissingMediaCard(
    icon: ImageVector,
    label: String,
) {
    AstralSurfaceCard(
        containerColor = PenumbraSurface,
        borderColor = OrbitalBorder,
        cornerRadius = 16.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = CoronaAmber)
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

fun typeIconFor(type: AssetType): ImageVector = when (type) {
    AssetType.POST -> Icons.Outlined.TextFields
    AssetType.IMAGE -> Icons.Outlined.Image
    AssetType.VIDEO -> Icons.Outlined.MovieCreation
    AssetType.AUDIO -> Icons.Outlined.GraphicEq
}

fun typeAccentColor(type: AssetType) = when (type) {
    AssetType.POST -> CoronaAmber
    AssetType.IMAGE -> NebulaRose
    AssetType.VIDEO -> PulsarCyan
    AssetType.AUDIO -> AuroraSuccess
}

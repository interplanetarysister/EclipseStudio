package com.example.ui.studio

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.data.media.KenBurnsMotion
import com.example.data.media.ReelScene
import com.example.data.model.AsyncOpState
import com.example.data.model.Campaign
import com.example.data.model.PlatformPreset
import com.example.ui.components.AstralSurfaceCard
import com.example.ui.components.OrbitalLoader
import com.example.ui.components.formatDurationMs
import com.example.ui.components.templateDrawableFor
import com.example.ui.theme.AuroraSuccess
import com.example.ui.theme.AuroraSuccessContainer
import com.example.ui.theme.CoronaAmber
import com.example.ui.theme.DeepOrbitSurface
import com.example.ui.theme.EclipseGoldContainer
import com.example.ui.theme.FlareError
import com.example.ui.theme.FlareErrorContainer
import com.example.ui.theme.NebulaRose
import com.example.ui.theme.OnCoronaAmber
import com.example.ui.theme.OrbitalBorder
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.VoidBackground
import java.io.File

@Composable
fun VideoReelEditorPane(
    campaign: Campaign?,
    preset: PlatformPreset?,
    isImportMode: Boolean,
    scenes: List<ReelScene>,
    showOutro: Boolean,
    attachedAudioLabel: String,
    importedVideoUri: Uri?,
    importedDurationMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    videoSpeed: Float,
    muteImported: Boolean,
    renderedFile: File?,
    opState: AsyncOpState<String>,
    onModeChange: (Boolean) -> Unit,
    onToggleOutro: (Boolean) -> Unit,
    onAddScene: (String, String) -> Unit,
    onUpdateScene: (String, (ReelScene) -> ReelScene) -> Unit,
    onRemoveScene: (String) -> Unit,
    onMoveScene: (Int, Int) -> Unit,
    onGoToAudio: () -> Unit,
    onClearAudio: () -> Unit,
    onImportVideo: (Uri, Long) -> Unit,
    onTrimRangeChange: (Long, Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onMuteChange: (Boolean) -> Unit,
    onRenderReel: (alsoDownload: Boolean) -> Unit,
    onExportTrimmed: (alsoDownload: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val dur = try {
                val ret = MediaMetadataRetriever()
                ret.setDataSource(context, uri)
                val d = ret.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 15_000L
                ret.release()
                d
            } catch (_: Exception) {
                15_000L
            }
            onImportVideo(uri, dur)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !isImportMode,
                onClick = { onModeChange(false) },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                modifier = Modifier.testTag("video_mode_reel"),
            ) { Text("AI Reel Builder") }
            SegmentedButton(
                selected = isImportMode,
                onClick = { onModeChange(true) },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                modifier = Modifier.testTag("video_mode_import"),
            ) { Text("Import & Trim") }
        }

        // Status / Progress Feedback
        when (opState) {
            is AsyncOpState.Loading -> AstralSurfaceCard(containerColor = DeepOrbitSurface) {
                OrbitalLoader(opState.label, progress = opState.progress, modifier = Modifier.fillMaxWidth())
            }
            is AsyncOpState.Success -> Surface(
                color = AuroraSuccessContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AuroraSuccess.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(opState.data, color = AuroraSuccess, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
            is AsyncOpState.Error -> Surface(
                color = FlareErrorContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, FlareError.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(opState.message, color = FlareError, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
            else -> Unit
        }

        // Rendered MP4 Preview Player
        if (!isImportMode && renderedFile != null && renderedFile.exists()) {
            AstralSurfaceCard(borderColor = CoronaAmber.copy(alpha = 0.55f)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Latest Rendered Reel Preview", style = MaterialTheme.typography.labelSmall, color = CoronaAmber)
                    InlineExoPlayer(uri = Uri.fromFile(renderedFile), modifier = Modifier.fillMaxWidth().height(230.dp))
                }
            }
        }

        if (!isImportMode) {
            // Audio Track Attachment Banner
            AstralSurfaceCard(containerColor = DeepOrbitSurface) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = PulsarCyan)
                        Column {
                            Text("Voiceover / Audio Track", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                            Text(
                                attachedAudioLabel.ifBlank { "None attached — optional narration or music" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (attachedAudioLabel.isNotBlank()) {
                        OutlinedButton(onClick = onClearAudio) { Text("Clear") }
                    } else {
                        OutlinedButton(onClick = onGoToAudio) { Text("Add Audio") }
                    }
                }
            }

            // Scene Storyboard List
            val totalSec = scenes.sumOf { it.durationSec.toDouble() } + if (showOutro) 2.5 else 0.0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Storyboard (${scenes.size} scenes)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        "Total: ${String.format("%.1f", totalSec)}s" +
                            if (preset != null && preset.maxDurationSec > 0) " / max ${preset.maxDurationSec}s" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoronaAmber,
                    )
                }
                OutlinedButton(
                    onClick = { onAddScene("Scene ${scenes.size + 1}", campaign?.talkingPoints?.firstOrNull() ?: "Share this mission") },
                    modifier = Modifier.testTag("add_reel_scene_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Scene")
                }
            }

            scenes.forEachIndexed { index, scene ->
                AstralSurfaceCard(containerColor = DeepOrbitSurface) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VoidBackground),
                            ) {
                                if (scene.bitmap != null) {
                                    Image(scene.bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(56.dp))
                                } else {
                                    Image(painterResource(templateDrawableFor(scene.fallbackDrawableKey)), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(56.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(scene.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                                Text("${String.format("%.1f", scene.durationSec)}s • ${scene.motion.label}", style = MaterialTheme.typography.labelSmall, color = PulsarCyan)
                            }
                            Row {
                                IconButton(onClick = { onMoveScene(index, -1) }, enabled = index > 0) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move scene up")
                                }
                                IconButton(onClick = { onMoveScene(index, 1) }, enabled = index < scenes.lastIndex) {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move scene down")
                                }
                                IconButton(onClick = { onRemoveScene(scene.id) }, enabled = scenes.size > 1) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove scene", tint = NebulaRose)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = scene.caption,
                            onValueChange = { txt -> onUpdateScene(scene.id) { it.copy(caption = txt.take(180)) } },
                            label = { Text("On-screen caption") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Duration", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${String.format("%.1f", scene.durationSec)}s", style = MaterialTheme.typography.labelSmall, color = CoronaAmber)
                        }
                        Slider(
                            value = scene.durationSec,
                            onValueChange = { v -> onUpdateScene(scene.id) { it.copy(durationSec = v) } },
                            valueRange = 1.5f..8.0f,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(KenBurnsMotion.entries) { motion ->
                                FilterChip(
                                    selected = scene.motion == motion,
                                    onClick = { onUpdateScene(scene.id) { it.copy(motion = motion) } },
                                    label = { Text(motion.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EclipseGoldContainer,
                                        selectedLabelColor = CoronaAmber,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            // Progress Outro Card toggle
            AstralSurfaceCard(containerColor = DeepOrbitSurface) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Eclipse Progress Outro Card", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                        Text("Adds an animated funding ring & CTA at the end", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = showOutro, onCheckedChange = onToggleOutro)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onRenderReel(false) },
                    enabled = opState !is AsyncOpState.Loading && scenes.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("render_reel_save"),
                ) {
                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Render & Save")
                }
                Button(
                    onClick = { onRenderReel(true) },
                    enabled = opState !is AsyncOpState.Loading && scenes.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = CoronaAmber, contentColor = OnCoronaAmber),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("render_reel_download"),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export MP4")
                }
            }
        } else {
            // IMPORT & TRIM MODE
            AstralSurfaceCard(containerColor = DeepOrbitSurface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (importedVideoUri != null) {
                        InlineExoPlayer(uri = importedVideoUri, modifier = Modifier.fillMaxWidth().height(230.dp))
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(VoidBackground),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Outlined.VideoLibrary, contentDescription = null, tint = NebulaRose, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Select a video clip to trim & reformat", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    OutlinedButton(
                        onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_video_button"),
                    ) {
                        Icon(Icons.Outlined.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (importedVideoUri != null) "Choose Different Clip" else "Import Video (Photo Picker)")
                    }
                }
            }

            if (importedVideoUri != null && importedDurationMs > 0L) {
                val maxDur = importedDurationMs.toFloat().coerceAtLeast(1000f)
                AstralSurfaceCard(containerColor = DeepOrbitSurface) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Trim Range", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Start ${formatDurationMs(trimStartMs.toInt())}", style = MaterialTheme.typography.labelMedium, color = PulsarCyan)
                            Text("End ${formatDurationMs(trimEndMs.toInt())}", style = MaterialTheme.typography.labelMedium, color = CoronaAmber)
                        }
                        RangeSlider(
                            value = trimStartMs.toFloat().coerceIn(0f, maxDur)..trimEndMs.toFloat().coerceIn(0f, maxDur),
                            onValueChange = { r -> onTrimRangeChange(r.start.toLong(), r.endInclusive.toLong()) },
                            valueRange = 0f..maxDur,
                        )
                        Text("Playback Speed", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                                FilterChip(
                                    selected = videoSpeed == spd,
                                    onClick = { onSpeedChange(spd) },
                                    label = { Text("${spd}x") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EclipseGoldContainer,
                                        selectedLabelColor = CoronaAmber,
                                    ),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Mute original clip audio", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Switch(checked = muteImported, onCheckedChange = onMuteChange)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onExportTrimmed(false) },
                        enabled = opState !is AsyncOpState.Loading,
                        modifier = Modifier.weight(1f).height(50.dp).testTag("export_trim_save"),
                    ) {
                        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save")
                    }
                    Button(
                        onClick = { onExportTrimmed(true) },
                        enabled = opState !is AsyncOpState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = CoronaAmber, contentColor = OnCoronaAmber),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("export_trim_download"),
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export MP4")
                    }
                }
            }
        }
    }
}

@Composable
fun InlineExoPlayer(
    uri: Uri,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = false
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
        },
        update = { it.player = player },
        modifier = modifier.clip(RoundedCornerShape(14.dp)),
    )
}

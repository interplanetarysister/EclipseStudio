package com.example.ui.studio

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.media.AudioEditParams
import com.example.data.model.AsyncOpState
import com.example.ui.components.AstralSurfaceCard
import com.example.ui.components.OrbitalLoader
import com.example.ui.components.formatDurationMs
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

private val VOICE_STYLES = listOf(
    "warm, inspiring, heartfelt",
    "urgent, energetic, bold",
    "calm, reflective, documentary",
    "confident, executive, crisp",
)

@Composable
fun AudioEditorPane(
    script: String,
    voiceStyle: String,
    hasAudio: Boolean,
    audioDurationMs: Int,
    waveformBars: List<Float>,
    editParams: AudioEditParams,
    isRecording: Boolean,
    recordingElapsedMs: Long,
    recordingLevels: List<Float>,
    isPlaying: Boolean,
    playFraction: Float,
    opState: AsyncOpState<String>,
    onScriptChange: (String) -> Unit,
    onVoiceStyleChange: (String) -> Unit,
    onGenerateTts: () -> Unit,
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onImportAudioUri: (Uri) -> Unit,
    onTogglePlay: () -> Unit,
    onEditParamsChange: ((AudioEditParams) -> AudioEditParams) -> Unit,
    onSave: (alsoDownload: Boolean, attachToReel: Boolean) -> Unit,
) {
    val context = LocalContext.current
    var micDeniedNote by remember { mutableStateOf(false) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            micDeniedNote = false
            onStartRecord()
        } else {
            micDeniedNote = true
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onImportAudioUri(uri) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // AI TTS Voiceover Generator
        AstralSurfaceCard(containerColor = DeepOrbitSurface) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("AI Voiceover (Gemini TTS)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                OutlinedTextField(
                    value = script,
                    onValueChange = onScriptChange,
                    label = { Text("Narration script") },
                    placeholder = { Text("In just two weeks, our community funded 60% of the solar microgrid…") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("tts_script_input"),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VOICE_STYLES) { style ->
                        FilterChip(
                            selected = voiceStyle == style,
                            onClick = { onVoiceStyleChange(style) },
                            label = { Text(style.substringBefore(",").replaceFirstChar { it.uppercase() }) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EclipseGoldContainer,
                                selectedLabelColor = CoronaAmber,
                            ),
                        )
                    }
                }
                Button(
                    onClick = onGenerateTts,
                    enabled = opState !is AsyncOpState.Loading && !isRecording,
                    colors = ButtonDefaults.buttonColors(containerColor = CoronaAmber, contentColor = OnCoronaAmber),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("generate_tts_button"),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Voiceover Audio")
                }
            }
        }

        // Record & Import Controls
        AstralSurfaceCard(containerColor = DeepOrbitSurface) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Record or Import", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                if (isRecording) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .background(VoidBackground, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        WaveformBarsCanvas(
                            bars = recordingLevels,
                            trimStart = 0f,
                            trimEnd = 1f,
                            playFraction = 1f,
                            activeColor = NebulaRose,
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                        )
                    }
                    Text(
                        text = "Recording • ${formatDurationMs(recordingElapsedMs.toInt())}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NebulaRose,
                    )
                }
                if (micDeniedNote) {
                    Text(
                        "Microphone permission denied. You can still generate AI voiceovers or import an audio file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FlareError,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (isRecording) {
                        Button(
                            onClick = onStopRecord,
                            colors = ButtonDefaults.buttonColors(containerColor = NebulaRose, contentColor = VoidBackground),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("stop_record_button"),
                        ) {
                            Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Stop")
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (granted) onStartRecord() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("start_record_button"),
                        ) {
                            Icon(Icons.Outlined.Mic, contentDescription = null, tint = NebulaRose, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Record Mic")
                        }
                    }
                    OutlinedButton(
                        onClick = { audioPicker.launch(arrayOf("audio/*")) },
                        enabled = !isRecording,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("import_audio_button"),
                    ) {
                        Icon(Icons.Outlined.AudioFile, contentDescription = null, tint = PulsarCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import Audio")
                    }
                }
            }
        }

        // Op Status Banner
        when (opState) {
            is AsyncOpState.Loading -> AstralSurfaceCard(containerColor = DeepOrbitSurface) {
                OrbitalLoader(opState.label, modifier = Modifier.fillMaxWidth())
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

        // Waveform Editor & Mix Controls
        if (hasAudio) {
            AstralSurfaceCard(borderColor = PulsarCyan.copy(alpha = 0.45f), containerColor = DeepOrbitSurface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Audio Editor", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            Text(
                                "Duration ${formatDurationMs(audioDurationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PulsarCyan,
                            )
                        }
                        Surface(
                            onClick = onTogglePlay,
                            shape = CircleShape,
                            color = PulsarCyan,
                            modifier = Modifier.size(48.dp).testTag("audio_play_toggle"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause audio" else "Play audio",
                                    tint = VoidBackground,
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .background(VoidBackground, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                    ) {
                        WaveformBarsCanvas(
                            bars = waveformBars,
                            trimStart = editParams.trimStartFraction,
                            trimEnd = editParams.trimEndFraction,
                            playFraction = playFraction,
                            activeColor = PulsarCyan,
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                        )
                    }

                    Text("Trim Window", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    RangeSlider(
                        value = editParams.trimStartFraction..editParams.trimEndFraction,
                        onValueChange = { r ->
                            onEditParamsChange { it.copy(trimStartFraction = r.start, trimEndFraction = r.endInclusive.coerceAtLeast(r.start + 0.05f)) }
                        },
                        valueRange = 0f..1f,
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Gain / Volume", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${(editParams.gain * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = CoronaAmber)
                    }
                    Slider(
                        value = editParams.gain,
                        onValueChange = { v -> onEditParamsChange { it.copy(gain = v) } },
                        valueRange = 0.2f..2.0f,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fade In ${String.format("%.1f", editParams.fadeInSec)}s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(value = editParams.fadeInSec, onValueChange = { v -> onEditParamsChange { it.copy(fadeInSec = v) } }, valueRange = 0f..2f)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fade Out ${String.format("%.1f", editParams.fadeOutSec)}s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(value = editParams.fadeOutSec, onValueChange = { v -> onEditParamsChange { it.copy(fadeOutSec = v) } }, valueRange = 0f..2f)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onSave(false, false) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("save_audio_button"),
                        ) {
                            Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save")
                        }
                        OutlinedButton(
                            onClick = { onSave(true, false) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("download_audio_button"),
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Download")
                        }
                    }
                    Button(
                        onClick = { onSave(false, true) },
                        colors = ButtonDefaults.buttonColors(containerColor = CoronaAmber, contentColor = OnCoronaAmber),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("attach_audio_reel_button"),
                    ) {
                        Icon(Icons.Outlined.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save & Attach to Reel")
                    }
                }
            }
        }
    }
}

@Composable
private fun WaveformBarsCanvas(
    bars: List<Float>,
    trimStart: Float,
    trimEnd: Float,
    playFraction: Float,
    activeColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (bars.isEmpty()) return@Canvas
        val gap = 3.dp.toPx()
        val barW = ((size.width - gap * (bars.size - 1)) / bars.size).coerceAtLeast(2f)
        bars.forEachIndexed { idx, amp ->
            val frac = idx.toFloat() / bars.size.coerceAtLeast(1)
            val inTrim = frac in trimStart..trimEnd
            val played = frac <= playFraction && playFraction > 0.005f
            val h = (size.height * amp.coerceIn(0.08f, 1f))
            val color = when {
                !inTrim -> OrbitalBorder
                played -> CoronaAmber
                else -> activeColor
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(idx * (barW + gap), (size.height - h) / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}

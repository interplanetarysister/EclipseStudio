package com.example.ui.create

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AsyncOpState
import com.example.data.model.Campaign
import com.example.data.model.GeneratedPostPack
import com.example.data.model.PlatformPreset
import com.example.data.model.StudioHandoff
import com.example.data.model.StudioTab
import com.example.ui.components.AstralSurfaceCard
import com.example.ui.components.CharacterMeter
import com.example.ui.components.EmptyOrbitState
import com.example.ui.components.OrbitalLoader
import com.example.ui.components.PlatformPresetBar
import com.example.ui.components.accentColorFor
import com.example.ui.theme.CoronaAmber
import com.example.ui.theme.DeepOrbitSurface
import com.example.ui.theme.EclipseGoldContainer
import com.example.ui.theme.FlareError
import com.example.ui.theme.FlareErrorContainer
import com.example.ui.theme.NebulaRose
import com.example.ui.theme.OnCoronaAmber
import com.example.ui.theme.OrbitalBorder
import com.example.ui.theme.PulsarCyan

private val POST_ANGLES = listOf("Launch", "Milestone", "Urgency", "Thank You", "Behind the Scenes", "Impact Story")
private val POST_TONES = listOf("Heartfelt", "Urgent", "Inspiring", "Professional", "Conversational")

@Composable
fun CreatePostScreen(
    activeCampaign: Campaign?,
    campaigns: List<Campaign>,
    selectedPreset: PlatformPreset?,
    angle: String,
    tone: String,
    extraNotes: String,
    genState: AsyncOpState<GeneratedPostPack>,
    editableHook: String,
    editableCaption: String,
    editableCta: String,
    editableHashtags: String,
    onSelectCampaign: (Campaign) -> Unit,
    onSelectPreset: (PlatformPreset?) -> Unit,
    onAngleChange: (String) -> Unit,
    onToneChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onHookChange: (String) -> Unit,
    onCaptionChange: (String) -> Unit,
    onCtaChange: (String) -> Unit,
    onHashtagsChange: (String) -> Unit,
    onGenerate: () -> Unit,
    onSaveToLibrary: () -> Unit,
    onSendToStudio: (StudioHandoff) -> Unit,
    onGoToCampaigns: () -> Unit,
) {
    if (activeCampaign == null) {
        EmptyOrbitState(
            icon = Icons.Outlined.Public,
            title = "Connect a campaign first",
            subtitle = "Choose or create a fundraising campaign so Gemini can tailor hooks, captions, storyboard beats, and voiceovers.",
            actionLabel = "Go to Campaigns",
            onAction = onGoToCampaigns,
            modifier = Modifier.fillMaxSize().padding(top = 80.dp),
        )
        return
    }

    val charCount = editableHook.length + editableCaption.length + editableCta.length +
        if (editableHook.isNotBlank() && editableCaption.isNotBlank()) 2 else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("AI POST STUDIO", style = MaterialTheme.typography.labelSmall, color = CoronaAmber)
                Text("Generate Campaign Content", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
            }
        }

        // Campaign Selector Strip
        if (campaigns.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(campaigns, key = { it.id }) { camp ->
                        val selected = camp.id == activeCampaign.id
                        val accent = accentColorFor(camp.accentEnum)
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCampaign(camp) },
                            label = { Text(camp.title.take(26)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.2f),
                                selectedLabelColor = accent,
                            ),
                        )
                    }
                }
            }
        }

        // Optional Platform Preset
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Platform Preset (Optional)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PlatformPresetBar(selectedPreset = selectedPreset, onSelectPreset = onSelectPreset)
            }
        }

        // Angle & Tone
        item {
            AstralSurfaceCard(containerColor = DeepOrbitSurface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Story Angle", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(POST_ANGLES) { item ->
                            FilterChip(
                                selected = angle == item,
                                onClick = { onAngleChange(item) },
                                label = { Text(item) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EclipseGoldContainer,
                                    selectedLabelColor = CoronaAmber,
                                ),
                            )
                        }
                    }
                    Text("Voice Tone", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(POST_TONES) { item ->
                            FilterChip(
                                selected = tone == item,
                                onClick = { onToneChange(item) },
                                label = { Text(item) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PulsarCyan.copy(alpha = 0.16f),
                                    selectedLabelColor = PulsarCyan,
                                ),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = extraNotes,
                        onValueChange = onNotesChange,
                        label = { Text("Special focus (e.g., matching gift deadline)") },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("post_extra_notes"),
                    )
                    Button(
                        onClick = onGenerate,
                        enabled = genState !is AsyncOpState.Loading && genState !is AsyncOpState.Streaming,
                        colors = ButtonDefaults.buttonColors(containerColor = CoronaAmber, contentColor = OnCoronaAmber),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("generate_post_button"),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (genState is AsyncOpState.Success) "Regenerate Post Pack" else "Generate Post Pack")
                    }
                }
            }
        }

        // Loading / Streaming / Error
        item {
            when (genState) {
                is AsyncOpState.Loading -> OrbitalLoader(genState.label, modifier = Modifier.fillMaxWidth())
                is AsyncOpState.Streaming -> OrbitalLoader(genState.partialText, modifier = Modifier.fillMaxWidth())
                is AsyncOpState.Error -> Surface(
                    color = FlareErrorContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, FlareError.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(genState.message, color = FlareError, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                }
                else -> Unit
            }
        }

        // Editable Post Pack & Studio Handoffs
        item {
            AnimatedVisibility(visible = genState is AsyncOpState.Success || editableCaption.isNotBlank()) {
                val pack = (genState as? AsyncOpState.Success)?.data
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    AstralSurfaceCard(borderColor = CoronaAmber.copy(alpha = 0.45f)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Post Copy", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                                if (selectedPreset != null) {
                                    Surface(color = EclipseGoldContainer, shape = CircleShape) {
                                        Text(
                                            selectedPreset.name,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CoronaAmber,
                                        )
                                    }
                                }
                            }
                            if (selectedPreset != null) {
                                CharacterMeter(currentCount = charCount, limit = selectedPreset.charLimit)
                            }
                            OutlinedTextField(
                                value = editableHook,
                                onValueChange = onHookChange,
                                label = { Text("Hook / Headline") },
                                modifier = Modifier.fillMaxWidth().testTag("editable_hook_field"),
                            )
                            OutlinedTextField(
                                value = editableCaption,
                                onValueChange = onCaptionChange,
                                label = { Text("Caption Body") },
                                minLines = 4,
                                modifier = Modifier.fillMaxWidth().testTag("editable_caption_field"),
                            )
                            OutlinedTextField(
                                value = editableCta,
                                onValueChange = onCtaChange,
                                label = { Text("Call to Action") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = editableHashtags,
                                onValueChange = onHashtagsChange,
                                label = { Text("Hashtags") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = onSaveToLibrary,
                                colors = ButtonDefaults.buttonColors(containerColor = PulsarCyan, contentColor = DeepOrbitSurface),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_post_library_button"),
                            ) {
                                Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Save Post to Library")
                            }
                        }
                    }

                    // Send directly into Media Studios
                    if (pack != null) {
                        AstralSurfaceCard(borderColor = OrbitalBorder) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Produce Matching Media", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                                Text(
                                    "Send this hook, prompt, script, and storyboard straight into the editing studio.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            onSendToStudio(
                                                StudioHandoff(
                                                    targetTab = StudioTab.IMAGE,
                                                    campaignId = activeCampaign.id,
                                                    presetId = selectedPreset?.id.orEmpty(),
                                                    promptText = pack.imagePrompt,
                                                    overlayHook = editableHook,
                                                    overlayCta = editableCta,
                                                ),
                                            )
                                        },
                                        modifier = Modifier.weight(1f).testTag("handoff_image_studio"),
                                    ) {
                                        Icon(Icons.Outlined.Image, contentDescription = null, tint = PulsarCyan, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Image")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onSendToStudio(
                                                StudioHandoff(
                                                    targetTab = StudioTab.VIDEO,
                                                    campaignId = activeCampaign.id,
                                                    presetId = selectedPreset?.id.orEmpty(),
                                                    scriptBeats = pack.scriptBeats,
                                                    overlayHook = editableHook,
                                                    overlayCta = editableCta,
                                                ),
                                            )
                                        },
                                        modifier = Modifier.weight(1f).testTag("handoff_video_studio"),
                                    ) {
                                        Icon(Icons.Outlined.MovieCreation, contentDescription = null, tint = NebulaRose, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reel")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onSendToStudio(
                                                StudioHandoff(
                                                    targetTab = StudioTab.AUDIO,
                                                    campaignId = activeCampaign.id,
                                                    presetId = selectedPreset?.id.orEmpty(),
                                                    voiceoverScript = pack.voiceoverScript,
                                                ),
                                            )
                                        },
                                        modifier = Modifier.weight(1f).testTag("handoff_audio_studio"),
                                    ) {
                                        Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = CoronaAmber, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Audio")
                                    }
                                }
                                if (pack.scriptBeats.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("Storyboard Beats", style = MaterialTheme.typography.titleSmall, color = PulsarCyan)
                                    pack.scriptBeats.forEachIndexed { i, beat ->
                                        Text(
                                            text = "${i + 1}. $beat",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(88.dp)) }
    }
}

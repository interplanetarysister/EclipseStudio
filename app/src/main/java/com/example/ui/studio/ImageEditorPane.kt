package com.example.ui.studio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.media.AstralFilter
import com.example.data.media.ImageEditSpec
import com.example.data.media.MediaStorageManager
import com.example.data.model.AsyncOpState
import com.example.data.model.Campaign
import com.example.data.model.PlatformPreset
import com.example.ui.components.AstralSurfaceCard
import com.example.ui.components.OrbitalLoader
import com.example.ui.components.SafeZoneOverlay
import com.example.ui.components.templateDrawableFor
import com.example.ui.theme.AuroraSuccess
import com.example.ui.theme.AuroraSuccessContainer
import com.example.ui.theme.CoronaAmber
import com.example.ui.theme.DeepOrbitSurface
import com.example.ui.theme.EclipseGoldContainer
import com.example.ui.theme.FlareError
import com.example.ui.theme.FlareErrorContainer
import com.example.ui.theme.OnCoronaAmber
import com.example.ui.theme.OrbitalBorder
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.VoidBackground

@Composable
fun ImageEditorPane(
    campaign: Campaign?,
    preset: PlatformPreset?,
    showSafeZones: Boolean,
    prompt: String,
    sourceBitmap: Bitmap?,
    spec: ImageEditSpec,
    opState: AsyncOpState<String>,
    mediaStorage: MediaStorageManager,
    onToggleSafeZones: () -> Unit,
    onPromptChange: (String) -> Unit,
    onGenerateAi: () -> Unit,
    onEditAi: () -> Unit,
    onImportUri: (android.net.Uri) -> Unit,
    onUseCampaignCover: (Bitmap) -> Unit,
    onFilterChange: (AstralFilter) -> Unit,
    onSpecChange: ((ImageEditSpec) -> ImageEditSpec) -> Unit,
    onSave: (alsoDownload: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) onImportUri(uri) }

    val colorFilter = remember(spec.filter, spec.brightness, spec.contrast, spec.saturation, spec.warmth) {
        val m = mediaStorage.buildColorMatrix(spec)
        ColorFilter.colorMatrix(ColorMatrix(m.array))
    }

    val canvasRatio = (preset?.aspectFloat ?: 1f).coerceIn(0.56f, 1.95f)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Preview Canvas
        AstralSurfaceCard(
            borderColor = if (preset != null && showSafeZones) PulsarCyan.copy(alpha = 0.5f) else OrbitalBorder,
            containerColor = VoidBackground,
            cornerRadius = 22.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (canvasRatio < 0.7f) 0.72f else 1f)
                        .aspectRatio(canvasRatio)
                        .clip(RoundedCornerShape(16.dp))
                        .background(DeepOrbitSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    if (sourceBitmap != null) {
                        Image(
                            bitmap = sourceBitmap.asImageBitmap(),
                            contentDescription = "Edited image preview",
                            contentScale = ContentScale.Crop,
                            colorFilter = colorFilter,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (spec.vignette > 0.02f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            listOf(Color.Transparent, VoidBackground.copy(alpha = spec.vignette.coerceIn(0f, 0.85f))),
                                        ),
                                    ),
                            )
                        }
                        // Live Text & Progress Overlay Preview
                        if (spec.showProgressBadge) {
                            Surface(
                                color = DeepOrbitSurface.copy(alpha = 0.82f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, CoronaAmber.copy(alpha = 0.75f)),
                                modifier = Modifier
                                    .align(if (spec.textAtTop) Alignment.BottomStart else Alignment.TopStart)
                                    .padding(12.dp),
                            ) {
                                Text(
                                    text = "${spec.progressPercent}% FUNDED" + if (spec.raisedLabel.isNotBlank()) " • ${spec.raisedLabel}" else "",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoronaAmber,
                                )
                            }
                        }
                        if (spec.headlineText.isNotBlank() || spec.ctaText.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(if (spec.textAtTop) Alignment.TopCenter else Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            if (spec.textAtTop) listOf(VoidBackground.copy(alpha = 0.88f), Color.Transparent)
                                            else listOf(Color.Transparent, VoidBackground.copy(alpha = 0.90f)),
                                        ),
                                    )
                                    .padding(16.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (spec.headlineText.isNotBlank()) {
                                        Text(
                                            text = spec.headlineText,
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                    if (spec.ctaText.isNotBlank()) {
                                        Surface(color = CoronaAmber, shape = CircleShape) {
                                            Text(
                                                text = spec.ctaText.take(40),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = OnCoronaAmber,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = PulsarCyan, modifier = Modifier.size(34.dp))
                            Text("Generate or import an image", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            Text(
                                "Pick a photo or load your campaign cover. AI image generation (Gemini Nano Banana) is BYOK-only — not free via API — and isn't enabled in standalone Eclipse yet; generate free in IFund Eclipse and import it here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (preset != null && showSafeZones) {
                        SafeZoneOverlay(preset = preset)
                    }
                    if (opState is AsyncOpState.Loading) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(VoidBackground.copy(alpha = 0.78f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            OrbitalLoader(opState.label)
                        }
                    }
                }
            }
        }

        // Source Buttons
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f).testTag("pick_photo_button"),
            ) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Photo Picker")
            }
            OutlinedButton(
                onClick = {
                    val resId = templateDrawableFor(campaign?.coverDrawableKey.orEmpty().ifBlank { "img_eclipse_hero" })
                    BitmapFactory.decodeResource(context.resources, resId)?.let(onUseCampaignCover)
                },
                modifier = Modifier.weight(1f).testTag("use_cover_button"),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Use Cover")
            }
            if (preset != null) {
                OutlinedButton(
                    onClick = onToggleSafeZones,
                    modifier = Modifier.testTag("toggle_safe_zone"),
                ) {
                    Icon(Icons.Outlined.Visibility, contentDescription = "Toggle safe zone", tint = if (showSafeZones) PulsarCyan else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Status / Error Banner
        when (opState) {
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

        // AI Image Generation / Edit Panel
        AstralSurfaceCard(containerColor = DeepOrbitSurface) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("AI Image Generate & Edit", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    "Nano Banana image generation is BYOK-only (free API limit 0/day) and not enabled in standalone Eclipse yet — no API key is asked for here. Photo import, campaign cover, filters, and overlays work now; free generation is in IFund Eclipse.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = prompt,
                    onValueChange = onPromptChange,
                    label = { Text("Prompt or edit instruction") },
                    placeholder = { Text("Golden solar panels under twilight stars, dramatic eclipse rim light") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("image_prompt_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onGenerateAi,
                        enabled = opState !is AsyncOpState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = CoronaAmber, contentColor = OnCoronaAmber),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("ai_generate_image_button"),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generate")
                    }
                    OutlinedButton(
                        onClick = onEditAi,
                        enabled = sourceBitmap != null && opState !is AsyncOpState.Loading,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("ai_edit_image_button"),
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI Edit")
                    }
                }
            }
        }

        // Astral Filter Presets & Color Controls
        AstralSurfaceCard(containerColor = DeepOrbitSurface) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Astral Grade & Adjustments", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    OutlinedButton(onClick = {
                        onSpecChange {
                            it.copy(filter = AstralFilter.NATURAL, brightness = 0f, contrast = 1f, saturation = 1f, warmth = 0f, vignette = 0.25f)
                        }
                    }) { Text("Reset") }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AstralFilter.entries) { filter ->
                        FilterChip(
                            selected = spec.filter == filter,
                            onClick = { onFilterChange(filter) },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EclipseGoldContainer,
                                selectedLabelColor = CoronaAmber,
                            ),
                        )
                    }
                }
                LabeledSlider("Brightness", spec.brightness, -0.35f..0.35f) { v -> onSpecChange { it.copy(brightness = v) } }
                LabeledSlider("Contrast", spec.contrast, 0.65f..1.45f) { v -> onSpecChange { it.copy(contrast = v) } }
                LabeledSlider("Saturation", spec.saturation, 0f..1.8f) { v -> onSpecChange { it.copy(saturation = v) } }
                LabeledSlider("Warmth", spec.warmth, -0.4f..0.4f) { v -> onSpecChange { it.copy(warmth = v) } }
                LabeledSlider("Vignette", spec.vignette, 0f..0.85f) { v -> onSpecChange { it.copy(vignette = v) } }
            }
        }

        // Overlay Compositor
        AstralSurfaceCard(containerColor = DeepOrbitSurface) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Campaign Text & Progress Badge", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                OutlinedTextField(
                    value = spec.headlineText,
                    onValueChange = { txt -> onSpecChange { it.copy(headlineText = txt.take(120)) } },
                    label = { Text("Headline overlay") },
                    modifier = Modifier.fillMaxWidth().testTag("image_headline_input"),
                )
                OutlinedTextField(
                    value = spec.ctaText,
                    onValueChange = { txt -> onSpecChange { it.copy(ctaText = txt.take(48)) } },
                    label = { Text("CTA pill button") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Show funding progress pill", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Switch(
                        checked = spec.showProgressBadge,
                        onCheckedChange = { checked ->
                            onSpecChange {
                                it.copy(
                                    showProgressBadge = checked,
                                    progressPercent = campaign?.progressPercent ?: it.progressPercent,
                                    raisedLabel = campaign?.let { c -> "$${c.raisedAmount.toInt()}" } ?: it.raisedLabel,
                                )
                            }
                        },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Place text at top edge", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Switch(
                        checked = spec.textAtTop,
                        onCheckedChange = { checked -> onSpecChange { it.copy(textAtTop = checked) } },
                    )
                }
            }
        }

        // Save / Download Actions
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { onSave(false) },
                enabled = sourceBitmap != null && opState !is AsyncOpState.Loading,
                modifier = Modifier.weight(1f).height(50.dp).testTag("save_image_library_button"),
            ) {
                Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save")
            }
            Button(
                onClick = { onSave(true) },
                enabled = sourceBitmap != null && opState !is AsyncOpState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = CoronaAmber, contentColor = OnCoronaAmber),
                modifier = Modifier.weight(1f).height(50.dp).testTag("download_image_button"),
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save & Download")
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(String.format("%.2f", value), style = MaterialTheme.typography.labelSmall, color = CoronaAmber)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = CoronaAmber, activeTrackColor = CoronaAmber, inactiveTrackColor = OrbitalBorder),
        )
    }
}

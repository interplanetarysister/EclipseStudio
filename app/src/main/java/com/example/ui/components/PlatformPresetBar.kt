package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AllPlatformPresets
import com.example.data.model.PlatformPreset
import com.example.data.model.SocialPlatformFamily
import com.example.ui.theme.CoronaAmber
import com.example.ui.theme.DeepOrbitSurface
import com.example.ui.theme.EclipseGoldContainer
import com.example.ui.theme.FlareError
import com.example.ui.theme.OrbitalBorder
import com.example.ui.theme.PenumbraSurface
import com.example.ui.theme.PulsarCyan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlatformPresetBar(
    selectedPreset: PlatformPreset?,
    onSelectPreset: (PlatformPreset?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            onClick = { showPicker = true },
            modifier = Modifier.testTag("open_preset_picker"),
            shape = RoundedCornerShape(14.dp),
            color = if (selectedPreset != null) EclipseGoldContainer else PenumbraSurface,
            border = BorderStroke(
                1.dp,
                if (selectedPreset != null) CoronaAmber.copy(alpha = 0.6f) else OrbitalBorder,
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (selectedPreset != null) Icons.Outlined.AspectRatio else Icons.Outlined.Tune,
                    contentDescription = "Platform optimization preset",
                    tint = if (selectedPreset != null) CoronaAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = selectedPreset?.name ?: "No Preset (Freeform)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (selectedPreset != null) {
                            "${selectedPreset.aspectRatioLabel} • ${selectedPreset.exportWidth}×${selectedPreset.exportHeight} • ${selectedPreset.charLimit} chars"
                        } else {
                            "Optional — tap to optimize for a platform"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (selectedPreset != null) {
            IconButton(
                onClick = { onSelectPreset(null) },
                modifier = Modifier.testTag("clear_preset_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Disable preset",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            sheetState = sheetState,
            containerColor = DeepOrbitSurface,
        ) {
            var activeFamily by remember { mutableStateOf<SocialPlatformFamily?>(null) }
            val filtered = remember(activeFamily) {
                if (activeFamily == null) AllPlatformPresets
                else AllPlatformPresets.filter { it.family == activeFamily }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            "Platform Presets",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            "Optional format, safe-zone, and copy constraints",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        onClick = {
                            onSelectPreset(null)
                            showPicker = false
                        },
                        shape = CircleShape,
                        color = PenumbraSurface,
                        border = BorderStroke(1.dp, OrbitalBorder),
                    ) {
                        Text(
                            "Off",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = activeFamily == null,
                            onClick = { activeFamily = null },
                            label = { Text("All (10)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EclipseGoldContainer,
                                selectedLabelColor = CoronaAmber,
                            ),
                        )
                    }
                    items(SocialPlatformFamily.entries) { family ->
                        FilterChip(
                            selected = activeFamily == family,
                            onClick = { activeFamily = family },
                            label = { Text(family.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EclipseGoldContainer,
                                selectedLabelColor = CoronaAmber,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(380.dp),
                ) {
                    items(filtered, key = { it.id }) { preset ->
                        val isSelected = selectedPreset?.id == preset.id
                        AstralSurfaceCard(
                            onClick = {
                                onSelectPreset(preset)
                                showPicker = false
                            },
                            borderColor = if (isSelected) CoronaAmber else OrbitalBorder,
                            containerColor = if (isSelected) EclipseGoldContainer.copy(alpha = 0.55f) else PenumbraSurface,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            preset.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        Surface(
                                            color = DeepOrbitSurface,
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.35f)),
                                        ) {
                                            Text(
                                                preset.aspectRatioLabel,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PulsarCyan,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "${preset.exportWidth}×${preset.exportHeight} • ${preset.charLimit} chars • ${preset.recommendedHashtags} tags" +
                                            if (preset.maxDurationSec > 0) " • max ${preset.maxDurationSec}s" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        preset.hookGuidance,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isSelected) {
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        Icons.Outlined.CheckCircle,
                                        contentDescription = "Selected preset",
                                        tint = CoronaAmber,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SafeZoneOverlay(
    preset: PlatformPreset,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sz = preset.safeZone
            val left = size.width * sz.left
            val top = size.height * sz.top
            val right = size.width * (1f - sz.right)
            val bottom = size.height * (1f - sz.bottom)
            // Dim unsafe exterior slightly
            drawRect(Color.Black.copy(alpha = 0.28f), Offset.Zero, Size(size.width, top))
            drawRect(Color.Black.copy(alpha = 0.28f), Offset(0f, bottom), Size(size.width, size.height - bottom))
            drawRect(
                color = PulsarCyan.copy(alpha = 0.85f),
                topLeft = Offset(left, top),
                size = Size(right - left, bottom - top),
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                ),
            )
        }
        Surface(
            color = DeepOrbitSurface.copy(alpha = 0.85f),
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp),
            border = BorderStroke(1.dp, PulsarCyan.copy(alpha = 0.5f)),
        ) {
            Text(
                text = preset.safeZone.label.uppercase(),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelSmall,
                color = PulsarCyan,
            )
        }
    }
}

@Composable
fun CharacterMeter(
    currentCount: Int,
    limit: Int,
    modifier: Modifier = Modifier,
) {
    val over = currentCount > limit
    val frac = (currentCount.toFloat() / limit.coerceAtLeast(1)).coerceIn(0f, 1f)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (over) "Over preset limit" else "Character budget",
                style = MaterialTheme.typography.labelSmall,
                color = if (over) FlareError else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "$currentCount / $limit",
                style = MaterialTheme.typography.labelSmall,
                color = if (over) FlareError else CoronaAmber,
            )
        }
        LinearProgressIndicator(
            progress = { frac },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = if (over) FlareError else CoronaAmber,
            trackColor = OrbitalBorder,
        )
    }
}

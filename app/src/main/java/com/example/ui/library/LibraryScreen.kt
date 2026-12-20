package com.example.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.media.MediaStorageManager
import com.example.data.model.AssetStatus
import com.example.data.model.AssetType
import com.example.data.model.Campaign
import com.example.data.model.DataUiState
import com.example.data.model.LibraryAsset
import com.example.data.model.PlatformPreset
import com.example.data.model.StudioHandoff
import com.example.data.model.findPresetById
import com.example.ui.components.AstralSurfaceCard
import com.example.ui.components.EmptyOrbitState
import com.example.ui.components.OrbitalLoader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.CoronaAmber
import com.example.ui.theme.DeepOrbitSurface
import com.example.ui.theme.EclipseGoldContainer
import com.example.ui.theme.FlareError
import com.example.ui.theme.OrbitalBorder
import com.example.ui.theme.PenumbraSurface
import com.example.ui.theme.PulsarCyan

@Composable
fun LibraryScreen(
    assetsState: DataUiState<List<LibraryAsset>>,
    campaigns: List<Campaign>,
    filterType: AssetType?,
    filterStatus: AssetStatus?,
    selectedAssetId: String?,
    mediaStorage: MediaStorageManager,
    onFilterTypeChange: (AssetType?) -> Unit,
    onFilterStatusChange: (AssetStatus?) -> Unit,
    onSelectAsset: (String?) -> Unit,
    onUpdateCopy: (
        asset: LibraryAsset,
        title: String,
        hook: String,
        caption: String,
        cta: String,
        hashtags: List<String>,
        presetId: String,
        status: AssetStatus,
    ) -> Unit,
    onMarkShared: (LibraryAsset, String) -> Unit,
    onRepurpose: (LibraryAsset, PlatformPreset) -> Unit,
    onSendToStudio: (StudioHandoff) -> Unit,
    onDeleteAsset: (String) -> Unit,
    onGoToCreate: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    val campaignsById = remember(campaigns) { campaigns.associateBy { it.id } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        when (assetsState) {
            is DataUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    OrbitalLoader("Syncing your astral library…")
                }
            }

            is DataUiState.Error -> {
                EmptyOrbitState(
                    icon = Icons.Outlined.ErrorOutline,
                    title = "Couldn't load library",
                    subtitle = assetsState.message,
                )
            }

            is DataUiState.Success -> {
                val allAssets = assetsState.data
                val filteredAssets = remember(allAssets, filterType, filterStatus, searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    allAssets.filter { asset ->
                        val typeOk = filterType == null || asset.typeEnum == filterType
                        val statusOk = filterStatus == null || asset.statusEnum == filterStatus
                        val queryOk = q.isEmpty() ||
                            asset.title.lowercase().contains(q) ||
                            asset.hook.lowercase().contains(q) ||
                            asset.caption.lowercase().contains(q) ||
                            asset.hashtags.any { it.lowercase().contains(q) }
                        typeOk && statusOk && queryOk
                    }
                }
                val selectedAsset = remember(allAssets, selectedAssetId) {
                    allAssets.firstOrNull { it.id == selectedAssetId }
                }

                if (isWide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        LibraryListPane(
                            totalCount = allAssets.size,
                            filteredAssets = filteredAssets,
                            campaignsById = campaignsById,
                            filterType = filterType,
                            filterStatus = filterStatus,
                            searchQuery = searchQuery,
                            selectedAssetId = selectedAsset?.id,
                            mediaStorage = mediaStorage,
                            onSearchChange = { searchQuery = it },
                            onFilterTypeChange = onFilterTypeChange,
                            onFilterStatusChange = onFilterStatusChange,
                            onSelectAsset = { onSelectAsset(it.id) },
                            onGoToCreate = onGoToCreate,
                            modifier = Modifier
                                .weight(0.48f)
                                .fillMaxHeight(),
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(OrbitalBorder),
                        )
                        Box(
                            modifier = Modifier
                                .weight(0.52f)
                                .fillMaxHeight()
                                .background(DeepOrbitSurface.copy(alpha = 0.55f)),
                        ) {
                            if (selectedAsset != null) {
                                AssetDetailContent(
                                    asset = selectedAsset,
                                    campaign = campaignsById[selectedAsset.campaignId],
                                    mediaStorage = mediaStorage,
                                    showCloseButton = false,
                                    onClose = { onSelectAsset(null) },
                                    onSaveChanges = { t, h, c, cta, tags, presetId, st ->
                                        onUpdateCopy(selectedAsset, t, h, c, cta, tags, presetId, st)
                                    },
                                    onMarkShared = { platform -> onMarkShared(selectedAsset, platform) },
                                    onRepurpose = { preset -> onRepurpose(selectedAsset, preset) },
                                    onSendToStudio = onSendToStudio,
                                    onDelete = { onDeleteAsset(selectedAsset.id) },
                                    onShowMessage = onShowMessage,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(20.dp),
                                )
                            } else {
                                EmptyOrbitState(
                                    icon = Icons.Outlined.CollectionsBookmark,
                                    title = "Select an asset",
                                    subtitle = "Pick a post, image, reel, or voiceover from the list to preview, download, repurpose, or share.",
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }
                        }
                    }
                } else {
                    LibraryListPane(
                        totalCount = allAssets.size,
                        filteredAssets = filteredAssets,
                        campaignsById = campaignsById,
                        filterType = filterType,
                        filterStatus = filterStatus,
                        searchQuery = searchQuery,
                        selectedAssetId = selectedAsset?.id,
                        mediaStorage = mediaStorage,
                        onSearchChange = { searchQuery = it },
                        onFilterTypeChange = onFilterTypeChange,
                        onFilterStatusChange = onFilterStatusChange,
                        onSelectAsset = { onSelectAsset(it.id) },
                        onGoToCreate = onGoToCreate,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (selectedAsset != null) {
                        AssetDetailModalSheet(
                            asset = selectedAsset,
                            campaign = campaignsById[selectedAsset.campaignId],
                            mediaStorage = mediaStorage,
                            onDismiss = { onSelectAsset(null) },
                            onSaveChanges = { t, h, c, cta, tags, presetId, st ->
                                onUpdateCopy(selectedAsset, t, h, c, cta, tags, presetId, st)
                            },
                            onMarkShared = { platform -> onMarkShared(selectedAsset, platform) },
                            onRepurpose = { preset -> onRepurpose(selectedAsset, preset) },
                            onSendToStudio = { handoff ->
                                onSelectAsset(null)
                                onSendToStudio(handoff)
                            },
                            onDelete = {
                                onDeleteAsset(selectedAsset.id)
                                onSelectAsset(null)
                            },
                            onShowMessage = onShowMessage,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryListPane(
    totalCount: Int,
    filteredAssets: List<LibraryAsset>,
    campaignsById: Map<String, Campaign>,
    filterType: AssetType?,
    filterStatus: AssetStatus?,
    searchQuery: String,
    selectedAssetId: String?,
    mediaStorage: MediaStorageManager,
    onSearchChange: (String) -> Unit,
    onFilterTypeChange: (AssetType?) -> Unit,
    onFilterStatusChange: (AssetStatus?) -> Unit,
    onSelectAsset: (LibraryAsset) -> Unit,
    onGoToCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Library",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "$totalCount saved ${if (totalCount == 1) "asset" else "assets"} • synced to your account",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val sharedCount = filteredAssets.count { it.statusEnum == AssetStatus.SHARED }
                if (sharedCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = PenumbraSurface,
                        border = BorderStroke(1.dp, OrbitalBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, tint = PulsarCyan, modifier = Modifier.size(14.dp))
                            Text(
                                text = "$sharedCount shared",
                                style = MaterialTheme.typography.labelSmall,
                                color = PulsarCyan,
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search captions, titles, hashtags…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_input"),
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterType == null,
                        onClick = { onFilterTypeChange(null) },
                        label = { Text("All Types") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EclipseGoldContainer,
                            selectedLabelColor = CoronaAmber,
                        ),
                        modifier = Modifier.testTag("filter_type_all"),
                    )
                }
                items(AssetType.entries) { type ->
                    FilterChip(
                        selected = filterType == type,
                        onClick = { onFilterTypeChange(if (filterType == type) null else type) },
                        label = { Text(type.label) },
                        leadingIcon = {
                            Icon(
                                imageVector = typeIconFor(type),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EclipseGoldContainer,
                            selectedLabelColor = CoronaAmber,
                            selectedLeadingIconColor = CoronaAmber,
                        ),
                        modifier = Modifier.testTag("filter_type_${type.name.lowercase()}"),
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterStatus == null,
                        onClick = { onFilterStatusChange(null) },
                        label = { Text("Any Status") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PenumbraSurface,
                            selectedLabelColor = PulsarCyan,
                        ),
                    )
                }
                items(AssetStatus.entries) { status ->
                    FilterChip(
                        selected = filterStatus == status,
                        onClick = { onFilterStatusChange(if (filterStatus == status) null else status) },
                        label = { Text(status.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PenumbraSurface,
                            selectedLabelColor = PulsarCyan,
                        ),
                        modifier = Modifier.testTag("filter_status_${status.name.lowercase()}"),
                    )
                }
            }
        }

        if (filteredAssets.isEmpty()) {
            item {
                if (totalCount == 0) {
                    EmptyOrbitState(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Your library is quiet",
                        subtitle = "Generate a social post pack or export an image, reel, or voiceover from Studio to start building your launch kit.",
                        actionLabel = "Create First Post",
                        onAction = onGoToCreate,
                    )
                } else {
                    EmptyOrbitState(
                        icon = Icons.Outlined.Search,
                        title = "No matching assets",
                        subtitle = "Try clearing your search or switching the type and status filters.",
                    )
                }
            }
        } else {
            items(filteredAssets, key = { it.id }) { asset ->
                LibraryAssetCard(
                    asset = asset,
                    campaignTitle = campaignsById[asset.campaignId]?.title,
                    isSelected = asset.id == selectedAssetId,
                    mediaStorage = mediaStorage,
                    onClick = { onSelectAsset(asset) },
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun LibraryAssetCard(
    asset: LibraryAsset,
    campaignTitle: String?,
    isSelected: Boolean,
    mediaStorage: MediaStorageManager,
    onClick: () -> Unit,
) {
    val accent = typeAccentColor(asset.typeEnum)
    val preset = remember(asset.platformPresetId) { findPresetById(asset.platformPresetId) }
    val thumbnail = remember(asset.localFileName, asset.assetType) {
        if (asset.typeEnum == AssetType.IMAGE && asset.localFileName.isNotBlank()) {
            mediaStorage.loadBitmap(asset.localFileName)
        } else null
    }

    AstralSurfaceCard(
        onClick = onClick,
        borderColor = if (isSelected) CoronaAmber else OrbitalBorder,
        containerColor = if (isSelected) EclipseGoldContainer.copy(alpha = 0.25f) else DeepOrbitSurface.copy(alpha = 0.92f),
        cornerRadius = 18.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_asset_card_${asset.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Thumbnail box
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = asset.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = typeIconFor(asset.typeEnum),
                        contentDescription = asset.typeEnum.label,
                        tint = accent,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = asset.title.ifBlank { "Untitled ${asset.typeEnum.label}" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    StatusPill(status = asset.statusEnum)
                }

                val snippet = asset.hook.ifBlank { asset.caption }.ifBlank { "Tap to edit, download, or share" }
                Text(
                    text = snippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (preset != null) {
                        Text(
                            text = "${preset.family.shortName} • ${preset.aspectRatioLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PulsarCyan,
                        )
                    } else if (asset.aspectRatioLabel.isNotBlank()) {
                        Text(
                            text = asset.aspectRatioLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = PulsarCyan,
                        )
                    }
                    if (asset.durationMs > 0) {
                        Text(
                            text = formatDurationMs(asset.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = CoronaAmber,
                        )
                    }
                    if (!campaignTitle.isNullOrBlank()) {
                        Text(
                            text = campaignTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

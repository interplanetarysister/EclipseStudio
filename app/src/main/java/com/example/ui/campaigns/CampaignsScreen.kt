package com.example.ui.campaigns

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AsyncOpState
import com.example.data.model.Campaign
import com.example.data.model.DataUiState
import com.example.data.model.ExtractedCampaignDraft
import com.example.data.model.StarterCampaignTemplates
import com.example.data.model.StudioTab
import com.example.ui.components.AstralSurfaceCard
import com.example.ui.components.EclipseProgressRing
import com.example.ui.components.EmptyOrbitState
import com.example.ui.components.OrbitalLoader
import com.example.ui.components.accentColorFor
import com.example.ui.components.formatCurrencyCompact
import com.example.ui.components.templateDrawableFor
import com.example.ui.theme.CoronaAmber
import com.example.ui.theme.DeepOrbitSurface
import com.example.ui.theme.EclipseGoldContainer
import com.example.ui.theme.NebulaRose
import com.example.ui.theme.OnCoronaAmber
import com.example.ui.theme.OrbitalBorder
import com.example.ui.theme.PenumbraSurface
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.VoidBackground

@Composable
fun CampaignsScreen(
    campaignsState: DataUiState<List<Campaign>>,
    activeCampaign: Campaign?,
    userDisplayName: String,
    extractState: AsyncOpState<ExtractedCampaignDraft>,
    saving: Boolean,
    onSelectCampaign: (Campaign) -> Unit,
    onExtract: (String, String) -> Unit,
    onClearExtract: () -> Unit,
    onSaveCampaign: (Campaign) -> Unit,
    onDeleteCampaign: (String) -> Unit,
    onLaunchCreate: () -> Unit,
    onLaunchStudio: (StudioTab) -> Unit,
    onSignOut: () -> Unit,
) {
    var showConnector by remember { mutableStateOf(false) }
    var editingCampaign by remember { mutableStateOf<Campaign?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MISSION CONTROL",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoronaAmber,
                    )
                    Text(
                        text = if (userDisplayName.isNotBlank()) "Hello, ${userDisplayName.substringBefore(" ")}" else "Eclipse Studio",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            editingCampaign = null
                            onClearExtract()
                            showConnector = true
                        },
                        modifier = Modifier.testTag("add_campaign_button"),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = CoronaAmber,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Add, contentDescription = "Connect campaign", tint = OnCoronaAmber, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Icon(
                            Icons.Outlined.Logout,
                            contentDescription = "Sign out",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Active Campaign Eclipse Hero
        item {
            if (activeCampaign != null) {
                ActiveCampaignHeroCard(
                    campaign = activeCampaign,
                    onEdit = {
                        editingCampaign = activeCampaign
                        onClearExtract()
                        showConnector = true
                    },
                    onGenerate = onLaunchCreate,
                )
            } else {
                AstralSurfaceCard(
                    onClick = {
                        editingCampaign = null
                        showConnector = true
                    },
                    borderColor = CoronaAmber.copy(alpha = 0.45f),
                ) {
                    Box {
                        Image(
                            painter = painterResource(templateDrawableFor("img_eclipse_hero")),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(VoidBackground.copy(alpha = 0.35f), VoidBackground.copy(alpha = 0.92f)),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Connect your first fundraiser", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                            Text(
                                "Paste a campaign description, build manually, or clone a starter template in one tap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = {
                                    editingCampaign = null
                                    showConnector = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CoronaAmber, contentColor = OnCoronaAmber),
                                modifier = Modifier.testTag("hero_connect_campaign"),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Connect Campaign")
                            }
                        }
                    }
                }
            }
        }

        // Studio Launchpad
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Creative Launchpad",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LaunchpadTile(
                        title = "Post Pack",
                        subtitle = "AI Copy & Beats",
                        icon = Icons.Outlined.AutoAwesome,
                        tint = CoronaAmber,
                        modifier = Modifier.weight(1f).testTag("launch_post_pack"),
                        onClick = onLaunchCreate,
                    )
                    LaunchpadTile(
                        title = "Image",
                        subtitle = "Gen & Edit",
                        icon = Icons.Outlined.Image,
                        tint = PulsarCyan,
                        modifier = Modifier.weight(1f).testTag("launch_image_studio"),
                        onClick = { onLaunchStudio(StudioTab.IMAGE) },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LaunchpadTile(
                        title = "Video & Reel",
                        subtitle = "Build & Trim MP4",
                        icon = Icons.Outlined.MovieCreation,
                        tint = NebulaRose,
                        modifier = Modifier.weight(1f).testTag("launch_video_studio"),
                        onClick = { onLaunchStudio(StudioTab.VIDEO) },
                    )
                    LaunchpadTile(
                        title = "Audio",
                        subtitle = "TTS & Mic Studio",
                        icon = Icons.Outlined.GraphicEq,
                        tint = Color(0xFF4ADE80),
                        modifier = Modifier.weight(1f).testTag("launch_audio_studio"),
                        onClick = { onLaunchStudio(StudioTab.AUDIO) },
                    )
                }
            }
        }

        // Connected Campaigns List
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Your Campaigns",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Surface(
                    onClick = {
                        editingCampaign = null
                        showConnector = true
                    },
                    shape = CircleShape,
                    color = EclipseGoldContainer,
                    border = BorderStroke(1.dp, CoronaAmber.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "+ Connect",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = CoronaAmber,
                    )
                }
            }
        }

        when (campaignsState) {
            is DataUiState.Loading -> {
                item {
                    OrbitalLoader(
                        message = "Syncing campaigns from orbit…",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            is DataUiState.Error -> {
                item {
                    EmptyOrbitState(
                        icon = Icons.Outlined.Public,
                        title = "Sync paused",
                        subtitle = campaignsState.message,
                    )
                }
            }
            is DataUiState.Success -> {
                val list = campaignsState.data
                if (list.isEmpty()) {
                    item {
                        Text(
                            text = "Quick-start with a template below or add your own:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(StarterCampaignTemplates, key = { it.id }) { template ->
                        TemplateQuickCard(
                            template = template,
                            onUseTemplate = { onSaveCampaign(template.copy(id = "")) },
                        )
                    }
                } else {
                    items(list, key = { it.id }) { campaign ->
                        val isActive = campaign.id == activeCampaign?.id
                        CampaignRowCard(
                            campaign = campaign,
                            isActive = isActive,
                            onClick = { onSelectCampaign(campaign) },
                            onEdit = {
                                editingCampaign = campaign
                                onClearExtract()
                                showConnector = true
                            },
                            onDelete = { onDeleteCampaign(campaign.id) },
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(88.dp)) }
    }

    if (showConnector) {
        CampaignConnectorSheet(
            initialCampaign = editingCampaign,
            extractState = extractState,
            saving = saving,
            onDismiss = { showConnector = false },
            onExtract = onExtract,
            onClearExtract = onClearExtract,
            onSave = { camp ->
                onSaveCampaign(camp)
                showConnector = false
            },
        )
    }
}

@Composable
private fun ActiveCampaignHeroCard(
    campaign: Campaign,
    onEdit: () -> Unit,
    onGenerate: () -> Unit,
) {
    val accent = accentColorFor(campaign.accentEnum)
    AstralSurfaceCard(
        borderColor = accent.copy(alpha = 0.5f),
        cornerRadius = 24.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(templateDrawableFor(campaign.coverDrawableKey)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .background(
                        Brush.horizontalGradient(
                            0f to VoidBackground.copy(alpha = 0.94f),
                            0.62f to VoidBackground.copy(alpha = 0.78f),
                            1f to VoidBackground.copy(alpha = 0.58f),
                        ),
                    ),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(accent, CircleShape),
                        )
                        Text(
                            text = campaign.categoryEnum.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                        )
                    }
                    Text(
                        text = campaign.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${formatCurrencyCompact(campaign.raisedAmount)} of ${formatCurrencyCompact(campaign.goalAmount)}" +
                            if (campaign.deadline.isNotBlank()) " • ${campaign.deadline}" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onGenerate,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = VoidBackground),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("hero_generate_post"),
                        ) {
                            Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate Post", style = MaterialTheme.typography.labelLarge)
                        }
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit campaign", tint = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
                EclipseProgressRing(
                    progressFraction = campaign.progressFraction,
                    percentLabel = "${campaign.progressPercent}%",
                    accent = accent,
                    size = 102.dp,
                )
            }
        }
    }
}

@Composable
private fun LaunchpadTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    AstralSurfaceCard(
        onClick = onClick,
        modifier = modifier,
        containerColor = DeepOrbitSurface,
        borderColor = OrbitalBorder,
        cornerRadius = 18.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(tint.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CampaignRowCard(
    campaign: Campaign,
    isActive: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val accent = accentColorFor(campaign.accentEnum)
    AstralSurfaceCard(
        onClick = onClick,
        borderColor = if (isActive) accent else OrbitalBorder,
        containerColor = if (isActive) PenumbraSurface else DeepOrbitSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(templateDrawableFor(campaign.coverDrawableKey)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    campaign.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${formatCurrencyCompact(campaign.raisedAmount)} / ${formatCurrencyCompact(campaign.goalAmount)} • ${campaign.progressPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
                LinearProgressIndicator(
                    progress = { campaign.progressFraction },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                    color = accent,
                    trackColor = OrbitalBorder,
                )
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit campaign", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete campaign", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun TemplateQuickCard(
    template: Campaign,
    onUseTemplate: () -> Unit,
) {
    val accent = accentColorFor(template.accentEnum)
    AstralSurfaceCard(onClick = onUseTemplate, borderColor = OrbitalBorder) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(templateDrawableFor(template.coverDrawableKey)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(template.categoryEnum.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
                Text(template.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Goal ${formatCurrencyCompact(template.goalAmount)} • Starter template", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.16f),
            ) {
                Text(
                    "Use",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                )
            }
        }
    }
}

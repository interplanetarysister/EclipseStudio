package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.EclipseAiService
import com.example.data.firebase.EclipseRepository
import com.example.data.media.AudioEngine
import com.example.data.media.MediaStorageManager
import com.example.data.media.ReelVideoEngine
import com.example.data.model.DataUiState
import com.example.data.model.StudioHandoff
import com.example.data.model.StudioTab
import com.example.ui.campaigns.CampaignsScreen
import com.example.ui.components.StarfieldBackdrop
import com.example.ui.create.CreatePostScreen
import com.example.ui.library.LibraryScreen
import com.example.ui.studio.StudioScreen
import com.example.ui.theme.CoronaAmber
import com.example.ui.theme.DeepOrbitSurface
import com.example.ui.theme.EclipseGoldContainer
import com.example.vm.CampaignsViewModel
import com.example.vm.CreatePostViewModel
import com.example.vm.LibraryViewModel
import com.example.vm.StudioViewModel
import kotlinx.coroutines.launch

enum class EclipseDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    CAMPAIGNS(
        label = "Campaigns",
        selectedIcon = Icons.Filled.RocketLaunch,
        unselectedIcon = Icons.Outlined.RocketLaunch,
        testTag = "nav_campaigns",
    ),
    CREATE(
        label = "Create",
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_create",
    ),
    STUDIO(
        label = "Studio",
        selectedIcon = Icons.Filled.Palette,
        unselectedIcon = Icons.Outlined.Palette,
        testTag = "nav_studio",
    ),
    LIBRARY(
        label = "Library",
        selectedIcon = Icons.Filled.CollectionsBookmark,
        unselectedIcon = Icons.Outlined.CollectionsBookmark,
        testTag = "nav_library",
    ),
}

@Composable
fun AppShell(
    currentUserId: String,
    userDisplayName: String,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext

    val repository = remember(currentUserId) { EclipseRepository(appContext) }
    val aiService = remember { EclipseAiService() }
    val mediaStorage = remember { MediaStorageManager(appContext) }
    val videoEngine = remember { ReelVideoEngine(appContext) }
    val audioEngine = remember { AudioEngine() }

    val factory = remember(currentUserId, repository) {
        viewModelFactory {
            initializer { CampaignsViewModel(currentUserId, repository, aiService) }
            initializer { CreatePostViewModel(repository, aiService) }
            initializer { StudioViewModel(repository, aiService, mediaStorage, videoEngine, audioEngine) }
            initializer { LibraryViewModel(currentUserId, repository) }
        }
    }

    val campaignsVm: CampaignsViewModel = viewModel(key = "campaigns_$currentUserId", factory = factory)
    val createVm: CreatePostViewModel = viewModel(key = "create_$currentUserId", factory = factory)
    val studioVm: StudioViewModel = viewModel(key = "studio_$currentUserId", factory = factory)
    val libraryVm: LibraryViewModel = viewModel(key = "library_$currentUserId", factory = factory)

    val campaignsState by campaignsVm.campaignsState.collectAsStateWithLifecycle()
    val selectedCampaignId by campaignsVm.selectedCampaignId.collectAsStateWithLifecycle()
    val extractState by campaignsVm.extractState.collectAsStateWithLifecycle()
    val savingCampaign by campaignsVm.saving.collectAsStateWithLifecycle()

    val createPreset by createVm.selectedPreset.collectAsStateWithLifecycle()
    val createAngle by createVm.angle.collectAsStateWithLifecycle()
    val createTone by createVm.tone.collectAsStateWithLifecycle()
    val createNotes by createVm.extraNotes.collectAsStateWithLifecycle()
    val createGenState by createVm.genState.collectAsStateWithLifecycle()
    val editableHook by createVm.editableHook.collectAsStateWithLifecycle()
    val editableCaption by createVm.editableCaption.collectAsStateWithLifecycle()
    val editableCta by createVm.editableCta.collectAsStateWithLifecycle()
    val editableHashtags by createVm.editableHashtags.collectAsStateWithLifecycle()

    val libraryState by libraryVm.assetsState.collectAsStateWithLifecycle()
    val filterType by libraryVm.filterType.collectAsStateWithLifecycle()
    val filterStatus by libraryVm.filterStatus.collectAsStateWithLifecycle()
    val selectedAssetId by libraryVm.selectedAssetId.collectAsStateWithLifecycle()

    val campaigns = (campaignsState as? DataUiState.Success)?.data.orEmpty()
    val activeCampaign = remember(campaigns, selectedCampaignId) {
        campaigns.firstOrNull { it.id == selectedCampaignId } ?: campaigns.firstOrNull()
    }

    LaunchedEffect(campaigns, selectedCampaignId) {
        if (selectedCampaignId == null && campaigns.isNotEmpty()) {
            campaignsVm.selectCampaign(campaigns.first().id)
        }
    }

    var currentDest by remember { mutableStateOf(EclipseDestination.CAMPAIGNS) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    val openStudioWithHandoff: (StudioHandoff) -> Unit = { handoff ->
        val campaignForHandoff = campaigns.firstOrNull { it.id == handoff.campaignId } ?: activeCampaign
        studioVm.applyHandoff(handoff, campaignForHandoff)
        currentDest = EclipseDestination.STUDIO
    }

    // Back gesture from secondary destinations returns to Campaigns
    BackHandler(enabled = currentDest != EclipseDestination.CAMPAIGNS) {
        currentDest = EclipseDestination.CAMPAIGNS
    }

    StarfieldBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 720.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = DeepOrbitSurface.copy(alpha = 0.96f),
                            tonalElevation = 4.dp,
                        ) {
                            EclipseDestination.entries.forEach { dest ->
                                val selected = currentDest == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentDest = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CoronaAmber,
                                        selectedTextColor = CoronaAmber,
                                        indicatorColor = EclipseGoldContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = DeepOrbitSurface.copy(alpha = 0.92f),
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(Modifier.weight(1f))
                            EclipseDestination.entries.forEach { dest ->
                                val selected = currentDest == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentDest = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CoronaAmber,
                                        selectedTextColor = CoronaAmber,
                                        indicatorColor = EclipseGoldContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val contentModifier = if (currentDest == EclipseDestination.LIBRARY) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                        }
                        Box(modifier = contentModifier) {
                            when (currentDest) {
                                EclipseDestination.CAMPAIGNS -> {
                                    CampaignsScreen(
                                        campaignsState = campaignsState,
                                        activeCampaign = activeCampaign,
                                        userDisplayName = userDisplayName,
                                        extractState = extractState,
                                        saving = savingCampaign,
                                        onSelectCampaign = { c -> campaignsVm.selectCampaign(c.id) },
                                        onExtract = { raw, url -> campaignsVm.extractCampaign(raw, url) },
                                        onClearExtract = { campaignsVm.clearExtractState() },
                                        onSaveCampaign = { campaign ->
                                            campaignsVm.saveCampaign(campaign) { res ->
                                                res.onSuccess { showMessage("Campaign saved to your workspace.") }
                                                    .onFailure { showMessage(it.localizedMessage ?: "Failed to save campaign.") }
                                            }
                                        },
                                        onDeleteCampaign = { id ->
                                            campaignsVm.deleteCampaign(id) { res ->
                                                res.onSuccess { showMessage("Campaign removed.") }
                                                    .onFailure { showMessage(it.localizedMessage ?: "Failed to delete campaign.") }
                                            }
                                        },
                                        onLaunchCreate = { currentDest = EclipseDestination.CREATE },
                                        onLaunchStudio = { tab: StudioTab ->
                                            studioVm.setTab(tab)
                                            currentDest = EclipseDestination.STUDIO
                                        },
                                        onSignOut = onSignOut,
                                    )
                                }

                                EclipseDestination.CREATE -> {
                                    CreatePostScreen(
                                        activeCampaign = activeCampaign,
                                        campaigns = campaigns,
                                        selectedPreset = createPreset,
                                        angle = createAngle,
                                        tone = createTone,
                                        extraNotes = createNotes,
                                        genState = createGenState,
                                        editableHook = editableHook,
                                        editableCaption = editableCaption,
                                        editableCta = editableCta,
                                        editableHashtags = editableHashtags,
                                        onSelectCampaign = { campaignsVm.selectCampaign(it.id) },
                                        onSelectPreset = { createVm.setPreset(it) },
                                        onAngleChange = { createVm.setAngle(it) },
                                        onToneChange = { createVm.setTone(it) },
                                        onNotesChange = { createVm.setExtraNotes(it) },
                                        onHookChange = { createVm.setEditableHook(it) },
                                        onCaptionChange = { createVm.setEditableCaption(it) },
                                        onCtaChange = { createVm.setEditableCta(it) },
                                        onHashtagsChange = { createVm.setEditableHashtags(it) },
                                        onGenerate = {
                                            activeCampaign?.let { createVm.generate(it) }
                                        },
                                        onSaveToLibrary = {
                                            activeCampaign?.let { camp ->
                                                createVm.savePostToLibrary(camp) { res ->
                                                    res.onSuccess { showMessage("Post saved to Library.") }
                                                        .onFailure { showMessage(it.localizedMessage ?: "Failed to save post.") }
                                                }
                                            }
                                        },
                                        onSendToStudio = openStudioWithHandoff,
                                        onGoToCampaigns = { currentDest = EclipseDestination.CAMPAIGNS },
                                    )
                                }

                                EclipseDestination.STUDIO -> {
                                    StudioScreen(
                                        activeCampaign = activeCampaign,
                                        studioViewModel = studioVm,
                                        mediaStorage = mediaStorage,
                                        onShowMessage = showMessage,
                                    )
                                }

                                EclipseDestination.LIBRARY -> {
                                    LibraryScreen(
                                        assetsState = libraryState,
                                        campaigns = campaigns,
                                        filterType = filterType,
                                        filterStatus = filterStatus,
                                        selectedAssetId = selectedAssetId,
                                        mediaStorage = mediaStorage,
                                        onFilterTypeChange = { libraryVm.setFilterType(it) },
                                        onFilterStatusChange = { libraryVm.setFilterStatus(it) },
                                        onSelectAsset = { libraryVm.selectAsset(it) },
                                        onUpdateCopy = { asset, title, hook, caption, cta, tags, presetId, status ->
                                            libraryVm.updateCopy(asset, title, hook, caption, cta, tags, presetId, status) { res ->
                                                res.onSuccess { showMessage("Changes saved.") }
                                                    .onFailure { showMessage(it.localizedMessage ?: "Update failed.") }
                                            }
                                        },
                                        onMarkShared = { asset, platformKey ->
                                            libraryVm.markShared(asset, platformKey) { res ->
                                                res.onSuccess { showMessage("Marked as shared on $platformKey.") }
                                                    .onFailure { showMessage(it.localizedMessage ?: "Could not update status.") }
                                            }
                                        },
                                        onRepurpose = { asset, preset ->
                                            libraryVm.repurposeForPreset(asset, preset.id, preset.name) { res ->
                                                res.onSuccess { newId ->
                                                    libraryVm.selectAsset(newId)
                                                    showMessage("Created draft copy for ${preset.name}.")
                                                }.onFailure {
                                                    showMessage(it.localizedMessage ?: "Repurpose failed.")
                                                }
                                            }
                                        },
                                        onSendToStudio = openStudioWithHandoff,
                                        onDeleteAsset = { id ->
                                            libraryVm.deleteAsset(id) { res ->
                                                res.onSuccess { showMessage("Asset deleted.") }
                                                    .onFailure { showMessage(it.localizedMessage ?: "Delete failed.") }
                                            }
                                        },
                                        onGoToCreate = { currentDest = EclipseDestination.CREATE },
                                        onShowMessage = showMessage,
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

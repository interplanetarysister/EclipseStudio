package com.example.ui.studio

import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.media.MediaStorageManager
import com.example.data.model.Campaign
import com.example.data.model.StudioTab
import com.example.ui.components.PlatformPresetBar
import com.example.ui.components.templateDrawableFor
import com.example.ui.theme.CoronaAmber
import com.example.vm.StudioViewModel

@Composable
fun StudioScreen(
    activeCampaign: Campaign?,
    studioViewModel: StudioViewModel,
    mediaStorage: MediaStorageManager,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val activeTab by studioViewModel.activeTab.collectAsStateWithLifecycle()
    val preset by studioViewModel.selectedPreset.collectAsStateWithLifecycle()
    val showSafeZones by studioViewModel.showSafeZones.collectAsStateWithLifecycle()

    val imgPrompt by studioViewModel.imagePrompt.collectAsStateWithLifecycle()
    val srcBitmap by studioViewModel.sourceBitmap.collectAsStateWithLifecycle()
    val imgSpec by studioViewModel.imageSpec.collectAsStateWithLifecycle()
    val imgOp by studioViewModel.imageOpState.collectAsStateWithLifecycle()

    val isImportVideo by studioViewModel.isImportVideoMode.collectAsStateWithLifecycle()
    val scenes by studioViewModel.reelScenes.collectAsStateWithLifecycle()
    val showOutro by studioViewModel.reelShowOutro.collectAsStateWithLifecycle()
    val attachedAudioLabel by studioViewModel.attachedAudioLabel.collectAsStateWithLifecycle()
    val importedVideoUri by studioViewModel.importedVideoUri.collectAsStateWithLifecycle()
    val importedDurMs by studioViewModel.importedVideoDurationMs.collectAsStateWithLifecycle()
    val trimStartMs by studioViewModel.trimStartMs.collectAsStateWithLifecycle()
    val trimEndMs by studioViewModel.trimEndMs.collectAsStateWithLifecycle()
    val videoSpeed by studioViewModel.videoSpeed.collectAsStateWithLifecycle()
    val muteImported by studioViewModel.muteImportedVideo.collectAsStateWithLifecycle()
    val renderedVideoFile by studioViewModel.renderedVideoFile.collectAsStateWithLifecycle()
    val videoOp by studioViewModel.videoOpState.collectAsStateWithLifecycle()

    val voScript by studioViewModel.voiceoverScript.collectAsStateWithLifecycle()
    val voStyle by studioViewModel.voiceStyle.collectAsStateWithLifecycle()
    val audioSrcFile by studioViewModel.audioSourceFile.collectAsStateWithLifecycle()
    val audioDurMs by studioViewModel.audioDurationMs.collectAsStateWithLifecycle()
    val waveform by studioViewModel.waveformBars.collectAsStateWithLifecycle()
    val audioParams by studioViewModel.audioEditParams.collectAsStateWithLifecycle()
    val isRecording by studioViewModel.isRecording.collectAsStateWithLifecycle()
    val recElapsed by studioViewModel.recordingElapsedMs.collectAsStateWithLifecycle()
    val recLevels by studioViewModel.recordingLevels.collectAsStateWithLifecycle()
    val isPlaying by studioViewModel.isPlayingAudio.collectAsStateWithLifecycle()
    val playFrac by studioViewModel.audioPlayFraction.collectAsStateWithLifecycle()
    val audioOp by studioViewModel.audioOpState.collectAsStateWithLifecycle()

    val decodeTemplate: (String) -> android.graphics.Bitmap? = { key ->
        BitmapFactory.decodeResource(context.resources, templateDrawableFor(key))
    }

    LaunchedEffect(activeCampaign?.id) {
        studioViewModel.seedDefaultScenesFromCampaign(activeCampaign, decodeTemplate)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("MULTIMODAL WORKSPACE", style = MaterialTheme.typography.labelSmall, color = CoronaAmber)
                Text("Media Studio", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
            }
        }

        item {
            PlatformPresetBar(selectedPreset = preset, onSelectPreset = studioViewModel::setPreset)
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                StudioTab.entries.forEachIndexed { idx, tab ->
                    SegmentedButton(
                        selected = activeTab == tab,
                        onClick = { studioViewModel.setTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(idx, StudioTab.entries.size),
                        modifier = Modifier.testTag("studio_tab_${tab.name.lowercase()}"),
                    ) {
                        Text(tab.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item {
            when (activeTab) {
                StudioTab.IMAGE -> ImageEditorPane(
                    campaign = activeCampaign,
                    preset = preset,
                    showSafeZones = showSafeZones,
                    prompt = imgPrompt,
                    sourceBitmap = srcBitmap,
                    spec = imgSpec,
                    opState = imgOp,
                    mediaStorage = mediaStorage,
                    onToggleSafeZones = studioViewModel::toggleSafeZones,
                    onPromptChange = studioViewModel::setImagePrompt,
                    onGenerateAi = studioViewModel::generateAiImage,
                    onEditAi = studioViewModel::editAiImage,
                    onImportUri = studioViewModel::importImageFromUri,
                    onUseCampaignCover = studioViewModel::setSourceBitmap,
                    onFilterChange = studioViewModel::setImageFilter,
                    onSpecChange = studioViewModel::updateImageSpec,
                    onSave = { dl ->
                        studioViewModel.saveAndMaybeDownloadImage(activeCampaign, dl) { res ->
                            onShowMessage(res.getOrElse { it.localizedMessage ?: "Failed to save image." })
                        }
                    },
                )

                StudioTab.VIDEO -> VideoReelEditorPane(
                    campaign = activeCampaign,
                    preset = preset,
                    isImportMode = isImportVideo,
                    scenes = scenes,
                    showOutro = showOutro,
                    attachedAudioLabel = attachedAudioLabel,
                    importedVideoUri = importedVideoUri,
                    importedDurationMs = importedDurMs,
                    trimStartMs = trimStartMs,
                    trimEndMs = trimEndMs,
                    videoSpeed = videoSpeed,
                    muteImported = muteImported,
                    renderedFile = renderedVideoFile,
                    opState = videoOp,
                    onModeChange = studioViewModel::setImportVideoMode,
                    onToggleOutro = studioViewModel::setReelShowOutro,
                    onAddScene = { t, c -> studioViewModel.addScene(t, c, srcBitmap ?: decodeTemplate(activeCampaign?.coverDrawableKey.orEmpty())) },
                    onUpdateScene = studioViewModel::updateScene,
                    onRemoveScene = studioViewModel::removeScene,
                    onMoveScene = studioViewModel::moveScene,
                    onGoToAudio = { studioViewModel.setTab(StudioTab.AUDIO) },
                    onClearAudio = { studioViewModel.attachAudioToReel(null, "") },
                    onImportVideo = studioViewModel::setImportedVideo,
                    onTrimRangeChange = studioViewModel::setTrimRange,
                    onSpeedChange = studioViewModel::setVideoSpeed,
                    onMuteChange = studioViewModel::setMuteImportedVideo,
                    onRenderReel = { dl ->
                        studioViewModel.compileReel(activeCampaign, dl, decodeTemplate) { res ->
                            onShowMessage(res.getOrElse { it.localizedMessage ?: "Reel render failed." })
                        }
                    },
                    onExportTrimmed = { dl ->
                        studioViewModel.exportTrimmedVideo(activeCampaign, dl) { res ->
                            onShowMessage(res.getOrElse { it.localizedMessage ?: "Video export failed." })
                        }
                    },
                )

                StudioTab.AUDIO -> AudioEditorPane(
                    script = voScript,
                    voiceStyle = voStyle,
                    hasAudio = audioSrcFile != null,
                    audioDurationMs = audioDurMs,
                    waveformBars = waveform,
                    editParams = audioParams,
                    isRecording = isRecording,
                    recordingElapsedMs = recElapsed,
                    recordingLevels = recLevels,
                    isPlaying = isPlaying,
                    playFraction = playFrac,
                    opState = audioOp,
                    onScriptChange = studioViewModel::setVoiceoverScript,
                    onVoiceStyleChange = studioViewModel::setVoiceStyle,
                    onGenerateTts = studioViewModel::generateTtsVoiceover,
                    onStartRecord = studioViewModel::startRecording,
                    onStopRecord = studioViewModel::stopRecording,
                    onImportAudioUri = studioViewModel::importAudioUri,
                    onTogglePlay = studioViewModel::toggleAudioPlayback,
                    onEditParamsChange = studioViewModel::updateAudioEditParams,
                    onSave = { dl, attach ->
                        studioViewModel.saveAndMaybeDownloadAudio(activeCampaign, dl, attach) { res ->
                            onShowMessage(res.getOrElse { it.localizedMessage ?: "Audio save failed." })
                            if (res.isSuccess && attach) {
                                studioViewModel.setTab(StudioTab.VIDEO)
                            }
                        }
                    },
                )
            }
        }

        item { Spacer(Modifier.height(88.dp)) }
    }
}

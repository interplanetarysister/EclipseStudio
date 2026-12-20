package com.example.vm

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.EclipseAiService
import com.example.data.firebase.EclipseRepository
import com.example.data.media.AstralFilter
import com.example.data.media.AudioEditParams
import com.example.data.media.AudioEngine
import com.example.data.media.ImageEditSpec
import com.example.data.media.KenBurnsMotion
import com.example.data.media.MediaStorageManager
import com.example.data.media.ReelScene
import com.example.data.media.ReelVideoEngine
import com.example.data.model.AssetStatus
import com.example.data.model.AssetType
import com.example.data.model.AsyncOpState
import com.example.data.model.Campaign
import com.example.data.model.LibraryAsset
import com.example.data.model.PlatformPreset
import com.example.data.model.StudioHandoff
import com.example.data.model.StudioTab
import com.example.data.model.findPresetById
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class StudioViewModel(
    private val repository: EclipseRepository,
    private val aiService: EclipseAiService,
    private val mediaStorage: MediaStorageManager,
    private val videoEngine: ReelVideoEngine,
    private val audioEngine: AudioEngine,
) : ViewModel() {

    private val _activeTab = MutableStateFlow(StudioTab.IMAGE)
    val activeTab: StateFlow<StudioTab> = _activeTab.asStateFlow()

    private val _selectedPreset = MutableStateFlow<PlatformPreset?>(null)
    val selectedPreset: StateFlow<PlatformPreset?> = _selectedPreset.asStateFlow()

    private val _showSafeZones = MutableStateFlow(true)
    val showSafeZones: StateFlow<Boolean> = _showSafeZones.asStateFlow()

    // --- IMAGE EDITOR STATE ---
    private val _imagePrompt = MutableStateFlow("")
    val imagePrompt: StateFlow<String> = _imagePrompt.asStateFlow()

    private val _sourceBitmap = MutableStateFlow<Bitmap?>(null)
    val sourceBitmap: StateFlow<Bitmap?> = _sourceBitmap.asStateFlow()

    private val _imageSpec = MutableStateFlow(ImageEditSpec())
    val imageSpec: StateFlow<ImageEditSpec> = _imageSpec.asStateFlow()

    private val _imageOpState = MutableStateFlow<AsyncOpState<String>>(AsyncOpState.Idle)
    val imageOpState: StateFlow<AsyncOpState<String>> = _imageOpState.asStateFlow()

    // --- VIDEO & REEL EDITOR STATE ---
    private val _isImportVideoMode = MutableStateFlow(false)
    val isImportVideoMode: StateFlow<Boolean> = _isImportVideoMode.asStateFlow()

    private val _reelScenes = MutableStateFlow<List<ReelScene>>(emptyList())
    val reelScenes: StateFlow<List<ReelScene>> = _reelScenes.asStateFlow()

    private val _reelShowOutro = MutableStateFlow(true)
    val reelShowOutro: StateFlow<Boolean> = _reelShowOutro.asStateFlow()

    private val _attachedAudioFile = MutableStateFlow<File?>(null)
    val attachedAudioFile: StateFlow<File?> = _attachedAudioFile.asStateFlow()

    private val _attachedAudioLabel = MutableStateFlow("")
    val attachedAudioLabel: StateFlow<String> = _attachedAudioLabel.asStateFlow()

    private val _importedVideoUri = MutableStateFlow<Uri?>(null)
    val importedVideoUri: StateFlow<Uri?> = _importedVideoUri.asStateFlow()

    private val _importedVideoDurationMs = MutableStateFlow(0L)
    val importedVideoDurationMs: StateFlow<Long> = _importedVideoDurationMs.asStateFlow()

    private val _trimStartMs = MutableStateFlow(0L)
    val trimStartMs: StateFlow<Long> = _trimStartMs.asStateFlow()

    private val _trimEndMs = MutableStateFlow(15_000L)
    val trimEndMs: StateFlow<Long> = _trimEndMs.asStateFlow()

    private val _videoSpeed = MutableStateFlow(1f)
    val videoSpeed: StateFlow<Float> = _videoSpeed.asStateFlow()

    private val _muteImportedVideo = MutableStateFlow(false)
    val muteImportedVideo: StateFlow<Boolean> = _muteImportedVideo.asStateFlow()

    private val _renderedVideoFile = MutableStateFlow<File?>(null)
    val renderedVideoFile: StateFlow<File?> = _renderedVideoFile.asStateFlow()

    private val _videoOpState = MutableStateFlow<AsyncOpState<String>>(AsyncOpState.Idle)
    val videoOpState: StateFlow<AsyncOpState<String>> = _videoOpState.asStateFlow()

    // --- AUDIO EDITOR STATE ---
    private val _voiceoverScript = MutableStateFlow("")
    val voiceoverScript: StateFlow<String> = _voiceoverScript.asStateFlow()

    private val _voiceStyle = MutableStateFlow("warm, inspiring, heartfelt")
    val voiceStyle: StateFlow<String> = _voiceStyle.asStateFlow()

    private val _audioSourceFile = MutableStateFlow<File?>(null)
    val audioSourceFile: StateFlow<File?> = _audioSourceFile.asStateFlow()

    private val _audioDurationMs = MutableStateFlow(0)
    val audioDurationMs: StateFlow<Int> = _audioDurationMs.asStateFlow()

    private val _waveformBars = MutableStateFlow<List<Float>>(List(64) { 0.14f })
    val waveformBars: StateFlow<List<Float>> = _waveformBars.asStateFlow()

    private val _audioEditParams = MutableStateFlow(AudioEditParams())
    val audioEditParams: StateFlow<AudioEditParams> = _audioEditParams.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingElapsedMs = MutableStateFlow(0L)
    val recordingElapsedMs: StateFlow<Long> = _recordingElapsedMs.asStateFlow()

    private val _recordingLevels = MutableStateFlow<List<Float>>(List(32) { 0.08f })
    val recordingLevels: StateFlow<List<Float>> = _recordingLevels.asStateFlow()

    private val _isPlayingAudio = MutableStateFlow(false)
    val isPlayingAudio: StateFlow<Boolean> = _isPlayingAudio.asStateFlow()

    private val _audioPlayFraction = MutableStateFlow(0f)
    val audioPlayFraction: StateFlow<Float> = _audioPlayFraction.asStateFlow()

    private val _audioOpState = MutableStateFlow<AsyncOpState<String>>(AsyncOpState.Idle)
    val audioOpState: StateFlow<AsyncOpState<String>> = _audioOpState.asStateFlow()

    private var recordJob: Job? = null
    private var playPollJob: Job? = null
    private var lastHandoffToken: Long = -1L

    fun setTab(tab: StudioTab) { _activeTab.value = tab }
    fun setPreset(preset: PlatformPreset?) { _selectedPreset.value = preset }
    fun toggleSafeZones() { _showSafeZones.value = !_showSafeZones.value }
    fun setImagePrompt(text: String) { _imagePrompt.value = text }
    fun setSourceBitmap(bmp: Bitmap?) { _sourceBitmap.value = bmp }
    fun updateImageSpec(transform: (ImageEditSpec) -> ImageEditSpec) { _imageSpec.update(transform) }
    fun setImageFilter(filter: AstralFilter) { _imageSpec.update { it.copy(filter = filter) } }
    fun setImportVideoMode(importMode: Boolean) { _isImportVideoMode.value = importMode }
    fun setReelShowOutro(show: Boolean) { _reelShowOutro.value = show }
    fun setImportedVideo(uri: Uri?, durationMs: Long = 0L) {
        _importedVideoUri.value = uri
        _importedVideoDurationMs.value = durationMs
        _trimStartMs.value = 0L
        _trimEndMs.value = if (durationMs > 0L) durationMs else 15_000L
    }
    fun setTrimRange(startMs: Long, endMs: Long) {
        _trimStartMs.value = startMs.coerceAtLeast(0L)
        _trimEndMs.value = endMs.coerceAtLeast(startMs + 500L)
    }
    fun setVideoSpeed(speed: Float) { _videoSpeed.value = speed }
    fun setMuteImportedVideo(mute: Boolean) { _muteImportedVideo.value = mute }
    fun setVoiceoverScript(text: String) { _voiceoverScript.value = text }
    fun setVoiceStyle(style: String) { _voiceStyle.value = style }
    fun updateAudioEditParams(transform: (AudioEditParams) -> AudioEditParams) { _audioEditParams.update(transform) }
    fun attachAudioToReel(file: File?, label: String) {
        _attachedAudioFile.value = file
        _attachedAudioLabel.value = label
    }
    fun clearMessages() {
        _imageOpState.value = AsyncOpState.Idle
        _videoOpState.value = AsyncOpState.Idle
        _audioOpState.value = AsyncOpState.Idle
    }

    fun applyHandoff(handoff: StudioHandoff, campaign: Campaign?) {
        if (handoff.token == lastHandoffToken) return
        lastHandoffToken = handoff.token
        _activeTab.value = handoff.targetTab
        findPresetById(handoff.presetId)?.let { _selectedPreset.value = it }
        if (handoff.promptText.isNotBlank()) _imagePrompt.value = handoff.promptText
        if (handoff.overlayHook.isNotBlank() || handoff.overlayCta.isNotBlank()) {
            _imageSpec.update {
                it.copy(
                    headlineText = handoff.overlayHook.ifBlank { it.headlineText },
                    ctaText = handoff.overlayCta.ifBlank { it.ctaText },
                    progressPercent = campaign?.progressPercent ?: it.progressPercent,
                    raisedLabel = campaign?.let { c -> "$${c.raisedAmount.toInt()}" } ?: it.raisedLabel,
                )
            }
        }
        if (handoff.voiceoverScript.isNotBlank()) _voiceoverScript.value = handoff.voiceoverScript
        if (handoff.scriptBeats.isNotEmpty()) {
            _reelScenes.value = handoff.scriptBeats.take(6).mapIndexed { idx, beat ->
                ReelScene(
                    id = "scene_${idx}_${UUID.randomUUID().toString().take(6)}",
                    title = "Scene ${idx + 1}",
                    caption = beat,
                    durationSec = 3.2f,
                    motion = KenBurnsMotion.entries[idx % KenBurnsMotion.entries.size],
                    bitmap = if (idx == 0) _sourceBitmap.value else null,
                    fallbackDrawableKey = campaign?.coverDrawableKey.orEmpty().ifBlank { "img_eclipse_hero" },
                )
            }
        }
        handoff.attachAudioFileName?.takeIf { it.isNotBlank() }?.let { fileName ->
            val f = mediaStorage.fileFor(fileName)
            if (f.exists()) {
                _attachedAudioFile.value = f
                _attachedAudioLabel.value = fileName
            }
        }
        handoff.attachImageFileName?.takeIf { it.isNotBlank() }?.let { fileName ->
            mediaStorage.loadBitmap(fileName)?.let { _sourceBitmap.value = it }
        }
    }

    fun seedDefaultScenesFromCampaign(campaign: Campaign?, defaultBitmapProvider: (String) -> Bitmap?) {
        if (_reelScenes.value.isNotEmpty()) return
        val key = campaign?.coverDrawableKey.orEmpty().ifBlank { "img_eclipse_hero" }
        val bmp = _sourceBitmap.value ?: defaultBitmapProvider(key)
        val lines = if (campaign != null && campaign.talkingPoints.isNotEmpty()) {
            listOf(campaign.title) + campaign.talkingPoints.take(2)
        } else {
            listOf(
                campaign?.title ?: "Light the way for our cause",
                "Every gift brings us closer to totality",
                "Share this reel and help us reach 100%",
            )
        }
        _reelScenes.value = lines.mapIndexed { idx, text ->
            ReelScene(
                id = "seed_$idx",
                title = "Scene ${idx + 1}",
                caption = text,
                durationSec = 3.0f,
                motion = KenBurnsMotion.entries[idx % KenBurnsMotion.entries.size],
                bitmap = bmp,
                fallbackDrawableKey = key,
            )
        }
    }

    fun addScene(title: String, caption: String, bitmap: Bitmap?) {
        _reelScenes.update { current ->
            current + ReelScene(
                id = "sc_${UUID.randomUUID().toString().take(8)}",
                title = title.ifBlank { "Scene ${current.size + 1}" },
                caption = caption,
                durationSec = 3.5f,
                motion = KenBurnsMotion.entries[current.size % KenBurnsMotion.entries.size],
                bitmap = bitmap ?: _sourceBitmap.value,
            )
        }
    }

    fun updateScene(id: String, transform: (ReelScene) -> ReelScene) {
        _reelScenes.update { list -> list.map { if (it.id == id) transform(it) else it } }
    }

    fun removeScene(id: String) {
        _reelScenes.update { list -> list.filterNot { it.id == id } }
    }

    fun moveScene(index: Int, delta: Int) {
        _reelScenes.update { list ->
            val target = index + delta
            if (index !in list.indices || target !in list.indices) return@update list
            list.toMutableList().apply {
                val item = removeAt(index)
                add(target, item)
            }
        }
    }

    // --- IMAGE OPERATIONS ---
    fun generateAiImage() {
        val prompt = _imagePrompt.value.trim()
        if (prompt.isBlank()) {
            _imageOpState.value = AsyncOpState.Error("Enter a visual prompt before generating.")
            return
        }
        viewModelScope.launch {
            _imageOpState.value = AsyncOpState.Loading("Synthesizing image with Gemini (30–60s)…")
            try {
                val bmp = aiService.generateImage(prompt, _selectedPreset.value)
                _sourceBitmap.value = bmp
                _imageOpState.value = AsyncOpState.Success("Generated fresh artwork. Edit or save it below.")
            } catch (e: TimeoutCancellationException) {
                _imageOpState.value = AsyncOpState.Error("Image generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _imageOpState.value = AsyncOpState.Error(e.localizedMessage ?: "Image generation failed.")
            }
        }
    }

    fun editAiImage() {
        val current = _sourceBitmap.value
        val instruction = _imagePrompt.value.trim()
        if (current == null) {
            _imageOpState.value = AsyncOpState.Error("Import or generate an image before applying an AI edit.")
            return
        }
        if (instruction.isBlank()) {
            _imageOpState.value = AsyncOpState.Error("Describe how you want to edit the image.")
            return
        }
        viewModelScope.launch {
            _imageOpState.value = AsyncOpState.Loading("Applying AI edit (30–60s)…")
            try {
                val edited = aiService.editImage(current, instruction, _selectedPreset.value)
                _sourceBitmap.value = edited
                _imageOpState.value = AsyncOpState.Success("AI edit applied.")
            } catch (e: TimeoutCancellationException) {
                _imageOpState.value = AsyncOpState.Error("Image edit timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _imageOpState.value = AsyncOpState.Error(e.localizedMessage ?: "AI image edit failed.")
            }
        }
    }

    fun importImageFromUri(uri: Uri) {
        viewModelScope.launch {
            val bmp = mediaStorage.loadBitmapFromUri(uri)
            if (bmp != null) {
                _sourceBitmap.value = bmp
                _imageOpState.value = AsyncOpState.Success("Photo loaded into Image Studio.")
            } else {
                _imageOpState.value = AsyncOpState.Error("Could not decode the selected photo.")
            }
        }
    }

    fun saveAndMaybeDownloadImage(
        campaign: Campaign?,
        alsoDownload: Boolean,
        onComplete: (Result<String>) -> Unit,
    ) {
        val bmp = _sourceBitmap.value
        if (bmp == null) {
            onComplete(Result.failure(IllegalStateException("Add or generate an image first.")))
            return
        }
        viewModelScope.launch {
            _imageOpState.value = AsyncOpState.Loading(if (alsoDownload) "Rendering & downloading PNG…" else "Saving image to Library…")
            try {
                val preset = _selectedPreset.value
                val targetW = preset?.exportWidth ?: 1080
                val targetH = preset?.exportHeight ?: 1080
                val flattened = mediaStorage.renderFlattenedImage(bmp, _imageSpec.value, targetW, targetH)
                val file = mediaStorage.saveBitmap(flattened, "eclipse_img")
                if (alsoDownload) {
                    val dl = mediaStorage.exportToMediaStore(file.name, file.name, "image/png")
                    if (dl.isFailure) throw dl.exceptionOrNull()!!
                }
                val asset = LibraryAsset(
                    campaignId = campaign?.id.orEmpty(),
                    assetType = AssetType.IMAGE.name,
                    platformPresetId = preset?.id.orEmpty(),
                    title = _imageSpec.value.headlineText.ifBlank { "${campaign?.title ?: "Campaign"} Graphic" }.take(120),
                    hook = _imageSpec.value.headlineText,
                    caption = campaign?.story?.take(280).orEmpty(),
                    cta = _imageSpec.value.ctaText,
                    localFileName = file.name,
                    mimeType = "image/png",
                    aspectRatioLabel = preset?.aspectRatioLabel ?: "1:1",
                    width = targetW,
                    height = targetH,
                    status = AssetStatus.READY.name,
                )
                val saved = repository.createAsset(asset)
                if (saved.isSuccess) {
                    val msg = if (alsoDownload) "Saved to Library & Pictures/EclipseStudio." else "Saved to Library."
                    _imageOpState.value = AsyncOpState.Success(msg)
                    onComplete(Result.success(msg))
                } else {
                    val ex = saved.exceptionOrNull()!!
                    _imageOpState.value = AsyncOpState.Error(ex.localizedMessage ?: "Save failed.")
                    onComplete(Result.failure(ex))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _imageOpState.value = AsyncOpState.Error(e.localizedMessage ?: "Render failed.")
                onComplete(Result.failure(e))
            }
        }
    }

    // --- VIDEO & REEL OPERATIONS ---
    fun compileReel(
        campaign: Campaign?,
        alsoDownload: Boolean,
        fallbackBitmapProvider: (String) -> Bitmap?,
        onComplete: (Result<String>) -> Unit,
    ) {
        val currentScenes = _reelScenes.value
        if (currentScenes.isEmpty()) {
            onComplete(Result.failure(IllegalStateException("Add at least one scene first.")))
            return
        }
        viewModelScope.launch {
            _videoOpState.value = AsyncOpState.Loading("Rendering MP4 reel…", 0.05f)
            try {
                val preset = _selectedPreset.value
                val outW = if (preset?.isVertical == false) 960 else 720
                val outH = when (preset?.aspectRatioLabel) {
                    "16:9", "1.91:1" -> 544
                    "1:1" -> 720
                    "4:5" -> 896
                    else -> 1280
                }
                val hydrated = currentScenes.map { s ->
                    if (s.bitmap != null) s else s.copy(bitmap = fallbackBitmapProvider(s.fallbackDrawableKey))
                }
                val outFile = mediaStorage.newFile("eclipse_reel", "mp4")
                val res = videoEngine.compileReelToMp4(
                    scenes = hydrated,
                    outFile = outFile,
                    videoWidth = outW,
                    videoHeight = outH,
                    showOutroProgress = _reelShowOutro.value,
                    campaignTitle = campaign?.title ?: "Eclipse Campaign",
                    progressPercent = campaign?.progressPercent ?: 0,
                    ctaText = campaign?.donationUrl?.ifBlank { "Donate via link in bio" } ?: "Support our fundraiser",
                    audioFile = _attachedAudioFile.value,
                    onProgress = { p -> _videoOpState.value = AsyncOpState.Loading("Rendering MP4 reel…", p) },
                )
                val durationMs = res.getOrThrow()
                _renderedVideoFile.value = outFile
                if (alsoDownload) {
                    mediaStorage.exportToMediaStore(outFile.name, outFile.name, "video/mp4").getOrThrow()
                }
                val asset = LibraryAsset(
                    campaignId = campaign?.id.orEmpty(),
                    assetType = AssetType.VIDEO.name,
                    platformPresetId = preset?.id.orEmpty(),
                    title = "${campaign?.title?.take(36) ?: "Fundraiser"} Reel",
                    hook = currentScenes.firstOrNull()?.caption.orEmpty().take(360),
                    caption = currentScenes.joinToString("\n") { it.caption }.take(4000),
                    cta = campaign?.donationUrl.orEmpty().take(200),
                    scriptBeats = currentScenes.map { it.caption }.take(20),
                    localFileName = outFile.name,
                    mimeType = "video/mp4",
                    aspectRatioLabel = preset?.aspectRatioLabel ?: "9:16",
                    width = outW,
                    height = outH,
                    durationMs = durationMs,
                    status = AssetStatus.READY.name,
                )
                repository.createAsset(asset).getOrThrow()
                val msg = if (alsoDownload) "Reel exported to Library & Movies/EclipseStudio." else "Reel saved to Library."
                _videoOpState.value = AsyncOpState.Success(msg)
                onComplete(Result.success(msg))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _videoOpState.value = AsyncOpState.Error(e.localizedMessage ?: "Reel export failed.")
                onComplete(Result.failure(e))
            }
        }
    }

    fun exportTrimmedVideo(
        campaign: Campaign?,
        alsoDownload: Boolean,
        onComplete: (Result<String>) -> Unit,
    ) {
        val uri = _importedVideoUri.value
        if (uri == null) {
            onComplete(Result.failure(IllegalStateException("Select a video clip first.")))
            return
        }
        viewModelScope.launch {
            _videoOpState.value = AsyncOpState.Loading("Trimming & exporting video with Media3…")
            try {
                val preset = _selectedPreset.value
                val outFile = mediaStorage.newFile("eclipse_clip", "mp4")
                val targetHeight = preset?.exportHeight?.coerceAtMost(1280)
                val durationMs = videoEngine.trimAndExportVideo(
                    inputUri = uri,
                    outputFile = outFile,
                    startMs = _trimStartMs.value,
                    endMs = _trimEndMs.value,
                    speed = _videoSpeed.value,
                    muteAudio = _muteImportedVideo.value,
                    targetHeight = targetHeight,
                ).getOrThrow()
                _renderedVideoFile.value = outFile
                if (alsoDownload) {
                    mediaStorage.exportToMediaStore(outFile.name, outFile.name, "video/mp4").getOrThrow()
                }
                val asset = LibraryAsset(
                    campaignId = campaign?.id.orEmpty(),
                    assetType = AssetType.VIDEO.name,
                    platformPresetId = preset?.id.orEmpty(),
                    title = "${campaign?.title?.take(36) ?: "Campaign"} Edited Clip",
                    localFileName = outFile.name,
                    mimeType = "video/mp4",
                    aspectRatioLabel = preset?.aspectRatioLabel ?: "Original",
                    width = preset?.exportWidth ?: 0,
                    height = targetHeight ?: 0,
                    durationMs = durationMs,
                    status = AssetStatus.READY.name,
                )
                repository.createAsset(asset).getOrThrow()
                val msg = if (alsoDownload) "Clip saved to Library & Movies/EclipseStudio." else "Clip saved to Library."
                _videoOpState.value = AsyncOpState.Success(msg)
                onComplete(Result.success(msg))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _videoOpState.value = AsyncOpState.Error(e.localizedMessage ?: "Video export failed.")
                onComplete(Result.failure(e))
            }
        }
    }

    // --- AUDIO OPERATIONS ---
    fun generateTtsVoiceover() {
        val script = _voiceoverScript.value.trim()
        if (script.isBlank()) {
            _audioOpState.value = AsyncOpState.Error("Enter a narration script first.")
            return
        }
        viewModelScope.launch {
            _audioOpState.value = AsyncOpState.Loading("Generating voiceover with Gemini TTS…")
            try {
                val res = aiService.generateVoiceover(script, _voiceStyle.value)
                val outFile = mediaStorage.saveBytes(res.wavBytes, "eclipse_tts", "wav")
                _audioSourceFile.value = outFile
                _audioDurationMs.value = res.durationMs
                _audioEditParams.value = AudioEditParams()
                _waveformBars.value = audioEngine.extractWaveform(outFile)
                _audioOpState.value = AsyncOpState.Success("Voiceover ready! Trim, preview, or attach to a reel.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _audioOpState.value = AsyncOpState.Error(e.localizedMessage ?: "TTS generation failed.")
            }
        }
    }

    fun startRecording() {
        if (_isRecording.value) return
        audioEngine.stopPlayback()
        _isPlayingAudio.value = false
        val outFile = mediaStorage.newFile("eclipse_rec", "wav")
        _isRecording.value = true
        _recordingElapsedMs.value = 0L
        _recordingLevels.value = List(32) { 0.08f }
        _audioOpState.value = AsyncOpState.Idle
        recordJob = viewModelScope.launch {
            val res = audioEngine.recordToWav(outFile) { level, elapsed ->
                _recordingElapsedMs.value = elapsed
                _recordingLevels.update { (it.drop(1) + level) }
            }
            _isRecording.value = false
            res.onSuccess { durMs ->
                _audioSourceFile.value = outFile
                _audioDurationMs.value = durMs
                _audioEditParams.value = AudioEditParams()
                _waveformBars.value = audioEngine.extractWaveform(outFile)
                _audioOpState.value = AsyncOpState.Success("Recording captured (${durMs / 1000}s).")
            }.onFailure { e ->
                _audioOpState.value = AsyncOpState.Error(e.localizedMessage ?: "Recording failed.")
            }
        }
    }

    fun stopRecording() {
        audioEngine.stopRecording()
    }

    fun importAudioUri(uri: Uri) {
        viewModelScope.launch {
            _audioOpState.value = AsyncOpState.Loading("Importing audio file…")
            try {
                val file = mediaStorage.copyUriToPrivateFile(uri, "eclipse_import", "m4a")
                _audioSourceFile.value = file
                _waveformBars.value = audioEngine.extractWaveform(file)
                _audioEditParams.value = AudioEditParams()
                // Read rough duration via MediaPlayer safely
                val mp = android.media.MediaPlayer()
                try {
                    mp.setDataSource(file.absolutePath)
                    mp.prepare()
                    _audioDurationMs.value = mp.duration.coerceAtLeast(1000)
                } finally {
                    mp.release()
                }
                _audioOpState.value = AsyncOpState.Success("Audio imported. Adjust trim, fade, or gain below.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _audioOpState.value = AsyncOpState.Error(e.localizedMessage ?: "Could not import audio.")
            }
        }
    }

    fun toggleAudioPlayback() {
        val file = _audioSourceFile.value ?: return
        if (_isPlayingAudio.value) {
            audioEngine.stopPlayback()
            playPollJob?.cancel()
            _isPlayingAudio.value = false
            return
        }
        val params = _audioEditParams.value
        val startMs = (_audioDurationMs.value * params.trimStartFraction).toInt()
        audioEngine.play(
            file = file,
            startMs = startMs,
            volume = params.gain.coerceIn(0f, 1f),
            onCompleted = {
                _isPlayingAudio.value = false
                _audioPlayFraction.value = 0f
            },
        )
        _isPlayingAudio.value = true
        playPollJob?.cancel()
        playPollJob = viewModelScope.launch {
            while (isActive && audioEngine.isPlaying()) {
                val pos = audioEngine.currentPositionMs()
                val dur = _audioDurationMs.value.coerceAtLeast(1)
                _audioPlayFraction.value = (pos.toFloat() / dur).coerceIn(0f, 1f)
                if (_audioPlayFraction.value >= params.trimEndFraction) {
                    audioEngine.stopPlayback()
                    break
                }
                delay(60L)
            }
            _isPlayingAudio.value = false
        }
    }

    fun saveAndMaybeDownloadAudio(
        campaign: Campaign?,
        alsoDownload: Boolean,
        attachToReel: Boolean,
        onComplete: (Result<String>) -> Unit,
    ) {
        val src = _audioSourceFile.value
        if (src == null || !src.exists()) {
            onComplete(Result.failure(IllegalStateException("Record, import, or generate audio first.")))
            return
        }
        viewModelScope.launch {
            _audioOpState.value = AsyncOpState.Loading("Applying trim/fade & saving audio…")
            try {
                val outFile = mediaStorage.newFile("eclipse_audio", "wav")
                val durMs = audioEngine.renderEditedWav(src, outFile, _audioEditParams.value).getOrThrow()
                if (attachToReel) {
                    _attachedAudioFile.value = outFile
                    _attachedAudioLabel.value = outFile.name
                }
                if (alsoDownload) {
                    mediaStorage.exportToMediaStore(outFile.name, outFile.name, "audio/wav").getOrThrow()
                }
                val asset = LibraryAsset(
                    campaignId = campaign?.id.orEmpty(),
                    assetType = AssetType.AUDIO.name,
                    platformPresetId = _selectedPreset.value?.id.orEmpty(),
                    title = "${campaign?.title?.take(36) ?: "Campaign"} Voiceover",
                    caption = _voiceoverScript.value.take(4000),
                    localFileName = outFile.name,
                    mimeType = "audio/wav",
                    durationMs = durMs,
                    status = AssetStatus.READY.name,
                )
                repository.createAsset(asset).getOrThrow()
                val msg = buildString {
                    append("Audio saved to Library")
                    if (attachToReel) append(" & attached to Reel")
                    if (alsoDownload) append(" & Music/EclipseStudio")
                    append(".")
                }
                _audioOpState.value = AsyncOpState.Success(msg)
                onComplete(Result.success(msg))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _audioOpState.value = AsyncOpState.Error(e.localizedMessage ?: "Audio save failed.")
                onComplete(Result.failure(e))
            }
        }
    }

    override fun onCleared() {
        recordJob?.cancel()
        playPollJob?.cancel()
        audioEngine.release()
        super.onCleared()
    }
}

package com.example.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.EclipseAiService
import com.example.data.firebase.EclipseRepository
import com.example.data.model.AssetStatus
import com.example.data.model.AssetType
import com.example.data.model.AsyncOpState
import com.example.data.model.Campaign
import com.example.data.model.GeneratedPostPack
import com.example.data.model.LibraryAsset
import com.example.data.model.PlatformPreset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CreatePostViewModel(
    private val repository: EclipseRepository,
    private val aiService: EclipseAiService,
) : ViewModel() {

    private val _selectedPreset = MutableStateFlow<PlatformPreset?>(null)
    val selectedPreset: StateFlow<PlatformPreset?> = _selectedPreset.asStateFlow()

    private val _angle = MutableStateFlow("Launch")
    val angle: StateFlow<String> = _angle.asStateFlow()

    private val _tone = MutableStateFlow("Heartfelt")
    val tone: StateFlow<String> = _tone.asStateFlow()

    private val _extraNotes = MutableStateFlow("")
    val extraNotes: StateFlow<String> = _extraNotes.asStateFlow()

    private val _genState = MutableStateFlow<AsyncOpState<GeneratedPostPack>>(AsyncOpState.Idle)
    val genState: StateFlow<AsyncOpState<GeneratedPostPack>> = _genState.asStateFlow()

    private val _editableHook = MutableStateFlow("")
    val editableHook: StateFlow<String> = _editableHook.asStateFlow()

    private val _editableCaption = MutableStateFlow("")
    val editableCaption: StateFlow<String> = _editableCaption.asStateFlow()

    private val _editableCta = MutableStateFlow("")
    val editableCta: StateFlow<String> = _editableCta.asStateFlow()

    private val _editableHashtags = MutableStateFlow("")
    val editableHashtags: StateFlow<String> = _editableHashtags.asStateFlow()

    fun setPreset(preset: PlatformPreset?) { _selectedPreset.value = preset }
    fun setAngle(value: String) { _angle.value = value }
    fun setTone(value: String) { _tone.value = value }
    fun setExtraNotes(value: String) { _extraNotes.value = value }
    fun setEditableHook(value: String) { _editableHook.value = value }
    fun setEditableCaption(value: String) { _editableCaption.value = value }
    fun setEditableCta(value: String) { _editableCta.value = value }
    fun setEditableHashtags(value: String) { _editableHashtags.value = value }

    fun generate(campaign: Campaign) {
        viewModelScope.launch {
            _genState.value = AsyncOpState.Loading("Drafting campaign post pack…")
            try {
                val pack = aiService.generatePostPack(
                    campaign = campaign,
                    preset = _selectedPreset.value,
                    angle = _angle.value,
                    tone = _tone.value,
                    extraNotes = _extraNotes.value,
                    onPartialCharCount = { chars ->
                        _genState.value = AsyncOpState.Streaming("Streaming from Gemini… ($chars chars)")
                    },
                )
                _editableHook.value = pack.hook
                _editableCaption.value = pack.caption
                _editableCta.value = pack.cta
                _editableHashtags.value = pack.hashtags.joinToString(" ")
                _genState.value = AsyncOpState.Success(pack)
            } catch (e: TimeoutCancellationException) {
                _genState.value = AsyncOpState.Error("Generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _genState.value = AsyncOpState.Error(e.localizedMessage ?: "Failed to generate post pack.")
            }
        }
    }

    fun savePostToLibrary(
        campaign: Campaign,
        onResult: (Result<String>) -> Unit,
    ) {
        val current = (_genState.value as? AsyncOpState.Success)?.data
        val preset = _selectedPreset.value
        val tags = _editableHashtags.value
            .split(Regex("[\\s,]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { if (it.startsWith("#")) it else "#$it" }
            .take(30)

        val asset = LibraryAsset(
            campaignId = campaign.id,
            assetType = AssetType.POST.name,
            platformPresetId = preset?.id.orEmpty(),
            title = current?.title ?: "${campaign.title.take(40)} • ${_angle.value}",
            hook = _editableHook.value,
            caption = _editableCaption.value,
            cta = _editableCta.value,
            hashtags = tags,
            scriptBeats = current?.scriptBeats.orEmpty(),
            localFileName = "",
            mimeType = "text/plain",
            aspectRatioLabel = preset?.aspectRatioLabel.orEmpty(),
            width = preset?.exportWidth ?: 0,
            height = preset?.exportHeight ?: 0,
            durationMs = (preset?.recommendedDurationSec ?: 0) * 1000,
            status = AssetStatus.READY.name,
        )
        viewModelScope.launch {
            onResult(repository.createAsset(asset))
        }
    }
}

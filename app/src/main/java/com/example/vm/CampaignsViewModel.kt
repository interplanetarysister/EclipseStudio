package com.example.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.EclipseAiService
import com.example.data.firebase.EclipseRepository
import com.example.data.model.AsyncOpState
import com.example.data.model.Campaign
import com.example.data.model.DataUiState
import com.example.data.model.ExtractedCampaignDraft
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CampaignsViewModel(
    private val userId: String,
    private val repository: EclipseRepository,
    private val aiService: EclipseAiService,
) : ViewModel() {

    val campaignsState: StateFlow<DataUiState<List<Campaign>>> =
        repository.observeCampaigns(userId)
            .map<List<Campaign>, DataUiState<List<Campaign>>> { DataUiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(DataUiState.Error((fsError ?: error).message ?: "Could not load campaigns."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading,
            )

    private val _selectedCampaignId = MutableStateFlow<String?>(null)
    val selectedCampaignId: StateFlow<String?> = _selectedCampaignId.asStateFlow()

    private val _extractState = MutableStateFlow<AsyncOpState<ExtractedCampaignDraft>>(AsyncOpState.Idle)
    val extractState: StateFlow<AsyncOpState<ExtractedCampaignDraft>> = _extractState.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    fun selectCampaign(campaignId: String?) {
        _selectedCampaignId.value = campaignId
    }

    fun extractCampaign(rawText: String, urlHint: String) {
        viewModelScope.launch {
            _extractState.value = AsyncOpState.Loading("Extracting campaign details with Gemini…")
            try {
                val draft = aiService.extractCampaign(rawText, urlHint)
                _extractState.value = AsyncOpState.Success(draft)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _extractState.value = AsyncOpState.Error(e.localizedMessage ?: "Extraction failed.")
            }
        }
    }

    fun clearExtractState() {
        _extractState.value = AsyncOpState.Idle
    }

    fun saveCampaign(
        campaign: Campaign,
        onResult: (Result<String>) -> Unit,
    ) {
        viewModelScope.launch {
            _saving.value = true
            val res = repository.saveCampaign(campaign)
            _saving.value = false
            res.onSuccess { id -> _selectedCampaignId.value = id }
            onResult(res)
        }
    }

    fun updateRaisedAmount(campaignId: String, newAmount: Double, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.updateCampaignProgress(campaignId, newAmount))
        }
    }

    fun deleteCampaign(campaignId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            if (_selectedCampaignId.value == campaignId) _selectedCampaignId.value = null
            onResult(repository.deleteCampaign(campaignId))
        }
    }
}

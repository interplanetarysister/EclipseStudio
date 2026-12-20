package com.example.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.EclipseRepository
import com.example.data.model.AssetStatus
import com.example.data.model.AssetType
import com.example.data.model.DataUiState
import com.example.data.model.LibraryAsset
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

class LibraryViewModel(
    private val userId: String,
    private val repository: EclipseRepository,
) : ViewModel() {

    val assetsState: StateFlow<DataUiState<List<LibraryAsset>>> =
        repository.observeAssets(userId)
            .map<List<LibraryAsset>, DataUiState<List<LibraryAsset>>> { DataUiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(DataUiState.Error((fsError ?: error).message ?: "Could not load library."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading,
            )

    private val _filterType = MutableStateFlow<AssetType?>(null)
    val filterType: StateFlow<AssetType?> = _filterType.asStateFlow()

    private val _filterStatus = MutableStateFlow<AssetStatus?>(null)
    val filterStatus: StateFlow<AssetStatus?> = _filterStatus.asStateFlow()

    private val _selectedAssetId = MutableStateFlow<String?>(null)
    val selectedAssetId: StateFlow<String?> = _selectedAssetId.asStateFlow()

    fun setFilterType(type: AssetType?) { _filterType.value = type }
    fun setFilterStatus(status: AssetStatus?) { _filterStatus.value = status }
    fun selectAsset(id: String?) { _selectedAssetId.value = id }

    fun updateCopy(
        asset: LibraryAsset,
        title: String,
        hook: String,
        caption: String,
        cta: String,
        hashtags: List<String>,
        presetId: String,
        status: AssetStatus,
        onResult: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            onResult(repository.updateAssetCopy(asset.id, title, hook, caption, cta, hashtags, presetId, status))
        }
    }

    fun markShared(asset: LibraryAsset, platformKey: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(repository.markAssetShared(asset.id, platformKey, asset.sharedPlatforms))
        }
    }

    fun repurposeForPreset(asset: LibraryAsset, newPresetId: String, newPresetName: String, onResult: (Result<String>) -> Unit) {
        val clone = asset.copy(
            id = "",
            title = "${asset.title.take(100)} ($newPresetName)",
            platformPresetId = newPresetId,
            status = AssetStatus.DRAFT.name,
            sharedPlatforms = emptyList(),
        )
        viewModelScope.launch {
            onResult(repository.createAsset(clone))
        }
    }

    fun deleteAsset(assetId: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            if (_selectedAssetId.value == assetId) _selectedAssetId.value = null
            onResult(repository.deleteAsset(assetId))
        }
    }
}

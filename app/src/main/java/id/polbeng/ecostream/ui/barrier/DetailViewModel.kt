package id.polbeng.ecostream.ui.barrier

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.polbeng.ecostream.model.BarrierDetail
import id.polbeng.ecostream.model.EvacuationRequest
import id.polbeng.ecostream.model.Telemetry
import id.polbeng.ecostream.repo.EcoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DetailViewModel(private val repo: EcoRepository) : ViewModel() {

    private val _state = MutableStateFlow<DetailState>(DetailState.Loading)
    val state = _state.asStateFlow()

    private val _submit = MutableStateFlow<SubmitState>(SubmitState.Idle)
    val submit = _submit.asStateFlow()

    private var openAlertId: String? = null

    sealed interface DetailState {
        data object Loading : DetailState
        data class Success(
            val barrier: BarrierDetail,
            val telemetry: List<Telemetry>,
            val hasOpenAlert: Boolean,
            val alertId: String? = null
        ) : DetailState
        data class Error(val message: String) : DetailState
    }

    sealed interface SubmitState {
        data object Idle : SubmitState
        data object Sending : SubmitState
        data object Sent : SubmitState
        data class Failed(val message: String) : SubmitState
    }

    fun load(deviceId: String) {
        _state.value = DetailState.Loading
        viewModelScope.launch {
            val barrier = repo.getBarrierDetail(deviceId).getOrNull()
            val telemetry = repo.getTelemetry(deviceId).getOrElse { emptyList() }
            if (barrier == null) {
                _state.value = DetailState.Error("Barrier tidak ditemukan")
                return@launch
            }
            openAlertId = repo.getOpenAlerts().getOrNull()
                ?.firstOrNull { it.device_id == deviceId }?.alert_id
            _state.value = DetailState.Success(barrier, telemetry, openAlertId != null, openAlertId)
        }
    }

    fun submitEvacuation(
        deviceId: String,
        weight: Double,
        before: Double,
        after: Double,
        notes: String,
        photoBytes: ByteArray? = null,
        photoName: String = "",
        photoMime: String = "image/jpeg"
    ) {
        val alertId = openAlertId
        if (alertId == null) {
            _submit.value = SubmitState.Failed("Tidak ada alert OPEN untuk barrier ini")
            return
        }
        _submit.value = SubmitState.Sending
        viewModelScope.launch {
            var photoUrl = "https://cdn.ecostream-bengkalis.id/evac/${deviceId.lowercase()}.jpg"
            if (photoBytes != null) {
                val uploaded = repo.uploadPhoto(photoBytes, photoName.ifBlank { "evac.jpg" }, photoMime)
                uploaded.onSuccess { photoUrl = it }
                    .onFailure {
                        _submit.value = SubmitState.Failed("Gagal mengunggah foto: ${it.message ?: "kesalahan jaringan"}")
                        return@launch
                    }
            }
            repo.postEvacuation(
                EvacuationRequest(
                    device_id = deviceId,
                    alert_id = alertId,
                    collected_weight_kg = weight,
                    before_capacity_pct = before,
                    after_capacity_pct = after,
                    photo_url = photoUrl,
                    notes = notes
                )
            ).onSuccess {
                openAlertId = null
                _submit.value = SubmitState.Sent
            }.onFailure {
                _submit.value = SubmitState.Failed(it.message ?: "Gagal mengirim evakuasi")
            }
        }
    }

    fun resetSubmit() {
        _submit.value = SubmitState.Idle
    }

    companion object {
        fun factory(repo: EcoRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { DetailViewModel(repo) }
        }
    }
}

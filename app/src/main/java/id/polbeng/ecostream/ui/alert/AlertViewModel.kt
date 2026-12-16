package id.polbeng.ecostream.ui.alert

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.polbeng.ecostream.model.Alert
import id.polbeng.ecostream.repo.EcoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AlertViewModel(private val repo: EcoRepository) : ViewModel() {

    private val _state = MutableStateFlow<AlertState>(AlertState.Loading)
    val state = _state.asStateFlow()

    sealed interface AlertState {
        data object Loading : AlertState
        data class Success(val alerts: List<Alert>) : AlertState
        data class Error(val message: String) : AlertState
    }

    fun load() {
        _state.value = AlertState.Loading
        viewModelScope.launch {
            repo.getAllAlerts()
                .onSuccess { _state.value = AlertState.Success(it) }
                .onFailure { _state.value = AlertState.Success(EcoRepository.fallbackAlerts()) }
        }
    }

    fun acknowledge(alert: Alert) {
        viewModelScope.launch {
            repo.patchAlert(alert.alert_id, "ACKNOWLEDGED").onSuccess { updated ->
                val cur = (_state.value as? AlertState.Success)?.alerts ?: return@onSuccess
                _state.value = AlertState.Success(cur.map { if (it.alert_id == updated.alert_id) updated else it })
            }
        }
    }

    companion object {
        fun factory(repo: EcoRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { AlertViewModel(repo) }
        }
    }
}

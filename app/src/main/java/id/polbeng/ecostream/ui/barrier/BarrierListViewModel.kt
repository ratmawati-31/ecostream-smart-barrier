package id.polbeng.ecostream.ui.barrier

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.polbeng.ecostream.model.Barrier
import id.polbeng.ecostream.repo.EcoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BarrierListViewModel(private val repo: EcoRepository) : ViewModel() {

    private val _state = MutableStateFlow<BarrierListState>(BarrierListState.Loading)
    val state = _state.asStateFlow()

    sealed interface BarrierListState {
        data object Loading : BarrierListState
        data class Success(val barriers: List<Barrier>) : BarrierListState
        data class Error(val message: String) : BarrierListState
    }

    fun load() {
        _state.value = BarrierListState.Loading
        viewModelScope.launch {
            repo.getBarriers()
                .onSuccess { _state.value = BarrierListState.Success(it) }
                .onFailure {
                    // Ensure Beranda still displays fallback Kanal Bengkalis units if an error reaches the ViewModel.
                    _state.value = BarrierListState.Success(EcoRepository.fallbackBarriers())
                }
        }
    }

    companion object {
        fun factory(repo: EcoRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { BarrierListViewModel(repo) }
        }
    }
}

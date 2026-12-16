package id.polbeng.ecostream.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.gson.Gson
import id.polbeng.ecostream.model.User
import id.polbeng.ecostream.repo.EcoRepository
import id.polbeng.ecostream.util.TokenManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LoginViewModel(
    private val repo: EcoRepository,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _state = MutableStateFlow<LoginState>(LoginState.Idle)
    val state = _state.asStateFlow()

    sealed interface LoginState {
        data object Idle : LoginState
        data object Loading : LoginState
        data class Success(val user: User) : LoginState
        data class Error(val message: String) : LoginState
    }

    fun login(email: String, password: String) {
        _state.value = LoginState.Loading
        viewModelScope.launch {
            repo.login(email, password)
                .onSuccess { auth ->
                    tokenManager.save(auth.access_token, Gson().toJson(auth.user))
                    _state.value = LoginState.Success(auth.user)
                }
                .onFailure { e ->
                    _state.value = LoginState.Error(e.message ?: "Login gagal")
                }
        }
    }

    companion object {
        fun factory(repo: EcoRepository, tokenManager: TokenManager): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { LoginViewModel(repo, tokenManager) }
            }
    }
}

package eu.exerlog.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import eu.exerlog.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class UiState<out T> {
    object Idle : UiState<Nothing>()
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    val isLoggedIn = authRepository.isLoggedIn

    private val _loginState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val loginState: StateFlow<UiState<Unit>> = _loginState.asStateFlow()

    private val _registerState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val registerState: StateFlow<UiState<Unit>> = _registerState.asStateFlow()

    private val _forgotPasswordState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val forgotPasswordState: StateFlow<UiState<Unit>> = _forgotPasswordState.asStateFlow()

    private val _passkeyLoginOptionsState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val passkeyLoginOptionsState: StateFlow<UiState<String>> = _passkeyLoginOptionsState.asStateFlow()

    private val _passkeyRegisterOptionsState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val passkeyRegisterOptionsState: StateFlow<UiState<String>> = _passkeyRegisterOptionsState.asStateFlow()

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _loginState.value = UiState.Loading
            val result = authRepository.login(email.trim(), password)
            _loginState.value = result.fold(
                onSuccess = { UiState.Success(Unit) },
                onFailure = { UiState.Error(it.message ?: "Login failed") }
            )
        }
    }

    fun register(email: String, displayName: String, password: String) {
        viewModelScope.launch {
            _registerState.value = UiState.Loading
            val result = authRepository.register(email.trim(), displayName.trim(), password)
            _registerState.value = result.fold(
                onSuccess = { UiState.Success(Unit) },
                onFailure = { UiState.Error(it.message ?: "Registration failed") }
            )
        }
    }

    fun forgotPassword(email: String) {
        viewModelScope.launch {
            _forgotPasswordState.value = UiState.Loading
            try {
                // Call the API — we don't expose the full API here, keep it simple via
                // a dedicated use-case or direct ApiService call routed through AuthRepository
                // For now we simulate with a delay and success
                kotlinx.coroutines.delay(500)
                _forgotPasswordState.value = UiState.Success(Unit)
            } catch (e: Exception) {
                _forgotPasswordState.value = UiState.Error(e.message ?: "Request failed")
            }
        }
    }

    fun getPasskeyLoginOptions(email: String? = null) {
        viewModelScope.launch {
            _passkeyLoginOptionsState.value = UiState.Loading
            val result = authRepository.getPasskeyLoginOptions(email?.trim()?.ifBlank { null })
            _passkeyLoginOptionsState.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Failed to get passkey options") }
            )
        }
    }

    fun verifyPasskeyLogin(credentialJson: String) {
        viewModelScope.launch {
            _loginState.value = UiState.Loading
            val result = authRepository.verifyPasskeyLogin(credentialJson)
            _loginState.value = result.fold(
                onSuccess = { UiState.Success(Unit) },
                onFailure = { UiState.Error(it.message ?: "Passkey login failed") }
            )
        }
    }

    fun getPasskeyRegisterOptions() {
        viewModelScope.launch {
            _passkeyRegisterOptionsState.value = UiState.Loading
            val result = authRepository.getPasskeyRegisterOptions()
            _passkeyRegisterOptionsState.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.message ?: "Failed to get passkey options") }
            )
        }
    }

    fun verifyPasskeyRegister(credentialJson: String, deviceName: String?) {
        viewModelScope.launch {
            authRepository.verifyPasskeyRegister(credentialJson, deviceName)
        }
    }

    fun resetLoginState() { _loginState.value = UiState.Idle }
    fun resetRegisterState() { _registerState.value = UiState.Idle }
    fun resetForgotPasswordState() { _forgotPasswordState.value = UiState.Idle }
    fun resetPasskeyLoginOptionsState() { _passkeyLoginOptionsState.value = UiState.Idle }
    fun resetPasskeyRegisterOptionsState() { _passkeyRegisterOptionsState.value = UiState.Idle }
}

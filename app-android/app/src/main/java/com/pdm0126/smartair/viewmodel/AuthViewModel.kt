package com.pdm0126.smartair.viewmodel

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pdm0126.smartair.data.api.ApiService
import com.pdm0126.smartair.data.local.SessionManager
import com.pdm0126.smartair.data.repository.AuthRepository
import com.pdm0126.smartair.data.repository.AuthRepositoryImpl
import com.pdm0126.smartair.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AuthRepository = AuthRepositoryImpl(
        api = ApiService(),
        session = SessionManager(application)
    )

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState

    // null = todavía leyendo DataStore, true = hay sesión guardada, false = no hay sesión
    val isLoggedIn: StateFlow<Boolean?> = repository.isLoggedIn
        .map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val currentUser: StateFlow<User?> = repository.currentUser
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState(errorMessage = "Escribe tu correo y tu contraseña")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            repository.login(email, password)
                .onSuccess {
                    _uiState.value = AuthUiState()
                    onSuccess()
                }
                .onFailure {
                    _uiState.value = AuthUiState(errorMessage = it.message)
                }
        }
    }

    fun register(
        name: String,
        email: String,
        password: String,
        confirmPassword: String = password,
        onSuccess: () -> Unit
    ) {
        val error = when {
            name.isBlank() || email.isBlank() || password.isBlank() ->
                "Completa todos los campos"
            !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() ->
                "Escribe un correo válido"
            password.length < 8 ->
                "La contraseña debe tener al menos 8 caracteres"
            password != confirmPassword ->
                "Las contraseñas no coinciden"
            else -> null
        }

        if (error != null) {
            _uiState.value = AuthUiState(errorMessage = error)
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            repository.register(name, email, password)
                .onSuccess {
                    _uiState.value = AuthUiState()
                    onSuccess()
                }
                .onFailure {
                    _uiState.value = AuthUiState(errorMessage = it.message)
                }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.logout()
            onDone()
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}
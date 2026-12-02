package com.example.urcast.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.urcast.data.remote.AppError
import com.example.urcast.data.remote.NetworkErrorMapper
import com.example.urcast.data.remote.TokenManager
import com.example.urcast.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val isLoggedIn: Boolean = false,
    val isRegistrationSuccessful: Boolean = false,
    val error: AppError? = null
) {
    val errorMessage: String? get() = error?.message

    val errorDetails: String? get() = error?.technicalDetails

    val canRetry: Boolean
        get() = error != null && error.kind != com.example.urcast.data.remote.ErrorKind.VALIDATION &&
                error.kind != com.example.urcast.data.remote.ErrorKind.UNAUTHORIZED
}

class AuthViewModel(
    private val repository: AuthRepository = `AuthRepository`()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState = _uiState.asStateFlow()

    private var accessToken: String? = null

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)

            try {
                val response = repository.login(email, password)

                TokenManager.accessToken = response.access_token

                _uiState.value = AuthUiState(
                    isLoggedIn = true
                )

            } catch (e: Exception) {
                _uiState.value = AuthUiState(
                    error = NetworkErrorMapper.map(e)
                )
            }
        }
    }
    fun register(
        username: String,
        email: String,
        password: String
    ) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)

            try {
                repository.register(username, email, password)

                _uiState.value = AuthUiState(
                    isRegistrationSuccessful = true
                )

            } catch (e: Exception) {
                _uiState.value = AuthUiState(
                    error = NetworkErrorMapper.map(e)
                )
            }
        }
    }
    fun resetState() {
        _uiState.value = AuthUiState()
    }
}
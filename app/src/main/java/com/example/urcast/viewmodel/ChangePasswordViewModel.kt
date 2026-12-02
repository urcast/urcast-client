package com.example.urcast.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.urcast.data.remote.TokenManager
import com.example.urcast.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

/**
 * Result of a change-password attempt, described in plain language for the UI.
 * [field] indicates which input the message belongs next to, if any.
 */
enum class ChangePasswordField {
    CURRENT,
    NEW,
    NONE
}

data class ChangePasswordUiState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null,
    val errorField: ChangePasswordField = ChangePasswordField.NONE,
    /** Set when the session is gone (401) and the user must log in again. */
    val sessionExpired: Boolean = false
)

class ChangePasswordViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChangePasswordUiState())
    val uiState = _uiState.asStateFlow()

    fun changePassword(currentPassword: String, newPassword: String) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.value = ChangePasswordUiState(isLoading = true)

            try {
                repository.changePassword(currentPassword, newPassword)

                _uiState.value = ChangePasswordUiState(isSuccess = true)
            } catch (e: HttpException) {
                val mapped = ChangePasswordErrorMapper.map(e)
                if (mapped.sessionExpired) {
                    TokenManager.clear()
                }
                _uiState.value = mapped
            } catch (e: Exception) {
                _uiState.value = ChangePasswordUiState(
                    errorMessage = ChangePasswordErrorMapper.GENERIC
                )
            }
        }
    }

    fun resetState() {
        _uiState.value = ChangePasswordUiState()
    }
}

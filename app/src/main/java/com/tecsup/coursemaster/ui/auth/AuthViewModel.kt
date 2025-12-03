package com.tecsup.coursemaster.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.coursemaster.repository.AuthRepository
import com.tecsup.coursemaster.repository.AuthResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Estado de la UI para las pantallas de autenticación.
 */
data class AuthUiState(
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val errorMessage: String? = null,
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null
)

/**
 * ViewModel para manejar la lógica de autenticación.
 * Implementa el patrón MVVM conectando la UI con el Repository.
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        // Verificar si el usuario ya está autenticado
        _uiState.value = _uiState.value.copy(
            isAuthenticated = authRepository.isUserAuthenticated
        )
    }

    /**
     * Actualiza el email en el estado.
     */
    fun onEmailChange(email: String) {
        _uiState.value = _uiState.value.copy(
            email = email,
            emailError = null,
            errorMessage = null
        )
    }

    /**
     * Actualiza la contraseña en el estado.
     */
    fun onPasswordChange(password: String) {
        _uiState.value = _uiState.value.copy(
            password = password,
            passwordError = null,
            errorMessage = null
        )
    }

    /**
     * Actualiza la confirmación de contraseña en el estado.
     */
    fun onConfirmPasswordChange(confirmPassword: String) {
        _uiState.value = _uiState.value.copy(
            confirmPassword = confirmPassword,
            confirmPasswordError = null,
            errorMessage = null
        )
    }

    /**
     * Valida el formato del email.
     */
    private fun validateEmail(): Boolean {
        val email = _uiState.value.email.trim()
        return when {
            email.isEmpty() -> {
                _uiState.value = _uiState.value.copy(emailError = "El email es requerido")
                false
            }
            !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                _uiState.value = _uiState.value.copy(emailError = "Email inválido")
                false
            }
            else -> true
        }
    }

    /**
     * Valida la contraseña.
     */
    private fun validatePassword(): Boolean {
        val password = _uiState.value.password
        return when {
            password.isEmpty() -> {
                _uiState.value = _uiState.value.copy(passwordError = "La contraseña es requerida")
                false
            }
            password.length < 6 -> {
                _uiState.value = _uiState.value.copy(passwordError = "Mínimo 6 caracteres")
                false
            }
            else -> true
        }
    }

    /**
     * Valida la confirmación de contraseña.
     */
    private fun validateConfirmPassword(): Boolean {
        val password = _uiState.value.password
        val confirmPassword = _uiState.value.confirmPassword
        return when {
            confirmPassword.isEmpty() -> {
                _uiState.value = _uiState.value.copy(confirmPasswordError = "Confirma tu contraseña")
                false
            }
            password != confirmPassword -> {
                _uiState.value = _uiState.value.copy(confirmPasswordError = "Las contraseñas no coinciden")
                false
            }
            else -> true
        }
    }

    /**
     * Inicia sesión con las credenciales actuales.
     */
    fun login() {
        if (!validateEmail() || !validatePassword()) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val result = authRepository.login(
                email = _uiState.value.email.trim(),
                password = _uiState.value.password
            )

            when (result) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isAuthenticated = true
                    )
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.message
                    )
                }
                is AuthResult.Loading -> {
                    _uiState.value = _uiState.value.copy(isLoading = true)
                }
            }
        }
    }

    /**
     * Registra un nuevo usuario con las credenciales actuales.
     */
    fun register() {
        val isEmailValid = validateEmail()
        val isPasswordValid = validatePassword()
        val isConfirmValid = validateConfirmPassword()

        if (!isEmailValid || !isPasswordValid || !isConfirmValid) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val result = authRepository.register(
                email = _uiState.value.email.trim(),
                password = _uiState.value.password
            )

            when (result) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isAuthenticated = true
                    )
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.message
                    )
                }
                is AuthResult.Loading -> {
                    _uiState.value = _uiState.value.copy(isLoading = true)
                }
            }
        }
    }

    /**
     * Cierra la sesión del usuario actual.
     */
    fun logout() {
        authRepository.logout()
        _uiState.value = AuthUiState() // Reset state
    }

    /**
     * Limpia los campos del formulario.
     */
    fun clearFields() {
        _uiState.value = _uiState.value.copy(
            email = "",
            password = "",
            confirmPassword = "",
            emailError = null,
            passwordError = null,
            confirmPasswordError = null,
            errorMessage = null
        )
    }

    /**
     * Limpia el mensaje de error.
     */
    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}
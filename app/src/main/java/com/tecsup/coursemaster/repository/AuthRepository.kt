package com.tecsup.coursemaster.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton


sealed class AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>()
    data class Error(val message: String) : AuthResult<Nothing>()
    data object Loading : AuthResult<Nothing>()
}

@Singleton
class AuthRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) {

    val currentUser: FirebaseUser?
        get() = firebaseAuth.currentUser

    val isUserAuthenticated: Boolean
        get() = firebaseAuth.currentUser != null

    val authStateFlow: Flow<FirebaseUser?> = callbackFlow {
        val authStateListener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser)
        }
        firebaseAuth.addAuthStateListener(authStateListener)
        awaitClose {
            firebaseAuth.removeAuthStateListener(authStateListener)
        }
    }

    suspend fun login(email: String, password: String): AuthResult<FirebaseUser> {
        return try {
            val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
            result.user?.let {
                AuthResult.Success(it)
            } ?: AuthResult.Error("Error al iniciar sesión")
        } catch (e: Exception) {
            AuthResult.Error(mapFirebaseError(e.message))
        }
    }

    /**
     * Registra un nuevo usuario con email y contraseña.
     * @param email Email del nuevo usuario.
     * @param password Contraseña del nuevo usuario.
     * @return AuthResult con el resultado de la operación.
     */
    suspend fun register(email: String, password: String): AuthResult<FirebaseUser> {
        return try {
            val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            result.user?.let {
                AuthResult.Success(it)
            } ?: AuthResult.Error("Error al registrar usuario")
        } catch (e: Exception) {
            AuthResult.Error(mapFirebaseError(e.message))
        }
    }


    fun logout() {
        firebaseAuth.signOut()
    }

    private fun mapFirebaseError(message: String?): String {
        return when {
            message == null -> "Error desconocido"
            message.contains("INVALID_EMAIL") -> "Email inválido"
            message.contains("WRONG_PASSWORD") || message.contains("INVALID_LOGIN_CREDENTIALS") ->
                "Credenciales incorrectas"
            message.contains("USER_NOT_FOUND") -> "Usuario no encontrado"
            message.contains("EMAIL_ALREADY_IN_USE") -> "El email ya está registrado"
            message.contains("WEAK_PASSWORD") -> "La contraseña debe tener al menos 6 caracteres"
            message.contains("NETWORK") -> "Error de conexión. Verifica tu internet"
            message.contains("TOO_MANY_REQUESTS") -> "Demasiados intentos. Intenta más tarde"
            else -> message
        }
    }
}
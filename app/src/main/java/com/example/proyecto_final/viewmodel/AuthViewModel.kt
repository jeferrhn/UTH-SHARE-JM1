package com.example.proyecto_final.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.proyecto_final.data.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth

class AuthViewModel : ViewModel() {

    // Estado de autenticación
    private val _authState = MutableLiveData<AuthState>(AuthState.Idle)
    val authState: LiveData<AuthState> get() = _authState

    // Repositorio
    private val repository = AuthRepository

    // Verificar sesión activa
    fun checkCurrentUser() {
        val firebaseUser = FirebaseAuth.getInstance().currentUser
        if (firebaseUser != null) {
            _authState.value = AuthState.Loading
            repository.initializeCurrentUser { success, _ ->
                if (success) {
                    val user = repository.getCurrentUser()
                    _authState.value = AuthState.Success(user?.isComplete() == true)
                } else {
                    _authState.value = AuthState.Idle
                }
            }
        } else {
            _authState.value = AuthState.Idle
        }
    }

    // Inicio de sesión
    fun login(email: String, pass: String) {
        if (email.isBlank() || pass.isBlank()) {
            _authState.value = AuthState.Error("Campos obligatorios")
            return
        }

        _authState.value = AuthState.Loading
        repository.login(email, pass) { success, msg ->
            if (success) {
                val user = repository.getCurrentUser()
                _authState.value = AuthState.Success(user?.isComplete() == true)
            } else {
                _authState.value = AuthState.Error(msg ?: "Error")
            }
        }
    }

    // Resetear estado
    fun resetState() {
        _authState.value = AuthState.Idle
    }
}

// Estados de la UI
sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Success(val isProfileComplete: Boolean) : AuthState()
    data class Error(val message: String) : AuthState()
}

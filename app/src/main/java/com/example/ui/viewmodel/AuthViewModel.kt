package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.UserProfile
import com.example.data.repository.StreamingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: StreamingRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = StreamingRepository(database.streamingDao())
    }

    val activeUserProfile: StateFlow<UserProfile?> = repository.activeUserProfile
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private val _availableProfiles = MutableStateFlow(
        listOf(
            UserProfile("p1", "Papá VIP", "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?auto=format&fit=crop&w=150&q=80", "carlosrf2007@gmail.com", "Activa", "2027-12-31", "Admin"),
            UserProfile("p2", "Mamá Cinefila", "https://images.unsplash.com/photo-1494790108377-be9c29b29330?auto=format&fit=crop&w=150&q=80", "mama@stream.com", "Activa", "2027-12-31", "User"),
            UserProfile("p3", "Zona Niños", "https://images.unsplash.com/photo-1607604276583-eef5d076aa5f?auto=format&fit=crop&w=150&q=80", "kids@stream.com", "Activa", "2027-12-31", "Kids")
        )
    )
    val availableProfiles: StateFlow<List<UserProfile>> = _availableProfiles.asStateFlow()

    private val _isAuthenticating = MutableStateFlow(false)
    val isAuthenticating = _isAuthenticating.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    fun login(email: String, name: String = "Usuario VIP") {
        viewModelScope.launch {
            _isAuthenticating.value = true
            _errorMessage.value = null
            try {
                if (email.contains("@") && email.length >= 5) {
                    repository.loginUser(email, name)
                } else {
                    _errorMessage.value = "Por favor, ingresa un correo electrónico válido."
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error al iniciar sesión: ${e.message}"
            } finally {
                _isAuthenticating.value = false
            }
        }
    }

    fun switchProfile(profile: UserProfile) {
        viewModelScope.launch {
            repository.loginUser(profile.email, profile.name)
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
        }
    }

    fun cleanError() {
        _errorMessage.value = null
    }
}

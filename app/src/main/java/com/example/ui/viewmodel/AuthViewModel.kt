package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AccentPalette
import com.example.data.model.ThemeMode
import com.example.data.model.UserSession
import com.example.data.repository.SocialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AuthUiState(
  val isInitializingDb: Boolean = true,
  val isSubmitting: Boolean = false,
  val errorMessage: String? = null,
)

class AuthViewModel(private val repository: SocialRepository) : ViewModel() {

  val session: StateFlow<UserSession?> = repository.sessionFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = null,
  )

  val themeMode: StateFlow<ThemeMode> = repository.themeModeFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = ThemeMode.SYSTEM,
  )

  val accentPalette: StateFlow<AccentPalette> = repository.accentPaletteFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = AccentPalette.BLUE,
  )

  private val _uiState = MutableStateFlow(AuthUiState())
  val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      runCatching { repository.initializeDatabase() }
        .onFailure { err ->
          _uiState.value = _uiState.value.copy(
            errorMessage = err.message ?: "Unable to connect to database"
          )
        }
      _uiState.value = _uiState.value.copy(isInitializingDb = false)
    }
  }

  fun login(identifier: String, password: String) {
    if (_uiState.value.isSubmitting) return
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isSubmitting = true, errorMessage = null)
      runCatching {
        repository.login(identifier, password)
      }.onFailure { err ->
        _uiState.value = _uiState.value.copy(
          isSubmitting = false,
          errorMessage = err.message ?: "Login failed"
        )
      }.onSuccess {
        _uiState.value = _uiState.value.copy(isSubmitting = false, errorMessage = null)
      }
    }
  }

  fun signUp(
    fullName: String,
    username: String,
    email: String,
    password: String,
    avatarUri: Uri?,
  ) {
    if (_uiState.value.isSubmitting) return
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isSubmitting = true, errorMessage = null)
      runCatching {
        repository.signUp(fullName, username, email, password, avatarUri)
      }.onFailure { err ->
        _uiState.value = _uiState.value.copy(
          isSubmitting = false,
          errorMessage = err.message ?: "Sign up failed"
        )
      }.onSuccess {
        _uiState.value = _uiState.value.copy(isSubmitting = false, errorMessage = null)
      }
    }
  }

  fun logout() {
    viewModelScope.launch {
      repository.logout()
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch {
      repository.setThemeMode(mode)
    }
  }

  fun setAccentPalette(palette: AccentPalette) {
    viewModelScope.launch {
      repository.setAccentPalette(palette)
    }
  }

  fun clearError() {
    _uiState.value = _uiState.value.copy(errorMessage = null)
  }
}

package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AccentPalette
import com.example.data.model.ThemeMode
import com.example.data.model.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "circle_session")

class SessionManager(private val context: Context) {
  private object Keys {
    val USER_ID = stringPreferencesKey("user_id")
    val USERNAME = stringPreferencesKey("username")
    val FULL_NAME = stringPreferencesKey("full_name")
    val AVATAR_URL = stringPreferencesKey("avatar_url")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
  }

  val sessionFlow: Flow<UserSession?> = context.dataStore.data.map { prefs ->
    val id = prefs[Keys.USER_ID]
    val username = prefs[Keys.USERNAME]
    if (id.isNullOrBlank() || username.isNullOrBlank()) {
      null
    } else {
      UserSession(
        id = id,
        username = username,
        fullName = prefs[Keys.FULL_NAME].orEmpty(),
        avatarUrl = prefs[Keys.AVATAR_URL].orEmpty(),
      )
    }
  }

  val themeModeFlow: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
    when (prefs[Keys.THEME_MODE]) {
      ThemeMode.LIGHT.name -> ThemeMode.LIGHT
      ThemeMode.DARK.name -> ThemeMode.DARK
      else -> ThemeMode.SYSTEM
    }
  }

  val accentPaletteFlow: Flow<AccentPalette> = context.dataStore.data.map { prefs ->
    val saved = prefs[Keys.ACCENT_PALETTE]
    AccentPalette.entries.find { it.name == saved } ?: AccentPalette.BLUE
  }

  suspend fun saveSession(session: UserSession) {
    context.dataStore.edit { prefs ->
      prefs[Keys.USER_ID] = session.id
      prefs[Keys.USERNAME] = session.username
      prefs[Keys.FULL_NAME] = session.fullName
      prefs[Keys.AVATAR_URL] = session.avatarUrl
    }
  }

  suspend fun clearSession() {
    context.dataStore.edit { prefs ->
      prefs.remove(Keys.USER_ID)
      prefs.remove(Keys.USERNAME)
      prefs.remove(Keys.FULL_NAME)
      prefs.remove(Keys.AVATAR_URL)
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { prefs ->
      prefs[Keys.THEME_MODE] = mode.name
    }
  }

  suspend fun setAccentPalette(palette: AccentPalette) {
    context.dataStore.edit { prefs ->
      prefs[Keys.ACCENT_PALETTE] = palette.name
    }
  }
}

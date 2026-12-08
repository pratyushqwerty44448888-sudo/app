package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.SessionManager
import com.example.data.network.CloudinaryUploader
import com.example.data.network.NeonSqlClient
import com.example.data.repository.SocialRepository

object AppContainer {
  @Volatile
  private var repositoryInstance: SocialRepository? = null

  fun getRepository(context: Context): SocialRepository {
    return repositoryInstance ?: synchronized(this) {
      repositoryInstance ?: SocialRepository(
        sql = NeonSqlClient(),
        uploader = CloudinaryUploader(context.applicationContext),
        sessionManager = SessionManager(context.applicationContext),
      ).also { repositoryInstance = it }
    }
  }
}

class AppViewModelFactory(private val repository: SocialRepository) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    return when {
      modelClass.isAssignableFrom(AuthViewModel::class.java) -> AuthViewModel(repository) as T
      modelClass.isAssignableFrom(SocialViewModel::class.java) -> SocialViewModel(repository) as T
      modelClass.isAssignableFrom(ChatViewModel::class.java) -> ChatViewModel(repository) as T
      else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
  }
}

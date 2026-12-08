package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.StoryRingBrush
import com.example.ui.viewmodel.AuthUiState

@Composable
fun AuthScreen(
  uiState: AuthUiState,
  onLogin: (identifier: String, password: String) -> Unit,
  onSignUp: (
    fullName: String,
    username: String,
    email: String,
    password: String,
    avatarUri: Uri?,
  ) -> Unit,
  onClearError: () -> Unit,
) {
  var isSignUpMode by remember { mutableStateOf(false) }

  var identifier by remember { mutableStateOf("") }
  var fullName by remember { mutableStateOf("") }
  var username by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }
  var selectedAvatarUri by remember { mutableStateOf<Uri?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri -> if (uri != null) selectedAvatarUri = uri }
  )

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 440.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "Circle",
          style = MaterialTheme.typography.displaySmall.copy(
            fontSize = androidx.compose.ui.unit.TextUnit(44f, androidx.compose.ui.unit.TextUnitType.Sp)
          ),
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = if (isSignUpMode) {
            "Join your private friends circle"
          } else {
            "Sign in to share moments with friends"
          },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(28.dp))

        if (isSignUpMode) {
          Box(
            modifier = Modifier
              .size(94.dp)
              .border(2.dp, StoryRingBrush, CircleShape)
              .padding(4.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .clickable {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              }
              .testTag("signup_avatar_picker"),
            contentAlignment = Alignment.Center,
          ) {
            if (selectedAvatarUri != null) {
              AsyncImage(
                model = selectedAvatarUri,
                contentDescription = "Selected profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Default.AddAPhoto,
                  contentDescription = "Choose profile photo",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "Photo",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(20.dp))

          OutlinedTextField(
            value = fullName,
            onValueChange = {
              fullName = it
              onClearError()
            },
            label = { Text("Full Name") },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("signup_fullname_input"),
          )
          Spacer(modifier = Modifier.height(12.dp))

          OutlinedTextField(
            value = username,
            onValueChange = {
              username = it.replace(" ", "")
              onClearError()
            },
            label = { Text("Username") },
            prefix = { Text("@") },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("signup_username_input"),
          )
          Spacer(modifier = Modifier.height(12.dp))

          OutlinedTextField(
            value = email,
            onValueChange = {
              email = it
              onClearError()
            },
            label = { Text("Email") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("signup_email_input"),
          )
          Spacer(modifier = Modifier.height(12.dp))
        } else {
          OutlinedTextField(
            value = identifier,
            onValueChange = {
              identifier = it
              onClearError()
            },
            label = { Text("Username or Email") },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("login_identifier_input"),
          )
          Spacer(modifier = Modifier.height(12.dp))
        }

        OutlinedTextField(
          value = password,
          onValueChange = {
            password = it
            onClearError()
          },
          label = { Text("Password") },
          singleLine = true,
          visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          trailingIcon = {
            IconButton(onClick = { showPassword = !showPassword }) {
              Icon(
                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = if (showPassword) "Hide password" else "Show password",
              )
            }
          },
          shape = MaterialTheme.shapes.small,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_password_input"),
        )

        AnimatedVisibility(visible = !uiState.errorMessage.isNullOrBlank()) {
          Text(
            text = uiState.errorMessage.orEmpty(),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 10.dp),
            textAlign = TextAlign.Start,
          )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
          onClick = {
            if (isSignUpMode) {
              onSignUp(fullName, username, email, password, selectedAvatarUri)
            } else {
              onLogin(identifier, password)
            }
          },
          enabled = !uiState.isSubmitting && !uiState.isInitializingDb,
          shape = MaterialTheme.shapes.small,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("auth_submit_button"),
        ) {
          if (uiState.isSubmitting || uiState.isInitializingDb) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              strokeWidth = 2.2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Text(
              text = if (isSignUpMode) "Create Account" else "Log In",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(14.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Text(
            text = if (isSignUpMode) "Already have an account?" else "New to Circle?",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          TextButton(
            onClick = {
              isSignUpMode = !isSignUpMode
              onClearError()
            },
            modifier = Modifier.testTag("toggle_auth_mode_button"),
          ) {
            Text(
              text = if (isSignUpMode) "Log In" else "Sign Up",
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }
}

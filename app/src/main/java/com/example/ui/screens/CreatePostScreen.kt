package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostScreen(
  isUploading: Boolean,
  onPublishPost: (imageUris: List<Uri>, caption: String, location: String) -> Unit,
) {
  var selectedImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
  var caption by remember { mutableStateOf("") }
  var location by remember { mutableStateOf("") }

  val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10),
    onResult = { uris -> if (uris.isNotEmpty()) selectedImageUris = uris }
  )

  val pagerState = rememberPagerState(pageCount = { selectedImageUris.size.coerceAtLeast(1) })

  Column(modifier = Modifier.fillMaxSize()) {
    TopAppBar(
      title = {
        Text(
          text = "New Post",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      },
      colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.background,
      ),
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(1f)
          .clip(MaterialTheme.shapes.medium)
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
          .clickable(enabled = !isUploading && selectedImageUris.isEmpty()) {
            multiPhotoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          }
          .testTag("create_post_image_picker"),
        contentAlignment = Alignment.Center,
      ) {
        if (selectedImageUris.isNotEmpty()) {
          HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
          ) { page ->
            val uri = selectedImageUris[page]
            Box(modifier = Modifier.fillMaxSize()) {
              AsyncImage(
                model = uri,
                contentDescription = "Selected photo ${page + 1}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              if (!isUploading) {
                IconButton(
                  onClick = {
                    selectedImageUris = selectedImageUris.filterIndexed { idx, _ -> idx != page }
                  },
                  modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .size(34.dp)
                    .background(Color.Black.copy(alpha = 0.6f), CircleShape),
                ) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove photo",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }

          if (selectedImageUris.size > 1) {
            Surface(
              color = Color.Black.copy(alpha = 0.65f),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            ) {
              Text(
                text = "${pagerState.currentPage + 1}/${selectedImageUris.size}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              )
            }
          }
        } else {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = Icons.Outlined.AddPhotoAlternate,
              contentDescription = "Pick photos",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(54.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = "Tap to choose photos",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Select 1 or up to 10 photos for a carousel post",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (selectedImageUris.size > 1) {
        Row(
          modifier = Modifier.align(Alignment.CenterHorizontally),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          repeat(selectedImageUris.size) { index ->
            val selected = pagerState.currentPage == index
            Box(
              modifier = Modifier
                .size(if (selected) 7.dp else 5.dp)
                .clip(CircleShape)
                .background(
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                )
            )
          }
        }
      }

      if (selectedImageUris.isNotEmpty()) {
        OutlinedButton(
          onClick = {
            multiPhotoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          enabled = !isUploading,
          shape = MaterialTheme.shapes.small,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("change_post_photo_button"),
        ) {
          Text("Choose Different Photos (${selectedImageUris.size} selected)")
        }
      }

      OutlinedTextField(
        value = caption,
        onValueChange = { caption = it },
        label = { Text("Caption") },
        placeholder = { Text("Write a caption... (use @username to tag friends)") },
        minLines = 3,
        maxLines = 5,
        enabled = !isUploading,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("create_post_caption_input"),
      )

      OutlinedTextField(
        value = location,
        onValueChange = { location = it },
        label = { Text("Location (optional)") },
        placeholder = { Text("Add a place or vibe") },
        leadingIcon = {
          Icon(imageVector = Icons.Outlined.LocationOn, contentDescription = null)
        },
        singleLine = true,
        enabled = !isUploading,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("create_post_location_input"),
      )

      Button(
        onClick = {
          if (selectedImageUris.isNotEmpty()) {
            onPublishPost(selectedImageUris, caption, location)
          }
        },
        enabled = selectedImageUris.isNotEmpty() && !isUploading,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("share_post_button"),
      ) {
        if (isUploading) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            strokeWidth = 2.2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        } else {
          Text(
            text = if (selectedImageUris.size > 1) "Share Carousel Post" else "Share Post",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

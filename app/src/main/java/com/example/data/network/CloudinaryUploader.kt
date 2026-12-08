package com.example.data.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.example.config.AppConfig
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class CloudinaryUploader(private val context: Context) {
  private val client = OkHttpClient.Builder()
    .connectTimeout(30, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .writeTimeout(60, TimeUnit.SECONDS)
    .build()

  suspend fun uploadImage(imageUri: Uri): String = withContext(Dispatchers.IO) {
    val compressedBytes = compressImage(imageUri)

    val requestBody = MultipartBody.Builder()
      .setType(MultipartBody.FORM)
      .addFormDataPart("upload_preset", AppConfig.CLOUDINARY_UPLOAD_PRESET)
      .addFormDataPart(
        "file",
        "upload_${System.currentTimeMillis()}.jpg",
        compressedBytes.toRequestBody("image/jpeg".toMediaType())
      )
      .build()

    val request = Request.Builder()
      .url(AppConfig.CLOUDINARY_UPLOAD_ENDPOINT)
      .post(requestBody)
      .build()

    client.newCall(request).execute().use { response ->
      val bodyStr = response.body?.string().orEmpty()
      if (!response.isSuccessful) {
        val errMsg = runCatching {
          JSONObject(bodyStr).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
        throw IOException("Image upload failed (${response.code}): ${errMsg.ifBlank { bodyStr }}")
      }
      val json = JSONObject(bodyStr)
      val secureUrl = json.optString("secure_url", "")
      if (secureUrl.isBlank()) {
        throw IOException("Cloudinary response missing secure_url")
      }
      secureUrl
    }
  }

  private fun compressImage(uri: Uri): ByteArray {
    val resolver = context.contentResolver
    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, boundsOptions)
    } ?: throw IOException("Unable to read selected image")

    val maxDim = 1440
    var sampleSize = 1
    while (
      boundsOptions.outWidth / sampleSize > maxDim * 2 ||
      boundsOptions.outHeight / sampleSize > maxDim * 2
    ) {
      sampleSize *= 2
    }

    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, decodeOptions)
    } ?: throw IOException("Unable to decode selected image")

    val orientation = runCatching {
      resolver.openInputStream(uri)?.use { stream ->
        ExifInterface(stream).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL
        )
      } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val rotated = applyExifOrientation(rawBitmap, orientation)
    val scaled = scaleDownIfNeeded(rotated, maxDim)

    val outputStream = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
    if (scaled !== rotated) scaled.recycle()
    if (rotated !== rawBitmap) rotated.recycle()
    rawBitmap.recycle()

    return outputStream.toByteArray()
  }

  private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }

  private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
    val longest = max(bitmap.width, bitmap.height)
    if (longest <= maxDim) return bitmap
    val ratio = maxDim.toFloat() / longest.toFloat()
    val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
    val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
  }
}

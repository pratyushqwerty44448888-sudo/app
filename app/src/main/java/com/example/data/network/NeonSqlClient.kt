package com.example.data.network

import com.example.config.AppConfig
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class NeonSqlClient {
  private val client = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .build()

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
  private val schemaMutex = Mutex()

  @Volatile
  private var schemaInitialized = false

  suspend fun ensureSchemaInitialized() {
    if (schemaInitialized) return
    schemaMutex.withLock {
      if (schemaInitialized) return
      val statements = listOf(
        "CREATE SCHEMA IF NOT EXISTS circle",
        """
        CREATE TABLE IF NOT EXISTS circle.users (
          id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
          username VARCHAR(30) UNIQUE NOT NULL,
          full_name VARCHAR(100) NOT NULL,
          email VARCHAR(255) UNIQUE NOT NULL,
          password VARCHAR(255) NOT NULL,
          bio TEXT DEFAULT '',
          avatar_url TEXT DEFAULT '',
          last_active_at TIMESTAMPTZ DEFAULT NOW(),
          created_at TIMESTAMPTZ DEFAULT NOW()
        )
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS circle.posts (
          id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
          user_id UUID REFERENCES circle.users(id) ON DELETE CASCADE,
          image_url TEXT NOT NULL,
          caption TEXT DEFAULT '',
          location VARCHAR(100) DEFAULT '',
          created_at TIMESTAMPTZ DEFAULT NOW()
        )
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS circle.likes (
          user_id UUID REFERENCES circle.users(id) ON DELETE CASCADE,
          post_id UUID REFERENCES circle.posts(id) ON DELETE CASCADE,
          created_at TIMESTAMPTZ DEFAULT NOW(),
          PRIMARY KEY (user_id, post_id)
        )
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS circle.comments (
          id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
          post_id UUID REFERENCES circle.posts(id) ON DELETE CASCADE,
          user_id UUID REFERENCES circle.users(id) ON DELETE CASCADE,
          content TEXT NOT NULL,
          created_at TIMESTAMPTZ DEFAULT NOW()
        )
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS circle.follows (
          follower_id UUID REFERENCES circle.users(id) ON DELETE CASCADE,
          following_id UUID REFERENCES circle.users(id) ON DELETE CASCADE,
          created_at TIMESTAMPTZ DEFAULT NOW(),
          PRIMARY KEY (follower_id, following_id)
        )
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS circle.stories (
          id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
          user_id UUID REFERENCES circle.users(id) ON DELETE CASCADE,
          media_url TEXT NOT NULL,
          expires_at TIMESTAMPTZ DEFAULT (NOW() + INTERVAL '24 hours'),
          created_at TIMESTAMPTZ DEFAULT NOW()
        )
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS circle.conversations (
          id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
          updated_at TIMESTAMPTZ DEFAULT NOW()
        )
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS circle.conversation_participants (
          conversation_id UUID REFERENCES circle.conversations(id) ON DELETE CASCADE,
          user_id UUID REFERENCES circle.users(id) ON DELETE CASCADE,
          PRIMARY KEY (conversation_id, user_id)
        )
        """.trimIndent(),
        """
        CREATE TABLE IF NOT EXISTS circle.messages (
          id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
          conversation_id UUID REFERENCES circle.conversations(id) ON DELETE CASCADE,
          sender_id UUID REFERENCES circle.users(id) ON DELETE CASCADE,
          text_content TEXT,
          image_url TEXT,
          shared_post_id UUID REFERENCES circle.posts(id) ON DELETE SET NULL,
          is_read BOOLEAN DEFAULT FALSE,
          created_at TIMESTAMPTZ DEFAULT NOW()
        )
        """.trimIndent(),
        "CREATE INDEX IF NOT EXISTS idx_circle_posts_created_at ON circle.posts(created_at DESC)",
        "CREATE INDEX IF NOT EXISTS idx_circle_stories_expires_at ON circle.stories(expires_at)",
        "CREATE INDEX IF NOT EXISTS idx_circle_messages_conversation_created ON circle.messages(conversation_id, created_at ASC)",
        """
        CREATE TABLE IF NOT EXISTS circle.post_images (
          id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
          post_id UUID REFERENCES circle.posts(id) ON DELETE CASCADE,
          image_url TEXT NOT NULL,
          sort_order INT NOT NULL DEFAULT 0
        )
        """.trimIndent(),
        "CREATE INDEX IF NOT EXISTS idx_circle_post_images_post_order ON circle.post_images(post_id, sort_order ASC)",
        """
        CREATE TABLE IF NOT EXISTS circle.saved_posts (
          user_id UUID REFERENCES circle.users(id) ON DELETE CASCADE,
          post_id UUID REFERENCES circle.posts(id) ON DELETE CASCADE,
          created_at TIMESTAMPTZ DEFAULT NOW(),
          PRIMARY KEY (user_id, post_id)
        )
        """.trimIndent(),
        "ALTER TABLE circle.users ADD COLUMN IF NOT EXISTS last_active_at TIMESTAMPTZ DEFAULT NOW()",
        "ALTER TABLE circle.messages ADD COLUMN IF NOT EXISTS shared_post_id UUID REFERENCES circle.posts(id) ON DELETE SET NULL",
      )

      for (sql in statements) {
        executeRaw(sql, emptyList())
      }
      schemaInitialized = true
    }
  }

  suspend fun query(sql: String, params: List<Any?> = emptyList()): List<JSONObject> {
    ensureSchemaInitialized()
    return executeRaw(sql, params)
  }

  private suspend fun executeRaw(sql: String, params: List<Any?>): List<JSONObject> =
    withContext(Dispatchers.IO) {
      val payload = JSONObject().apply {
        put("query", sql)
        put("params", JSONArray().apply {
          params.forEach { param ->
            if (param == null) put(JSONObject.NULL) else put(param)
          }
        })
      }

      val request = Request.Builder()
        .url(AppConfig.NEON_SQL_ENDPOINT)
        .addHeader("Neon-Connection-String", AppConfig.NEON_CONNECTION_STRING)
        .addHeader("Content-Type", "application/json")
        .post(payload.toString().toRequestBody(jsonMediaType))
        .build()

      client.newCall(request).execute().use { response ->
        val bodyStr = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
          val errMsg = runCatching {
            JSONObject(bodyStr).optString("message").ifBlank { bodyStr }
          }.getOrDefault(bodyStr.ifBlank { "HTTP ${response.code}" })
          throw IOException("Database error: $errMsg")
        }

        if (bodyStr.isBlank()) return@withContext emptyList()
        val json = JSONObject(bodyStr)
        val rowsArray = json.optJSONArray("rows") ?: return@withContext emptyList()
        buildList(rowsArray.length()) {
          for (i in 0 until rowsArray.length()) {
            add(rowsArray.getJSONObject(i))
          }
        }
      }
    }
}

fun JSONObject.safeString(key: String, default: String = ""): String =
  if (!has(key) || isNull(key)) default else optString(key, default)

fun JSONObject.safeNullableString(key: String): String? =
  if (!has(key) || isNull(key)) null else optString(key)

fun JSONObject.safeInt(key: String, default: Int = 0): Int {
  if (!has(key) || isNull(key)) return default
  val raw = opt(key)
  return when (raw) {
    is Number -> raw.toInt()
    is String -> raw.toIntOrNull() ?: default
    else -> default
  }
}

fun JSONObject.safeBool(key: String, default: Boolean = false): Boolean {
  if (!has(key) || isNull(key)) return default
  val raw = opt(key)
  return when (raw) {
    is Boolean -> raw
    is String -> raw.equals("true", ignoreCase = true) || raw == "t"
    is Number -> raw.toInt() != 0
    else -> default
  }
}

fun JSONObject.safeStringList(key: String): List<String> {
  if (!has(key) || isNull(key)) return emptyList()
  val raw = opt(key)
  val array = when (raw) {
    is JSONArray -> raw
    is String -> runCatching { JSONArray(raw) }.getOrNull()
    else -> null
  } ?: return emptyList()

  return buildList {
    for (i in 0 until array.length()) {
      if (!array.isNull(i)) {
        val item = array.optString(i, "")
        if (item.isNotBlank()) add(item)
      }
    }
  }
}

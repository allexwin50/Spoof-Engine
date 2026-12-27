package com.example.data

import android.content.Context
import com.example.R
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Root-free reader for the read-only system profile catalog at /product/etc/assets/games_spoof.prop.
 */
object SystemPropReader {

  const val SYSTEM_PROP_PATH = "/product/etc/assets/games_spoof.prop"

  fun readSystemPropSync(): String? {
    val file = File(SYSTEM_PROP_PATH)
    if (!file.exists() || !file.canRead()) return null
    return runCatching { file.readText() }.getOrNull()?.takeIf { it.isNotBlank() }
  }

  suspend fun readSystemProp(context: Context): Result<String> = withContext(Dispatchers.IO) {
    val file = File(SYSTEM_PROP_PATH)
    if (!file.exists()) {
      return@withContext Result.failure(
        IllegalStateException(context.getString(R.string.err_system_prop_missing, SYSTEM_PROP_PATH))
      )
    }
    if (!file.canRead()) {
      return@withContext Result.failure(
        SecurityException(context.getString(R.string.err_system_prop_unreadable, SYSTEM_PROP_PATH))
      )
    }
    runCatching { file.readText() }
  }
}

package com.example.provider

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import com.example.data.SpoofRepository
import java.io.FileNotFoundException

object SpoofPropContract {
  const val AUTHORITY = "com.android.stomo.spoofer.provider"
  val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY")
  val RAW_URI: Uri = Uri.parse("content://$AUTHORITY/raw")
  val PROFILES_URI: Uri = Uri.parse("content://$AUTHORITY/profiles")
  val MAP_URI: Uri = Uri.parse("content://$AUTHORITY/map")

  const val METHOD_GET_PROPS_FOR_PACKAGE = "getPropsForPackage"
  const val METHOD_GET_RAW_PROP = "getRawProp"
  const val METHOD_PING = "ping"

  fun appUri(packageName: String): Uri =
    Uri.parse("content://$AUTHORITY/app/$packageName")
}

class SpoofPropProvider : ContentProvider() {

  private lateinit var repository: SpoofRepository

  override fun onCreate(): Boolean {
    val ctx = context ?: return false
    repository = SpoofRepository.getInstance(ctx)
    return true
  }

  override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
    if (!::repository.isInitialized) {
      context?.let { repository = SpoofRepository.getInstance(it) }
    }
    val config = repository.getCurrentConfigSnapshot()
    return when (method) {
      SpoofPropContract.METHOD_GET_PROPS_FOR_PACKAGE -> {
        val packageName = arg ?: extras?.getString("package_name").orEmpty()
        val profile = config.resolveProfileForPackage(packageName)
        Bundle().apply {
          putBoolean("matched", profile != null)
          putString("package_name", packageName)
          if (profile != null) {
            putString("profile", profile.id)
            profile.toPropMap().forEach { (key, value) ->
              putString(key, value)
            }
            // Aliases for framework.jar compatibility
            if (profile.name.isNotBlank()) putString("product", profile.name)
            if (profile.buildId.isNotBlank()) putString("id", profile.buildId)
          }
        }
      }

      SpoofPropContract.METHOD_GET_RAW_PROP -> {
        Bundle().apply {
          putString("content", repository.getRawPropText())
          putInt("profiles_count", config.profiles.size)
          putInt("mappings_count", config.mappings.size)
        }
      }

      SpoofPropContract.METHOD_PING -> {
        Bundle().apply {
          putBoolean("ready", true)
          putString("source", config.sourceType.name)
          putInt("profiles_count", config.profiles.size)
          putInt("mappings_count", config.mappings.size)
          putLong("last_updated", config.lastUpdatedMillis)
        }
      }

      else -> Bundle.EMPTY
    }
  }

  override fun query(
    uri: Uri,
    projection: Array<out String>?,
    selection: String?,
    selectionArgs: Array<out String>?,
    sortOrder: String?,
  ): Cursor {
    if (!::repository.isInitialized) {
      context?.let { repository = SpoofRepository.getInstance(it) }
    }
    val config = repository.getCurrentConfigSnapshot()
    return when (uriMatcher.match(uri)) {
      CODE_APP_PACKAGE -> {
        val pkg = uri.lastPathSegment.orEmpty()
        val profile = config.resolveProfileForPackage(pkg)
        val cursor = MatrixCursor(arrayOf("key", "value", "profile_id"))
        if (profile != null) {
          profile.toPropMap().forEach { (k, v) ->
            cursor.addRow(arrayOf<Any?>(k, v, profile.id))
          }
        }
        cursor
      }

      CODE_PROFILES -> {
        val cursor = MatrixCursor(
          arrayOf(
            "profile_id",
            "display_name",
            "manufacturer",
            "brand",
            "device",
            "model",
            "name",
            "board",
            "build_id",
            "incremental",
            "type",
            "tags",
            "fingerprint",
            "security_patch",
            "release",
            "device_initial_sdk_int",
          )
        )
        config.profiles.forEach { p ->
          cursor.addRow(
            arrayOf<Any?>(
              p.id,
              p.displayName,
              p.manufacturer,
              p.brand,
              p.device,
              p.model,
              p.name,
              p.board,
              p.buildId,
              p.incremental,
              p.type,
              p.tags,
              p.fingerprint,
              p.securityPatch,
              p.release,
              p.deviceInitialSdkInt,
            )
          )
        }
        cursor
      }

      CODE_MAP -> {
        val cursor = MatrixCursor(arrayOf("package_name", "profile_id"))
        config.mappings.forEach { (pkg, profId) ->
          cursor.addRow(arrayOf<Any?>(pkg, profId))
        }
        cursor
      }

      CODE_RAW -> {
        MatrixCursor(arrayOf("content")).apply {
          addRow(arrayOf<Any?>(repository.getRawPropText()))
        }
      }

      else -> MatrixCursor(arrayOf("key", "value"))
    }
  }

  override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
    if (uriMatcher.match(uri) != CODE_RAW) {
      throw FileNotFoundException("URI não suportada para openFile: $uri")
    }
    if (!::repository.isInitialized) {
      context?.let { repository = SpoofRepository.getInstance(it) }
    }
    val rawBytes = repository.getRawPropText().toByteArray(Charsets.UTF_8)
    val pipe = ParcelFileDescriptor.createPipe()
    val readSide = pipe[0]
    val writeSide = pipe[1]
    Thread {
      try {
        ParcelFileDescriptor.AutoCloseOutputStream(writeSide).use { out ->
          out.write(rawBytes)
          out.flush()
        }
      } catch (_: Exception) {
        runCatching { writeSide.close() }
      }
    }.start()
    return readSide
  }

  override fun getType(uri: Uri): String = when (uriMatcher.match(uri)) {
    CODE_RAW -> "text/plain"
    CODE_APP_PACKAGE -> "vnd.android.cursor.dir/vnd.stomo.spoof.props"
    CODE_PROFILES -> "vnd.android.cursor.dir/vnd.stomo.spoof.profiles"
    CODE_MAP -> "vnd.android.cursor.dir/vnd.stomo.spoof.map"
    else -> "application/octet-stream"
  }

  override fun insert(uri: Uri, values: ContentValues?): Uri? = null

  override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

  override fun update(
    uri: Uri,
    values: ContentValues?,
    selection: String?,
    selectionArgs: Array<out String>?,
  ): Int = 0

  companion object {
    private const val CODE_APP_PACKAGE = 1
    private const val CODE_PROFILES = 2
    private const val CODE_MAP = 3
    private const val CODE_RAW = 4

    private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
      addURI(SpoofPropContract.AUTHORITY, "app/*", CODE_APP_PACKAGE)
      addURI(SpoofPropContract.AUTHORITY, "profiles", CODE_PROFILES)
      addURI(SpoofPropContract.AUTHORITY, "map", CODE_MAP)
      addURI(SpoofPropContract.AUTHORITY, "raw", CODE_RAW)
    }
  }
}

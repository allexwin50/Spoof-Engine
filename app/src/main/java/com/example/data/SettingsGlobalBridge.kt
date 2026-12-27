package com.example.data

import android.content.Context
import android.provider.Settings

/**
 * Persists dynamic spoof configuration into Settings.Global so it:
 * 1) Survives "Limpar dados" (Clear App Storage) on the app itself.
 * 2) Can be read directly by framework.jar inside any process via Settings.Global.getString().
 */
object SettingsGlobalBridge {

  const val KEY_LIVE_PROP = "stomo_games_spoof_live_prop"
  const val KEY_USER_STATE = "stomo_games_spoof_user_state"

  // Optional live execution telemetry written by the framework.jar patch
  const val KEY_FW_STATUS = "stomo_games_spoof_fw_status"
  const val KEY_FW_SOURCE = "stomo_games_spoof_fw_source"
  const val KEY_FW_LAST_PKG = "stomo_games_spoof_fw_last_pkg"
  const val KEY_FW_LAST_PROFILE = "stomo_games_spoof_fw_last_profile"
  const val KEY_FW_LAST_TS = "stomo_games_spoof_fw_last_ts"

  data class FrameworkTelemetry(
    val status: String?,
    val source: String?,
    val lastPackage: String?,
    val lastProfile: String?,
    val lastTimestampMs: Long?,
  ) {
    val hasHeartbeat: Boolean
      get() = !status.isNullOrBlank() || (lastTimestampMs != null && lastTimestampMs > 0L)
  }

  fun writeLiveState(
    context: Context,
    fullLiveProp: String,
    userStateProp: String,
  ): Boolean {
    return runCatching {
      val cr = context.contentResolver
      val okLive = Settings.Global.putString(cr, KEY_LIVE_PROP, fullLiveProp)
      val okState = Settings.Global.putString(cr, KEY_USER_STATE, userStateProp)
      okLive && okState
    }.getOrDefault(false)
  }

  fun readLiveProp(context: Context): String? {
    return runCatching {
      Settings.Global.getString(context.contentResolver, KEY_LIVE_PROP)
    }.getOrNull()?.takeIf { it.isNotBlank() }
  }

  fun readUserState(context: Context): String? {
    return runCatching {
      Settings.Global.getString(context.contentResolver, KEY_USER_STATE)
    }.getOrNull()?.takeIf { it.isNotBlank() }
  }

  fun readFrameworkTelemetry(context: Context): FrameworkTelemetry {
    val cr = context.contentResolver
    val status = runCatching { Settings.Global.getString(cr, KEY_FW_STATUS) }.getOrNull()
    val source = runCatching { Settings.Global.getString(cr, KEY_FW_SOURCE) }.getOrNull()
    val lastPkg = runCatching { Settings.Global.getString(cr, KEY_FW_LAST_PKG) }.getOrNull()
    val lastProfile = runCatching { Settings.Global.getString(cr, KEY_FW_LAST_PROFILE) }.getOrNull()
    val lastTsRaw = runCatching { Settings.Global.getString(cr, KEY_FW_LAST_TS) }.getOrNull()
    return FrameworkTelemetry(
      status = status?.takeIf { it.isNotBlank() },
      source = source?.takeIf { it.isNotBlank() },
      lastPackage = lastPkg?.takeIf { it.isNotBlank() },
      lastProfile = lastProfile?.takeIf { it.isNotBlank() },
      lastTimestampMs = lastTsRaw?.toLongOrNull(),
    )
  }
}

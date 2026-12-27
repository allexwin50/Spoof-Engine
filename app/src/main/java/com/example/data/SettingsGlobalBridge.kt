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

  fun readUserState(context: Context): String? {
    return runCatching {
      Settings.Global.getString(context.contentResolver, KEY_USER_STATE)
    }.getOrNull()?.takeIf { it.isNotBlank() }
  }
}

package com.example.data

import androidx.annotation.StringRes
import com.example.R

enum class PropSourceType(@StringRes val labelRes: Int) {
  SYSTEM_PRODUCT(R.string.source_system_product),
  BUNDLED_TEMPLATE(R.string.source_bundled_template),
}

enum class PersistenceChannel(@StringRes val labelRes: Int) {
  CONTENT_PROVIDER(R.string.channel_content_provider),
  SETTINGS_GLOBAL(R.string.channel_settings_global),
  APP_PRIVATE(R.string.channel_app_private),
}

data class SpoofProfile(
  val id: String,
  val displayName: String,
  val manufacturer: String = "",
  val brand: String = "",
  val device: String = "",
  val model: String = "",
  val name: String = "",
  val board: String = "",
  val buildId: String = "",
  val incremental: String = "",
  val type: String = "",
  val tags: String = "",
  val fingerprint: String = "",
  val securityPatch: String = "",
  val release: String = "",
  val deviceInitialSdkInt: String = "",
  val extraProps: Map<String, String> = emptyMap(),
  val isFixedSystem: Boolean = false,
) {
  val isEmptyTemplate: Boolean
    get() = toPropMap().isEmpty()

  fun toPropMap(): Map<String, String> = buildMap {
    if (manufacturer.isNotBlank()) put("manufacturer", manufacturer)
    if (brand.isNotBlank()) put("brand", brand)
    if (device.isNotBlank()) put("device", device)
    if (model.isNotBlank()) put("model", model)
    if (name.isNotBlank()) put("name", name)
    if (board.isNotBlank()) put("board", board)
    if (buildId.isNotBlank()) put("build_id", buildId)
    if (incremental.isNotBlank()) put("incremental", incremental)
    if (type.isNotBlank()) put("type", type)
    if (tags.isNotBlank()) put("tags", tags)
    if (fingerprint.isNotBlank()) put("fingerprint", fingerprint)
    if (securityPatch.isNotBlank()) put("security_patch", securityPatch)
    if (release.isNotBlank()) put("release", release)
    if (deviceInitialSdkInt.isNotBlank()) put("device_initial_sdk_int", deviceInitialSdkInt)
    extraProps.forEach { (k, v) ->
      if (k.isNotBlank() && v.isNotBlank()) put(k, v)
    }
  }

  fun summaryLine(): String {
    val parts = listOfNotNull(
      brand.takeIf { it.isNotBlank() },
      model.takeIf { it.isNotBlank() },
      device.takeIf { it.isNotBlank() },
    )
    return if (parts.isEmpty()) id else parts.joinToString(" • ")
  }
}

data class SpoofConfig(
  val profiles: List<SpoofProfile> = emptyList(),
  val mappings: Map<String, String> = emptyMap(),
  val mappingComments: Map<String, String> = emptyMap(),
  val sourceType: PropSourceType = PropSourceType.SYSTEM_PRODUCT,
  val activeChannels: Set<PersistenceChannel> = setOf(
    PersistenceChannel.CONTENT_PROVIDER,
    PersistenceChannel.APP_PRIVATE,
  ),
  val lastUpdatedMillis: Long = System.currentTimeMillis(),
) {
  fun findProfile(profileId: String?): SpoofProfile? {
    if (profileId.isNullOrBlank()) return null
    return profiles.firstOrNull { it.id == profileId }
  }

  fun resolveProfileForPackage(packageName: String): SpoofProfile? {
    val profileId = mappings[packageName] ?: return null
    return findProfile(profileId)
  }
}

data class InstalledAppInfo(
  val packageName: String,
  val label: String,
  val isSystemApp: Boolean,
  val isGame: Boolean,
  val versionName: String,
)

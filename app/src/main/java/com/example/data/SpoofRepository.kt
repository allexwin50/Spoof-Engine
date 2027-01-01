package com.example.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.R
import com.example.provider.SpoofPropContract
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class SpoofRepository private constructor(private val appContext: Context) {

  private val userStateFile = File(appContext.filesDir, "user_state.prop")
  private val lock = Any()

  private var lastKnownSystemRaw: String? = null

  private val _config = MutableStateFlow(rebuildMergedConfig())
  val config: StateFlow<SpoofConfig> = _config.asStateFlow()

  private fun readBaseSystemConfig(): SpoofConfig {
    val overrideRaw = lastKnownSystemRaw
    if (!overrideRaw.isNullOrBlank()) {
      return SpoofPropParser.parse(overrideRaw, PropSourceType.SYSTEM_PRODUCT)
    }

    val rawSystem = SystemPropReader.readSystemPropSync()
    if (!rawSystem.isNullOrBlank()) {
      return SpoofPropParser.parse(rawSystem, PropSourceType.SYSTEM_PRODUCT)
    }

    val defaultRaw = appContext.resources.openRawResource(R.raw.games_spoof_default)
      .bufferedReader()
      .use { it.readText() }
    return SpoofPropParser.parse(defaultRaw, PropSourceType.BUNDLED_TEMPLATE)
  }

  /**
   * Loads temporary profiles and user mapping overrides.
   * If app storage was cleared, automatically restores from Settings.Global.
   */
  private fun readUserDynamicState(): SpoofConfig {
    val localRaw = if (userStateFile.exists() && userStateFile.length() > 0L) {
      runCatching { userStateFile.readText() }.getOrNull()
    } else {
      null
    }

    val recoveredRaw = localRaw ?: SettingsGlobalBridge.readUserState(appContext)
    if (recoveredRaw.isNullOrBlank()) {
      return SpoofConfig()
    }

    if (localRaw == null) {
      runCatching { userStateFile.writeText(recoveredRaw) }
    }

    val parsed = SpoofPropParser.parse(recoveredRaw, PropSourceType.BUNDLED_TEMPLATE)
    return parsed.copy(
      profiles = parsed.profiles.map { it.copy(isFixedSystem = false) },
    )
  }

  private fun rebuildMergedConfig(): SpoofConfig {
    synchronized(lock) {
      val baseSystem = readBaseSystemConfig()
      val userState = readUserDynamicState()

      val fixedIds = baseSystem.profiles.mapTo(HashSet()) { it.id }
      val tempProfiles = userState.profiles
        .filter { it.id !in fixedIds }
        .map { it.copy(isFixedSystem = false) }

      // Start with default [map] from /product/etc/assets/games_spoof.prop,
      // then apply user overrides (UNLINKED_MARKER removes a default mapping)
      val mergedMappings = linkedMapOf<String, String>()
      mergedMappings.putAll(baseSystem.mappings)
      userState.mappings.forEach { (pkg, profId) ->
        if (profId == UNLINKED_MARKER || profId.isBlank()) {
          mergedMappings.remove(pkg)
        } else {
          mergedMappings[pkg] = profId
        }
      }

      val mergedComments = linkedMapOf<String, String>()
      mergedComments.putAll(baseSystem.mappingComments)
      mergedComments.putAll(userState.mappingComments)

      val channels = linkedSetOf(
        PersistenceChannel.CONTENT_PROVIDER,
        PersistenceChannel.APP_PRIVATE,
      )
      if (SettingsGlobalBridge.readLiveProp(appContext) != null) {
        channels.add(PersistenceChannel.SETTINGS_GLOBAL)
      }

      return SpoofConfig(
        profiles = baseSystem.profiles + tempProfiles,
        mappings = mergedMappings,
        mappingComments = mergedComments,
        sourceType = baseSystem.sourceType,
        activeChannels = channels,
        lastUpdatedMillis = System.currentTimeMillis(),
      )
    }
  }

  fun getCurrentConfigSnapshot(): SpoofConfig = _config.value

  fun getRawPropText(): String = SpoofPropParser.serialize(_config.value)

  fun setAppMapping(packageName: String, appLabel: String?, profileId: String?) {
    synchronized(lock) {
      val baseSystem = readBaseSystemConfig()
      val currentUser = readUserDynamicState()
      val nextMappings = currentUser.mappings.toMutableMap()
      val nextComments = currentUser.mappingComments.toMutableMap()

      if (profileId.isNullOrBlank()) {
        if (baseSystem.mappings.containsKey(packageName)) {
          // Explicitly mark unlinked so base [map] entry is suppressed
          nextMappings[packageName] = UNLINKED_MARKER
        } else {
          nextMappings.remove(packageName)
          nextComments.remove(packageName)
        }
      } else {
        if (baseSystem.mappings[packageName] == profileId) {
          // Matches base system default; no override needed
          nextMappings.remove(packageName)
        } else {
          nextMappings[packageName] = profileId
        }
        if (!appLabel.isNullOrBlank()) {
          nextComments[packageName] = appLabel
        }
      }

      persistUserStateLocked(
        currentUser.copy(
          mappings = nextMappings,
          mappingComments = nextComments,
        )
      )
    }
  }

  fun saveTemporaryProfile(profile: SpoofProfile, originalId: String? = null): Boolean {
    synchronized(lock) {
      val baseSystem = readBaseSystemConfig()
      val fixedIds = baseSystem.profiles.mapTo(HashSet()) { it.id }

      var cleanId = profile.id.trim().lowercase().replace(Regex("[^a-z0-9_.-]"), "_")
      if (cleanId.isBlank()) return false
      if (cleanId in fixedIds) {
        cleanId = "${cleanId}_temp"
      }

      val normalized = profile.copy(id = cleanId, isFixedSystem = false)
      val currentUser = readUserDynamicState()
      val nextTempProfiles = currentUser.profiles.toMutableList()
      val targetIndex = nextTempProfiles.indexOfFirst { it.id == (originalId ?: cleanId) }
      if (targetIndex >= 0) {
        nextTempProfiles[targetIndex] = normalized
      } else {
        nextTempProfiles.add(normalized)
      }

      val nextMappings = if (originalId != null && originalId != cleanId) {
        currentUser.mappings.mapValues { (_, mappedId) ->
          if (mappedId == originalId) cleanId else mappedId
        }
      } else {
        currentUser.mappings
      }

      persistUserStateLocked(
        currentUser.copy(
          profiles = nextTempProfiles,
          mappings = nextMappings,
        )
      )
      return true
    }
  }

  fun deleteTemporaryProfile(profileId: String): Boolean {
    synchronized(lock) {
      val baseSystem = readBaseSystemConfig()
      if (baseSystem.profiles.any { it.id == profileId }) {
        return false
      }

      val currentUser = readUserDynamicState()
      val nextTemp = currentUser.profiles.filterNot { it.id == profileId }
      val nextMappings = currentUser.mappings.toMutableMap()
      // Unlink any apps currently pointing to this temporary profile
      currentUser.mappings.forEach { (pkg, mappedId) ->
        if (mappedId == profileId) {
          if (baseSystem.mappings.containsKey(pkg)) {
            nextMappings[pkg] = UNLINKED_MARKER
          } else {
            nextMappings.remove(pkg)
          }
        }
      }

      persistUserStateLocked(
        currentUser.copy(
          profiles = nextTemp,
          mappings = nextMappings,
        )
      )
      return true
    }
  }

  fun importDynamicRaw(rawContent: String): SpoofConfig {
    synchronized(lock) {
      val baseSystem = readBaseSystemConfig()
      val fixedIds = baseSystem.profiles.mapTo(HashSet()) { it.id }
      val parsed = SpoofPropParser.parse(rawContent, PropSourceType.BUNDLED_TEMPLATE)

      val tempProfiles = parsed.profiles
        .filter { it.id !in fixedIds }
        .map { it.copy(isFixedSystem = false) }

      val overrides = linkedMapOf<String, String>()
      parsed.mappings.forEach { (pkg, profId) -> overrides[pkg] = profId }
      baseSystem.mappings.keys.forEach { basePkg ->
        if (!parsed.mappings.containsKey(basePkg)) {
          overrides[basePkg] = UNLINKED_MARKER
        }
      }

      return persistUserStateLocked(
        SpoofConfig(
          profiles = tempProfiles,
          mappings = overrides,
          mappingComments = parsed.mappingComments,
        )
      )
    }
  }

  fun clearDynamicState(): SpoofConfig {
    synchronized(lock) {
      if (userStateFile.exists()) userStateFile.delete()
      return persistUserStateLocked(SpoofConfig())
    }
  }

  suspend fun reloadSystemCatalog(): Result<SpoofConfig> = withContext(Dispatchers.IO) {
    val sysResult = SystemPropReader.readSystemProp(appContext)
    synchronized(lock) {
      if (sysResult.isSuccess) {
        lastKnownSystemRaw = sysResult.getOrNull()
      }
      val merged = rebuildMergedConfig()
      _config.value = merged
      runCatching {
        appContext.contentResolver.notifyChange(SpoofPropContract.CONTENT_URI, null)
      }
      sysResult.map { merged }
    }
  }

  suspend fun syncDynamicChannels(): String = withContext(Dispatchers.IO) {
    synchronized(lock) {
      val userRaw = if (userStateFile.exists()) userStateFile.readText() else ""
      val fullLiveRaw = getRawPropText()
      val settingsOk = SettingsGlobalBridge.writeLiveState(appContext, fullLiveRaw, userRaw)
      _config.value = rebuildMergedConfig()
      runCatching {
        appContext.contentResolver.notifyChange(SpoofPropContract.CONTENT_URI, null)
      }
      if (settingsOk) {
        appContext.getString(R.string.msg_synced_provider_and_global)
      } else {
        appContext.getString(R.string.msg_synced_provider_only)
      }
    }
  }

  suspend fun resetToSystemDefaults(): Pair<SpoofConfig, Boolean> = withContext(Dispatchers.IO) {
    val sysResult = SystemPropReader.readSystemProp(appContext)
    synchronized(lock) {
      if (sysResult.isSuccess) {
        lastKnownSystemRaw = sysResult.getOrNull()
      }
      if (userStateFile.exists()) userStateFile.delete()
      val merged = persistUserStateLocked(SpoofConfig())
      val settingsOk = PersistenceChannel.SETTINGS_GLOBAL in merged.activeChannels
      merged to settingsOk
    }
  }

  private fun persistUserStateLocked(userState: SpoofConfig): SpoofConfig {
    val serializedUserState = SpoofPropParser.serialize(userState)
    val tempFile = File(appContext.filesDir, "user_state.prop.tmp")
    tempFile.writeText(serializedUserState)
    if (!tempFile.renameTo(userStateFile)) {
      userStateFile.writeText(serializedUserState)
    }

    val merged = rebuildMergedConfig()
    val fullLiveProp = SpoofPropParser.serialize(merged)
    val settingsOk = SettingsGlobalBridge.writeLiveState(appContext, fullLiveProp, serializedUserState)

    val nextChannels = merged.activeChannels.toMutableSet()
    if (settingsOk) nextChannels.add(PersistenceChannel.SETTINGS_GLOBAL)
    val finalMerged = merged.copy(activeChannels = nextChannels)

    _config.value = finalMerged
    runCatching {
      appContext.contentResolver.notifyChange(SpoofPropContract.CONTENT_URI, null)
    }

    return finalMerged
  }

  suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
    val pm = appContext.packageManager
    val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
    } else {
      @Suppress("DEPRECATION")
      pm.getInstalledPackages(0)
    }

    packages.mapNotNull { pkgInfo ->
      val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
      val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
        (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
      val isGame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        appInfo.category == ApplicationInfo.CATEGORY_GAME
      } else {
        @Suppress("DEPRECATION")
        (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
      }
      val label = runCatching { appInfo.loadLabel(pm).toString() }
        .getOrDefault(pkgInfo.packageName)
      InstalledAppInfo(
        packageName = pkgInfo.packageName,
        label = label,
        isSystemApp = isSystem,
        isGame = isGame || looksLikeGamePackage(pkgInfo.packageName),
        versionName = pkgInfo.versionName ?: "—",
      )
    }.sortedWith(compareBy<InstalledAppInfo> { it.isSystemApp }.thenBy { it.label.lowercase() })
  }

  private fun looksLikeGamePackage(packageName: String): Boolean {
    val lower = packageName.lowercase()
    return lower.contains("pubg") ||
      lower.contains("callofduty") ||
      lower.contains("freefire") ||
      lower.contains("genshin") ||
      lower.contains("fortnite") ||
      lower.contains("gameloft") ||
      lower.contains("codm") ||
      lower.contains("warzone") ||
      lower.contains("wildrift") ||
      lower.contains("standoff") ||
      lower.contains("arena") ||
      lower.contains("game")
  }

  companion object {
    private const val UNLINKED_MARKER = "__NONE__"

    @Volatile
    private var instance: SpoofRepository? = null

    fun getInstance(context: Context): SpoofRepository {
      return instance ?: synchronized(this) {
        instance ?: SpoofRepository(context.applicationContext).also { instance = it }
      }
    }
  }
}

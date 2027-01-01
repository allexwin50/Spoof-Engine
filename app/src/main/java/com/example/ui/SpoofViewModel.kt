package com.example.ui

import android.app.Application
import android.os.Build
import android.os.Bundle
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.InstalledAppInfo
import com.example.data.PersistenceChannel
import com.example.data.SettingsGlobalBridge
import com.example.data.SpoofConfig
import com.example.data.SpoofProfile
import com.example.data.SpoofPropParser
import com.example.data.SpoofRepository
import com.example.data.SystemPropReader
import com.example.provider.SpoofPropContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppFilter(@StringRes val labelRes: Int) {
  ALL(R.string.filter_all),
  LINKED(R.string.filter_linked),
  GAMES(R.string.filter_games),
  USER(R.string.filter_user),
  SYSTEM(R.string.filter_system),
}

enum class FrameworkExecutionState {
  CONFIRMED_BY_FRAMEWORK,
  CONFIRMED_SELF_CHECK,
  WAITING_HEARTBEAT,
}

enum class DataSourceOrigin(@StringRes val labelRes: Int) {
  SETTINGS_GLOBAL(R.string.origin_settings_global),
  CONTENT_PROVIDER(R.string.origin_content_provider),
  PRODUCT_PROP(R.string.origin_product_prop),
  BUNDLED_DEFAULT(R.string.origin_bundled_default),
}

data class FrameworkStatusReport(
  val executionState: FrameworkExecutionState = FrameworkExecutionState.WAITING_HEARTBEAT,
  val activeSource: DataSourceOrigin = DataSourceOrigin.BUNDLED_DEFAULT,
  val reportedByFramework: Boolean = false,
  val settingsGlobalHasPayload: Boolean = false,
  val settingsGlobalInSync: Boolean = false,
  val providerIpcReady: Boolean = false,
  val providerProfilesCount: Int = 0,
  val providerMappingsCount: Int = 0,
  val productFileReadable: Boolean = false,
  val lastPackage: String? = null,
  val lastProfile: String? = null,
  val lastTimestampMs: Long? = null,
  val checkedAtMs: Long = 0L,
)

data class SpoofUiState(
  val config: SpoofConfig = SpoofConfig(),
  val installedApps: List<InstalledAppInfo> = emptyList(),
  val isLoadingApps: Boolean = true,
  val searchQuery: String = "",
  val selectedFilter: AppFilter = AppFilter.ALL,
  val isBusy: Boolean = false,
  val statusMessage: String? = null,
  val frameworkStatus: FrameworkStatusReport = FrameworkStatusReport(),
) {
  val hasSystemGlobalAccess: Boolean
    get() = PersistenceChannel.SETTINGS_GLOBAL in config.activeChannels

  val filteredApps: List<InstalledAppInfo>
    get() {
      val query = searchQuery.trim().lowercase()
      return installedApps.filter { app ->
        val matchesFilter = when (selectedFilter) {
          AppFilter.ALL -> true
          AppFilter.LINKED -> config.mappings.containsKey(app.packageName)
          AppFilter.GAMES -> app.isGame
          AppFilter.USER -> !app.isSystemApp
          AppFilter.SYSTEM -> app.isSystemApp
        }
        val matchesQuery = query.isEmpty() ||
          app.label.lowercase().contains(query) ||
          app.packageName.lowercase().contains(query) ||
          (config.mappings[app.packageName]?.lowercase()?.contains(query) == true)
        matchesFilter && matchesQuery
      }
    }
}

class SpoofViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = SpoofRepository.getInstance(application)

  private val installedAppsFlow = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
  private val isLoadingAppsFlow = MutableStateFlow(true)
  private val searchQueryFlow = MutableStateFlow("")
  private val selectedFilterFlow = MutableStateFlow(AppFilter.ALL)
  private val isBusyFlow = MutableStateFlow(false)
  private val statusMessageFlow = MutableStateFlow<String?>(null)
  private val frameworkStatusFlow = MutableStateFlow(FrameworkStatusReport())

  private data class AuxState(
    val apps: List<InstalledAppInfo>,
    val loadingApps: Boolean,
    val query: String,
    val filter: AppFilter,
    val busy: Boolean,
    val message: String?,
    val frameworkStatus: FrameworkStatusReport,
  )

  private val auxFlow = combine(
    installedAppsFlow,
    isLoadingAppsFlow,
    searchQueryFlow,
    selectedFilterFlow,
  ) { apps, loading, query, filter ->
    AuxState(apps, loading, query, filter, false, null, FrameworkStatusReport())
  }.combine(
    combine(isBusyFlow, statusMessageFlow, frameworkStatusFlow) { busy, msg, fw ->
      Triple(busy, msg, fw)
    }
  ) { base, extra ->
    base.copy(busy = extra.first, message = extra.second, frameworkStatus = extra.third)
  }

  val uiState: StateFlow<SpoofUiState> = combine(repository.config, auxFlow) { config, aux ->
    SpoofUiState(
      config = config,
      installedApps = aux.apps,
      isLoadingApps = aux.loadingApps,
      searchQuery = aux.query,
      selectedFilter = aux.filter,
      isBusy = aux.busy,
      statusMessage = aux.message,
      frameworkStatus = aux.frameworkStatus,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = SpoofUiState(
      config = repository.getCurrentConfigSnapshot(),
    ),
  )

  init {
    refreshEnvironment()
  }

  private fun str(@StringRes resId: Int, vararg args: Any): String =
    getApplication<Application>().getString(resId, *args)

  fun refreshEnvironment() {
    viewModelScope.launch {
      isLoadingAppsFlow.value = true
      val apps = repository.loadInstalledApps()
      installedAppsFlow.value = apps
      isLoadingAppsFlow.value = false
      repository.reloadSystemCatalog()
      refreshFrameworkStatus()
    }
  }

  fun setSearchQuery(query: String) {
    searchQueryFlow.value = query
  }

  fun setFilter(filter: AppFilter) {
    selectedFilterFlow.value = filter
  }

  fun linkAppToProfile(packageName: String, appLabel: String?, profileId: String) {
    repository.setAppMapping(packageName, appLabel, profileId)
    statusMessageFlow.value = str(R.string.msg_linked_app, packageName, profileId)
    refreshFrameworkStatus()
  }

  fun unlinkApp(packageName: String) {
    repository.setAppMapping(packageName, null, null)
    statusMessageFlow.value = str(R.string.msg_unlinked_app, packageName)
    refreshFrameworkStatus()
  }

  fun saveTemporaryProfile(profile: SpoofProfile, originalId: String? = null) {
    val saved = repository.saveTemporaryProfile(profile, originalId)
    statusMessageFlow.value = if (saved) {
      str(R.string.msg_temp_saved, profile.id)
    } else {
      str(R.string.msg_invalid_profile_id)
    }
    if (saved) refreshFrameworkStatus()
  }

  fun deleteTemporaryProfile(profileId: String) {
    val deleted = repository.deleteTemporaryProfile(profileId)
    statusMessageFlow.value = if (deleted) {
      str(R.string.msg_temp_deleted, profileId)
    } else {
      str(R.string.msg_fixed_cannot_delete, SystemPropReader.SYSTEM_PROP_PATH)
    }
    if (deleted) refreshFrameworkStatus()
  }

  fun reloadFromSystemProp() {
    viewModelScope.launch {
      isBusyFlow.value = true
      val result = repository.reloadSystemCatalog()
      isBusyFlow.value = false
      statusMessageFlow.value = result.fold(
        onSuccess = { cfg ->
          val fixedCount = cfg.profiles.count { it.isFixedSystem }
          str(R.string.msg_catalog_reloaded, SystemPropReader.SYSTEM_PROP_PATH, fixedCount)
        },
        onFailure = {
          str(R.string.msg_using_default_catalog, it.message.orEmpty())
        },
      )
      refreshFrameworkStatus()
    }
  }

  fun syncDynamicChannels() {
    viewModelScope.launch {
      isBusyFlow.value = true
      val message = repository.syncDynamicChannels()
      isBusyFlow.value = false
      statusMessageFlow.value = message
      refreshFrameworkStatus()
    }
  }

  fun resetToSystemDefaults() {
    viewModelScope.launch {
      isBusyFlow.value = true
      val (cfg, settingsOk) = repository.resetToSystemDefaults()
      isBusyFlow.value = false
      statusMessageFlow.value = if (settingsOk) {
        str(R.string.msg_reset_defaults_global, cfg.mappings.size)
      } else {
        str(R.string.msg_reset_defaults_provider, cfg.mappings.size)
      }
      refreshFrameworkStatus()
    }
  }

  fun refreshFrameworkStatus() {
    viewModelScope.launch {
      val report = withContext(Dispatchers.IO) {
        val app = getApplication<Application>()
        val config = repository.getCurrentConfigSnapshot()
        val expectedRaw = SpoofPropParser.serialize(config).trim()

        val liveGlobal = SettingsGlobalBridge.readLiveProp(app)?.trim()
        val globalHasPayload = !liveGlobal.isNullOrEmpty()
        val globalInSync = globalHasPayload && liveGlobal == expectedRaw

        val pingBundle: Bundle? = runCatching {
          app.contentResolver.call(
            SpoofPropContract.CONTENT_URI,
            SpoofPropContract.METHOD_PING,
            null,
            null,
          )
        }.getOrNull()
        val providerReady = pingBundle?.getBoolean("ready", false) == true
        val profilesCount = pingBundle?.getInt("profiles_count", config.profiles.size)
          ?: config.profiles.size
        val mappingsCount = pingBundle?.getInt("mappings_count", config.mappings.size)
          ?: config.mappings.size

        val productReadable = SystemPropReader.readSystemPropSync() != null

        val telemetry = SettingsGlobalBridge.readFrameworkTelemetry(app)
        val selfProfile = config.resolveProfileForPackage(app.packageName)
        val selfCheckMatched = selfProfile != null && listOfNotNull(
          selfProfile.model.takeIf { it.isNotBlank() }?.let { Build.MODEL == it },
          selfProfile.manufacturer.takeIf { it.isNotBlank() }?.let { Build.MANUFACTURER == it },
          selfProfile.brand.takeIf { it.isNotBlank() }?.let { Build.BRAND == it },
        ).let { checks -> checks.isNotEmpty() && checks.all { it } }

        val executionState = when {
          telemetry.hasHeartbeat -> FrameworkExecutionState.CONFIRMED_BY_FRAMEWORK
          selfCheckMatched -> FrameworkExecutionState.CONFIRMED_SELF_CHECK
          else -> FrameworkExecutionState.WAITING_HEARTBEAT
        }

        val fwOrigin = when (telemetry.source?.lowercase()) {
          "settings_global", "global" -> DataSourceOrigin.SETTINGS_GLOBAL
          "content_provider", "provider", "ipc" -> DataSourceOrigin.CONTENT_PROVIDER
          "product_prop", "product", "file" -> DataSourceOrigin.PRODUCT_PROP
          else -> null
        }

        val activeOrigin = fwOrigin ?: when {
          globalHasPayload -> DataSourceOrigin.SETTINGS_GLOBAL
          providerReady -> DataSourceOrigin.CONTENT_PROVIDER
          productReadable -> DataSourceOrigin.PRODUCT_PROP
          else -> DataSourceOrigin.BUNDLED_DEFAULT
        }

        FrameworkStatusReport(
          executionState = executionState,
          activeSource = activeOrigin,
          reportedByFramework = fwOrigin != null,
          settingsGlobalHasPayload = globalHasPayload,
          settingsGlobalInSync = globalInSync,
          providerIpcReady = providerReady,
          providerProfilesCount = profilesCount,
          providerMappingsCount = mappingsCount,
          productFileReadable = productReadable,
          lastPackage = telemetry.lastPackage ?: if (selfCheckMatched) app.packageName else null,
          lastProfile = telemetry.lastProfile ?: if (selfCheckMatched) selfProfile?.id else null,
          lastTimestampMs = telemetry.lastTimestampMs,
          checkedAtMs = System.currentTimeMillis(),
        )
      }
      frameworkStatusFlow.value = report
    }
  }

  fun clearMessage() {
    statusMessageFlow.value = null
  }
}

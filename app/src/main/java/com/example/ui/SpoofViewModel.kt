package com.example.ui

import android.app.Application
import android.os.Bundle
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.InstalledAppInfo
import com.example.data.PersistenceChannel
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

data class ProviderTestResult(
  val packageName: String,
  val matched: Boolean,
  val profileId: String?,
  val props: Map<String, String>,
)

data class SpoofUiState(
  val config: SpoofConfig = SpoofConfig(),
  val installedApps: List<InstalledAppInfo> = emptyList(),
  val isLoadingApps: Boolean = true,
  val searchQuery: String = "",
  val selectedFilter: AppFilter = AppFilter.ALL,
  val isBusy: Boolean = false,
  val statusMessage: String? = null,
  val providerTestResult: ProviderTestResult? = null,
  val rawPropText: String = "",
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
  private val providerTestFlow = MutableStateFlow<ProviderTestResult?>(null)

  private data class AuxState(
    val apps: List<InstalledAppInfo>,
    val loadingApps: Boolean,
    val query: String,
    val filter: AppFilter,
    val busy: Boolean,
    val message: String?,
    val testResult: ProviderTestResult?,
  )

  private val auxFlow = combine(
    installedAppsFlow,
    isLoadingAppsFlow,
    searchQueryFlow,
    selectedFilterFlow,
  ) { apps, loading, query, filter ->
    AuxState(apps, loading, query, filter, false, null, null)
  }.combine(
    combine(isBusyFlow, statusMessageFlow, providerTestFlow) { busy, msg, test ->
      Triple(busy, msg, test)
    }
  ) { base, extra ->
    base.copy(busy = extra.first, message = extra.second, testResult = extra.third)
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
      providerTestResult = aux.testResult,
      rawPropText = SpoofPropParser.serialize(config),
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = SpoofUiState(
      config = repository.getCurrentConfigSnapshot(),
      rawPropText = repository.getRawPropText(),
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
  }

  fun unlinkApp(packageName: String) {
    repository.setAppMapping(packageName, null, null)
    statusMessageFlow.value = str(R.string.msg_unlinked_app, packageName)
  }

  fun saveTemporaryProfile(profile: SpoofProfile, originalId: String? = null) {
    val saved = repository.saveTemporaryProfile(profile, originalId)
    statusMessageFlow.value = if (saved) {
      str(R.string.msg_temp_saved, profile.id)
    } else {
      str(R.string.msg_invalid_profile_id)
    }
  }

  fun deleteTemporaryProfile(profileId: String) {
    val deleted = repository.deleteTemporaryProfile(profileId)
    statusMessageFlow.value = if (deleted) {
      str(R.string.msg_temp_deleted, profileId)
    } else {
      str(R.string.msg_fixed_cannot_delete, SystemPropReader.SYSTEM_PROP_PATH)
    }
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
    }
  }

  fun syncDynamicChannels() {
    viewModelScope.launch {
      isBusyFlow.value = true
      val message = repository.syncDynamicChannels()
      isBusyFlow.value = false
      statusMessageFlow.value = message
    }
  }

  fun importRawProp(rawContent: String) {
    if (rawContent.isBlank()) {
      statusMessageFlow.value = str(R.string.msg_empty_prop)
      return
    }
    val parsed = repository.importDynamicRaw(rawContent)
    val tempCount = parsed.profiles.count { !it.isFixedSystem }
    statusMessageFlow.value = str(R.string.msg_imported_summary, tempCount, parsed.mappings.size)
  }

  fun clearDynamicState() {
    repository.clearDynamicState()
    statusMessageFlow.value = str(R.string.msg_dynamic_cleared)
  }

  fun testProviderLookup(packageName: String) {
    viewModelScope.launch {
      val result = withContext(Dispatchers.IO) {
        val resolver = getApplication<Application>().contentResolver
        val response: Bundle? = runCatching {
          resolver.call(
            SpoofPropContract.CONTENT_URI,
            SpoofPropContract.METHOD_GET_PROPS_FOR_PACKAGE,
            packageName,
            null,
          )
        }.getOrNull()

        if (response == null) {
          ProviderTestResult(packageName, false, null, emptyMap())
        } else {
          val matched = response.getBoolean("matched", false)
          val profileId = response.getString("profile")
          val props = linkedMapOf<String, String>()
          response.keySet().sorted().forEach { key ->
            if (key != "matched" && key != "package_name" && key != "profile") {
              val value = response.getString(key)
              if (!value.isNullOrBlank()) {
                props[key] = value
              }
            }
          }
          ProviderTestResult(packageName, matched, profileId, props)
        }
      }
      providerTestFlow.value = result
    }
  }

  fun clearMessage() {
    statusMessageFlow.value = null
  }
}

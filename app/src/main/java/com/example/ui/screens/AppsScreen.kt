package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.InstalledAppInfo
import com.example.data.PersistenceChannel
import com.example.data.SpoofProfile
import com.example.ui.AppFilter
import com.example.ui.SpoofUiState
import com.example.ui.components.GlassCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
  uiState: SpoofUiState,
  onSearchChange: (String) -> Unit,
  onFilterSelect: (AppFilter) -> Unit,
  onLinkApp: (packageName: String, label: String?, profileId: String) -> Unit,
  onUnlinkApp: (packageName: String) -> Unit,
  onReloadSystemProp: () -> Unit,
  onSyncDynamicChannels: () -> Unit,
  onResetDefaults: () -> Unit,
  onRefreshApps: () -> Unit,
  modifier: Modifier = Modifier,
  bottomOverlayPadding: Dp = 0.dp,
) {
  val context = LocalContext.current
  var selectedAppForPicker by remember { mutableStateOf<InstalledAppInfo?>(null) }
  var showManualLinkDialog by remember { mutableStateOf(false) }
  var showResetConfirmDialog by remember { mutableStateOf(false) }

  val filteredApps = remember(uiState.filteredApps) { uiState.filteredApps }
  val fixedCount = remember(uiState.config.profiles) {
    uiState.config.profiles.count { it.isFixedSystem }
  }
  val tempCount = remember(uiState.config.profiles) {
    uiState.config.profiles.count { !it.isFixedSystem }
  }

  Column(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = 8.dp,
        bottom = 24.dp + bottomOverlayPadding,
      ),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "telemetry_header") {
        MonetTelemetryHeader(
          linkedCount = uiState.config.mappings.size,
          fixedProfilesCount = fixedCount,
          tempProfilesCount = tempCount,
          activeChannels = uiState.config.activeChannels,
          hasSystemGlobalAccess = uiState.hasSystemGlobalAccess,
          isBusy = uiState.isBusy,
          sourceLabel = stringResource(uiState.config.sourceType.labelRes),
          onReloadSystemProp = onReloadSystemProp,
          onSyncDynamicChannels = onSyncDynamicChannels,
          onResetDefaults = { showResetConfirmDialog = true },
          onOpenManualLink = { showManualLinkDialog = true },
        )
      }

      item(key = "search_bar") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
              .weight(1f)
              .testTag("search_apps_input"),
            placeholder = { Text(stringResource(R.string.search_apps_hint)) },
            leadingIcon = {
              Icon(Icons.Default.Search, contentDescription = stringResource(R.string.cd_search))
            },
            trailingIcon = {
              if (uiState.searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }) {
                  Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.cd_clear_search),
                  )
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.50f),
            ),
          )
          GlassCard(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .size(54.dp)
              .clip(RoundedCornerShape(16.dp))
              .clickable(onClick = onRefreshApps)
              .testTag("refresh_apps_button"),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = stringResource(R.string.cd_refresh_apps),
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }

      item(key = "filter_chips") {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          contentPadding = PaddingValues(vertical = 2.dp),
        ) {
          items(AppFilter.entries) { filter ->
            val selected = uiState.selectedFilter == filter
            FilterChip(
              selected = selected,
              onClick = { onFilterSelect(filter) },
              label = { Text(stringResource(filter.labelRes)) },
              shape = RoundedCornerShape(12.dp),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
              modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
            )
          }
        }
      }

      if (uiState.isLoadingApps) {
        item(key = "loading_apps") {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 48.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
              Text(
                stringResource(R.string.scanning_apps),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else if (filteredApps.isEmpty()) {
        item(key = "empty_apps") {
          EmptyAppsState(
            query = uiState.searchQuery,
            onClearSearch = {
              onSearchChange("")
              onFilterSelect(AppFilter.ALL)
            },
          )
        }
      } else {
        items(filteredApps, key = { it.packageName }) { app ->
          val linkedProfileId = uiState.config.mappings[app.packageName]
          val linkedProfile = uiState.config.findProfile(linkedProfileId)
          AppMappingGlassCard(
            app = app,
            linkedProfileId = linkedProfileId,
            linkedProfile = linkedProfile,
            onClick = { selectedAppForPicker = app },
          )
        }
      }
    }
  }

  val pickerApp = selectedAppForPicker
  if (pickerApp != null) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentProfileId = uiState.config.mappings[pickerApp.packageName]
    ModalBottomSheet(
      onDismissRequest = { selectedAppForPicker = null },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
      ProfilePickerSheetContent(
        app = pickerApp,
        profiles = uiState.config.profiles,
        currentProfileId = currentProfileId,
        onSelectProfile = { profileId ->
          onLinkApp(pickerApp.packageName, pickerApp.label, profileId)
          selectedAppForPicker = null
        },
        onUnlink = {
          onUnlinkApp(pickerApp.packageName)
          selectedAppForPicker = null
        },
        onOpenAppInfo = {
          runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
              data = Uri.fromParts("package", pickerApp.packageName, null)
            }
            context.startActivity(intent)
          }
        },
      )
    }
  }

  if (showManualLinkDialog) {
    ManualPackageLinkDialog(
      profiles = uiState.config.profiles,
      onDismiss = { showManualLinkDialog = false },
      onConfirm = { pkg, label, profileId ->
        onLinkApp(pkg, label.ifBlank { null }, profileId)
        showManualLinkDialog = false
      },
    )
  }

  if (showResetConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showResetConfirmDialog = false },
      title = { Text(stringResource(R.string.reset_defaults_dialog_title)) },
      text = { Text(stringResource(R.string.reset_defaults_dialog_body)) },
      confirmButton = {
        Button(
          onClick = {
            showResetConfirmDialog = false
            onResetDefaults()
          },
          modifier = Modifier.testTag("confirm_reset_defaults_button"),
        ) {
          Text(stringResource(R.string.btn_reset_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirmDialog = false }) {
          Text(stringResource(R.string.btn_cancel))
        }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonetTelemetryHeader(
  linkedCount: Int,
  fixedProfilesCount: Int,
  tempProfilesCount: Int,
  activeChannels: Set<PersistenceChannel>,
  hasSystemGlobalAccess: Boolean,
  isBusy: Boolean,
  sourceLabel: String,
  onReloadSystemProp: () -> Unit,
  onSyncDynamicChannels: () -> Unit,
  onResetDefaults: () -> Unit,
  onOpenManualLink: () -> Unit,
) {
  GlassCard(
    shape = RoundedCornerShape(24.dp),
    highlighted = true,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary),
          )
          Text(
            text = stringResource(R.string.provider_active_badge),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = if (hasSystemGlobalAccess) {
            MaterialTheme.colorScheme.secondaryContainer
          } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
          },
          contentColor = if (hasSystemGlobalAccess) {
            MaterialTheme.colorScheme.onSecondaryContainer
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Default.VerifiedUser,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
              tint = if (hasSystemGlobalAccess) {
                MaterialTheme.colorScheme.onSecondaryContainer
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
            Text(
              text = stringResource(
                if (hasSystemGlobalAccess) R.string.badge_system_priv else R.string.badge_provider_ipc
              ),
              style = MaterialTheme.typography.labelSmall,
              color = if (hasSystemGlobalAccess) {
                MaterialTheme.colorScheme.onSecondaryContainer
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TelemetryStatPill(
          title = stringResource(R.string.stat_linked),
          value = linkedCount.toString(),
          subtitle = stringResource(R.string.stat_linked_sub),
          modifier = Modifier.weight(1f),
        )
        TelemetryStatPill(
          title = stringResource(R.string.stat_fixed),
          value = fixedProfilesCount.toString(),
          subtitle = stringResource(R.string.stat_fixed_sub),
          modifier = Modifier.weight(1f),
        )
        TelemetryStatPill(
          title = stringResource(R.string.stat_temp),
          value = tempProfilesCount.toString(),
          subtitle = stringResource(R.string.stat_temp_sub),
          modifier = Modifier.weight(1f),
        )
      }

      Text(
        text = stringResource(R.string.catalog_label, sourceLabel),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        activeChannels.forEach { channel ->
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
            contentColor = MaterialTheme.colorScheme.onSurface,
          ) {
            Text(
              text = stringResource(channel.labelRes),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = onReloadSystemProp,
          enabled = !isBusy,
          modifier = Modifier
            .weight(1f)
            .testTag("reload_system_prop_button"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        ) {
          Icon(Icons.Default.Memory, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.btn_read_product), maxLines = 1)
        }
        Button(
          onClick = onSyncDynamicChannels,
          enabled = !isBusy,
          modifier = Modifier
            .weight(1f)
            .testTag("sync_channels_button"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        ) {
          Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.btn_sync), maxLines = 1)
        }
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
          contentColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenManualLink)
            .testTag("manual_link_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.AddLink,
              contentDescription = stringResource(R.string.cd_manual_link),
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      OutlinedButton(
        onClick = onResetDefaults,
        enabled = !isBusy,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("reset_defaults_button"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
      ) {
        Icon(
          imageVector = Icons.Default.RestartAlt,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.btn_reset_defaults), maxLines = 1)
      }
    }
  }
}

@Composable
private fun TelemetryStatPill(
  title: String,
  value: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun AppMappingGlassCard(
  app: InstalledAppInfo,
  linkedProfileId: String?,
  linkedProfile: SpoofProfile?,
  onClick: () -> Unit,
) {
  val isLinked = linkedProfileId != null
  GlassCard(
    shape = RoundedCornerShape(20.dp),
    highlighted = isLinked,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onClick)
      .testTag("app_card_${app.packageName}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AppPackageIcon(packageName = app.packageName)

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = app.label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (app.isGame) {
            Icon(
              imageVector = Icons.Default.SportsEsports,
              contentDescription = stringResource(R.string.cd_game_badge),
              modifier = Modifier.size(15.dp),
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
        Text(
          text = app.packageName,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        AnimatedVisibility(visible = isLinked) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f),
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(top = 4.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Text(
                text = linkedProfile?.displayName ?: linkedProfileId.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      if (!isLinked) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
          contentColor = MaterialTheme.colorScheme.primary,
        ) {
          Text(
            text = stringResource(R.string.btn_link),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun AppPackageIcon(packageName: String) {
  val context = LocalContext.current
  val iconBitmap by produceState<ImageBitmap?>(initialValue = null, packageName) {
    value = withContext(Dispatchers.IO) {
      runCatching {
        val drawable = context.packageManager.getApplicationIcon(packageName)
        drawableToBitmap(drawable).asImageBitmap()
      }.getOrNull()
    }
  }

  Box(
    modifier = Modifier
      .size(48.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)),
    contentAlignment = Alignment.Center,
  ) {
    val bmp = iconBitmap
    if (bmp != null) {
      Image(
        bitmap = bmp,
        contentDescription = stringResource(R.string.cd_app_icon, packageName),
        modifier = Modifier.size(40.dp),
      )
    } else {
      Icon(
        imageVector = Icons.Default.Apps,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
  if (drawable is BitmapDrawable && drawable.bitmap != null) {
    return drawable.bitmap
  }
  val width = drawable.intrinsicWidth.coerceAtLeast(96)
  val height = drawable.intrinsicHeight.coerceAtLeast(96)
  val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(bitmap)
  drawable.setBounds(0, 0, canvas.width, canvas.height)
  drawable.draw(canvas)
  return bitmap
}

@Composable
private fun ProfilePickerSheetContent(
  app: InstalledAppInfo,
  profiles: List<SpoofProfile>,
  currentProfileId: String?,
  onSelectProfile: (String) -> Unit,
  onUnlink: () -> Unit,
  onOpenAppInfo: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp)
      .padding(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AppPackageIcon(app.packageName)
      Column(modifier = Modifier.weight(1f)) {
        Text(app.label, style = MaterialTheme.typography.titleLarge)
        Text(
          app.packageName,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (currentProfileId != null) {
        OutlinedButton(
          onClick = onUnlink,
          modifier = Modifier.weight(1f),
          colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.error,
          ),
        ) {
          Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.btn_remove_spoof))
        }
      }
      FilledTonalButton(
        onClick = onOpenAppInfo,
        modifier = Modifier.weight(1f),
      ) {
        Icon(
          Icons.AutoMirrored.Filled.OpenInNew,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.btn_app_info))
      }
    }

    Text(
      text = stringResource(R.string.available_profiles_title),
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.primary,
    )

    val selectableProfiles = remember(profiles) { profiles.filterNot { it.isEmptyTemplate } }

    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .height(340.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(selectableProfiles, key = { it.id }) { profile ->
        val isSelected = profile.id == currentProfileId
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
          },
          contentColor = if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurface
          },
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onSelectProfile(profile.id) },
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = profile.displayName,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  } else {
                    MaterialTheme.colorScheme.onSurface
                  },
                )
                if (profile.isFixedSystem) {
                  Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = stringResource(R.string.cd_fixed_profile),
                    modifier = Modifier.size(13.dp),
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              Text(
                text = "[profile.${profile.id}] • ${profile.summaryLine()}",
                style = MaterialTheme.typography.bodySmall,
                color = if (isSelected) {
                  MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
              )
            }
            if (isSelected) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = stringResource(R.string.cd_active_profile),
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyAppsState(
  query: String,
  onClearSearch: () -> Unit,
) {
  GlassCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Default.Apps,
        contentDescription = null,
        modifier = Modifier.size(44.dp),
        tint = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = if (query.isBlank()) {
          stringResource(R.string.empty_filter_title)
        } else {
          stringResource(R.string.empty_search_title, query)
        },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.empty_apps_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      TextButton(onClick = onClearSearch) {
        Text(stringResource(R.string.btn_show_all_apps))
      }
    }
  }
}

@Composable
private fun ManualPackageLinkDialog(
  profiles: List<SpoofProfile>,
  onDismiss: () -> Unit,
  onConfirm: (packageName: String, label: String, profileId: String) -> Unit,
) {
  val selectableProfiles = remember(profiles) { profiles.filterNot { it.isEmptyTemplate } }
  var packageName by remember { mutableStateOf("") }
  var label by remember { mutableStateOf("") }
  var selectedProfileId by remember { mutableStateOf(selectableProfiles.firstOrNull()?.id.orEmpty()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.manual_link_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          stringResource(R.string.manual_link_desc),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = packageName,
          onValueChange = { packageName = it.trim() },
          label = { Text(stringResource(R.string.label_package_name)) },
          placeholder = { Text(stringResource(R.string.hint_package_name)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text(stringResource(R.string.label_comment_optional)) },
          placeholder = { Text(stringResource(R.string.hint_comment_optional)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.label_profile), style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(selectableProfiles, key = { it.id }) { profile ->
            FilterChip(
              selected = selectedProfileId == profile.id,
              onClick = { selectedProfileId = profile.id },
              label = { Text(profile.displayName) },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(packageName, label, selectedProfileId) },
        enabled = packageName.contains(".") && selectedProfileId.isNotBlank(),
      ) {
        Text(stringResource(R.string.btn_link))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.btn_cancel))
      }
    },
  )
}

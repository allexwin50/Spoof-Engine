package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SettingsGlobalBridge
import com.example.data.SystemPropReader
import com.example.provider.SpoofPropContract
import com.example.ui.DataSourceOrigin
import com.example.ui.FrameworkExecutionState
import com.example.ui.FrameworkStatusReport
import com.example.ui.SpoofUiState
import com.example.ui.components.GlassCard
import java.text.DateFormat
import java.util.Date

@Composable
fun ProviderCoherenceScreen(
  uiState: SpoofUiState,
  onRefreshStatus: () -> Unit,
  modifier: Modifier = Modifier,
  bottomOverlayPadding: Dp = 0.dp,
) {
  val report = uiState.frameworkStatus

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = 16.dp,
      end = 16.dp,
      top = 8.dp,
      bottom = 24.dp + bottomOverlayPadding,
    ),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "framework_execution_card") {
      FrameworkExecutionStatusCard(report = report)
    }

    item(key = "active_source_card") {
      ActiveDataSourceCard(report = report)
    }

    item(key = "refresh_status_button") {
      Button(
        onClick = onRefreshStatus,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("refresh_framework_status_button"),
        contentPadding = PaddingValues(vertical = 14.dp),
      ) {
        Icon(
          imageVector = Icons.Default.Refresh,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.btn_refresh_status))
      }
    }
  }
}

@Composable
private fun FrameworkExecutionStatusCard(report: FrameworkStatusReport) {
  val confirmed = report.executionState != FrameworkExecutionState.WAITING_HEARTBEAT

  val statusIcon = if (confirmed) Icons.Default.CheckCircle else Icons.Default.Schedule
  val statusTint = if (confirmed) {
    MaterialTheme.colorScheme.secondary
  } else {
    MaterialTheme.colorScheme.tertiary
  }
  val badgeContainer = if (confirmed) {
    MaterialTheme.colorScheme.secondaryContainer
  } else {
    MaterialTheme.colorScheme.tertiaryContainer
  }
  val badgeContent = if (confirmed) {
    MaterialTheme.colorScheme.onSecondaryContainer
  } else {
    MaterialTheme.colorScheme.onTertiaryContainer
  }

  val headlineRes = when (report.executionState) {
    FrameworkExecutionState.CONFIRMED_BY_FRAMEWORK -> R.string.fw_status_active_title
    FrameworkExecutionState.CONFIRMED_SELF_CHECK -> R.string.fw_status_self_title
    FrameworkExecutionState.WAITING_HEARTBEAT -> R.string.fw_status_waiting_title
  }
  val descRes = when (report.executionState) {
    FrameworkExecutionState.CONFIRMED_BY_FRAMEWORK -> R.string.fw_status_active_desc
    FrameworkExecutionState.CONFIRMED_SELF_CHECK -> R.string.fw_status_self_desc
    FrameworkExecutionState.WAITING_HEARTBEAT -> R.string.fw_status_waiting_desc
  }
  val badgeTextRes = when (report.executionState) {
    FrameworkExecutionState.CONFIRMED_BY_FRAMEWORK -> R.string.fw_badge_active
    FrameworkExecutionState.CONFIRMED_SELF_CHECK -> R.string.fw_badge_verified
    FrameworkExecutionState.WAITING_HEARTBEAT -> R.string.fw_badge_waiting
  }

  val formattedTime = remember(report.lastTimestampMs) {
    report.lastTimestampMs?.takeIf { it > 0L }?.let { ts ->
      DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(Date(ts))
    }
  }

  GlassCard(
    shape = RoundedCornerShape(24.dp),
    highlighted = confirmed,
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
        Text(
          text = stringResource(R.string.fw_section_execution),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = badgeContainer,
          contentColor = badgeContent,
        ) {
          Text(
            text = stringResource(badgeTextRes),
            style = MaterialTheme.typography.labelSmall,
            color = badgeContent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = statusIcon,
          contentDescription = null,
          tint = statusTint,
          modifier = Modifier.size(34.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(headlineRes),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (confirmed) {
              MaterialTheme.colorScheme.onPrimaryContainer
            } else {
              MaterialTheme.colorScheme.onSurface
            },
          )
          Text(
            text = stringResource(descRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (report.lastPackage != null || report.lastProfile != null || formattedTime != null) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
          contentColor = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (report.lastPackage != null) {
              DetailRow(
                label = stringResource(R.string.fw_label_last_app),
                value = report.lastPackage,
              )
            }
            if (report.lastProfile != null) {
              DetailRow(
                label = stringResource(R.string.fw_label_last_profile),
                value = report.lastProfile,
              )
            }
            if (formattedTime != null) {
              DetailRow(
                label = stringResource(R.string.fw_label_last_time),
                value = formattedTime,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ActiveDataSourceCard(report: FrameworkStatusReport) {
  val originIcon = when (report.activeSource) {
    DataSourceOrigin.SETTINGS_GLOBAL -> Icons.Default.Settings
    DataSourceOrigin.CONTENT_PROVIDER -> Icons.Default.Hub
    DataSourceOrigin.PRODUCT_PROP -> Icons.Default.Folder
    DataSourceOrigin.BUNDLED_DEFAULT -> Icons.Default.ErrorOutline
  }

  GlassCard(
    shape = RoundedCornerShape(24.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.fw_section_source),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = originIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = stringResource(report.activeSource.labelRes),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = stringResource(
                if (report.reportedByFramework) {
                  R.string.fw_source_reported_by_fw
                } else {
                  R.string.fw_source_detected_channel
                }
              ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SourceChannelRow(
          icon = Icons.Default.Settings,
          title = stringResource(R.string.origin_settings_global),
          subtitle = SettingsGlobalBridge.KEY_LIVE_PROP,
          isActive = report.activeSource == DataSourceOrigin.SETTINGS_GLOBAL,
          statusText = stringResource(
            when {
              report.settingsGlobalInSync -> R.string.channel_state_synced
              report.settingsGlobalHasPayload -> R.string.channel_state_present
              else -> R.string.channel_state_unavailable
            }
          ),
          isOk = report.settingsGlobalHasPayload,
        )

        SourceChannelRow(
          icon = Icons.Default.Hub,
          title = stringResource(R.string.origin_content_provider),
          subtitle = SpoofPropContract.AUTHORITY,
          isActive = report.activeSource == DataSourceOrigin.CONTENT_PROVIDER,
          statusText = if (report.providerIpcReady) {
            stringResource(
              R.string.channel_state_provider_ok,
              report.providerProfilesCount,
              report.providerMappingsCount,
            )
          } else {
            stringResource(R.string.channel_state_unavailable)
          },
          isOk = report.providerIpcReady,
        )

        SourceChannelRow(
          icon = Icons.Default.Folder,
          title = stringResource(R.string.origin_product_prop),
          subtitle = SystemPropReader.SYSTEM_PROP_PATH,
          isActive = report.activeSource == DataSourceOrigin.PRODUCT_PROP,
          statusText = stringResource(
            if (report.productFileReadable) {
              R.string.channel_state_readable
            } else {
              R.string.channel_state_not_found
            }
          ),
          isOk = report.productFileReadable,
        )
      }
    }
  }
}

@Composable
private fun SourceChannelRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  isActive: Boolean,
  statusText: String,
  isOk: Boolean,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isActive) 0.85f else 0.55f),
    contentColor = MaterialTheme.colorScheme.onSurface,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (isActive) {
          MaterialTheme.colorScheme.primary
        } else {
          MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = Modifier.size(20.dp),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        if (isActive) {
          Text(
            text = stringResource(R.string.channel_badge_in_use),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Text(
          text = statusText,
          style = MaterialTheme.typography.labelSmall,
          color = if (isOk) {
            MaterialTheme.colorScheme.secondary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
        )
      }
    }
  }
}

@Composable
private fun DetailRow(
  label: String,
  value: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.Medium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

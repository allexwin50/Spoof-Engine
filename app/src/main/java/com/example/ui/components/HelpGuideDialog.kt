package com.example.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R

private data class HelpItemSpec(
  @StringRes val titleRes: Int,
  @StringRes val descRes: Int,
)

@Composable
fun HelpGuideDialog(
  currentRoute: String,
  onDismiss: () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
        .testTag("help_guide_dialog"),
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      contentColor = MaterialTheme.colorScheme.onSurface,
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
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.help_dialog_title),
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(R.string.help_dialog_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = stringResource(R.string.btn_close),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .heightIn(max = 460.dp)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          val sections = listOf(
            Triple("apps", Icons.Default.Apps, R.string.nav_apps to listOf(
              HelpItemSpec(R.string.help_apps_read_title, R.string.help_apps_read_desc),
              HelpItemSpec(R.string.help_apps_sync_title, R.string.help_apps_sync_desc),
              HelpItemSpec(R.string.help_apps_manual_title, R.string.help_apps_manual_desc),
              HelpItemSpec(R.string.help_apps_reset_title, R.string.help_apps_reset_desc),
              HelpItemSpec(R.string.help_apps_search_title, R.string.help_apps_search_desc),
              HelpItemSpec(R.string.help_apps_card_title, R.string.help_apps_card_desc),
            )),
            Triple("profiles", Icons.Default.Devices, R.string.nav_profiles to listOf(
              HelpItemSpec(R.string.help_prof_fixed_title, R.string.help_prof_fixed_desc),
              HelpItemSpec(R.string.help_prof_temp_title, R.string.help_prof_temp_desc),
              HelpItemSpec(R.string.help_prof_expand_title, R.string.help_prof_expand_desc),
            )),
            Triple("provider", Icons.Default.Hub, R.string.nav_provider to listOf(
              HelpItemSpec(R.string.help_prov_exec_title, R.string.help_prov_exec_desc),
              HelpItemSpec(R.string.help_prov_source_title, R.string.help_prov_source_desc),
              HelpItemSpec(R.string.help_prov_refresh_title, R.string.help_prov_refresh_desc),
            )),
          ).sortedByDescending { it.first == currentRoute }

          sections.forEach { (route, icon, titleAndItems) ->
            HelpMenuSection(
              icon = icon,
              title = stringResource(titleAndItems.first),
              isCurrentTab = route == currentRoute,
              items = titleAndItems.second,
            )
          }
        }

        Button(
          onClick = onDismiss,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("help_close_button"),
        ) {
          Text(stringResource(R.string.help_btn_got_it))
        }
      }
    }
  }
}

@Composable
private fun HelpMenuSection(
  icon: ImageVector,
  title: String,
  isCurrentTab: Boolean,
  items: List<HelpItemSpec>,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (isCurrentTab) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
      MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
    },
    contentColor = if (isCurrentTab) {
      MaterialTheme.colorScheme.onPrimaryContainer
    } else {
      MaterialTheme.colorScheme.onSurface
    },
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = if (isCurrentTab) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurface
          },
          modifier = Modifier.weight(1f),
        )
        if (isCurrentTab) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ) {
            Text(
              text = stringResource(R.string.help_badge_current),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
      }

      items.forEach { item ->
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
          Text(
            text = stringResource(item.titleRes),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = stringResource(item.descRes),
            style = MaterialTheme.typography.bodySmall,
            color = if (isCurrentTab) {
              MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          )
        }
      }
    }
  }
}

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.SpoofProfile
import com.example.ui.SpoofUiState
import com.example.ui.components.GlassCard

@Composable
fun ProfilesScreen(
  uiState: SpoofUiState,
  onSaveTemporaryProfile: (profile: SpoofProfile, originalId: String?) -> Unit,
  onDeleteTemporaryProfile: (String) -> Unit,
  modifier: Modifier = Modifier,
  bottomOverlayPadding: Dp = 0.dp,
) {
  var editingTarget by remember { mutableStateOf<Pair<SpoofProfile, String?>?>(null) }
  var pendingDeleteProfile by remember { mutableStateOf<SpoofProfile?>(null) }

  val tempProfiles = remember(uiState.config.profiles) {
    uiState.config.profiles.filter { !it.isFixedSystem }
  }
  val fixedProfiles = remember(uiState.config.profiles) {
    uiState.config.profiles.filter { it.isFixedSystem }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    contentColor = MaterialTheme.colorScheme.onBackground,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          editingTarget = SpoofProfile(
            id = "",
            displayName = "",
            type = "user",
            tags = "release-keys",
            isFixedSystem = false,
          ) to null
        },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier
          .padding(bottom = bottomOverlayPadding)
          .testTag("add_profile_fab"),
      ) {
        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_add_temp_profile))
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = 8.dp,
        bottom = 92.dp + bottomOverlayPadding,
      ),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "profiles_header") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.profiles_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.profiles_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (tempProfiles.isNotEmpty()) {
        item(key = "temp_section_header") {
          Text(
            text = stringResource(R.string.section_temp_profiles, tempProfiles.size),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.padding(top = 4.dp),
          )
        }
        items(tempProfiles, key = { "temp_${it.id}" }) { profile ->
          val usageCount = uiState.config.mappings.values.count { it == profile.id }
          ProfileGlassCard(
            profile = profile,
            usageCount = usageCount,
            onEdit = { editingTarget = profile to profile.id },
            onDuplicateAsTemp = {
              editingTarget = profile.copy(
                id = "${profile.id}_temp",
                displayName = "${profile.displayName} (Temp)",
                isFixedSystem = false,
              ) to null
            },
            onDelete = { pendingDeleteProfile = profile },
          )
        }
      }

      item(key = "fixed_section_header") {
        Text(
          text = stringResource(R.string.section_fixed_profiles, fixedProfiles.size),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(top = 4.dp),
        )
      }

      items(fixedProfiles, key = { "fixed_${it.id}" }) { profile ->
        val usageCount = uiState.config.mappings.values.count { it == profile.id }
        ProfileGlassCard(
          profile = profile,
          usageCount = usageCount,
          onEdit = null,
          onDuplicateAsTemp = {
            editingTarget = profile.copy(
              id = "${profile.id}_temp",
              displayName = "${profile.displayName} (Temp)",
              isFixedSystem = false,
            ) to null
          },
          onDelete = null,
        )
      }
    }
  }

  val target = editingTarget
  if (target != null) {
    ProfileEditorDialog(
      initialProfile = target.first,
      isNew = target.second == null,
      onDismiss = { editingTarget = null },
      onSave = { saved ->
        onSaveTemporaryProfile(saved, target.second)
        editingTarget = null
      },
    )
  }

  val deleteCandidate = pendingDeleteProfile
  if (deleteCandidate != null) {
    AlertDialog(
      onDismissRequest = { pendingDeleteProfile = null },
      title = { Text(stringResource(R.string.delete_temp_dialog_title)) },
      text = {
        Text(stringResource(R.string.delete_temp_dialog_body, deleteCandidate.id))
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteTemporaryProfile(deleteCandidate.id)
            pendingDeleteProfile = null
          },
        ) {
          Text(stringResource(R.string.btn_delete))
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteProfile = null }) {
          Text(stringResource(R.string.btn_cancel))
        }
      },
    )
  }
}

@Composable
private fun ProfileGlassCard(
  profile: SpoofProfile,
  usageCount: Int,
  onEdit: (() -> Unit)?,
  onDuplicateAsTemp: () -> Unit,
  onDelete: (() -> Unit)?,
) {
  var expanded by remember { mutableStateOf(false) }
  val props = remember(profile) { profile.toPropMap() }

  GlassCard(
    shape = RoundedCornerShape(20.dp),
    highlighted = !profile.isFixedSystem,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .clickable { expanded = !expanded }
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (profile.isFixedSystem) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.tertiaryContainer
          },
          contentColor = if (profile.isFixedSystem) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onTertiaryContainer
          },
          modifier = Modifier.size(46.dp),
        ) {
          Icon(
            imageVector = if (profile.isFixedSystem) Icons.Default.Lock else Icons.Default.Smartphone,
            contentDescription = null,
            tint = if (profile.isFixedSystem) {
              MaterialTheme.colorScheme.onPrimaryContainer
            } else {
              MaterialTheme.colorScheme.onTertiaryContainer
            },
            modifier = Modifier.padding(11.dp),
          )
        }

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
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f, fill = false),
            )
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = if (profile.isFixedSystem) {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
              } else {
                MaterialTheme.colorScheme.tertiaryContainer
              },
              contentColor = if (profile.isFixedSystem) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onTertiaryContainer
              },
            ) {
              Text(
                text = stringResource(
                  if (profile.isFixedSystem) R.string.badge_fixed else R.string.badge_temp
                ),
                style = MaterialTheme.typography.labelSmall,
                color = if (profile.isFixedSystem) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.onTertiaryContainer
                },
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
          }
          Text(
            text = "[profile.${profile.id}]",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = if (profile.isEmptyTemplate) {
              stringResource(R.string.empty_template_usage, usageCount)
            } else {
              stringResource(R.string.profile_summary_usage, profile.summaryLine(), usageCount)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Icon(
          imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
          contentDescription = stringResource(
            if (expanded) R.string.cd_collapse_props else R.string.cd_expand_props
          ),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      AnimatedVisibility(visible = expanded) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
              if (props.isEmpty()) {
                Text(
                  text = stringResource(R.string.empty_template_hint),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              } else {
                props.forEach { (key, value) ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = "$key=",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = value,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TextButton(onClick = onDuplicateAsTemp) {
              Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(stringResource(R.string.btn_create_temp))
            }
            if (onEdit != null) {
              IconButton(onClick = onEdit) {
                Icon(
                  imageVector = Icons.Default.Edit,
                  contentDescription = stringResource(R.string.cd_edit_temp_profile),
                  modifier = Modifier.size(20.dp),
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
            if (onDelete != null) {
              IconButton(onClick = onDelete) {
                Icon(
                  imageVector = Icons.Default.Delete,
                  contentDescription = stringResource(R.string.cd_delete_temp_profile),
                  modifier = Modifier.size(20.dp),
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ProfileEditorDialog(
  initialProfile: SpoofProfile,
  isNew: Boolean,
  onDismiss: () -> Unit,
  onSave: (SpoofProfile) -> Unit,
) {
  var displayName by remember { mutableStateOf(initialProfile.displayName) }
  var id by remember { mutableStateOf(initialProfile.id) }
  var manufacturer by remember { mutableStateOf(initialProfile.manufacturer) }
  var brand by remember { mutableStateOf(initialProfile.brand) }
  var device by remember { mutableStateOf(initialProfile.device) }
  var model by remember { mutableStateOf(initialProfile.model) }
  var name by remember { mutableStateOf(initialProfile.name) }
  var board by remember { mutableStateOf(initialProfile.board) }
  var buildId by remember { mutableStateOf(initialProfile.buildId) }
  var incremental by remember { mutableStateOf(initialProfile.incremental) }
  var type by remember { mutableStateOf(initialProfile.type) }
  var tags by remember { mutableStateOf(initialProfile.tags) }
  var fingerprint by remember { mutableStateOf(initialProfile.fingerprint) }
  var securityPatch by remember { mutableStateOf(initialProfile.securityPatch) }
  var release by remember { mutableStateOf(initialProfile.release) }
  var initialSdk by remember { mutableStateOf(initialProfile.deviceInitialSdkInt) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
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
        Text(
          text = if (isNew) {
            stringResource(R.string.editor_new_temp_title)
          } else {
            stringResource(R.string.editor_edit_title, initialProfile.id)
          },
          style = MaterialTheme.typography.titleLarge,
        )

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .height(420.dp)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ProfileField(
            stringResource(R.string.field_display_name),
            displayName,
            stringResource(R.string.hint_display_name),
          ) {
            displayName = it
            if (isNew && id.isBlank()) {
              id = it.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
            }
          }
          ProfileField(
            stringResource(R.string.field_section_id),
            id,
            stringResource(R.string.hint_section_id),
          ) { id = it }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileField("manufacturer", manufacturer, "ZTE", Modifier.weight(1f)) {
              manufacturer = it
            }
            ProfileField("brand", brand, "REDMAGIC", Modifier.weight(1f)) { brand = it }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileField("device", device, "NX819J_A", Modifier.weight(1f)) { device = it }
            ProfileField("model", model, "NX819J", Modifier.weight(1f)) { model = it }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileField("name (PRODUCT)", name, "NX819J-UN", Modifier.weight(1f)) { name = it }
            ProfileField("board", board, "kalama", Modifier.weight(1f)) { board = it }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileField("build_id", buildId, "CP4A.261105.040", Modifier.weight(1f)) {
              buildId = it
            }
            ProfileField("incremental", incremental, "16731845", Modifier.weight(1f)) {
              incremental = it
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileField("type", type, "user", Modifier.weight(1f)) { type = it }
            ProfileField("tags", tags, "release-keys", Modifier.weight(1f)) { tags = it }
          }
          ProfileField("fingerprint", fingerprint, "google/kodiak/kodiak:17/...") {
            fingerprint = it
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileField("security_patch", securityPatch, "2026-11-05", Modifier.weight(1f)) {
              securityPatch = it
            }
            ProfileField("release", release, "17", Modifier.weight(0.6f)) { release = it }
          }
          ProfileField(
            stringResource(R.string.field_initial_sdk),
            initialSdk,
            stringResource(R.string.hint_initial_sdk),
          ) { initialSdk = it.filter { ch -> ch.isDigit() } }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss) {
            Text(stringResource(R.string.btn_cancel))
          }
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = {
              val finalId = id.ifBlank {
                displayName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
              }
              onSave(
                initialProfile.copy(
                  id = finalId,
                  displayName = displayName.ifBlank { finalId },
                  manufacturer = manufacturer.trim(),
                  brand = brand.trim(),
                  device = device.trim(),
                  model = model.trim(),
                  name = name.trim(),
                  board = board.trim(),
                  buildId = buildId.trim(),
                  incremental = incremental.trim(),
                  type = type.trim(),
                  tags = tags.trim(),
                  fingerprint = fingerprint.trim(),
                  securityPatch = securityPatch.trim(),
                  release = release.trim(),
                  deviceInitialSdkInt = initialSdk.trim(),
                  isFixedSystem = false,
                )
              )
            },
            enabled = id.isNotBlank() || displayName.isNotBlank(),
          ) {
            Text(stringResource(R.string.btn_save_temp))
          }
        }
      }
    }
  }
}

@Composable
private fun ProfileField(
  label: String,
  value: String,
  placeholder: String,
  modifier: Modifier = Modifier,
  onValueChange: (String) -> Unit,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label, maxLines = 1) },
    placeholder = { Text(placeholder) },
    singleLine = true,
    textStyle = MaterialTheme.typography.bodySmall,
    modifier = modifier.fillMaxWidth(),
  )
}

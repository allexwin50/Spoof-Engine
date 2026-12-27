package com.example.ui.screens

import android.content.ClipData
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.provider.SpoofPropContract
import com.example.ui.ProviderTestResult
import com.example.ui.SpoofUiState
import com.example.ui.components.GlassCard
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch

@Composable
fun ProviderCoherenceScreen(
  uiState: SpoofUiState,
  onTestProvider: (String) -> Unit,
  onImportRawProp: (String) -> Unit,
  onClearDynamicState: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboard.current
  val coroutineScope = rememberCoroutineScope()

  var testPackage by remember {
    mutableStateOf(uiState.config.mappings.keys.firstOrNull() ?: "com.tencent.ig")
  }
  var showRawEditorDialog by remember { mutableStateOf(false) }

  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      val content = runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
      }.getOrNull()
      if (content != null) {
        onImportRawProp(content)
      }
    }
  }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/plain"),
  ) { uri ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
          it.write(uiState.rawPropText)
        }
      }
    }
  }

  val copyText: (String) -> Unit = { textToCopy ->
    coroutineScope.launch {
      clipboard.setClipEntry(
        ClipEntry(ClipData.newPlainText("stomo_spoof", textToCopy))
      )
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "live_provider_tester") {
      LiveProviderTesterCard(
        testPackage = testPackage,
        onTestPackageChange = { testPackage = it },
        quickPackages = uiState.config.mappings.keys.take(5).toList(),
        testResult = uiState.providerTestResult,
        onRunTest = { onTestProvider(testPackage) },
      )
    }

    item(key = "raw_prop_card") {
      RawPropManagerCard(
        rawPropText = uiState.rawPropText,
        onImportClick = { importLauncher.launch(arrayOf("text/*", "*/*")) },
        onExportClick = { exportLauncher.launch("games_spoof.prop") },
        onCopyClick = { copyText(uiState.rawPropText) },
        onEditRawClick = { showRawEditorDialog = true },
        onClearClick = onClearDynamicState,
      )
    }

    item(key = "framework_coherence_card") {
      FrameworkCoherenceCard(
        onCopySnippet = copyText,
      )
    }
  }

  if (showRawEditorDialog) {
    RawPropEditorDialog(
      initialText = uiState.rawPropText,
      onDismiss = { showRawEditorDialog = false },
      onApply = { updated ->
        onImportRawProp(updated)
        showRawEditorDialog = false
      },
    )
  }
}

@Composable
private fun LiveProviderTesterCard(
  testPackage: String,
  onTestPackageChange: (String) -> Unit,
  quickPackages: List<String>,
  testResult: ProviderTestResult?,
  onRunTest: () -> Unit,
) {
  GlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          Icons.Default.Terminal,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          stringResource(R.string.ipc_test_title),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Text(
        text = stringResource(R.string.authority_label, SpoofPropContract.AUTHORITY),
        style = MaterialTheme.typography.bodySmall,
        fontFamily = JetBrainsMonoFamily,
        color = MaterialTheme.colorScheme.secondary,
      )

      OutlinedTextField(
        value = testPackage,
        onValueChange = onTestPackageChange,
        label = { Text(stringResource(R.string.label_package_to_query)) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodySmall,
        modifier = Modifier.fillMaxWidth(),
      )

      if (quickPackages.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(quickPackages) { pkg ->
            SuggestionChip(
              onClick = { onTestPackageChange(pkg) },
              label = { Text(pkg, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
      }

      Button(
        onClick = onRunTest,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("test_provider_button"),
      ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.btn_query_provider_now))
      }

      if (testResult != null) {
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
            Text(
              text = if (testResult.matched) {
                stringResource(R.string.test_match_title, testResult.profileId.orEmpty())
              } else {
                stringResource(R.string.test_no_link_title, testResult.packageName)
              },
              style = MaterialTheme.typography.labelLarge,
              color = if (testResult.matched) {
                MaterialTheme.colorScheme.secondary
              } else {
                MaterialTheme.colorScheme.tertiary
              },
            )
            testResult.props.forEach { (k, v) ->
              Text(
                text = "$k = $v",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = JetBrainsMonoFamily,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RawPropManagerCard(
  rawPropText: String,
  onImportClick: () -> Unit,
  onExportClick: () -> Unit,
  onCopyClick: () -> Unit,
  onEditRawClick: () -> Unit,
  onClearClick: () -> Unit,
) {
  GlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        stringResource(R.string.dynamic_payload_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(onClick = onImportClick, modifier = Modifier.weight(1f)) {
          Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.btn_import))
        }
        FilledTonalButton(onClick = onExportClick, modifier = Modifier.weight(1f)) {
          Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.btn_export))
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(onClick = onEditRawClick, modifier = Modifier.weight(1f)) {
          Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.btn_edit))
        }
        OutlinedButton(onClick = onCopyClick, modifier = Modifier.weight(1f)) {
          Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.btn_copy))
        }
        OutlinedButton(onClick = onClearClick) {
          Icon(
            Icons.Default.DeleteSweep,
            contentDescription = stringResource(R.string.cd_clear_dynamic),
            modifier = Modifier.size(16.dp),
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
      ) {
        val lines = rawPropText.lines()
        val preview = if (lines.size > 24) {
          lines.take(24).joinToString("\n") + stringResource(R.string.more_lines_suffix, lines.size)
        } else {
          rawPropText
        }
        Text(
          text = preview,
          style = MaterialTheme.typography.bodySmall,
          fontFamily = JetBrainsMonoFamily,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier
            .padding(12.dp)
            .horizontalScroll(rememberScrollState()),
        )
      }
    }
  }
}

@Composable
private fun FrameworkCoherenceCard(
  onCopySnippet: (String) -> Unit,
) {
  val frameworkSnippet = remember {
    """
    // Stomo Engine (framework.jar)
    // 1) Settings.Global (survives Clear App Data, direct lookup)
    String live = Settings.Global.getString(
        context.getContentResolver(), "stomo_games_spoof_live_prop");
    if (live != null && !live.isEmpty()) {
        parseGamesSpoofProp(live);
        return;
    }
    // 2) Live ContentProvider IPC (fast Bundle or /raw stream)
    Bundle b = context.getContentResolver().call(
        Uri.parse("content://com.stomo.spoof.provider"),
        "getPropsForPackage", context.getPackageName(), null);
    """.trimIndent()
  }

  GlassCard(
    shape = RoundedCornerShape(22.dp),
    highlighted = true,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        stringResource(R.string.coherence_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.coherence_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = frameworkSnippet,
          style = MaterialTheme.typography.bodySmall,
          fontFamily = JetBrainsMonoFamily,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier
            .padding(12.dp)
            .horizontalScroll(rememberScrollState()),
        )
      }
      OutlinedButton(
        onClick = { onCopySnippet(frameworkSnippet) },
        modifier = Modifier.align(Alignment.End),
      ) {
        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.btn_copy_java_snippet))
      }
    }
  }
}

@Composable
private fun RawPropEditorDialog(
  initialText: String,
  onDismiss: () -> Unit,
  onApply: (String) -> Unit,
) {
  var text by remember { mutableStateOf(initialText) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.raw_editor_title)) },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        modifier = Modifier
          .fillMaxWidth()
          .height(340.dp)
          .verticalScroll(rememberScrollState()),
        textStyle = MaterialTheme.typography.bodySmall,
      )
    },
    confirmButton = {
      Button(onClick = { onApply(text) }) {
        Text(stringResource(R.string.btn_apply))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.btn_cancel))
      }
    },
  )
}

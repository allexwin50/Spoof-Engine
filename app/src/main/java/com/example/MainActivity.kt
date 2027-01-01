package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.SpoofViewModel
import com.example.ui.components.FloatingNavItem
import com.example.ui.components.FloatingPillNavBar
import com.example.ui.components.HelpGuideDialog
import com.example.ui.components.MonetAmbientBackdrop
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.ProviderCoherenceScreen
import com.example.ui.theme.StomoSpoofTheme

private enum class StomoDest(
  val route: String,
  @StringRes val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  APPS("apps", R.string.nav_apps, Icons.Filled.Apps, Icons.Outlined.Apps),
  PROFILES("profiles", R.string.nav_profiles, Icons.Filled.Devices, Icons.Outlined.Devices),
  PROVIDER("provider", R.string.nav_provider, Icons.Filled.Hub, Icons.Outlined.Hub),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      StomoSpoofTheme(dynamicColor = true) {
        StomoSpoofApp()
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StomoSpoofApp(
  viewModel: SpoofViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: StomoDest.APPS.route
  val snackbarHostState = remember { SnackbarHostState() }
  var showHelpDialog by remember { mutableStateOf(false) }

  LaunchedEffect(uiState.statusMessage) {
    val msg = uiState.statusMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessage()
    }
  }

  val navigateTo: (StomoDest) -> Unit = { dest ->
    navController.navigate(dest.route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  MonetAmbientBackdrop {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 840.dp
      val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
      val bottomOverlayPadding = if (!useRail) 72.dp + navBarBottomPadding else navBarBottomPadding
      val navItems = remember {
        StomoDest.entries.map { dest ->
          FloatingNavItem(
            route = dest.route,
            labelRes = dest.labelRes,
            selectedIcon = dest.selectedIcon,
            unselectedIcon = dest.unselectedIcon,
          )
        }
      }

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing.only(
          WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        ),
        snackbarHost = {
          SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
              .windowInsetsPadding(WindowInsets.navigationBars)
              .padding(bottom = if (!useRail) 80.dp else 12.dp),
          )
        },
        topBar = {
          TopAppBar(
            title = {
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
              )
            },
            actions = {
              IconButton(
                onClick = { showHelpDialog = true },
                modifier = Modifier.testTag("top_help_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                  contentDescription = stringResource(R.string.cd_help),
                  tint = MaterialTheme.colorScheme.onBackground,
                )
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(
              containerColor = Color.Transparent,
              titleContentColor = MaterialTheme.colorScheme.onBackground,
              actionIconContentColor = MaterialTheme.colorScheme.onBackground,
            ),
          )
        },
      ) { innerPadding ->
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
              NavigationRail(
                containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.82f),
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
              ) {
                StomoDest.entries.forEach { dest ->
                  val selected = currentRoute == dest.route
                  val label = stringResource(dest.labelRes)
                  NavigationRailItem(
                    selected = selected,
                    onClick = { navigateTo(dest) },
                    icon = {
                      Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = label,
                      )
                    },
                    label = { Text(label) },
                    modifier = Modifier.testTag("rail_${dest.route}"),
                  )
                }
              }
            }

            Box(
              modifier = Modifier.fillMaxSize(),
              contentAlignment = Alignment.TopCenter,
            ) {
              NavHost(
                navController = navController,
                startDestination = StomoDest.APPS.route,
                enterTransition = { fadeIn(animationSpec = tween(150)) },
                exitTransition = { fadeOut(animationSpec = tween(120)) },
                popEnterTransition = { fadeIn(animationSpec = tween(150)) },
                popExitTransition = { fadeOut(animationSpec = tween(120)) },
                modifier = Modifier
                  .fillMaxSize()
                  .widthIn(max = 760.dp),
              ) {
                composable(StomoDest.APPS.route) {
                  AppsScreen(
                    uiState = uiState,
                    onSearchChange = viewModel::setSearchQuery,
                    onFilterSelect = viewModel::setFilter,
                    onLinkApp = viewModel::linkAppToProfile,
                    onUnlinkApp = viewModel::unlinkApp,
                    onReloadSystemProp = viewModel::reloadFromSystemProp,
                    onSyncDynamicChannels = viewModel::syncDynamicChannels,
                    onResetDefaults = viewModel::resetToSystemDefaults,
                    onRefreshApps = viewModel::refreshEnvironment,
                    bottomOverlayPadding = bottomOverlayPadding,
                  )
                }
                composable(StomoDest.PROFILES.route) {
                  ProfilesScreen(
                    uiState = uiState,
                    onSaveTemporaryProfile = viewModel::saveTemporaryProfile,
                    onDeleteTemporaryProfile = viewModel::deleteTemporaryProfile,
                    bottomOverlayPadding = bottomOverlayPadding,
                  )
                }
                composable(StomoDest.PROVIDER.route) {
                  ProviderCoherenceScreen(
                    uiState = uiState,
                    onRefreshStatus = viewModel::refreshFrameworkStatus,
                    bottomOverlayPadding = bottomOverlayPadding,
                  )
                }
              }
            }
          }

          if (!useRail) {
            FloatingPillNavBar(
              items = navItems,
              currentRoute = currentRoute,
              onSelect = { item ->
                StomoDest.entries.firstOrNull { it.route == item.route }?.let(navigateTo)
              },
              modifier = Modifier.align(Alignment.BottomCenter),
            )
          }
        }
      }
    }

    if (showHelpDialog) {
      HelpGuideDialog(
        currentRoute = currentRoute,
        onDismiss = { showHelpDialog = false },
      )
    }
  }
}

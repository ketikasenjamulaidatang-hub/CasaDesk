package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.ThemeMode
import com.example.ui.CasaMonitorViewModel
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ServerConnectionDialog
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.StorageScreen
import com.example.ui.theme.CasaPulseTheme

private data class CasaNavItem(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private object CasaRoutes {
  const val ROUTE_OVERVIEW = "overview"
  const val ROUTE_APPS = "apps"
  const val ROUTE_STORAGE = "storage"
  const val ROUTE_SERVERS = "servers"
}

private val casaNavItems = listOf(
  CasaNavItem(
    route = CasaRoutes.ROUTE_OVERVIEW,
    labelRes = R.string.nav_overview,
    selectedIcon = Icons.Rounded.MonitorHeart,
    unselectedIcon = Icons.Outlined.MonitorHeart,
    testTag = "nav_overview",
  ),
  CasaNavItem(
    route = CasaRoutes.ROUTE_APPS,
    labelRes = R.string.nav_apps,
    selectedIcon = Icons.Rounded.Apps,
    unselectedIcon = Icons.Outlined.Apps,
    testTag = "nav_apps",
  ),
  CasaNavItem(
    route = CasaRoutes.ROUTE_STORAGE,
    labelRes = R.string.nav_storage,
    selectedIcon = Icons.Rounded.Storage,
    unselectedIcon = Icons.Outlined.Storage,
    testTag = "nav_storage",
  ),
  CasaNavItem(
    route = CasaRoutes.ROUTE_SERVERS,
    labelRes = R.string.nav_nodes,
    selectedIcon = Icons.Rounded.Dns,
    unselectedIcon = Icons.Outlined.Dns,
    testTag = "nav_servers",
  ),
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      CasaPulseRoot()
    }
  }
}

@Composable
fun CasaPulseRoot(
  viewModel: CasaMonitorViewModel = viewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val systemDark = isSystemInDarkTheme()
  val useDarkTheme = when (state.themeMode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
  }

  CasaPulseTheme(darkTheme = useDarkTheme) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    LaunchedEffect(state.snackbarMessage) {
      val msg = state.snackbarMessage
      if (!msg.isNullOrBlank()) {
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
      }
    }

    val navigateToRoute: (String) -> Unit = { route ->
      navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
          saveState = true
        }
        launchSingleTop = true
        restoreState = true
      }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavigationRail = maxWidth >= 600.dp

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          if (!useNavigationRail) {
            NavigationBar(
              windowInsets = WindowInsets.navigationBars,
              containerColor = MaterialTheme.colorScheme.surface,
            ) {
              casaNavItems.forEach { item ->
                val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateToRoute(item.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                      contentDescription = stringResource(item.labelRes),
                    )
                  },
                  label = { Text(stringResource(item.labelRes)) },
                  modifier = Modifier.testTag(item.testTag),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          if (useNavigationRail) {
            NavigationRail(
              containerColor = MaterialTheme.colorScheme.surface,
            ) {
              casaNavItems.forEach { item ->
                val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateToRoute(item.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                      contentDescription = stringResource(item.labelRes),
                    )
                  },
                  label = { Text(stringResource(item.labelRes)) },
                  modifier = Modifier.testTag(item.testTag),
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
              startDestination = CasaRoutes.ROUTE_OVERVIEW,
              modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            ) {
              composable(CasaRoutes.ROUTE_OVERVIEW) {
                OverviewScreen(
                  state = state,
                  onAddServer = viewModel::openAddServerEditor,
                  onRefresh = viewModel::refreshNow,
                  onTogglePause = viewModel::togglePollingPaused,
                  onOpenServersTab = { navigateToRoute(CasaRoutes.ROUTE_SERVERS) },
                  onOpenAppsTab = { navigateToRoute(CasaRoutes.ROUTE_APPS) },
                  onOpenStorageTab = { navigateToRoute(CasaRoutes.ROUTE_STORAGE) },
                )
              }
              composable(CasaRoutes.ROUTE_APPS) {
                AppsScreen(
                  state = state,
                  onSearchQueryChange = viewModel::updateAppSearchQuery,
                  onFilterModeChange = viewModel::updateAppFilterMode,
                  onControlApp = viewModel::controlApp,
                  onAddServer = viewModel::openAddServerEditor,
                  onRefresh = viewModel::refreshNow,
                )
              }
              composable(CasaRoutes.ROUTE_STORAGE) {
                StorageScreen(
                  state = state,
                  onAddServer = viewModel::openAddServerEditor,
                  onRefresh = viewModel::refreshNow,
                )
              }
              composable(CasaRoutes.ROUTE_SERVERS) {
                ServersScreen(
                  state = state,
                  onSelectServer = viewModel::selectServer,
                  onAddServer = viewModel::openAddServerEditor,
                  onEditServer = viewModel::openEditServerEditor,
                  onDeleteServer = viewModel::deleteServer,
                  onPollingIntervalChange = viewModel::setPollingInterval,
                  onThemeModeChange = viewModel::setThemeMode,
                )
              }
            }
          }
        }
      }
    }

    ServerConnectionDialog(
      editor = state.editorState,
      onDismiss = viewModel::closeServerEditor,
      onFieldChange = viewModel::updateEditorFields,
      onTestConnection = viewModel::testEditorConnection,
      onSave = viewModel::saveEditorServer,
    )
  }
}

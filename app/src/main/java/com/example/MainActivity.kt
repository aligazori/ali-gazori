package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.AppLanguages
import com.example.ui.AppStrings
import com.example.ui.MainViewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.stringsFor
import com.example.ui.theme.LinkPulseTheme
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_HISTORY = "history"
const val ROUTE_SETTINGS = "settings"

private data class NavItem(
  val route: String,
  val labelSelector: (AppStrings) -> String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val navItems =
  listOf(
    NavItem(
      route = ROUTE_DASHBOARD,
      labelSelector = { it.navDashboard },
      selectedIcon = Icons.Filled.Dashboard,
      unselectedIcon = Icons.Outlined.Dashboard,
      testTag = "nav_dashboard",
    ),
    NavItem(
      route = ROUTE_HISTORY,
      labelSelector = { it.navHistory },
      selectedIcon = Icons.Filled.History,
      unselectedIcon = Icons.Outlined.History,
      testTag = "nav_history",
    ),
    NavItem(
      route = ROUTE_SETTINGS,
      labelSelector = { it.navSettings },
      selectedIcon = Icons.Filled.Settings,
      unselectedIcon = Icons.Outlined.Settings,
      testTag = "nav_settings",
    ),
  )

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { LinkPulseRootApp() }
  }
}

@Composable
fun LinkPulseRootApp(viewModel: MainViewModel = viewModel()) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val isPersian = settings.appLanguage == AppLanguages.FA
  val strings = remember(settings.appLanguage) { stringsFor(settings.appLanguage) }

  LinkPulseTheme(isPersian = isPersian) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val runtimeState by viewModel.runtimeState.collectAsStateWithLifecycle()
    val isAccessibilityEnabled by viewModel.isAccessibilityEnabled.collectAsStateWithLifecycle()
    val isLinkedInInstalled by viewModel.isLinkedInInstalled.collectAsStateWithLifecycle()
    val todayDoneCount by viewModel.selectedAccountTodayDone.collectAsStateWithLifecycle()
    val accountStats by viewModel.selectedAccountStats.collectAsStateWithLifecycle()
    val allPosts by viewModel.allPosts.collectAsStateWithLifecycle()
    val debugLogs by viewModel.debugLogs.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val apiTestStatus by viewModel.apiTestStatus.collectAsStateWithLifecycle()
    val isTestingApi by viewModel.isTestingApi.collectAsStateWithLifecycle()

    DisposableEffect(lifecycleOwner) {
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          viewModel.refreshSystemStatus()
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val showMessage: (String) -> Unit = { msg ->
      scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val navigateToRoute: (String) -> Unit = { route ->
      navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }

    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!isWideScreen) {
          NavigationBar {
            navItems.forEach { item ->
              val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
              val label = item.labelSelector(strings)
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToRoute(item.route) },
                modifier = Modifier.testTag(item.testTag),
                icon = {
                  NavIconWithBadge(
                    item = item,
                    label = label,
                    selected = selected,
                    debugCount = debugLogs.size,
                  )
                },
                label = { Text(label) },
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (isWideScreen) {
          NavigationRail {
            navItems.forEach { item ->
              val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
              val label = item.labelSelector(strings)
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToRoute(item.route) },
                modifier = Modifier.testTag(item.testTag),
                icon = {
                  NavIconWithBadge(
                    item = item,
                    label = label,
                    selected = selected,
                    debugCount = debugLogs.size,
                  )
                },
                label = { Text(label) },
              )
            }
          }
        }

        Box(modifier = Modifier.fillMaxSize()) {
          NavHost(
            navController = navController,
            startDestination = ROUTE_DASHBOARD,
          ) {
            composable(ROUTE_DASHBOARD) {
              DashboardScreen(
                strings = strings,
                settings = settings,
                runtimeState = runtimeState,
                isAccessibilityEnabled = isAccessibilityEnabled,
                isLinkedInInstalled = isLinkedInInstalled,
                todayDoneCount = todayDoneCount,
                accountStats = accountStats,
                onSelectAccount = viewModel::selectAccount,
                onToggleLanguage = viewModel::setAppLanguage,
                onToggleAutomation = {
                  val error = viewModel.toggleAutomation()
                  if (error != null) showMessage(error)
                },
                onToggleDebugMode = viewModel::toggleDebugMode,
                onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings(context) },
                onOpenLinkedIn = {
                  if (!viewModel.launchLinkedIn(context)) {
                    showMessage(strings.linkedInNotInstalledMsg)
                  }
                },
                onNavigateToSettings = { navigateToRoute(ROUTE_SETTINGS) },
              )
            }

            composable(ROUTE_HISTORY) {
              HistoryScreen(
                strings = strings,
                posts = allPosts,
                debugLogs = debugLogs,
                activeFilter = historyFilter,
                onSelectFilter = viewModel::setHistoryFilter,
                onClearPosts = viewModel::clearAllPosts,
                onClearDebugLogs = viewModel::clearDebugLogs,
                onShowFeedback = showMessage,
              )
            }

            composable(ROUTE_SETTINGS) {
              SettingsScreen(
                strings = strings,
                settings = settings,
                apiTestStatus = apiTestStatus,
                isTestingApi = isTestingApi,
                onSelectLanguage = viewModel::setAppLanguage,
                onSaveSettings = viewModel::saveSettings,
                onTestApiKey = viewModel::testGeminiApiKey,
                onClearApiTestStatus = viewModel::clearApiTestStatus,
                onShowFeedback = showMessage,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun NavIconWithBadge(
  item: NavItem,
  label: String,
  selected: Boolean,
  debugCount: Int,
) {
  val icon = if (selected) item.selectedIcon else item.unselectedIcon
  if (item.route == ROUTE_HISTORY && debugCount > 0) {
    BadgedBox(badge = { Badge { Text(debugCount.coerceAtMost(99).toString()) } }) {
      Icon(imageVector = icon, contentDescription = label)
    }
  } else {
    Icon(imageVector = icon, contentDescription = label)
  }
}

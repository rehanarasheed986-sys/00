package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.components.FloatingGameToolkitOverlay
import com.example.ui.screens.ConsoleSettingsScreen
import com.example.ui.screens.GameLabScreen
import com.example.ui.screens.HudBoostScreen
import com.example.ui.screens.MacroScreen
import com.example.ui.screens.SpaceScreen
import com.example.ui.theme.ZayonSpaceTheme

private object ZayonRoutes {
  const val SPACE = "space"
  const val HUD = "hud"
  const val MACROS = "macros"
  const val LAB = "lab"
  const val CONSOLE = "console"
}

private data class ZayonNavDestination(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String
)

private val navDestinations =
  listOf(
    ZayonNavDestination(
      route = ZayonRoutes.SPACE,
      labelRes = R.string.nav_space,
      selectedIcon = Icons.Filled.SportsEsports,
      unselectedIcon = Icons.Outlined.SportsEsports,
      testTag = "nav_space"
    ),
    ZayonNavDestination(
      route = ZayonRoutes.HUD,
      labelRes = R.string.nav_hud,
      selectedIcon = Icons.Filled.Speed,
      unselectedIcon = Icons.Outlined.Speed,
      testTag = "nav_hud"
    ),
    ZayonNavDestination(
      route = ZayonRoutes.MACROS,
      labelRes = R.string.nav_macros,
      selectedIcon = Icons.Filled.Bolt,
      unselectedIcon = Icons.Outlined.Bolt,
      testTag = "nav_macros"
    ),
    ZayonNavDestination(
      route = ZayonRoutes.LAB,
      labelRes = R.string.nav_lab,
      selectedIcon = Icons.Filled.Science,
      unselectedIcon = Icons.Outlined.Science,
      testTag = "nav_lab"
    ),
    ZayonNavDestination(
      route = ZayonRoutes.CONSOLE,
      labelRes = R.string.nav_settings,
      selectedIcon = Icons.Filled.Tune,
      unselectedIcon = Icons.Outlined.Tune,
      testTag = "nav_console"
    )
  )

@Composable
fun ZayonApp(
  viewModel: ZayonViewModel,
  onApplyBrightness: (Float?) -> Unit
) {
  val preferences by viewModel.preferences.collectAsStateWithLifecycle()
  val pinnedGames by viewModel.pinnedGames.collectAsStateWithLifecycle()
  val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
  val isScanningApps by viewModel.isScanningApps.collectAsStateWithLifecycle()
  val touchProfiles by viewModel.touchProfiles.collectAsStateWithLifecycle()
  val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
  val selectedPackage by viewModel.selectedGamePackage.collectAsStateWithLifecycle()
  val isBoosting by viewModel.isBoosting.collectAsStateWithLifecycle()
  val lastBoostResult by viewModel.lastBoostResult.collectAsStateWithLifecycle()
  val isTestingPing by viewModel.isTestingPing.collectAsStateWithLifecycle()
  val toolkitVisible by viewModel.showFloatingToolkit.collectAsStateWithLifecycle()
  val macrosWithSteps by viewModel.macrosWithSteps.collectAsStateWithLifecycle()
  val isMacroServiceEnabled by viewModel.isMacroServiceEnabled.collectAsStateWithLifecycle()
  val macroPlaybackState by viewModel.macroPlaybackState.collectAsStateWithLifecycle()
  val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  LaunchedEffect(statusMessage) {
    val msg = statusMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusMessage()
    }
  }

  ZayonSpaceTheme(themePreference = preferences.themePreference) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ZayonRoutes.SPACE

    fun navigateTo(route: String) {
      navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }

    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  MaterialTheme.colorScheme.background,
                  MaterialTheme.colorScheme.surface
                )
            )
          )
    ) {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
          containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f),
          contentWindowInsets = WindowInsets.safeDrawing,
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          bottomBar = {
            if (!useNavRail) {
              NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 4.dp
              ) {
                navDestinations.forEach { dest ->
                  val selected = currentRoute == dest.route
                  NavigationBarItem(
                    selected = selected,
                    onClick = { navigateTo(dest.route) },
                    icon = {
                      Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = stringResource(dest.labelRes)
                      )
                    },
                    label = { Text(stringResource(dest.labelRes)) },
                    colors =
                      NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                      ),
                    modifier = Modifier.testTag(dest.testTag)
                  )
                }
              }
            }
          }
        ) { innerPadding ->
          Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (useNavRail) {
              NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxHeight()
              ) {
                navDestinations.forEach { dest ->
                  val selected = currentRoute == dest.route
                  NavigationRailItem(
                    selected = selected,
                    onClick = { navigateTo(dest.route) },
                    icon = {
                      Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = stringResource(dest.labelRes)
                      )
                    },
                    label = { Text(stringResource(dest.labelRes)) },
                    modifier = Modifier.testTag(dest.testTag)
                  )
                }
              }
            }

            Box(
              modifier = Modifier.weight(1f).fillMaxHeight(),
              contentAlignment = Alignment.TopCenter
            ) {
              NavHost(
                navController = navController,
                startDestination = ZayonRoutes.SPACE,
                modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()
              ) {
                composable(ZayonRoutes.SPACE) {
                  SpaceScreen(
                    pinnedGames = pinnedGames,
                    installedApps = installedApps,
                    isScanningApps = isScanningApps,
                    touchProfiles = touchProfiles,
                    telemetry = telemetry,
                    preferences = preferences,
                    selectedPackage = selectedPackage,
                    toolkitVisible = toolkitVisible,
                    onSelectGame = viewModel::selectGame,
                    onLaunchGame = { game ->
                      viewModel.launchGameWithProfile(game, onApplyBrightness)
                    },
                    onUpdateGame = viewModel::updateGameConfig,
                    onAddApp = viewModel::addAppToSpace,
                    onRemoveApp = viewModel::removeFromSpace,
                    onRefreshApps = viewModel::refreshInstalledApps,
                    onToggleToolkit = { viewModel.setShowFloatingToolkit(!toolkitVisible) },
                    onApplyFfMaxPreset = { pkg -> viewModel.applyFreeFireMaxSuperSmoothPreset(pkg) },
                    loadIcon = viewModel::loadAppIcon
                  )
                }

                composable(ZayonRoutes.HUD) {
                  HudBoostScreen(
                    telemetry = telemetry,
                    preferences = preferences,
                    isBoosting = isBoosting,
                    lastBoostResult = lastBoostResult,
                    isTestingPing = isTestingPing,
                    toolkitVisible = toolkitVisible,
                    onBoostMemory = viewModel::runMemoryBoost,
                    onTestPing = viewModel::runPingDiagnostic,
                    onToggleToolkit = { viewModel.setShowFloatingToolkit(!toolkitVisible) },
                    onUpdateCrosshair = viewModel::setCrosshairConfig,
                    onUpdateAimAssist = viewModel::setAimAssistConfig,
                    onToggleSuperSmooth = viewModel::setFfMaxSuperSmoothEnabled,
                    onApplyFfMaxPreset = { viewModel.applyFreeFireMaxSuperSmoothPreset(selectedPackage) }
                  )
                }

                composable(ZayonRoutes.MACROS) {
                  MacroScreen(
                    macros = macrosWithSteps,
                    pinnedGames = pinnedGames,
                    isServiceEnabled = isMacroServiceEnabled,
                    playbackState = macroPlaybackState,
                    onRunMacro = viewModel::runMacro,
                    onStopMacro = viewModel::stopMacroPlayback,
                    onSaveMacro = viewModel::saveMacro,
                    onDeleteMacro = viewModel::deleteMacro,
                    onOpenAccessibilitySettings = {
                      context.startActivity(viewModel.buildAccessibilitySettingsIntent())
                    }
                  )
                }

                composable(ZayonRoutes.LAB) {
                  GameLabScreen(
                    telemetry = telemetry,
                    onSaveTouchProfile = viewModel::saveTouchProfile
                  )
                }

                composable(ZayonRoutes.CONSOLE) {
                  ConsoleSettingsScreen(
                    telemetry = telemetry,
                    preferences = preferences,
                    touchProfiles = touchProfiles,
                    isMacroServiceEnabled = isMacroServiceEnabled,
                    onDefaultModeChange = viewModel::setDefaultPerformanceMode,
                    onThermalAlertChange = viewModel::setThermalAlertCelsius,
                    onUseFahrenheitChange = viewModel::setUseFahrenheit,
                    onAutoDndChange = viewModel::setAutoDndOnLaunch,
                    onThemeChange = viewModel::setThemePreference,
                    onOpenDndSettings = {
                      context.startActivity(viewModel.buildDndSettingsIntent())
                    },
                    onOpenAccessibilitySettings = {
                      context.startActivity(viewModel.buildAccessibilitySettingsIntent())
                    },
                    onOpenDeveloperSettings = {
                      val ok =
                        runCatching {
                          context.startActivity(viewModel.buildDeveloperSettingsIntent())
                          true
                        }.getOrDefault(false)
                      if (!ok) {
                        scope.launch {
                          snackbarHostState.showSnackbar("Open Settings > About Phone > Tap Build Number 7x")
                        }
                      }
                    },
                    onOpenShizuku = viewModel::openShizukuApp,
                    onCommandCopied = { cmd ->
                      scope.launch {
                        snackbarHostState.showSnackbar("Copied: $cmd")
                      }
                    },
                    onDeleteTouchProfile = viewModel::deleteTouchProfile
                  )
                }
              }
            }
          }
        }
      }

      FloatingGameToolkitOverlay(
        visible = toolkitVisible,
        telemetry = telemetry,
        useFahrenheit = preferences.useFahrenheit,
        crosshairStyle = preferences.crosshairStyle,
        crosshairColorIndex = preferences.crosshairColorIndex,
        crosshairSizeDp = preferences.crosshairSizeDp,
        aimAssistRingEnabled = preferences.aimAssistRingEnabled,
        macros = macrosWithSteps,
        macroPlaybackState = macroPlaybackState,
        onRunMacro = viewModel::runMacro,
        onStopMacro = viewModel::stopMacroPlayback,
        onBoostMemory = viewModel::runMemoryBoost,
        onToggleDnd = { enable -> viewModel.toggleDnd(enable) },
        onApplyBrightness = { level -> onApplyBrightness(level) },
        onClose = { viewModel.setShowFloatingToolkit(false) }
      )
    }
  }
}

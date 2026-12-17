package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.device.DeviceTelemetry
import com.example.data.device.InstalledAppInfo
import com.example.data.local.GameEntryEntity
import com.example.data.local.GraphicsPreset
import com.example.data.local.PerformanceMode
import com.example.data.local.TouchProfileEntity
import com.example.data.preferences.ConsolePreferences
import com.example.ui.components.AppIconBadge
import com.example.ui.components.MiniHudHeaderBar
import com.example.ui.theme.ZayonHudNumberStyle
import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpaceScreen(
  pinnedGames: List<GameEntryEntity>,
  installedApps: List<InstalledAppInfo>,
  isScanningApps: Boolean,
  touchProfiles: List<TouchProfileEntity>,
  telemetry: DeviceTelemetry,
  preferences: ConsolePreferences,
  selectedPackage: String?,
  toolkitVisible: Boolean,
  onSelectGame: (String?) -> Unit,
  onLaunchGame: (GameEntryEntity) -> Unit,
  onUpdateGame: (GameEntryEntity) -> Unit,
  onAddApp: (InstalledAppInfo) -> Unit,
  onRemoveApp: (String, String) -> Unit,
  onRefreshApps: () -> Unit,
  onToggleToolkit: () -> Unit,
  onApplyFfMaxPreset: (String?) -> Unit,
  loadIcon: suspend (String) -> ImageBitmap?,
  modifier: Modifier = Modifier
) {
  var showAddAppsSheet by remember { mutableStateOf(false) }
  var tuningGame by remember { mutableStateOf<GameEntryEntity?>(null) }
  val scope = rememberCoroutineScope()

  val activeGame =
    remember(pinnedGames, selectedPackage) {
      pinnedGames.firstOrNull { it.packageName == selectedPackage } ?: pinnedGames.firstOrNull()
    }

  val pagerState = rememberPagerState(pageCount = { pinnedGames.size.coerceAtLeast(1) })

  LaunchedEffect(pinnedGames, selectedPackage) {
    val targetIdx = pinnedGames.indexOfFirst { it.packageName == selectedPackage }
    if (targetIdx >= 0 && targetIdx != pagerState.currentPage) {
      pagerState.scrollToPage(targetIdx)
    }
  }

  LaunchedEffect(pagerState.currentPage, pinnedGames) {
    val current = pinnedGames.getOrNull(pagerState.currentPage)
    if (current != null && current.packageName != selectedPackage) {
      onSelectGame(current.packageName)
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column {
          Text(
            text = "ZAYON SPACE",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
          Text(
            text = "${pinnedGames.size} games docked · ${telemetry.displayInfo.refreshRateHz}Hz display",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Button(
          onClick = { showAddAppsSheet = true },
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
          modifier = Modifier.height(48.dp).testTag("add_game_button")
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Add App")
        }
      }
    }

    item {
      MiniHudHeaderBar(
        telemetry = telemetry,
        useFahrenheit = preferences.useFahrenheit,
        thermalAlertCelsius = preferences.thermalAlertCelsius,
        toolkitVisible = toolkitVisible,
        onToggleToolkit = onToggleToolkit,
        modifier = Modifier.padding(horizontal = 16.dp)
      )
    }

    if (activeGame == null) {
      item {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
          EmptySpaceHeroCard(
            isScanning = isScanningApps,
            installedCount = installedApps.size,
            onOpenAddSheet = { showAddAppsSheet = true },
            onRescan = onRefreshApps
          )
        }
      }
    } else {
      item {
        HorizontalPager(
          state = pagerState,
          contentPadding = PaddingValues(horizontal = 24.dp),
          pageSpacing = 12.dp,
          modifier = Modifier.fillMaxWidth().testTag("zayon_card_carousel")
        ) { pageIndex ->
          val pageGame = pinnedGames[pageIndex]
          val pageOffset =
            ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
              .absoluteValue
              .coerceIn(0f, 1f)
          val scale = 1f - (pageOffset * 0.06f)
          val alpha = 1f - (pageOffset * 0.28f)

          Box(
            modifier =
              Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
              }
          ) {
            FeaturedGameHeroCard(
              game = pageGame,
              touchProfileName =
                touchProfiles.firstOrNull { it.id == pageGame.touchProfileId }?.name,
              loadIcon = loadIcon,
              onLaunch = { onLaunchGame(pageGame) },
              onTune = { tuningGame = pageGame }
            )
          }
        }
      }

      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f)
            ) {
              Icon(
                imageVector = Icons.Filled.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text("Free Fire MAX Preset", style = MaterialTheme.typography.titleSmall)
                Text(
                  "Super Smooth ${telemetry.displayInfo.supportedRefreshRatesHz.maxOrNull() ?: 60}Hz + Aim Assist",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            OutlinedButton(
              onClick = { onApplyFfMaxPreset(activeGame.packageName) },
              modifier = Modifier.height(48.dp).testTag("space_apply_ffmax_button")
            ) {
              Text("Apply")
            }
          }
        }
      }

      if (pinnedGames.size > 1) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "QUICK DOCK",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = "${pagerState.currentPage + 1} / ${pinnedGames.size}",
              style = ZayonHudNumberStyle.copy(fontSize = 12.sp),
              color = MaterialTheme.colorScheme.primary
            )
          }
        }

        item {
          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            items(pinnedGames.size, key = { pinnedGames[it].packageName }) { idx ->
              val game = pinnedGames[idx]
              val isSelected = idx == pagerState.currentPage
              DockedGameTile(
                game = game,
                isSelected = isSelected,
                loadIcon = loadIcon,
                onClick = {
                  onSelectGame(game.packageName)
                  scope.launch { pagerState.animateScrollToPage(idx) }
                },
                onTune = { tuningGame = game }
              )
            }
          }
        }
      }

      item {
        Text(
          text = "LIBRARY & PROFILES",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 16.dp)
        )
      }

      items(pinnedGames, key = { "row_${it.packageName}" }) { game ->
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
          LibraryGameRowCard(
            game = game,
            loadIcon = loadIcon,
            onLaunch = { onLaunchGame(game) },
            onTune = { tuningGame = game }
          )
        }
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }

  if (showAddAppsSheet) {
    AddAppsBottomSheet(
      installedApps = installedApps,
      pinnedPackages = pinnedGames.map { it.packageName }.toSet(),
      onAddApp = onAddApp,
      onRemoveApp = { app -> onRemoveApp(app.packageName, app.label) },
      onRefresh = onRefreshApps,
      onDismiss = { showAddAppsSheet = false },
      loadIcon = loadIcon
    )
  }

  val gameToTune = tuningGame
  if (gameToTune != null) {
    GameTuningBottomSheet(
      game = gameToTune,
      supportedRefreshRates = telemetry.displayInfo.supportedRefreshRatesHz,
      touchProfiles = touchProfiles,
      onSave = { updated ->
        onUpdateGame(updated)
        tuningGame = null
      },
      onRemove = {
        onRemoveApp(gameToTune.packageName, gameToTune.displayName)
        tuningGame = null
      },
      onDismiss = { tuningGame = null }
    )
  }
}

@Composable
private fun EmptySpaceHeroCard(
  isScanning: Boolean,
  installedCount: Int,
  onOpenAddSheet: () -> Unit,
  onRescan: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_console_banner),
        contentDescription = "Console deck background",
        contentScale = ContentScale.Crop,
        alpha = 0.45f,
        modifier = Modifier.matchParentSize()
      )
      Column(
        modifier = Modifier.fillMaxWidth().padding(22.dp),
        horizontalAlignment = Alignment.Start
      ) {
        Icon(
          imageVector = Icons.Filled.SportsEsports,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = if (isScanning) "Scanning Installed Games..." else "Dock Your Favorite Games",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text =
            "No Android games were auto-tagged yet ($installedCount launchable apps found). Add any installed game or app to unlock per-game FPS, DND, and boost tuning.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = onOpenAddSheet,
            modifier = Modifier.height(48.dp).testTag("empty_add_game_button")
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Browse Installed Apps")
          }
          OutlinedButton(
            onClick = onRescan,
            modifier = Modifier.height(48.dp)
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Rescan")
          }
        }
      }
    }
  }
}

@Composable
private fun FeaturedGameHeroCard(
  game: GameEntryEntity,
  touchProfileName: String?,
  loadIcon: suspend (String) -> ImageBitmap?,
  onLaunch: () -> Unit,
  onTune: () -> Unit
) {
  val mode =
    runCatching { PerformanceMode.valueOf(game.performanceMode) }
      .getOrDefault(PerformanceMode.BALANCED)
  val modeColor =
    when (mode) {
      PerformanceMode.PRO_BOOST -> MaterialTheme.colorScheme.secondary
      PerformanceMode.BALANCED -> MaterialTheme.colorScheme.primary
      PerformanceMode.ECO -> MaterialTheme.colorScheme.tertiary
    }

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.5.dp, modeColor.copy(alpha = 0.65f)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_console_banner),
        contentDescription = "Featured game backdrop",
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize()
      )
      Box(
        modifier =
          Modifier.matchParentSize()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                  )
              )
            )
      )

      Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          AppIconBadge(
            packageName = game.packageName,
            loadIcon = loadIcon,
            contentDescription = "${game.displayName} icon",
            modifier = Modifier.size(64.dp)
          )
          Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = modeColor.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, modeColor.copy(alpha = 0.55f))
              ) {
                Text(
                  text = "${mode.label.uppercase()} · ${game.targetFps} FPS",
                  style = MaterialTheme.typography.labelSmall,
                  color = modeColor,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
              val gfx =
                runCatching { GraphicsPreset.valueOf(game.graphicsPreset) }
                  .getOrDefault(GraphicsPreset.BALANCED)
              if (gfx == GraphicsPreset.SUPER_SMOOTH) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                  Text(
                    text = "SUPER SMOOTH",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                  )
                }
              }
              if (game.aimAssistEnabled) {
                Icon(
                  imageVector = Icons.Filled.CenterFocusStrong,
                  contentDescription = "Aim Assist active",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp).align(Alignment.CenterVertically)
                )
              }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = game.displayName,
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text =
                buildString {
                  append("${game.sessionCount} sessions")
                  if (game.totalPlaySeconds > 0) {
                    val mins = (game.totalPlaySeconds / 60L).coerceAtLeast(1L)
                    append(" · ${mins}m logged")
                  }
                  if (touchProfileName != null) {
                    append(" · $touchProfileName")
                  }
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Button(
            onClick = onLaunch,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
              ),
            modifier = Modifier.weight(1f).height(50.dp).testTag("launch_game_button")
          ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("LAUNCH GAME", fontWeight = FontWeight.Bold)
          }

          OutlinedButton(
            onClick = onTune,
            modifier = Modifier.height(50.dp).testTag("tune_game_button")
          ) {
            Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Tune")
          }
        }
      }
    }
  }
}

@Composable
private fun DockedGameTile(
  game: GameEntryEntity,
  isSelected: Boolean,
  loadIcon: suspend (String) -> ImageBitmap?,
  onClick: () -> Unit,
  onTune: () -> Unit
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color =
      if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
      else MaterialTheme.colorScheme.surfaceContainer,
    border =
      BorderStroke(
        width = if (isSelected) 1.5.dp else 1.dp,
        color =
          if (isSelected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outlineVariant
      ),
    modifier = Modifier.width(136.dp)
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        AppIconBadge(
          packageName = game.packageName,
          loadIcon = loadIcon,
          contentDescription = game.displayName,
          modifier = Modifier.size(48.dp)
        )
        IconButton(onClick = onTune) {
          Icon(
            imageVector = Icons.Filled.Tune,
            contentDescription = "Configure ${game.displayName}",
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = game.displayName,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = "${game.targetFps} FPS",
        style = ZayonHudNumberStyle.copy(fontSize = 11.sp),
        color = MaterialTheme.colorScheme.primary
      )
    }
  }
}

@Composable
private fun LibraryGameRowCard(
  game: GameEntryEntity,
  loadIcon: suspend (String) -> ImageBitmap?,
  onLaunch: () -> Unit,
  onTune: () -> Unit
) {
  val mode =
    runCatching { PerformanceMode.valueOf(game.performanceMode) }
      .getOrDefault(PerformanceMode.BALANCED)

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().clickable(onClick = onTune)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      AppIconBadge(
        packageName = game.packageName,
        loadIcon = loadIcon,
        contentDescription = game.displayName,
        modifier = Modifier.size(48.dp)
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = game.displayName,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = "${mode.label} · ${game.targetFps}Hz",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
          )
          if (game.dndEnabled) {
            Icon(
              imageVector = Icons.Filled.DoNotDisturbOn,
              contentDescription = "DND enabled",
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(13.dp)
            )
          }
          if (game.sessionCount > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(12.dp)
              )
              Spacer(modifier = Modifier.width(2.dp))
              Text(
                text = "${game.sessionCount}x",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
      IconButton(onClick = onTune) {
        Icon(
          imageVector = Icons.Filled.Tune,
          contentDescription = "Tune ${game.displayName}",
          tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      IconButton(onClick = onLaunch) {
        Icon(
          imageVector = Icons.Filled.PlayArrow,
          contentDescription = "Launch ${game.displayName}",
          tint = MaterialTheme.colorScheme.secondary
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAppsBottomSheet(
  installedApps: List<InstalledAppInfo>,
  pinnedPackages: Set<String>,
  onAddApp: (InstalledAppInfo) -> Unit,
  onRemoveApp: (InstalledAppInfo) -> Unit,
  onRefresh: () -> Unit,
  onDismiss: () -> Unit,
  loadIcon: suspend (String) -> ImageBitmap?
) {
  var searchQuery by remember { mutableStateOf("") }
  var gamesOnly by remember { mutableStateOf(false) }

  val filteredApps =
    remember(installedApps, searchQuery, gamesOnly) {
      installedApps.filter { app ->
        val matchesFilter = !gamesOnly || app.isGameCategory
        val matchesQuery =
          searchQuery.isBlank() ||
            app.label.contains(searchQuery, ignoreCase = true) ||
            app.packageName.contains(searchQuery, ignoreCase = true)
        matchesFilter && matchesQuery
      }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = MaterialTheme.colorScheme.surface
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text("Add Games & Apps", style = MaterialTheme.typography.titleLarge)
        Row {
          IconButton(onClick = onRefresh) {
            Icon(Icons.Filled.Refresh, contentDescription = "Rescan apps")
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Close")
          }
        }
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Search installed apps...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = !gamesOnly,
          onClick = { gamesOnly = false },
          label = { Text("All Apps (${installedApps.size})") }
        )
        FilterChip(
          selected = gamesOnly,
          onClick = { gamesOnly = true },
          label = { Text("Games (${installedApps.count { it.isGameCategory }})") }
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      LazyColumn(
        modifier = Modifier.fillMaxWidth().height(380.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        items(filteredApps, key = { it.packageName }) { app ->
          val isAdded = app.packageName in pinnedPackages
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              AppIconBadge(
                packageName = app.packageName,
                loadIcon = loadIcon,
                contentDescription = app.label,
                modifier = Modifier.size(42.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = app.label,
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = if (app.isGameCategory) "Detected Game" else app.packageName,
                  style = MaterialTheme.typography.bodySmall,
                  color =
                    if (app.isGameCategory) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              if (isAdded) {
                OutlinedButton(
                  onClick = { onRemoveApp(app) },
                  modifier = Modifier.height(48.dp)
                ) {
                  Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Docked")
                }
              } else {
                Button(
                  onClick = { onAddApp(app) },
                  modifier = Modifier.height(48.dp)
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Add")
                }
              }
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameTuningBottomSheet(
  game: GameEntryEntity,
  supportedRefreshRates: List<Int>,
  touchProfiles: List<TouchProfileEntity>,
  onSave: (GameEntryEntity) -> Unit,
  onRemove: () -> Unit,
  onDismiss: () -> Unit
) {
  var selectedMode by remember {
    mutableStateOf(
      runCatching { PerformanceMode.valueOf(game.performanceMode) }
        .getOrDefault(PerformanceMode.BALANCED)
    )
  }
  var selectedGraphics by remember {
    mutableStateOf(
      runCatching { GraphicsPreset.valueOf(game.graphicsPreset) }
        .getOrDefault(GraphicsPreset.BALANCED)
    )
  }
  var targetFps by remember { mutableStateOf(game.targetFps) }
  var dndEnabled by remember { mutableStateOf(game.dndEnabled) }
  var brightnessLock by remember { mutableStateOf(game.brightnessLockEnabled) }
  var brightnessLevel by remember { mutableStateOf(game.brightnessLevel) }
  var crosshairEnabled by remember { mutableStateOf(game.crosshairEnabled) }
  var aimAssistEnabled by remember { mutableStateOf(game.aimAssistEnabled) }
  var aimSensBoost by remember { mutableStateOf(game.aimSensitivityBoost) }
  var selectedTouchProfileId by remember { mutableStateOf(game.touchProfileId) }

  val fpsOptions =
    remember(supportedRefreshRates) {
      (listOf(30, 60, 90, 120) + supportedRefreshRates).distinct().sorted()
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = MaterialTheme.colorScheme.surface
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Tune ${game.displayName}",
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "Per-game launch profile & environment locks",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Filled.Close, contentDescription = "Close tuning")
        }
      }

      Text("Performance Engine", style = MaterialTheme.typography.labelLarge)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        PerformanceMode.entries.forEach { mode ->
          val active = selectedMode == mode
          Surface(
            onClick = { selectedMode = mode },
            shape = RoundedCornerShape(14.dp),
            color =
              if (active) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceContainer,
            border =
              BorderStroke(
                1.dp,
                if (active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant
              ),
            modifier = Modifier.weight(1f)
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = null,
                tint =
                  if (active) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = mode.label,
                style = MaterialTheme.typography.labelLarge,
                color =
                  if (active) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurface
              )
            }
          }
        }
      }

      Text("Graphics & Smoothness Preset", style = MaterialTheme.typography.labelLarge)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(GraphicsPreset.entries) { preset ->
          FilterChip(
            selected = selectedGraphics == preset,
            onClick = {
              selectedGraphics = preset
              if (preset == GraphicsPreset.SUPER_SMOOTH) {
                targetFps = supportedRefreshRates.maxOrNull()?.coerceAtLeast(60) ?: 120
              }
            },
            label = { Text(preset.label) }
          )
        }
      }

      Text("Target Frame Pacing", style = MaterialTheme.typography.labelLarge)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(fpsOptions) { fps ->
          FilterChip(
            selected = targetFps == fps,
            onClick = { targetFps = fps },
            label = { Text("$fps FPS") }
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Aim Assist & Reticle HUD", style = MaterialTheme.typography.titleSmall)
          Text(
            "Enable HUD reticle focus ring & drag-shot boost (${String.format("%.2f", aimSensBoost)}x)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Switch(
          checked = aimAssistEnabled,
          onCheckedChange = {
            aimAssistEnabled = it
            if (it) crosshairEnabled = true
          }
        )
      }

      if (aimAssistEnabled) {
        Slider(
          value = aimSensBoost,
          onValueChange = { aimSensBoost = it },
          valueRange = 1.0f..2.0f
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Do Not Disturb Shield", style = MaterialTheme.typography.titleSmall)
          Text(
            "Silence notifications during launch session",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Switch(checked = dndEnabled, onCheckedChange = { dndEnabled = it })
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Brightness Lock", style = MaterialTheme.typography.titleSmall)
          Text(
            "Apply fixed display brightness (${(brightnessLevel * 100).roundToInt()}%)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Switch(checked = brightnessLock, onCheckedChange = { brightnessLock = it })
      }

      if (brightnessLock) {
        Slider(
          value = brightnessLevel,
          onValueChange = { brightnessLevel = it },
          valueRange = 0.15f..1.0f
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Crosshair Preset", style = MaterialTheme.typography.titleSmall)
          Text(
            "Highlight reticle ready in Zayon HUD",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Switch(checked = crosshairEnabled, onCheckedChange = { crosshairEnabled = it })
      }

      if (touchProfiles.isNotEmpty()) {
        Text("Game Lab Touch Profile", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = selectedTouchProfileId == null,
              onClick = { selectedTouchProfileId = null },
              label = { Text("Default") }
            )
          }
          items(touchProfiles, key = { it.id }) { profile ->
            FilterChip(
              selected = selectedTouchProfileId == profile.id,
              onClick = { selectedTouchProfileId = profile.id },
              label = { Text(profile.name) }
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        TextButton(
          onClick = onRemove,
          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.height(48.dp)
        ) {
          Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Remove")
        }

        Button(
          onClick = {
            onSave(
              game.copy(
                performanceMode = selectedMode.name,
                graphicsPreset = selectedGraphics.name,
                targetFps = targetFps,
                dndEnabled = dndEnabled,
                brightnessLockEnabled = brightnessLock,
                brightnessLevel = brightnessLevel,
                crosshairEnabled = crosshairEnabled,
                aimAssistEnabled = aimAssistEnabled,
                aimSensitivityBoost = aimSensBoost,
                touchProfileId = selectedTouchProfileId
              )
            )
          },
          modifier = Modifier.height(48.dp).testTag("save_game_tuning_button")
        ) {
          Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Save Profile")
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

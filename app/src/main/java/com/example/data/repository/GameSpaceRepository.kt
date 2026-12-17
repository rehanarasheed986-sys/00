package com.example.data.repository

import com.example.data.device.DeviceAppsRepository
import com.example.data.device.InstalledAppInfo
import com.example.data.local.GameEntryEntity
import com.example.data.local.GameSpaceDao
import com.example.data.local.GraphicsPreset
import com.example.data.local.MacroActionType
import com.example.data.local.MacroEntity
import com.example.data.local.MacroStepEntity
import com.example.data.local.PerformanceMode
import com.example.data.local.TouchProfileEntity
import kotlinx.coroutines.flow.Flow

class GameSpaceRepository(
  private val dao: GameSpaceDao,
  private val appsRepository: DeviceAppsRepository
) {
  companion object {
    const val FREE_FIRE_MAX_PACKAGE = "com.dts.freefiremax"
    const val FREE_FIRE_PACKAGE = "com.dts.freefireth"
  }

  val pinnedGames: Flow<List<GameEntryEntity>> = dao.observePinnedGames()
  val allStoredGames: Flow<List<GameEntryEntity>> = dao.observeAllStoredGames()
  val touchProfiles: Flow<List<TouchProfileEntity>> = dao.observeTouchProfiles()
  val macros: Flow<List<MacroEntity>> = dao.observeMacros()
  val allMacroSteps: Flow<List<MacroStepEntity>> = dao.observeAllMacroSteps()

  suspend fun syncInstalledAppsAndSeedProfiles(): List<InstalledAppInfo> {
    seedDefaultTouchProfilesIfNeeded()
    seedDefaultMacrosIfNeeded()
    val installedApps = appsRepository.getLaunchableApps()
    val autoDetectedGames =
      installedApps
        .filter { it.isGameCategory || isFreeFirePackage(it.packageName) }
        .map { app ->
          val isFf = isFreeFirePackage(app.packageName)
          GameEntryEntity(
            packageName = app.packageName,
            displayName = app.label,
            isAutoDetectedGame = true,
            isPinnedToSpace = true,
            performanceMode =
              if (isFf) PerformanceMode.PRO_BOOST.name else PerformanceMode.BALANCED.name,
            targetFps = if (isFf) 120 else 60,
            crosshairEnabled = isFf,
            graphicsPreset =
              if (isFf) GraphicsPreset.SUPER_SMOOTH.name else GraphicsPreset.BALANCED.name,
            aimAssistEnabled = isFf,
            aimSensitivityBoost = if (isFf) 1.35f else 1.0f
          )
        }
    if (autoDetectedGames.isNotEmpty()) {
      dao.insertGamesIfAbsent(autoDetectedGames)
    }
    return installedApps
  }

  private fun isFreeFirePackage(pkg: String): Boolean =
    pkg == FREE_FIRE_MAX_PACKAGE || pkg == FREE_FIRE_PACKAGE

  private suspend fun seedDefaultTouchProfilesIfNeeded() {
    if (dao.countTouchProfiles() == 0) {
      dao.upsertTouchProfile(
        TouchProfileEntity(
          name = "FPS Precision",
          sensitivityScale = 1.25f,
          responseSpeed = 9,
          edgeDeadZonePercent = 6,
          measuredSamplingHz = 120,
          maxTouchPoints = 5
        )
      )
      dao.upsertTouchProfile(
        TouchProfileEntity(
          name = "MOBA Fast Swipe",
          sensitivityScale = 1.45f,
          responseSpeed = 10,
          edgeDeadZonePercent = 3,
          measuredSamplingHz = 120,
          maxTouchPoints = 5
        )
      )
    }
  }

  private suspend fun seedDefaultMacrosIfNeeded() {
    if (dao.countMacros() == 0) {
      dao.saveMacroWithSteps(
        macro = MacroEntity(name = "Quick Drop & Reload", repeatCount = 1, speedMultiplier = 1.0f),
        steps =
          listOf(
            MacroStepEntity(
              macroId = 0,
              stepOrder = 0,
              actionType = MacroActionType.TAP.name,
              startXRatio = 0.84f,
              startYRatio = 0.72f,
              durationMs = 70L,
              delayAfterMs = 140L
            ),
            MacroStepEntity(
              macroId = 0,
              stepOrder = 1,
              actionType = MacroActionType.SWIPE.name,
              startXRatio = 0.72f,
              startYRatio = 0.78f,
              endXRatio = 0.88f,
              endYRatio = 0.54f,
              durationMs = 220L,
              delayAfterMs = 160L
            ),
            MacroStepEntity(
              macroId = 0,
              stepOrder = 2,
              actionType = MacroActionType.TAP.name,
              startXRatio = 0.86f,
              startYRatio = 0.62f,
              durationMs = 70L,
              delayAfterMs = 120L
            )
          )
      )
      dao.saveMacroWithSteps(
        macro = MacroEntity(name = "Auto Collect Cycle", repeatCount = 3, speedMultiplier = 1.0f),
        steps =
          listOf(
            MacroStepEntity(
              macroId = 0,
              stepOrder = 0,
              actionType = MacroActionType.TAP.name,
              startXRatio = 0.52f,
              startYRatio = 0.68f,
              durationMs = 80L,
              delayAfterMs = 260L
            ),
            MacroStepEntity(
              macroId = 0,
              stepOrder = 1,
              actionType = MacroActionType.HOLD.name,
              startXRatio = 0.78f,
              startYRatio = 0.76f,
              durationMs = 450L,
              delayAfterMs = 200L
            )
          )
      )
    }
  }

  suspend fun addAppToSpace(app: InstalledAppInfo, defaultMode: PerformanceMode) {
    val existing = dao.getGameByPackage(app.packageName)
    if (existing != null) {
      dao.setPinned(app.packageName, true)
    } else {
      dao.upsertGame(
        GameEntryEntity(
          packageName = app.packageName,
          displayName = app.label,
          isAutoDetectedGame = app.isGameCategory,
          isPinnedToSpace = true,
          performanceMode = defaultMode.name,
          targetFps = 60
        )
      )
    }
  }

  suspend fun removeFromSpace(packageName: String) {
    dao.setPinned(packageName, false)
  }

  suspend fun updateGameConfig(game: GameEntryEntity) {
    dao.updateGame(game)
  }

  suspend fun recordLaunch(packageName: String) {
    dao.recordLaunchSession(packageName, System.currentTimeMillis(), addedSeconds = 0L)
  }

  suspend fun recordSessionDuration(packageName: String, seconds: Long) {
    if (seconds > 0L) {
      dao.recordLaunchSession(packageName, System.currentTimeMillis(), addedSeconds = seconds)
    }
  }

  suspend fun saveTouchProfile(profile: TouchProfileEntity) {
    dao.upsertTouchProfile(profile)
  }

  suspend fun deleteTouchProfile(id: Int) {
    dao.deleteTouchProfile(id)
  }

  suspend fun saveMacro(macro: MacroEntity, steps: List<MacroStepEntity>): Int {
    return dao.saveMacroWithSteps(macro, steps)
  }

  suspend fun deleteMacro(macroId: Int) {
    dao.deleteMacroAndSteps(macroId)
  }
}

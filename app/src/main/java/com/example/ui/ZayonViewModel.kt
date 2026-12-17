package com.example.ui

import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.device.DeviceAppsRepository
import com.example.data.device.DeviceTelemetry
import com.example.data.device.DeviceTelemetryMonitor
import com.example.data.device.InstalledAppInfo
import com.example.data.device.MemoryBoostResult
import com.example.data.device.ZayonMacroAccessibilityService
import com.example.data.local.GameEntryEntity
import com.example.data.local.MacroActionType
import com.example.data.local.MacroEntity
import com.example.data.local.MacroStepEntity
import com.example.data.local.PerformanceMode
import com.example.data.local.TouchProfileEntity
import com.example.data.local.ZayonDatabase
import com.example.data.preferences.ConsolePreferences
import com.example.data.preferences.ConsolePreferencesRepository
import com.example.data.preferences.CrosshairStyle
import com.example.data.preferences.ThemePreference
import com.example.data.repository.GameSpaceRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ActiveGameSession(
  val game: GameEntryEntity,
  val startedAtMillis: Long,
  val dndWasActivated: Boolean
)

data class MacroWithSteps(
  val macro: MacroEntity,
  val steps: List<MacroStepEntity>
)

data class MacroPlaybackState(
  val macroId: Int,
  val macroName: String,
  val currentStepIndex: Int,
  val currentCycle: Int,
  val totalCycles: Int,
  val activeStep: MacroStepEntity?,
  val usingSystemService: Boolean
)

class ZayonViewModel(application: Application) : AndroidViewModel(application) {
  private val database = ZayonDatabase.getInstance(application)
  private val appsRepository = DeviceAppsRepository(application)
  private val repository = GameSpaceRepository(database.gameSpaceDao(), appsRepository)
  private val telemetryMonitor = DeviceTelemetryMonitor(application)
  private val prefsRepository = ConsolePreferencesRepository(application)

  val pinnedGames: StateFlow<List<GameEntryEntity>> =
    repository.pinnedGames.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val touchProfiles: StateFlow<List<TouchProfileEntity>> =
    repository.touchProfiles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val macrosWithSteps: StateFlow<List<MacroWithSteps>> =
    combine(repository.macros, repository.allMacroSteps) { macroList, stepList ->
        val grouped = stepList.groupBy { it.macroId }
        macroList.map { macro ->
          MacroWithSteps(macro = macro, steps = grouped[macro.id].orEmpty())
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val isMacroServiceEnabled: StateFlow<Boolean> = ZayonMacroAccessibilityService.isConnected

  val telemetry: StateFlow<DeviceTelemetry> = telemetryMonitor.telemetry

  val preferences: StateFlow<ConsolePreferences> =
    prefsRepository.preferences.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      ConsolePreferences()
    )

  private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
  val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

  private val _isScanningApps = MutableStateFlow(true)
  val isScanningApps: StateFlow<Boolean> = _isScanningApps.asStateFlow()

  private val _selectedGamePackage = MutableStateFlow<String?>(null)
  val selectedGamePackage: StateFlow<String?> = _selectedGamePackage.asStateFlow()

  private val _isBoosting = MutableStateFlow(false)
  val isBoosting: StateFlow<Boolean> = _isBoosting.asStateFlow()

  private val _lastBoostResult = MutableStateFlow<MemoryBoostResult?>(null)
  val lastBoostResult: StateFlow<MemoryBoostResult?> = _lastBoostResult.asStateFlow()

  private val _isTestingPing = MutableStateFlow(false)
  val isTestingPing: StateFlow<Boolean> = _isTestingPing.asStateFlow()

  private val _showFloatingToolkit = MutableStateFlow(false)
  val showFloatingToolkit: StateFlow<Boolean> = _showFloatingToolkit.asStateFlow()

  private val _activeSession = MutableStateFlow<ActiveGameSession?>(null)
  val activeSession: StateFlow<ActiveGameSession?> = _activeSession.asStateFlow()

  private val _macroPlaybackState = MutableStateFlow<MacroPlaybackState?>(null)
  val macroPlaybackState: StateFlow<MacroPlaybackState?> = _macroPlaybackState.asStateFlow()

  private var macroPlaybackJob: Job? = null

  private val _statusMessage = MutableStateFlow<String?>(null)
  val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

  init {
    telemetryMonitor.start(viewModelScope)
    refreshInstalledApps()
    viewModelScope.launch {
      telemetryMonitor.measurePingLatency()
    }
  }

  override fun onCleared() {
    super.onCleared()
    telemetryMonitor.stop()
  }

  fun refreshInstalledApps() {
    viewModelScope.launch {
      _isScanningApps.value = true
      val apps = repository.syncInstalledAppsAndSeedProfiles()
      _installedApps.value = apps
      _isScanningApps.value = false
    }
  }

  fun refreshSystemStatus() {
    telemetryMonitor.refreshDndStatus()
    val currentSession = _activeSession.value
    if (currentSession != null) {
      val elapsedSec = ((System.currentTimeMillis() - currentSession.startedAtMillis) / 1000L).coerceAtLeast(0L)
      viewModelScope.launch {
        repository.recordSessionDuration(currentSession.game.packageName, elapsedSec)
      }
      if (currentSession.dndWasActivated) {
        telemetryMonitor.toggleDnd(false)
      }
      _activeSession.value = null
      _statusMessage.value = "Session ended for ${currentSession.game.displayName} (${elapsedSec}s logged)"
    }
  }

  fun selectGame(packageName: String?) {
    _selectedGamePackage.value = packageName
  }

  fun addAppToSpace(app: InstalledAppInfo) {
    viewModelScope.launch {
      val mode = preferences.first().defaultPerformanceMode
      repository.addAppToSpace(app, mode)
      _selectedGamePackage.value = app.packageName
      _statusMessage.value = "${app.label} added to Zayon Space"
    }
  }

  fun removeFromSpace(packageName: String, displayName: String) {
    viewModelScope.launch {
      repository.removeFromSpace(packageName)
      if (_selectedGamePackage.value == packageName) {
        _selectedGamePackage.value = null
      }
      _statusMessage.value = "$displayName removed from Space"
    }
  }

  fun updateGameConfig(updated: GameEntryEntity) {
    viewModelScope.launch {
      repository.updateGameConfig(updated)
    }
  }

  fun launchGameWithProfile(game: GameEntryEntity, onApplyBrightness: (Float?) -> Unit) {
    viewModelScope.launch {
      _isBoosting.value = true
      val boostResult = telemetryMonitor.boostMemory()
      _lastBoostResult.value = boostResult

      var activatedDnd = false
      if (game.dndEnabled && preferences.value.autoDndOnLaunch) {
        activatedDnd = telemetryMonitor.toggleDnd(true)
      }

      if (game.brightnessLockEnabled) {
        onApplyBrightness(game.brightnessLevel)
      } else {
        onApplyBrightness(null)
      }

      delay(350L)
      _isBoosting.value = false

      repository.recordLaunch(game.packageName)
      val launched = appsRepository.launchApp(game.packageName)
      if (launched) {
        _activeSession.value =
          ActiveGameSession(
            game = game,
            startedAtMillis = System.currentTimeMillis(),
            dndWasActivated = activatedDnd
          )
      } else {
        if (activatedDnd) telemetryMonitor.toggleDnd(false)
        _statusMessage.value = "Unable to launch ${game.displayName}"
      }
    }
  }

  fun runMemoryBoost() {
    if (_isBoosting.value) return
    viewModelScope.launch {
      _isBoosting.value = true
      val result = telemetryMonitor.boostMemory()
      _lastBoostResult.value = result
      _isBoosting.value = false
      _statusMessage.value =
        if (result.freedMb > 0L) "Freed ${result.freedMb} MB (${result.afterAvailMb} MB available)"
        else "Memory optimized (${result.afterAvailMb} MB available)"
    }
  }

  fun runPingDiagnostic() {
    if (_isTestingPing.value) return
    viewModelScope.launch {
      _isTestingPing.value = true
      val ping = telemetryMonitor.measurePingLatency()
      _isTestingPing.value = false
      if (ping == null) {
        _statusMessage.value = "Network unreachable — check Wi-Fi or cellular data"
      }
    }
  }

  fun toggleDnd(enable: Boolean): Boolean {
    val ok = telemetryMonitor.toggleDnd(enable)
    if (!ok) {
      _statusMessage.value = "Grant Do Not Disturb access in Console settings to toggle DND"
    }
    return ok
  }

  fun buildDndSettingsIntent(): Intent =
    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

  fun setShowFloatingToolkit(visible: Boolean) {
    _showFloatingToolkit.value = visible
  }

  fun saveTouchProfile(
    name: String,
    sensitivityScale: Float,
    responseSpeed: Int,
    edgeDeadZonePercent: Int,
    measuredSamplingHz: Int,
    maxTouchPoints: Int
  ) {
    viewModelScope.launch {
      val cleanName = name.trim().ifEmpty { "Custom Profile" }
      repository.saveTouchProfile(
        TouchProfileEntity(
          name = cleanName,
          sensitivityScale = sensitivityScale,
          responseSpeed = responseSpeed,
          edgeDeadZonePercent = edgeDeadZonePercent,
          measuredSamplingHz = measuredSamplingHz,
          maxTouchPoints = maxTouchPoints
        )
      )
      _statusMessage.value = "Saved touch profile: $cleanName"
    }
  }

  fun deleteTouchProfile(profile: TouchProfileEntity) {
    viewModelScope.launch {
      repository.deleteTouchProfile(profile.id)
      _statusMessage.value = "Deleted ${profile.name}"
    }
  }

  fun setDefaultPerformanceMode(mode: PerformanceMode) {
    viewModelScope.launch { prefsRepository.setDefaultPerformanceMode(mode) }
  }

  fun setThermalAlertCelsius(tempC: Float) {
    viewModelScope.launch { prefsRepository.setThermalAlertCelsius(tempC) }
  }

  fun setUseFahrenheit(useF: Boolean) {
    viewModelScope.launch { prefsRepository.setUseFahrenheit(useF) }
  }

  fun setAutoDndOnLaunch(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setAutoDndOnLaunch(enabled) }
  }

  fun setShowOverlayDock(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setShowOverlayDock(enabled) }
  }

  fun setCrosshairConfig(style: CrosshairStyle, colorIndex: Int, sizeDp: Float) {
    viewModelScope.launch { prefsRepository.setCrosshairConfig(style, colorIndex, sizeDp) }
  }

  fun setAimAssistConfig(ringEnabled: Boolean, dragSensitivity: Float) {
    viewModelScope.launch { prefsRepository.setAimAssistConfig(ringEnabled, dragSensitivity) }
  }

  fun setFfMaxSuperSmoothEnabled(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setFfMaxSuperSmoothEnabled(enabled) }
  }

  fun applyFreeFireMaxSuperSmoothPreset(targetPackage: String? = null) {
    viewModelScope.launch {
      val maxHz = telemetry.value.displayInfo.supportedRefreshRatesHz.maxOrNull() ?: 60
      val targetFps = maxHz.coerceAtLeast(60)
      prefsRepository.setFfMaxSuperSmoothEnabled(true)
      prefsRepository.setAimAssistConfig(ringEnabled = true, dragSensitivity = 1.45f)

      val pinned = pinnedGames.value
      val target =
        pinned.firstOrNull {
          it.packageName == GameSpaceRepository.FREE_FIRE_MAX_PACKAGE ||
            it.packageName == GameSpaceRepository.FREE_FIRE_PACKAGE
        } ?: pinned.firstOrNull { it.packageName == targetPackage } ?: pinned.firstOrNull()

      if (target != null) {
        repository.updateGameConfig(
          target.copy(
            performanceMode = PerformanceMode.PRO_BOOST.name,
            graphicsPreset = com.example.data.local.GraphicsPreset.SUPER_SMOOTH.name,
            targetFps = targetFps,
            crosshairEnabled = true,
            aimAssistEnabled = true,
            aimSensitivityBoost = 1.45f
          )
        )
        _statusMessage.value =
          "Super Smooth (${targetFps}Hz) + Aim Assist applied to ${target.displayName}"
      } else {
        _statusMessage.value = "Super Smooth (${targetFps}Hz) + Aim Assist preset activated"
      }
      _showFloatingToolkit.value = true
    }
  }

  fun setThemePreference(theme: ThemePreference) {
    viewModelScope.launch { prefsRepository.setThemePreference(theme) }
  }

  fun clearStatusMessage() {
    _statusMessage.value = null
  }

  fun saveMacro(macro: MacroEntity, steps: List<MacroStepEntity>) {
    viewModelScope.launch {
      val cleanMacro = macro.copy(name = macro.name.trim().ifEmpty { "Custom Macro" })
      repository.saveMacro(cleanMacro, steps)
      _statusMessage.value = "Saved macro: ${cleanMacro.name}"
    }
  }

  fun deleteMacro(macro: MacroEntity) {
    viewModelScope.launch {
      if (_macroPlaybackState.value?.macroId == macro.id) {
        stopMacroPlayback()
      }
      repository.deleteMacro(macro.id)
      _statusMessage.value = "Deleted ${macro.name}"
    }
  }

  fun runMacro(item: MacroWithSteps) {
    if (item.steps.isEmpty()) {
      _statusMessage.value = "Add at least one step before running ${item.macro.name}"
      return
    }
    macroPlaybackJob?.cancel()
    macroPlaybackJob =
      viewModelScope.launch {
        val service = ZayonMacroAccessibilityService.activeInstance
        val usingSystem = service != null
        val totalCycles = item.macro.repeatCount.coerceAtLeast(0)
        val speed = item.macro.speedMultiplier.coerceIn(0.25f, 4f)
        var cycle = 1

        while (isActive && (totalCycles == 0 || cycle <= totalCycles)) {
          item.steps.forEachIndexed { idx, step ->
            if (!isActive) return@launch
            _macroPlaybackState.value =
              MacroPlaybackState(
                macroId = item.macro.id,
                macroName = item.macro.name,
                currentStepIndex = idx,
                currentCycle = cycle,
                totalCycles = totalCycles,
                activeStep = step,
                usingSystemService = usingSystem
              )
            val action =
              runCatching { MacroActionType.valueOf(step.actionType) }
                .getOrDefault(MacroActionType.TAP)
            if (service != null && action != MacroActionType.DELAY) {
              service.executeStep(step, speed)
            } else {
              val scaledDur = (step.durationMs / speed).toLong().coerceIn(40L, 4000L)
              delay(scaledDur)
            }
            val scaledDelay = (step.delayAfterMs / speed).toLong().coerceIn(0L, 5000L)
            if (scaledDelay > 0L) delay(scaledDelay)
          }
          cycle++
        }
        _macroPlaybackState.value = null
      }
  }

  fun stopMacroPlayback() {
    macroPlaybackJob?.cancel()
    macroPlaybackJob = null
    _macroPlaybackState.value = null
  }

  fun buildAccessibilitySettingsIntent(): Intent =
    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

  fun buildDeveloperSettingsIntent(): Intent =
    Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

  fun openShizukuApp() {
    val launched = appsRepository.launchApp("moe.shizuku.privileged.api")
    if (!launched) {
      _statusMessage.value = "Shizuku not installed — install Shizuku & follow Wireless ADB steps below"
    }
  }

  suspend fun loadAppIcon(packageName: String): ImageBitmap? = appsRepository.loadAppIcon(packageName)
}

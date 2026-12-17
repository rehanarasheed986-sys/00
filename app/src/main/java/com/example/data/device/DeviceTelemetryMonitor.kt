package com.example.data.device

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import android.view.Choreographer
import android.view.Display
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ThermalState(val label: String, val severityIndex: Int) {
  NOMINAL("Nominal", 0),
  LIGHT("Warm", 1),
  MODERATE("Moderate", 2),
  SEVERE("High Heat", 3),
  CRITICAL("Thermal Alert", 4)
}

data class DisplayModeInfo(
  val refreshRateHz: Int,
  val widthPx: Int,
  val heightPx: Int,
  val supportedRefreshRatesHz: List<Int>,
  val densityDpi: Int
)

data class DeviceTelemetry(
  val totalRamMb: Long = 0L,
  val availRamMb: Long = 0L,
  val ramUsedPercent: Int = 0,
  val isLowMemory: Boolean = false,
  val batteryPercent: Int = 100,
  val batteryTempCelsius: Float = 30.0f,
  val batteryVoltageMv: Int = 0,
  val isCharging: Boolean = false,
  val thermalState: ThermalState = ThermalState.NOMINAL,
  val totalStorageGb: Float = 0f,
  val availStorageGb: Float = 0f,
  val measuredFps: Int = 60,
  val frameTimeMs: Float = 16.6f,
  val fpsHistory: List<Int> = emptyList(),
  val networkType: String = "Offline",
  val downstreamKbps: Int = 0,
  val lastPingMs: Int? = null,
  val pingHistoryMs: List<Int> = emptyList(),
  val displayInfo: DisplayModeInfo =
    DisplayModeInfo(
      refreshRateHz = 60,
      widthPx = 1080,
      heightPx = 2400,
      supportedRefreshRatesHz = listOf(60),
      densityDpi = 420
    ),
  val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
  val deviceModel: String = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
  val androidVersion: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
  val isDndAccessGranted: Boolean = false,
  val isDndActive: Boolean = false,
  val isShizukuInstalled: Boolean = false,
  val isDeveloperOptionsEnabled: Boolean = false
)

data class MemoryBoostResult(
  val beforeAvailMb: Long,
  val afterAvailMb: Long,
  val freedMb: Long
)

class DeviceTelemetryMonitor(private val context: Context) {
  private val activityManager =
    context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
  private val powerManager =
    context.getSystemService(Context.POWER_SERVICE) as PowerManager
  private val notificationManager =
    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
  private val connectivityManager =
    context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
  private val displayManager =
    context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager

  private val _telemetry = MutableStateFlow(readSnapshot(currentFps = 60, frameMs = 16.6f))
  val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

  private var pollingJob: Job? = null
  private var choreographerRunning = false
  private var lastFrameNanos = 0L
  private var frameCount = 0
  private var windowStartNanos = 0L
  private var latestFps = 60
  private var latestFrameTimeMs = 16.6f

  private val frameCallback =
    object : Choreographer.FrameCallback {
      override fun doFrame(frameTimeNanos: Long) {
        if (!choreographerRunning) return
        if (lastFrameNanos > 0L) {
          val deltaNs = frameTimeNanos - lastFrameNanos
          if (deltaNs > 0L) {
            latestFrameTimeMs = deltaNs / 1_000_000f
          }
        }
        lastFrameNanos = frameTimeNanos
        if (windowStartNanos == 0L) {
          windowStartNanos = frameTimeNanos
        }
        frameCount++
        val elapsedNs = frameTimeNanos - windowStartNanos
        if (elapsedNs >= 500_000_000L) {
          val fps = ((frameCount * 1_000_000_000.0) / elapsedNs).toInt().coerceIn(1, 240)
          latestFps = fps
          frameCount = 0
          windowStartNanos = frameTimeNanos
        }
        Choreographer.getInstance().postFrameCallback(this)
      }
    }

  fun start(scope: CoroutineScope) {
    if (pollingJob?.isActive == true) return
    scope.launch(Dispatchers.Main.immediate) {
      if (!choreographerRunning) {
        choreographerRunning = true
        lastFrameNanos = 0L
        windowStartNanos = 0L
        frameCount = 0
        Choreographer.getInstance().postFrameCallback(frameCallback)
      }
    }
    pollingJob =
      scope.launch(Dispatchers.Default) {
        while (isActive) {
          val snapshot = readSnapshot(latestFps, latestFrameTimeMs)
          _telemetry.update { prev ->
            val updatedFpsHistory = (prev.fpsHistory + snapshot.measuredFps).takeLast(24)
            snapshot.copy(
              fpsHistory = updatedFpsHistory,
              lastPingMs = prev.lastPingMs,
              pingHistoryMs = prev.pingHistoryMs
            )
          }
          delay(1000L)
        }
      }
  }

  fun stop() {
    pollingJob?.cancel()
    pollingJob = null
    choreographerRunning = false
  }

  fun refreshDndStatus() {
    val granted = notificationManager.isNotificationPolicyAccessGranted
    val active =
      if (granted) {
        notificationManager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
      } else {
        false
      }
    _telemetry.update { it.copy(isDndAccessGranted = granted, isDndActive = active) }
  }

  fun toggleDnd(enable: Boolean): Boolean {
    if (!notificationManager.isNotificationPolicyAccessGranted) {
      refreshDndStatus()
      return false
    }
    return runCatching {
      notificationManager.setInterruptionFilter(
        if (enable) NotificationManager.INTERRUPTION_FILTER_PRIORITY
        else NotificationManager.INTERRUPTION_FILTER_ALL
      )
      refreshDndStatus()
      true
    }.getOrDefault(false)
  }

  suspend fun boostMemory(): MemoryBoostResult =
    withContext(Dispatchers.IO) {
      val memBefore = ActivityManager.MemoryInfo()
      activityManager.getMemoryInfo(memBefore)
      val beforeMb = memBefore.availMem / (1024L * 1024L)

      runCatching {
        context.cacheDir.listFiles()?.forEach { file ->
          if (file.isFile && file.name.startsWith("tmp_")) {
            file.delete()
          }
        }
      }
      System.gc()
      delay(350L)

      val memAfter = ActivityManager.MemoryInfo()
      activityManager.getMemoryInfo(memAfter)
      val afterMb = memAfter.availMem / (1024L * 1024L)
      val freedMb = (afterMb - beforeMb).coerceAtLeast(0L)

      _telemetry.update { current ->
        val totalMb = memAfter.totalMem / (1024L * 1024L)
        val usedPct =
          if (totalMb > 0L) (((totalMb - afterMb).toFloat() / totalMb) * 100f).toInt().coerceIn(0, 100)
          else current.ramUsedPercent
        current.copy(availRamMb = afterMb, ramUsedPercent = usedPct)
      }
      MemoryBoostResult(beforeAvailMb = beforeMb, afterAvailMb = afterMb, freedMb = freedMb)
    }

  suspend fun measurePingLatency(): Int? =
    withContext(Dispatchers.IO) {
      val rtt = probeTcpRtt("1.1.1.1", 443) ?: probeTcpRtt("8.8.8.8", 53)
      if (rtt != null) {
        _telemetry.update { prev ->
          prev.copy(
            lastPingMs = rtt,
            pingHistoryMs = (prev.pingHistoryMs + rtt).takeLast(16)
          )
        }
      } else {
        _telemetry.update { prev -> prev.copy(lastPingMs = null) }
      }
      rtt
    }

  private fun probeTcpRtt(host: String, port: Int): Int? {
    return runCatching {
      val startNs = System.nanoTime()
      Socket().use { socket ->
        socket.connect(InetSocketAddress(host, port), 1800)
      }
      ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
    }.getOrNull()
  }

  private fun readSnapshot(currentFps: Int, frameMs: Float): DeviceTelemetry {
    val memInfo = ActivityManager.MemoryInfo()
    activityManager.getMemoryInfo(memInfo)
    val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
    val availRamMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(0L)
    val ramUsedPct = (((totalRamMb - availRamMb).toFloat() / totalRamMb) * 100f).toInt().coerceIn(0, 100)

    val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val batteryPct =
      if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
    val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300) ?: 300
    val batteryTempC = rawTemp / 10f
    val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
    val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val isCharging =
      status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL

    val thermalState = readThermalState(batteryTempC)

    val statFs = StatFs(Environment.getDataDirectory().path)
    val totalBytes = statFs.blockCountLong * statFs.blockSizeLong
    val availBytes = statFs.availableBlocksLong * statFs.blockSizeLong
    val totalGb = totalBytes / (1024f * 1024f * 1024f)
    val availGb = availBytes / (1024f * 1024f * 1024f)

    val (networkType, downstreamKbps) = readNetworkSummary()
    val displayInfo = readDisplayInfo()

    val dndGranted = notificationManager.isNotificationPolicyAccessGranted
    val dndActive =
      if (dndGranted) {
        notificationManager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
      } else {
        false
      }

    val shizukuInstalled =
      runCatching {
        context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
        true
      }.getOrDefault(false)

    val devOptionsEnabled =
      runCatching {
        Settings.Global.getInt(
          context.contentResolver,
          Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
          0
        ) == 1
      }.getOrDefault(false)

    return DeviceTelemetry(
      totalRamMb = totalRamMb,
      availRamMb = availRamMb,
      ramUsedPercent = ramUsedPct,
      isLowMemory = memInfo.lowMemory,
      batteryPercent = batteryPct,
      batteryTempCelsius = batteryTempC,
      batteryVoltageMv = voltageMv,
      isCharging = isCharging,
      thermalState = thermalState,
      totalStorageGb = totalGb,
      availStorageGb = availGb,
      measuredFps = currentFps,
      frameTimeMs = frameMs,
      networkType = networkType,
      downstreamKbps = downstreamKbps,
      displayInfo = displayInfo,
      isDndAccessGranted = dndGranted,
      isDndActive = dndActive,
      isShizukuInstalled = shizukuInstalled,
      isDeveloperOptionsEnabled = devOptionsEnabled
    )
  }

  private fun readThermalState(tempC: Float): ThermalState {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      return when (powerManager.currentThermalStatus) {
        PowerManager.THERMAL_STATUS_NONE -> ThermalState.NOMINAL
        PowerManager.THERMAL_STATUS_LIGHT -> ThermalState.LIGHT
        PowerManager.THERMAL_STATUS_MODERATE -> ThermalState.MODERATE
        PowerManager.THERMAL_STATUS_SEVERE -> ThermalState.SEVERE
        PowerManager.THERMAL_STATUS_CRITICAL,
        PowerManager.THERMAL_STATUS_EMERGENCY,
        PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalState.CRITICAL
        else -> ThermalState.NOMINAL
      }
    }
    return when {
      tempC >= 45f -> ThermalState.CRITICAL
      tempC >= 42f -> ThermalState.SEVERE
      tempC >= 39f -> ThermalState.MODERATE
      tempC >= 36f -> ThermalState.LIGHT
      else -> ThermalState.NOMINAL
    }
  }

  private fun readNetworkSummary(): Pair<String, Int> {
    val activeNetwork = connectivityManager.activeNetwork ?: return "Offline" to 0
    val caps = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return "Offline" to 0
    val type =
      when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
        else -> "Connected"
      }
    return type to caps.linkDownstreamBandwidthKbps.coerceAtLeast(0)
  }

  private fun readDisplayInfo(): DisplayModeInfo {
    val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
    val metrics = context.resources.displayMetrics
    if (display == null) {
      return DisplayModeInfo(
        refreshRateHz = 60,
        widthPx = metrics.widthPixels,
        heightPx = metrics.heightPixels,
        supportedRefreshRatesHz = listOf(60),
        densityDpi = metrics.densityDpi
      )
    }
    val activeMode = display.mode
    val supportedRates =
      display.supportedModes
        .map { it.refreshRate.toInt() }
        .distinct()
        .sorted()
        .ifEmpty { listOf(activeMode.refreshRate.toInt().coerceAtLeast(60)) }
    return DisplayModeInfo(
      refreshRateHz = activeMode.refreshRate.toInt().coerceAtLeast(30),
      widthPx = activeMode.physicalWidth,
      heightPx = activeMode.physicalHeight,
      supportedRefreshRatesHz = supportedRates,
      densityDpi = metrics.densityDpi
    )
  }
}

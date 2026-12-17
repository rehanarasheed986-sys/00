package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.device.DeviceTelemetry
import com.example.data.device.MemoryBoostResult
import com.example.data.device.ThermalState
import com.example.data.preferences.ConsolePreferences
import com.example.data.preferences.CrosshairStyle
import com.example.ui.components.CrosshairReticleCanvas
import com.example.ui.components.RadialTelemetryGauge
import com.example.ui.components.TelemetrySparklineChart
import com.example.ui.components.crosshairColorForIndex
import com.example.ui.components.formatTemp
import com.example.ui.theme.ZayonHudNumberStyle
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Switch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.example.ui.components.SuperSmoothBezierGraph
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun HudBoostScreen(
  telemetry: DeviceTelemetry,
  preferences: ConsolePreferences,
  isBoosting: Boolean,
  lastBoostResult: MemoryBoostResult?,
  isTestingPing: Boolean,
  toolkitVisible: Boolean,
  onBoostMemory: () -> Unit,
  onTestPing: () -> Unit,
  onToggleToolkit: () -> Unit,
  onUpdateCrosshair: (CrosshairStyle, Int, Float) -> Unit,
  onUpdateAimAssist: (Boolean, Float) -> Unit,
  onToggleSuperSmooth: (Boolean) -> Unit,
  onApplyFfMaxPreset: () -> Unit,
  modifier: Modifier = Modifier
) {
  val tempProgress = ((telemetry.batteryTempCelsius - 20f) / 30f).coerceIn(0.05f, 1f)
  val isHot =
    telemetry.batteryTempCelsius >= preferences.thermalAlertCelsius ||
      telemetry.thermalState.severityIndex >= ThermalState.SEVERE.severityIndex
  val tempColor =
    if (isHot) MaterialTheme.colorScheme.error
    else if (telemetry.thermalState == ThermalState.MODERATE) MaterialTheme.colorScheme.tertiary
    else MaterialTheme.colorScheme.secondary

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column {
          Text(
            text = "TELEMETRY HUD",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
          Text(
            text = "${telemetry.deviceModel} · ${telemetry.cpuCores} cores",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        OutlinedButton(
          onClick = onToggleToolkit,
          modifier = Modifier.height(48.dp).testTag("toggle_toolkit_button")
        ) {
          Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (toolkitVisible) "Hide Dock" else "Open Dock")
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        RadialTelemetryGauge(
          title = "Memory",
          valueText = "${telemetry.ramUsedPercent}%",
          subtitle = "${telemetry.availRamMb}MB free",
          progress = telemetry.ramUsedPercent / 100f,
          accentColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f)
        )
        RadialTelemetryGauge(
          title = "Frame Rate",
          valueText = "${telemetry.measuredFps}",
          subtitle = "${telemetry.displayInfo.refreshRateHz}Hz cap",
          progress = telemetry.measuredFps / telemetry.displayInfo.refreshRateHz.toFloat().coerceAtLeast(60f),
          accentColor = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.weight(1f)
        )
        RadialTelemetryGauge(
          title = "Thermal",
          valueText = formatTemp(telemetry.batteryTempCelsius, preferences.useFahrenheit),
          subtitle = telemetry.thermalState.label,
          progress = tempProgress,
          accentColor = tempColor,
          modifier = Modifier.weight(1f)
        )
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.CleaningServices,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text("RAM & Storage Optimizer", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "${telemetry.availRamMb} MB available of ${telemetry.totalRamMb} MB",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            Button(
              onClick = onBoostMemory,
              enabled = !isBoosting,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.secondary,
                  contentColor = MaterialTheme.colorScheme.onSecondary
                ),
              modifier = Modifier.height(48.dp).testTag("boost_memory_button")
            ) {
              if (isBoosting) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onSecondary
                )
              } else {
                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
              }
              Spacer(modifier = Modifier.width(6.dp))
              Text(if (isBoosting) "Boosting" else "Boost")
            }
          }

          if (lastBoostResult != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
            ) {
              Text(
                text =
                  "Last optimization: ${lastBoostResult.beforeAvailMb} MB -> ${lastBoostResult.afterAvailMb} MB available (+${lastBoostResult.freedMb} MB reclaimed)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Storage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Internal Storage", style = MaterialTheme.typography.labelMedium)
            }
            Text(
              text =
                "${String.format("%.1f", telemetry.availStorageGb)} GB free / ${String.format("%.1f", telemetry.totalStorageGb)} GB",
              style = ZayonHudNumberStyle.copy(fontSize = 12.sp),
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          val storageUsedRatio =
            if (telemetry.totalStorageGb > 0f) {
              ((telemetry.totalStorageGb - telemetry.availStorageGb) / telemetry.totalStorageGb)
                .coerceIn(0f, 1f)
            } else 0f
          LinearProgressIndicator(
            progress = { storageUsedRatio },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
          )
        }
      }
    }

    item {
      val maxHz = telemetry.displayInfo.supportedRefreshRatesHz.maxOrNull()?.coerceAtLeast(60) ?: 60
      val targetFps = if (preferences.ffMaxSuperSmoothEnabled) maxHz else 60
      val smoothnessPct =
        remember(telemetry.fpsHistory, targetFps) {
          if (telemetry.fpsHistory.isEmpty()) 98
          else {
            val avg = telemetry.fpsHistory.average().toFloat()
            ((avg / targetFps.toFloat()) * 100f).roundToInt().coerceIn(50, 100)
          }
        }

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border =
          BorderStroke(
            1.dp,
            if (preferences.ffMaxSuperSmoothEnabled)
              MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outlineVariant
          )
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text("Free Fire MAX · Super Smooth Graph", style = MaterialTheme.typography.titleMedium)
                Text(
                  text =
                    "Target ${targetFps}Hz (${String.format("%.1f", 1000f / targetFps)}ms budget) · ${smoothnessPct}% stability",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            Text(
              text = "${telemetry.measuredFps} FPS",
              style = ZayonHudNumberStyle.copy(fontSize = 15.sp),
              color = MaterialTheme.colorScheme.secondary
            )
          }

          SuperSmoothBezierGraph(
            fpsHistory = telemetry.fpsHistory,
            targetFps = targetFps,
            superSmoothActive = preferences.ffMaxSuperSmoothEnabled,
            primaryLineColor = MaterialTheme.colorScheme.secondary,
            targetBudgetColor = MaterialTheme.colorScheme.primary,
            gridColor = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.fillMaxWidth().height(92.dp).testTag("super_smooth_graph")
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            FilterChip(
              selected = !preferences.ffMaxSuperSmoothEnabled,
              onClick = { onToggleSuperSmooth(false) },
              label = { Text("Standard") }
            )
            FilterChip(
              selected = preferences.ffMaxSuperSmoothEnabled,
              onClick = { onToggleSuperSmooth(true) },
              label = { Text("Super Smooth") }
            )
            Spacer(modifier = Modifier.weight(1f))
            Button(
              onClick = onApplyFfMaxPreset,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.secondary,
                  contentColor = MaterialTheme.colorScheme.onSecondary
                ),
              modifier = Modifier.height(48.dp).testTag("apply_ffmax_super_smooth_button")
            ) {
              Text("Apply FF MAX")
            }
          }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.NetworkCheck,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text("Network & Ping Probe", style = MaterialTheme.typography.titleMedium)
                val speedMbps = telemetry.downstreamKbps / 1000
                Text(
                  text =
                    if (telemetry.networkType == "Offline") "No active network"
                    else "${telemetry.networkType} · ${speedMbps} Mbps link",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            OutlinedButton(
              onClick = onTestPing,
              enabled = !isTestingPing,
              modifier = Modifier.height(48.dp).testTag("test_ping_button")
            ) {
              if (isTestingPing) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(6.dp))
              }
              Text(if (telemetry.lastPingMs != null) "${telemetry.lastPingMs} ms" else "Ping")
            }
          }

          if (telemetry.pingHistoryMs.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            TelemetrySparklineChart(
              values = telemetry.pingHistoryMs,
              lineColor = MaterialTheme.colorScheme.primary,
              minValue = 0f,
              maxValue = (telemetry.pingHistoryMs.maxOrNull() ?: 100).coerceAtLeast(80).toFloat(),
              modifier = Modifier.fillMaxWidth().height(54.dp)
            )
          }
        }
      }
    }

    item {
      val dragTrail = remember { mutableStateListOf<Offset>() }
      var dragVelocityText by remember { mutableStateOf("Swipe upward to calibrate drag-shot") }
      var dragLinearityPct by remember { mutableStateOf<Int?>(null) }
      val primaryColor = MaterialTheme.colorScheme.primary
      val secondaryColor = MaterialTheme.colorScheme.secondary
      val gridColor = MaterialTheme.colorScheme.outlineVariant

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.CenterFocusStrong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text("Aim Assist & Reticle Studio", style = MaterialTheme.typography.titleMedium)
                Text(
                  "Center reticle, focus ring & FF MAX drag-shot pad",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            Box(
              modifier =
                Modifier.size(54.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant),
              contentAlignment = Alignment.Center
            ) {
              CrosshairReticleCanvas(
                style = preferences.crosshairStyle,
                color = crosshairColorForIndex(preferences.crosshairColorIndex),
                sizeDp = preferences.crosshairSizeDp.coerceAtMost(40f),
                aimAssistRing = preferences.aimAssistRingEnabled
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Aim Assist Focus Ring", style = MaterialTheme.typography.titleSmall)
              Text(
                "Add tactical acquisition ring around HUD reticle",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Switch(
              checked = preferences.aimAssistRingEnabled,
              onCheckedChange = { enabled ->
                onUpdateAimAssist(enabled, preferences.dragShotSensitivity)
              }
            )
          }

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CrosshairStyle.entries) { style ->
              FilterChip(
                selected = preferences.crosshairStyle == style,
                onClick = {
                  onUpdateCrosshair(
                    style,
                    preferences.crosshairColorIndex,
                    preferences.crosshairSizeDp
                  )
                },
                label = { Text(style.label) }
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Text("Reticle Color", style = MaterialTheme.typography.labelMedium)
            listOf(0, 1, 2, 3).forEach { idx ->
              val swatchColor = crosshairColorForIndex(idx)
              val selected = preferences.crosshairColorIndex == idx
              Box(
                modifier =
                  Modifier.size(48.dp).padding(6.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(
                      width = if (selected) 3.dp else 1.dp,
                      color =
                        if (selected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.outline,
                      shape = CircleShape
                    )
                    .clickable {
                      onUpdateCrosshair(preferences.crosshairStyle, idx, preferences.crosshairSizeDp)
                    }
              )
            }
          }

          Column {
            Text(
              "Reticle Size: ${preferences.crosshairSizeDp.roundToInt()} dp",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
              value = preferences.crosshairSizeDp,
              onValueChange = {
                onUpdateCrosshair(preferences.crosshairStyle, preferences.crosshairColorIndex, it)
              },
              valueRange = 16f..48f
            )
          }

          Column {
            Text(
              "Drag-Shot Sensitivity Curve: ${String.format("%.2f", preferences.dragShotSensitivity)}x",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary
            )
            Slider(
              value = preferences.dragShotSensitivity,
              onValueChange = { onUpdateAimAssist(preferences.aimAssistRingEnabled, it) },
              valueRange = 1.0f..2.0f
            )
          }

          Text("Drag-Shot Calibration Pad", style = MaterialTheme.typography.labelLarge)
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().height(150.dp)
          ) {
            Box(modifier = Modifier.fillMaxSize()) {
              Canvas(
                modifier =
                  Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                      awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startTime = System.currentTimeMillis()
                        val startPos = down.position
                        var endPos = startPos
                        dragTrail.clear()
                        dragTrail.add(startPos)
                        down.consume()

                        while (true) {
                          val event = awaitPointerEvent()
                          val ch = event.changes.firstOrNull() ?: break
                          endPos = ch.position
                          dragTrail.add(endPos)
                          ch.consume()
                          if (!ch.pressed) break
                        }

                        val dt = (System.currentTimeMillis() - startTime).coerceAtLeast(16L)
                        val dy = startPos.y - endPos.y
                        val dx = abs(endPos.x - startPos.x)
                        val dist = hypot(dx, abs(dy))
                        val velocity = dist / dt.toFloat()
                        val linearity =
                          if (dist > 10f) (((dy.coerceAtLeast(0f) / dist) * 100f).roundToInt())
                          else 0
                        dragLinearityPct = linearity
                        dragVelocityText =
                          if (dy > 40f && linearity >= 82)
                            "Head-Drag Zone! ${String.format("%.2f", velocity)} px/ms · $linearity% vertical"
                          else
                            "Drag upward straighter (${String.format("%.2f", velocity)} px/ms · $linearity%)"
                      }
                    }
                    .testTag("drag_shot_calibration_pad")
              ) {
                val targetCenter = Offset(size.width / 2f, size.height * 0.25f)
                drawCircle(
                  color = secondaryColor.copy(alpha = 0.22f),
                  radius = 22.dp.toPx(),
                  center = targetCenter
                )
                drawCircle(
                  color = secondaryColor,
                  radius = 12.dp.toPx(),
                  center = targetCenter,
                  style = Stroke(width = 2.dp.toPx())
                )
                drawLine(
                  color = gridColor,
                  start = Offset(size.width / 2f, size.height * 0.85f),
                  end = targetCenter,
                  strokeWidth = 1.dp.toPx()
                )
                if (dragTrail.size >= 2) {
                  val path = Path()
                  dragTrail.forEachIndexed { idx, pt ->
                    if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                  }
                  drawPath(
                    path = path,
                    color = primaryColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                  )
                }
              }
              Text(
                text = dragVelocityText,
                style = MaterialTheme.typography.labelSmall,
                color =
                  if ((dragLinearityPct ?: 0) >= 82) MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp)
              )
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }
}

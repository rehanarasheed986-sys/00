package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.device.DeviceTelemetry
import com.example.ui.theme.ZayonHudNumberStyle
import kotlin.math.roundToInt

private enum class GameLabTab(val label: String) {
  TOUCH_HZ("Touch & Hz"),
  DEAD_ZONE("Edge Grid"),
  DISPLAY("Display")
}

@Composable
fun GameLabScreen(
  telemetry: DeviceTelemetry,
  onSaveTouchProfile: (name: String, sensitivity: Float, response: Int, deadZone: Int, samplingHz: Int, maxPoints: Int) -> Unit,
  modifier: Modifier = Modifier
) {
  var selectedTab by remember { mutableStateOf(GameLabTab.TOUCH_HZ) }
  var showSaveDialog by remember { mutableStateOf(false) }

  var measuredSamplingHz by remember { mutableIntStateOf(0) }
  var peakSamplingHz by remember { mutableIntStateOf(0) }
  var maxSimultaneousPointers by remember { mutableIntStateOf(0) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          Image(
            painter = painterResource(id = R.drawable.img_gamelab_banner),
            contentDescription = "Game Lab sensor matrix",
            contentScale = ContentScale.Crop,
            alpha = 0.4f,
            modifier = Modifier.matchParentSize()
          )
          Box(
            modifier =
              Modifier.matchParentSize()
                .background(
                  Brush.horizontalGradient(
                    colors =
                      listOf(
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                      )
                  )
                )
          )
          Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
            Text(
              text = "GAME LAB",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = "Touch sampling diagnostics, dead-zone matrix & display Hz test",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        GameLabTab.entries.forEach { tab ->
          FilterChip(
            selected = selectedTab == tab,
            onClick = { selectedTab = tab },
            leadingIcon = {
              Icon(
                imageVector =
                  when (tab) {
                    GameLabTab.TOUCH_HZ -> Icons.Filled.TouchApp
                    GameLabTab.DEAD_ZONE -> Icons.Filled.GridOn
                    GameLabTab.DISPLAY -> Icons.Filled.Monitor
                  },
                contentDescription = null,
                modifier = Modifier.size(16.dp)
              )
            },
            label = { Text(tab.label) },
            modifier = Modifier.weight(1f).testTag("lab_tab_${tab.name.lowercase()}")
          )
        }
      }
    }

    when (selectedTab) {
      GameLabTab.TOUCH_HZ -> {
        item {
          TouchSamplingArenaCard(
            measuredHz = measuredSamplingHz,
            peakHz = peakSamplingHz,
            maxPointers = maxSimultaneousPointers,
            onMetricsUpdate = { currentHz, activeCount ->
              measuredSamplingHz = currentHz
              if (currentHz > peakSamplingHz) peakSamplingHz = currentHz
              if (activeCount > maxSimultaneousPointers) maxSimultaneousPointers = activeCount
            },
            onReset = {
              measuredSamplingHz = 0
              peakSamplingHz = 0
              maxSimultaneousPointers = 0
            },
            onSaveProfileClick = { showSaveDialog = true }
          )
        }
      }
      GameLabTab.DEAD_ZONE -> {
        item { DeadZoneGridCard() }
      }
      GameLabTab.DISPLAY -> {
        item { DisplayRefreshInspectorCard(telemetry = telemetry) }
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }

  if (showSaveDialog) {
    SaveTouchProfileDialog(
      measuredHz = peakSamplingHz.coerceAtLeast(60),
      maxPointers = maxSimultaneousPointers.coerceAtLeast(1),
      onSave = { name, sensitivity, response, deadZone ->
        onSaveTouchProfile(
          name,
          sensitivity,
          response,
          deadZone,
          peakSamplingHz.coerceAtLeast(60),
          maxSimultaneousPointers.coerceAtLeast(1)
        )
        showSaveDialog = false
      },
      onDismiss = { showSaveDialog = false }
    )
  }
}

@Composable
private fun TouchSamplingArenaCard(
  measuredHz: Int,
  peakHz: Int,
  maxPointers: Int,
  onMetricsUpdate: (currentHz: Int, activePointers: Int) -> Unit,
  onReset: () -> Unit,
  onSaveProfileClick: () -> Unit
) {
  val activePointers = remember { mutableStateMapOf<Long, Offset>() }
  val trailPoints = remember { mutableStateListOf<Offset>() }
  var lastEventNanos by remember { mutableStateOf(0L) }

  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val gridColor = MaterialTheme.colorScheme.outlineVariant

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      LabMetricBox(
        label = "LIVE HZ",
        value = "$measuredHz Hz",
        accent = secondaryColor,
        modifier = Modifier.weight(1f)
      )
      LabMetricBox(
        label = "PEAK HZ",
        value = "$peakHz Hz",
        accent = primaryColor,
        modifier = Modifier.weight(1f)
      )
      LabMetricBox(
        label = "MULTI-TOUCH",
        value = "$maxPointers pts",
        accent = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.weight(1f)
      )
    }

    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surfaceContainer,
      border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.55f)),
      modifier = Modifier.fillMaxWidth().height(320.dp)
    ) {
      Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
          modifier =
            Modifier.fillMaxSize()
              .pointerInput(Unit) {
                awaitEachGesture {
                  while (true) {
                    val event = awaitPointerEvent()
                    val now = System.nanoTime()
                    if (lastEventNanos > 0L) {
                      val deltaNs = now - lastEventNanos
                      if (deltaNs in 500_000L..250_000_000L) {
                        val hz = (1_000_000_000.0 / deltaNs).toInt().coerceIn(15, 1000)
                        onMetricsUpdate(hz, event.changes.count { it.pressed })
                      }
                    }
                    lastEventNanos = now

                    activePointers.clear()
                    event.changes.forEach { change ->
                      if (change.pressed) {
                        activePointers[change.id.value] = change.position
                        trailPoints.add(change.position)
                        if (trailPoints.size > 90) {
                          trailPoints.removeAt(0)
                        }
                      }
                      change.consume()
                    }
                    if (event.changes.none { it.pressed }) {
                      activePointers.clear()
                      lastEventNanos = 0L
                      break
                    }
                  }
                }
              }
              .testTag("touch_sampling_arena")
        ) {
          // Tactical radar grid
          val step = 48.dp.toPx()
          var x = step
          while (x < size.width) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
            x += step
          }
          var y = step
          while (y < size.height) {
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            y += step
          }

          if (trailPoints.size >= 2) {
            val path = Path()
            trailPoints.forEachIndexed { index, pt ->
              if (index == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            drawPath(
              path = path,
              color = primaryColor.copy(alpha = 0.65f),
              style = Stroke(width = 3.dp.toPx())
            )
          }

          activePointers.values.forEach { pos ->
            drawCircle(
              color = secondaryColor.copy(alpha = 0.25f),
              radius = 44.dp.toPx(),
              center = pos
            )
            drawCircle(
              color = secondaryColor,
              radius = 28.dp.toPx(),
              center = pos,
              style = Stroke(width = 2.5.dp.toPx())
            )
            drawLine(
              color = primaryColor.copy(alpha = 0.45f),
              start = Offset(0f, pos.y),
              end = Offset(size.width, pos.y),
              strokeWidth = 1.dp.toPx()
            )
            drawLine(
              color = primaryColor.copy(alpha = 0.45f),
              start = Offset(pos.x, 0f),
              end = Offset(pos.x, size.height),
              strokeWidth = 1.dp.toPx()
            )
          }
        }

        if (activePointers.isEmpty() && trailPoints.isEmpty()) {
          Column(
            modifier = Modifier.align(Alignment.Center).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Icon(
              imageVector = Icons.Filled.TouchApp,
              contentDescription = null,
              tint = primaryColor,
              modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Swipe & Multi-Touch Here",
              style = MaterialTheme.typography.titleMedium
            )
            Text(
              text = "Measures live touch polling rate (Hz) & simultaneous fingers",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      OutlinedButton(
        onClick = {
          trailPoints.clear()
          activePointers.clear()
          onReset()
        },
        modifier = Modifier.height(48.dp)
      ) {
        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Reset")
      }
      Button(
        onClick = onSaveProfileClick,
        modifier = Modifier.weight(1f).height(48.dp).testTag("save_touch_profile_button")
      ) {
        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Save Touch Profile")
      }
    }
  }
}

@Composable
private fun LabMetricBox(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = value,
        style = ZayonHudNumberStyle.copy(fontSize = 15.sp),
        color = accent
      )
    }
  }
}

@Composable
private fun DeadZoneGridCard() {
  val rows = 6
  val cols = 5
  val total = rows * cols
  val verifiedCells = remember { mutableStateMapOf<Int, Boolean>() }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surfaceContainer,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text("Edge & Dead-Zone Matrix", style = MaterialTheme.typography.titleMedium)
            Text(
              "Tap all $total zones to verify touch accuracy",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Text(
            text = "${verifiedCells.size}/$total",
            style = ZayonHudNumberStyle.copy(fontSize = 16.sp),
            color = MaterialTheme.colorScheme.secondary
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          for (r in 0 until rows) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              for (c in 0 until cols) {
                val cellIndex = r * cols + c
                val active = verifiedCells[cellIndex] == true
                Box(
                  modifier =
                    Modifier.weight(1f)
                      .height(48.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(
                        if (active) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                      )
                      .border(
                        1.dp,
                        if (active) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(10.dp)
                      )
                      .clickable { verifiedCells[cellIndex] = true }
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
          onClick = { verifiedCells.clear() },
          modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Clear Matrix")
        }
      }
    }
  }
}

@Composable
private fun DisplayRefreshInspectorCard(telemetry: DeviceTelemetry) {
  val transition = rememberInfiniteTransition(label = "hz_motion")
  val sweep by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
      label = "hz_sweep"
    )
  val cyan = MaterialTheme.colorScheme.primary
  val lime = MaterialTheme.colorScheme.secondary

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text("Display & Refresh Rate Inspector", style = MaterialTheme.typography.titleMedium)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        LabMetricBox(
          label = "ACTIVE HZ",
          value = "${telemetry.displayInfo.refreshRateHz} Hz",
          accent = lime,
          modifier = Modifier.weight(1f)
        )
        LabMetricBox(
          label = "RESOLUTION",
          value = "${telemetry.displayInfo.widthPx}x${telemetry.displayInfo.heightPx}",
          accent = cyan,
          modifier = Modifier.weight(1f)
        )
        LabMetricBox(
          label = "DENSITY",
          value = "${telemetry.displayInfo.densityDpi} dpi",
          accent = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f)
        )
      }

      Text(
        text = "Supported Modes: ${telemetry.displayInfo.supportedRefreshRatesHz.joinToString(" / ") { "${it}Hz" }}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary
      )

      Text(
        text = "Motion Clarity Sweep (${telemetry.measuredFps} FPS)",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().height(92.dp)
      ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
          val barWidth = 24.dp.toPx()
          val x = (size.width - barWidth) * sweep
          drawRect(
            color = cyan,
            topLeft = Offset(x, 4.dp.toPx()),
            size = Size(barWidth, size.height * 0.42f)
          )
          val x2 = (size.width - barWidth) * (1f - sweep)
          drawRect(
            color = lime,
            topLeft = Offset(x2, size.height * 0.54f),
            size = Size(barWidth, size.height * 0.42f)
          )
        }
      }
    }
  }
}

@Composable
private fun SaveTouchProfileDialog(
  measuredHz: Int,
  maxPointers: Int,
  onSave: (name: String, sensitivity: Float, response: Int, deadZone: Int) -> Unit,
  onDismiss: () -> Unit
) {
  var name by remember { mutableStateOf("Pro Touch $measuredHz Hz") }
  var sensitivity by remember { mutableStateOf(1.25f) }
  var responseSpeed by remember { mutableStateOf(8) }
  var edgeDeadZone by remember { mutableStateOf(4) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Save Touch Profile") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Profile Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Text(
          "Captured: ${measuredHz}Hz peak · ${maxPointers} touch pts",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary
        )
        Text("Sensitivity Scale: ${String.format("%.2f", sensitivity)}x", style = MaterialTheme.typography.bodySmall)
        Slider(value = sensitivity, onValueChange = { sensitivity = it }, valueRange = 0.6f..2.0f)

        Text("Response Speed: $responseSpeed / 10", style = MaterialTheme.typography.bodySmall)
        Slider(
          value = responseSpeed.toFloat(),
          onValueChange = { responseSpeed = it.roundToInt() },
          valueRange = 1f..10f,
          steps = 8
        )

        Text("Edge Dead Zone: $edgeDeadZone%", style = MaterialTheme.typography.bodySmall)
        Slider(
          value = edgeDeadZone.toFloat(),
          onValueChange = { edgeDeadZone = it.roundToInt() },
          valueRange = 0f..15f
        )
      }
    },
    confirmButton = {
      Button(onClick = { onSave(name, sensitivity, responseSpeed, edgeDeadZone) }) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}

package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.device.DeviceTelemetry
import com.example.data.device.ThermalState
import com.example.data.preferences.CrosshairStyle
import com.example.ui.MacroPlaybackState
import com.example.ui.MacroWithSteps
import com.example.ui.theme.ZayonHudNumberStyle
import kotlin.math.roundToInt

fun formatTemp(celsius: Float, useFahrenheit: Boolean): String {
  return if (useFahrenheit) {
    val f = (celsius * 9f / 5f) + 32f
    "${f.roundToInt()}°F"
  } else {
    "${String.format("%.1f", celsius)}°C"
  }
}

@Composable
fun MiniHudHeaderBar(
  telemetry: DeviceTelemetry,
  useFahrenheit: Boolean,
  thermalAlertCelsius: Float,
  toolkitVisible: Boolean,
  onToggleToolkit: () -> Unit,
  modifier: Modifier = Modifier
) {
  val isOverheated =
    telemetry.batteryTempCelsius >= thermalAlertCelsius ||
      telemetry.thermalState.severityIndex >= ThermalState.SEVERE.severityIndex
  val thermalColor =
    when {
      isOverheated -> MaterialTheme.colorScheme.error
      telemetry.thermalState == ThermalState.MODERATE -> MaterialTheme.colorScheme.tertiary
      else -> MaterialTheme.colorScheme.secondary
    }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.weight(1f)
      ) {
        HudChipMetric(
          icon = Icons.Filled.Thermostat,
          value = formatTemp(telemetry.batteryTempCelsius, useFahrenheit),
          tint = thermalColor
        )
        HudChipMetric(
          icon = Icons.Filled.Memory,
          value = "${telemetry.ramUsedPercent}% RAM",
          tint = MaterialTheme.colorScheme.primary
        )
        HudChipMetric(
          icon = Icons.Filled.Speed,
          value = "${telemetry.measuredFps} FPS",
          tint = MaterialTheme.colorScheme.secondary
        )
      }

      Surface(
        onClick = onToggleToolkit,
        shape = RoundedCornerShape(12.dp),
        color =
          if (toolkitVisible) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surfaceVariant,
        border =
          BorderStroke(
            1.dp,
            if (toolkitVisible) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline
          ),
        modifier = Modifier.testTag("hud_toolkit_chip")
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.Tune,
            contentDescription = "Toggle floating toolkit",
            tint =
              if (toolkitVisible) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
          )
          Text(
            text = if (toolkitVisible) "HUD ON" else "HUD",
            style = MaterialTheme.typography.labelSmall,
            color =
              if (toolkitVisible) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurface
          )
        }
      }
    }
  }
}

@Composable
private fun HudChipMetric(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  value: String,
  tint: Color
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(15.dp)
    )
    Text(
      text = value,
      style = ZayonHudNumberStyle.copy(fontSize = 12.sp),
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
fun RadialTelemetryGauge(
  title: String,
  valueText: String,
  subtitle: String,
  progress: Float,
  accentColor: Color,
  modifier: Modifier = Modifier
) {
  val animatedProgress by
    animateFloatAsState(
      targetValue = progress.coerceIn(0f, 1f),
      animationSpec = tween(durationMillis = 500),
      label = "gauge_progress"
    )
  val trackColor = MaterialTheme.colorScheme.surfaceVariant

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Box(
        modifier = Modifier.size(86.dp),
        contentAlignment = Alignment.Center
      ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
          val strokeWidth = 8.dp.toPx()
          val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
          val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
          drawArc(
            color = trackColor,
            startAngle = 135f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
          )
          drawArc(
            color = accentColor,
            startAngle = 135f,
            sweepAngle = 270f * animatedProgress,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
          )
        }
        Text(
          text = valueText,
          style = ZayonHudNumberStyle.copy(fontSize = 15.sp),
          color = MaterialTheme.colorScheme.onSurface
        )
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun TelemetrySparklineChart(
  values: List<Int>,
  lineColor: Color,
  minValue: Float = 0f,
  maxValue: Float = 120f,
  modifier: Modifier = Modifier
) {
  Canvas(modifier = modifier) {
    if (values.size < 2) {
      val midY = size.height / 2f
      drawLine(
        color = lineColor.copy(alpha = 0.4f),
        start = Offset(0f, midY),
        end = Offset(size.width, midY),
        strokeWidth = 2.dp.toPx()
      )
      return@Canvas
    }
    val range = (maxValue - minValue).coerceAtLeast(1f)
    val stepX = size.width / (values.size - 1).coerceAtLeast(1)
    val linePath = Path()
    val fillPath = Path()

    values.forEachIndexed { idx, v ->
      val x = idx * stepX
      val norm = ((v - minValue) / range).coerceIn(0f, 1f)
      val y = size.height - (norm * (size.height - 8.dp.toPx())) - 4.dp.toPx()
      if (idx == 0) {
        linePath.moveTo(x, y)
        fillPath.moveTo(x, size.height)
        fillPath.lineTo(x, y)
      } else {
        linePath.lineTo(x, y)
        fillPath.lineTo(x, y)
      }
    }
    fillPath.lineTo(size.width, size.height)
    fillPath.close()

    drawPath(
      path = fillPath,
      brush =
        Brush.verticalGradient(
          colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent)
        )
    )
    drawPath(
      path = linePath,
      color = lineColor,
      style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
    )
  }
}

@Composable
fun SuperSmoothBezierGraph(
  fpsHistory: List<Int>,
  targetFps: Int,
  superSmoothActive: Boolean,
  primaryLineColor: Color,
  targetBudgetColor: Color,
  gridColor: Color,
  modifier: Modifier = Modifier
) {
  Canvas(modifier = modifier) {
    val maxFps = targetFps.coerceAtLeast(60).toFloat()
    val padTop = 8.dp.toPx()
    val padBottom = 8.dp.toPx()
    val usableHeight = (size.height - padTop - padBottom).coerceAtLeast(10f)

    // Subtle horizontal reference grid (50% and 100% target line)
    val midY = padTop + usableHeight * 0.5f
    drawLine(
      color = gridColor.copy(alpha = 0.45f),
      start = Offset(0f, midY),
      end = Offset(size.width, midY),
      strokeWidth = 1.dp.toPx()
    )

    val targetY = padTop + usableHeight * (1f - (targetFps.toFloat() / maxFps).coerceIn(0f, 1f))
    drawLine(
      color = targetBudgetColor.copy(alpha = 0.65f),
      start = Offset(0f, targetY),
      end = Offset(size.width, targetY),
      strokeWidth = 1.5.dp.toPx(),
      pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    )

    val pointsSource =
      if (fpsHistory.size >= 2) fpsHistory else listOf(targetFps, targetFps)
    val smoothedValues =
      if (superSmoothActive && pointsSource.size >= 3) {
        pointsSource.mapIndexed { idx, value ->
          val prev = pointsSource[(idx - 1).coerceAtLeast(0)]
          val next = pointsSource[(idx + 1).coerceAtMost(pointsSource.lastIndex)]
          ((prev + value * 2 + next) / 4f)
        }
      } else {
        pointsSource.map { it.toFloat() }
      }

    val stepX = size.width / (smoothedValues.size - 1).coerceAtLeast(1)
    val coords =
      smoothedValues.mapIndexed { idx, v ->
        val norm = (v / maxFps).coerceIn(0.05f, 1f)
        val x = idx * stepX
        val y = padTop + usableHeight * (1f - norm)
        Offset(x, y)
      }

    val curvePath = Path()
    val fillPath = Path()
    coords.forEachIndexed { idx, pt ->
      if (idx == 0) {
        curvePath.moveTo(pt.x, pt.y)
        fillPath.moveTo(pt.x, size.height)
        fillPath.lineTo(pt.x, pt.y)
      } else {
        val prev = coords[idx - 1]
        val midX = (prev.x + pt.x) / 2f
        curvePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
        fillPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
      }
    }
    fillPath.lineTo(coords.last().x, size.height)
    fillPath.close()

    drawPath(
      path = fillPath,
      brush =
        Brush.verticalGradient(
          colors = listOf(primaryLineColor.copy(alpha = 0.34f), Color.Transparent)
        )
    )
    drawPath(
      path = curvePath,
      color = primaryLineColor,
      style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
    )

    val lastPt = coords.last()
    drawCircle(color = primaryLineColor.copy(alpha = 0.25f), radius = 8.dp.toPx(), center = lastPt)
    drawCircle(color = primaryLineColor, radius = 4.dp.toPx(), center = lastPt)
  }
}

@Composable
fun AppIconBadge(
  packageName: String,
  loadIcon: suspend (String) -> ImageBitmap?,
  contentDescription: String?,
  modifier: Modifier = Modifier
) {
  val iconBitmap by
    produceState<ImageBitmap?>(initialValue = null, key1 = packageName) {
      value = loadIcon(packageName)
    }

  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant),
    contentAlignment = Alignment.Center
  ) {
    val bitmap = iconBitmap
    if (bitmap != null) {
      Image(
        bitmap = bitmap,
        contentDescription = contentDescription,
        modifier = Modifier.fillMaxSize()
      )
    } else {
      Icon(
        imageVector = Icons.Filled.SportsEsports,
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(28.dp)
      )
    }
  }
}

@Composable
fun CrosshairReticleCanvas(
  style: CrosshairStyle,
  color: Color,
  sizeDp: Float,
  aimAssistRing: Boolean = false,
  modifier: Modifier = Modifier
) {
  Canvas(modifier = modifier.size(sizeDp.dp)) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = size.minDimension / 2f
    val stroke = 2.2.dp.toPx()

    if (aimAssistRing) {
      drawCircle(
        color = color.copy(alpha = 0.28f),
        radius = r * 0.94f,
        center = c,
        style = Stroke(width = 1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f))
      )
    }

    when (style) {
      CrosshairStyle.DOT -> {
        drawCircle(color = color, radius = (r * 0.25f).coerceAtLeast(3.dp.toPx()), center = c)
        drawCircle(
          color = color.copy(alpha = 0.35f),
          radius = r * 0.6f,
          center = c,
          style = Stroke(width = 1.5.dp.toPx())
        )
      }
      CrosshairStyle.CROSS -> {
        val gap = r * 0.28f
        drawLine(color, Offset(c.x - r, c.y), Offset(c.x - gap, c.y), stroke, StrokeCap.Round)
        drawLine(color, Offset(c.x + gap, c.y), Offset(c.x + r, c.y), stroke, StrokeCap.Round)
        drawLine(color, Offset(c.x, c.y - r), Offset(c.x, c.y - gap), stroke, StrokeCap.Round)
        drawLine(color, Offset(c.x, c.y + gap), Offset(c.x, c.y + r), stroke, StrokeCap.Round)
        drawCircle(color, radius = 2.dp.toPx(), center = c)
      }
      CrosshairStyle.CIRCLE -> {
        drawCircle(color = color, radius = r * 0.78f, center = c, style = Stroke(width = stroke))
        drawCircle(color = color, radius = 2.5.dp.toPx(), center = c)
      }
      CrosshairStyle.BRACKETS -> {
        val b = r * 0.78f
        val arm = r * 0.35f
        // Top-left
        drawLine(color, Offset(c.x - b, c.y - b), Offset(c.x - b + arm, c.y - b), stroke)
        drawLine(color, Offset(c.x - b, c.y - b), Offset(c.x - b, c.y - b + arm), stroke)
        // Top-right
        drawLine(color, Offset(c.x + b, c.y - b), Offset(c.x + b - arm, c.y - b), stroke)
        drawLine(color, Offset(c.x + b, c.y - b), Offset(c.x + b, c.y - b + arm), stroke)
        // Bottom-left
        drawLine(color, Offset(c.x - b, c.y + b), Offset(c.x - b + arm, c.y + b), stroke)
        drawLine(color, Offset(c.x - b, c.y + b), Offset(c.x - b, c.y + b - arm), stroke)
        // Bottom-right
        drawLine(color, Offset(c.x + b, c.y + b), Offset(c.x + b - arm, c.y + b), stroke)
        drawLine(color, Offset(c.x + b, c.y + b), Offset(c.x + b, c.y + b - arm), stroke)
        drawCircle(color, radius = 2.dp.toPx(), center = c)
      }
    }
  }
}

@Composable
fun crosshairColorForIndex(index: Int): Color {
  return when (index) {
    0 -> MaterialTheme.colorScheme.primary
    1 -> MaterialTheme.colorScheme.secondary
    2 -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.tertiary
  }
}

@Composable
fun FloatingGameToolkitOverlay(
  visible: Boolean,
  telemetry: DeviceTelemetry,
  useFahrenheit: Boolean,
  crosshairStyle: CrosshairStyle,
  crosshairColorIndex: Int,
  crosshairSizeDp: Float,
  aimAssistRingEnabled: Boolean,
  macros: List<MacroWithSteps>,
  macroPlaybackState: MacroPlaybackState?,
  onRunMacro: (MacroWithSteps) -> Unit,
  onStopMacro: () -> Unit,
  onBoostMemory: () -> Unit,
  onToggleDnd: (Boolean) -> Unit,
  onApplyBrightness: (Float) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier
) {
  var expanded by remember { mutableStateOf(true) }
  var showCrosshairOnScreen by remember { mutableStateOf(true) }
  var brightnessSlider by remember { mutableFloatStateOf(0.8f) }
  var offsetX by remember { mutableFloatStateOf(24f) }
  var offsetY by remember { mutableFloatStateOf(160f) }

  if (visible && showCrosshairOnScreen) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CrosshairReticleCanvas(
        style = crosshairStyle,
        color = crosshairColorForIndex(crosshairColorIndex),
        sizeDp = crosshairSizeDp,
        aimAssistRing = aimAssistRingEnabled
      )
    }
  }

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn() + scaleIn(initialScale = 0.9f),
    exit = fadeOut() + scaleOut(targetScale = 0.9f),
    modifier = modifier
  ) {
    Box(
      modifier =
        Modifier.offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
          .pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
              change.consume()
              offsetX = (offsetX + dragAmount.x).coerceIn(0f, 700f)
              offsetY = (offsetY + dragAmount.y).coerceIn(40f, 1600f)
            }
          }
    ) {
      if (!expanded) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
          border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
          shadowElevation = 8.dp,
          modifier =
            Modifier.size(56.dp).clickable { expanded = true }.testTag("floating_hud_pill")
        ) {
          Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text(
              text = "${telemetry.measuredFps}",
              style = ZayonHudNumberStyle.copy(fontSize = 15.sp),
              color = MaterialTheme.colorScheme.secondary
            )
            Text(
              text = "FPS",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
              color = MaterialTheme.colorScheme.primary
            )
          }
        }
      } else {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
          border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
          shadowElevation = 12.dp,
          modifier = Modifier.width(292.dp).testTag("floating_hud_panel")
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier =
                    Modifier.size(8.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.secondary)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "ZAYON HUD",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary
                )
              }
              Row {
                IconButton(onClick = { expanded = false }) {
                  Icon(
                    imageVector = Icons.Filled.SportsEsports,
                    contentDescription = "Minimize HUD",
                    modifier = Modifier.size(18.dp)
                  )
                }
                IconButton(onClick = onClose) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close HUD",
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column {
                Text("FPS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                  "${telemetry.measuredFps} (${String.format("%.1f", telemetry.frameTimeMs)}ms)",
                  style = ZayonHudNumberStyle.copy(fontSize = 13.sp),
                  color = MaterialTheme.colorScheme.secondary
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text("TEMP / RAM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                  "${formatTemp(telemetry.batteryTempCelsius, useFahrenheit)} · ${telemetry.availRamMb}MB",
                  style = ZayonHudNumberStyle.copy(fontSize = 13.sp),
                  color = MaterialTheme.colorScheme.primary
                )
              }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              FilledTonalButton(
                onClick = onBoostMemory,
                modifier = Modifier.weight(1f).height(48.dp)
              ) {
                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Boost", style = MaterialTheme.typography.labelMedium)
              }
              FilledTonalButton(
                onClick = { showCrosshairOnScreen = !showCrosshairOnScreen },
                modifier = Modifier.weight(1f).height(48.dp)
              ) {
                Icon(Icons.Filled.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  if (showCrosshairOnScreen) "Aim ON" else "Aim",
                  style = MaterialTheme.typography.labelMedium
                )
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector =
                    if (telemetry.isDndActive) Icons.Filled.DoNotDisturbOn
                    else Icons.Filled.NotificationsOff,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("DND Shield", style = MaterialTheme.typography.bodySmall)
              }
              Switch(
                checked = telemetry.isDndActive,
                onCheckedChange = { onToggleDnd(it) }
              )
            }

            Text(
              text = "Screen Brightness (${(brightnessSlider * 100).roundToInt()}%)",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
              value = brightnessSlider,
              onValueChange = {
                brightnessSlider = it
                onApplyBrightness(it)
              },
              valueRange = 0.1f..1.0f
            )

            if (macros.isNotEmpty()) {
              Text(
                text = "Quick Macros",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(macros, key = { "hud_macro_${it.macro.id}" }) { item ->
                  val running = macroPlaybackState?.macroId == item.macro.id
                  FilterChip(
                    selected = running,
                    onClick = {
                      if (running) onStopMacro() else onRunMacro(item)
                    },
                    leadingIcon = {
                      Icon(
                        imageVector = if (running) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                      )
                    },
                    label = {
                      Text(
                        text = item.macro.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

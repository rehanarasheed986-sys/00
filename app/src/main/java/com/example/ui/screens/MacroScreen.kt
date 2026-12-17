package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.GameEntryEntity
import com.example.data.local.MacroActionType
import com.example.data.local.MacroEntity
import com.example.data.local.MacroStepEntity
import com.example.ui.MacroPlaybackState
import com.example.ui.MacroWithSteps
import com.example.ui.theme.ZayonHudNumberStyle
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun MacroScreen(
  macros: List<MacroWithSteps>,
  pinnedGames: List<GameEntryEntity>,
  isServiceEnabled: Boolean,
  playbackState: MacroPlaybackState?,
  onRunMacro: (MacroWithSteps) -> Unit,
  onStopMacro: () -> Unit,
  onSaveMacro: (MacroEntity, List<MacroStepEntity>) -> Unit,
  onDeleteMacro: (MacroEntity) -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  modifier: Modifier = Modifier
) {
  var editingMacro by remember { mutableStateOf<MacroWithSteps?>(null) }
  var showEditor by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "MACRO ENGINE",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
          Text(
            text = "Record tap, hold & swipe combos for rapid execution",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Button(
          onClick = {
            editingMacro = null
            showEditor = true
          },
          modifier = Modifier.height(48.dp).testTag("create_macro_button")
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("New Macro")
        }
      }
    }

    item {
      MacroServiceStatusBanner(
        isServiceEnabled = isServiceEnabled,
        onOpenSettings = onOpenAccessibilitySettings
      )
    }

    if (playbackState != null) {
      item {
        ActiveMacroPlaybackBanner(
          playback = playbackState,
          onStop = onStopMacro
        )
      }
    }

    if (macros.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Icon(
              imageVector = Icons.Filled.Gesture,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text("No Macros Configured", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Create a macro by tapping and swiping directly on the visual pad.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    } else {
      items(macros, key = { it.macro.id }) { item ->
        val isRunning = playbackState?.macroId == item.macro.id
        val linkedGameName =
          pinnedGames.firstOrNull { it.packageName == item.macro.targetPackageName }?.displayName
        MacroCard(
          item = item,
          linkedGameName = linkedGameName,
          isRunning = isRunning,
          activeStepIndex = if (isRunning) playbackState?.currentStepIndex else null,
          onRun = { onRunMacro(item) },
          onStop = onStopMacro,
          onEdit = {
            editingMacro = item
            showEditor = true
          },
          onDelete = { onDeleteMacro(item.macro) }
        )
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }

  if (showEditor) {
    MacroEditorBottomSheet(
      initial = editingMacro,
      pinnedGames = pinnedGames,
      playbackState = playbackState,
      onTestPlayback = { macro, steps ->
        onRunMacro(MacroWithSteps(macro, steps))
      },
      onStopPlayback = onStopMacro,
      onSave = { macro, steps ->
        onSaveMacro(macro, steps)
        showEditor = false
      },
      onDismiss = { showEditor = false }
    )
  }
}

@Composable
private fun MacroServiceStatusBanner(
  isServiceEnabled: Boolean,
  onOpenSettings: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color =
      if (isServiceEnabled) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
      else MaterialTheme.colorScheme.surfaceContainer,
    border =
      BorderStroke(
        1.dp,
        if (isServiceEnabled) MaterialTheme.colorScheme.secondary
        else MaterialTheme.colorScheme.outlineVariant
      )
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f)
      ) {
        Icon(
          imageVector =
            if (isServiceEnabled) Icons.Filled.CheckCircle else Icons.Filled.TouchApp,
          contentDescription = null,
          tint =
            if (isServiceEnabled) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text =
              if (isServiceEnabled) "System Gesture Service Active"
              else "In-App Preview Mode",
            style = MaterialTheme.typography.titleSmall
          )
          Text(
            text =
              if (isServiceEnabled) "Real touch playback enabled across apps"
              else "Enable Zayon Macro Engine in Accessibility for live game touch injection",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      if (!isServiceEnabled) {
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(
          onClick = onOpenSettings,
          modifier = Modifier.height(48.dp).testTag("enable_macro_service_button")
        ) {
          Text("Enable")
        }
      }
    }
  }
}

@Composable
private fun ActiveMacroPlaybackBanner(
  playback: MacroPlaybackState,
  onStop: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "RUNNING: ${playback.macroName}",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary
        )
        val cycleText =
          if (playback.totalCycles == 0) "Cycle ${playback.currentCycle} (Loop)"
          else "Cycle ${playback.currentCycle}/${playback.totalCycles}"
        Text(
          text = "$cycleText · Step ${playback.currentStepIndex + 1}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer
        )
      }
      Button(
        onClick = onStop,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError
          ),
        modifier = Modifier.height(48.dp).testTag("stop_macro_button")
      ) {
        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Stop")
      }
    }
  }
}

@Composable
private fun MacroCard(
  item: MacroWithSteps,
  linkedGameName: String?,
  isRunning: Boolean,
  activeStepIndex: Int?,
  onRun: () -> Unit,
  onStop: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit
) {
  val totalMs = item.steps.sumOf { it.durationMs + it.delayAfterMs }
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border =
      BorderStroke(
        width = if (isRunning) 1.5.dp else 1.dp,
        color =
          if (isRunning) MaterialTheme.colorScheme.secondary
          else MaterialTheme.colorScheme.outlineVariant
      )
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.macro.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text =
              buildString {
                append(linkedGameName ?: "Global")
                append(" · ${item.steps.size} steps")
                append(" · ${totalMs}ms")
                append(" · ")
                append(if (item.macro.repeatCount == 0) "Loop" else "${item.macro.repeatCount}x")
                append(" · ${item.macro.speedMultiplier}x spd")
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Row {
          IconButton(onClick = onEdit) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit ${item.macro.name}")
          }
          IconButton(onClick = onDelete) {
            Icon(
              Icons.Filled.DeleteOutline,
              contentDescription = "Delete ${item.macro.name}",
              tint = MaterialTheme.colorScheme.error
            )
          }
        }
      }

      if (item.steps.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(item.steps.size) { idx ->
            val step = item.steps[idx]
            val active = activeStepIndex == idx
            Surface(
              shape = RoundedCornerShape(8.dp),
              color =
                if (active) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
              border =
                if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                else null
            ) {
              Text(
                text = "${idx + 1}. ${step.actionType} ${step.durationMs}ms",
                style = ZayonHudNumberStyle.copy(fontSize = 11.sp),
                color =
                  if (active) MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
      ) {
        if (isRunning) {
          Button(
            onClick = onStop,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
              ),
            modifier = Modifier.height(48.dp)
          ) {
            Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Stop")
          }
        } else {
          Button(
            onClick = onRun,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
              ),
            modifier = Modifier.height(48.dp).testTag("run_macro_${item.macro.id}")
          ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Run Macro")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MacroEditorBottomSheet(
  initial: MacroWithSteps?,
  pinnedGames: List<GameEntryEntity>,
  playbackState: MacroPlaybackState?,
  onTestPlayback: (MacroEntity, List<MacroStepEntity>) -> Unit,
  onStopPlayback: () -> Unit,
  onSave: (MacroEntity, List<MacroStepEntity>) -> Unit,
  onDismiss: () -> Unit
) {
  var name by remember { mutableStateOf(initial?.macro?.name ?: "Combat Combo") }
  var selectedPackage by remember { mutableStateOf(initial?.macro?.targetPackageName) }
  var repeatCount by remember { mutableIntStateOf(initial?.macro?.repeatCount ?: 1) }
  var speedMultiplier by remember { mutableFloatStateOf(initial?.macro?.speedMultiplier ?: 1.0f) }

  val steps = remember {
    mutableStateListOf<MacroStepEntity>().apply {
      if (initial != null) addAll(initial.steps)
    }
  }

  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val gridColor = MaterialTheme.colorScheme.outlineVariant

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = MaterialTheme.colorScheme.surface
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 18.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = if (initial == null) "Record Touch Macro" else "Edit Macro",
          style = MaterialTheme.typography.titleLarge
        )
        IconButton(onClick = onDismiss) {
          Icon(Icons.Filled.Close, contentDescription = "Close macro editor")
        }
      }

      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Macro Name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("macro_name_input")
      )

      if (pinnedGames.isNotEmpty()) {
        Text("Target Game", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = selectedPackage == null,
              onClick = { selectedPackage = null },
              label = { Text("Global") }
            )
          }
          items(pinnedGames, key = { it.packageName }) { game ->
            FilterChip(
              selected = selectedPackage == game.packageName,
              onClick = { selectedPackage = game.packageName },
              label = { Text(game.displayName) }
            )
          }
        }
      }

      Text(
        text = "Tap, Hold, or Swipe on Pad to Record Steps",
        style = MaterialTheme.typography.labelLarge
      )

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().aspectRatio(1.45f)
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          Canvas(
            modifier =
              Modifier.fillMaxSize()
                .pointerInput(Unit) {
                  awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downTime = System.currentTimeMillis()
                    val startPos = down.position
                    var lastPos = startPos
                    down.consume()

                    while (true) {
                      val event = awaitPointerEvent()
                      val change = event.changes.firstOrNull() ?: break
                      lastPos = change.position
                      change.consume()
                      if (!change.pressed) break
                    }

                    val upTime = System.currentTimeMillis()
                    val elapsed = (upTime - downTime).coerceAtLeast(50L)
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val dist = hypot(lastPos.x - startPos.x, lastPos.y - startPos.y)

                    val sx = (startPos.x / w).coerceIn(0.02f, 0.98f)
                    val sy = (startPos.y / h).coerceIn(0.02f, 0.98f)
                    val ex = (lastPos.x / w).coerceIn(0.02f, 0.98f)
                    val ey = (lastPos.y / h).coerceIn(0.02f, 0.98f)

                    val action =
                      when {
                        dist > 36f -> MacroActionType.SWIPE
                        elapsed >= 320L -> MacroActionType.HOLD
                        else -> MacroActionType.TAP
                      }
                    val stepDuration =
                      when (action) {
                        MacroActionType.TAP -> 75L
                        MacroActionType.HOLD -> elapsed.coerceIn(320L, 2500L)
                        MacroActionType.SWIPE -> elapsed.coerceIn(120L, 1200L)
                        MacroActionType.DELAY -> 300L
                      }

                    steps.add(
                      MacroStepEntity(
                        macroId = initial?.macro?.id ?: 0,
                        stepOrder = steps.size,
                        actionType = action.name,
                        startXRatio = sx,
                        startYRatio = sy,
                        endXRatio = ex,
                        endYRatio = ey,
                        durationMs = stepDuration,
                        delayAfterMs = 180L
                      )
                    )
                  }
                }
                .testTag("macro_recorder_pad")
          ) {
            val cols = 4
            val rows = 3
            for (c in 1 until cols) {
              val x = size.width * c / cols
              drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
            }
            for (r in 1 until rows) {
              val y = size.height * r / rows
              drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }

            steps.forEachIndexed { idx, step ->
              val sx = step.startXRatio * size.width
              val sy = step.startYRatio * size.height
              val ex = step.endXRatio * size.width
              val ey = step.endYRatio * size.height
              val isActivePreview = playbackState?.currentStepIndex == idx
              val color = if (isActivePreview) secondaryColor else primaryColor

              when (runCatching { MacroActionType.valueOf(step.actionType) }.getOrNull()) {
                MacroActionType.SWIPE -> {
                  drawLine(
                    color = color,
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = if (isActivePreview) 5.dp.toPx() else 3.dp.toPx(),
                    cap = StrokeCap.Round
                  )
                  drawCircle(color, radius = 8.dp.toPx(), center = Offset(sx, sy))
                  drawCircle(
                    color,
                    radius = 11.dp.toPx(),
                    center = Offset(ex, ey),
                    style = Stroke(width = 2.5.dp.toPx())
                  )
                }
                MacroActionType.HOLD -> {
                  drawCircle(
                    color = color.copy(alpha = 0.28f),
                    radius = if (isActivePreview) 24.dp.toPx() else 18.dp.toPx(),
                    center = Offset(sx, sy)
                  )
                  drawCircle(
                    color = color,
                    radius = 14.dp.toPx(),
                    center = Offset(sx, sy),
                    style = Stroke(width = 2.5.dp.toPx())
                  )
                }
                MacroActionType.TAP -> {
                  drawCircle(
                    color = color.copy(alpha = 0.25f),
                    radius = if (isActivePreview) 20.dp.toPx() else 14.dp.toPx(),
                    center = Offset(sx, sy)
                  )
                  drawCircle(color = color, radius = 6.dp.toPx(), center = Offset(sx, sy))
                }
                else -> Unit
              }
            }
          }

          if (steps.isEmpty()) {
            Text(
              text = "Tap or swipe anywhere here to add steps",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.align(Alignment.Center)
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = {
            steps.add(
              MacroStepEntity(
                macroId = initial?.macro?.id ?: 0,
                stepOrder = steps.size,
                actionType = MacroActionType.DELAY.name,
                durationMs = 350L,
                delayAfterMs = 0L
              )
            )
          },
          modifier = Modifier.height(48.dp)
        ) {
          Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("+350ms Delay")
        }

        OutlinedButton(
          onClick = {
            if (playbackState != null) onStopPlayback()
            else {
              onTestPlayback(
                MacroEntity(
                  id = initial?.macro?.id ?: -99,
                  name = name.ifBlank { "Preview" },
                  targetPackageName = selectedPackage,
                  repeatCount = 1,
                  speedMultiplier = speedMultiplier
                ),
                steps.toList()
              )
            }
          },
          enabled = steps.isNotEmpty(),
          modifier = Modifier.weight(1f).height(48.dp)
        ) {
          Icon(
            imageVector = if (playbackState != null) Icons.Filled.Stop else Icons.Filled.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (playbackState != null) "Stop Test" else "Test Steps")
        }
      }

      if (steps.isNotEmpty()) {
        Text("Recorded Sequence (${steps.size})", style = MaterialTheme.typography.labelLarge)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          steps.forEachIndexed { idx, step ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "#${idx + 1}",
                  style = ZayonHudNumberStyle.copy(fontSize = 12.sp),
                  color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${step.actionType} (${step.durationMs}ms)",
                    style = MaterialTheme.typography.labelLarge
                  )
                  val coordText =
                    if (step.actionType == MacroActionType.DELAY.name) "Pause timer"
                    else
                      "X ${(step.startXRatio * 100).roundToInt()}% · Y ${(step.startYRatio * 100).roundToInt()}% · +${step.delayAfterMs}ms"
                  Text(
                    text = coordText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                IconButton(onClick = { steps.removeAt(idx) }) {
                  Icon(
                    Icons.Filled.DeleteOutline,
                    contentDescription = "Remove step ${idx + 1}",
                    tint = MaterialTheme.colorScheme.error
                  )
                }
              }
            }
          }
        }
      }

      Text("Repeat & Speed", style = MaterialTheme.typography.labelLarge)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val repeats = listOf(1 to "1x", 2 to "2x", 3 to "3x", 5 to "5x", 0 to "Loop")
        items(repeats) { (count, label) ->
          FilterChip(
            selected = repeatCount == count,
            onClick = { repeatCount = count },
            label = { Text(label) }
          )
        }
      }
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val speeds = listOf(0.5f, 1.0f, 1.5f, 2.0f)
        items(speeds) { spd ->
          FilterChip(
            selected = speedMultiplier == spd,
            onClick = { speedMultiplier = spd },
            label = { Text("${spd}x Speed") }
          )
        }
      }

      Button(
        onClick = {
          onSave(
            MacroEntity(
              id = initial?.macro?.id ?: 0,
              name = name,
              targetPackageName = selectedPackage,
              repeatCount = repeatCount,
              speedMultiplier = speedMultiplier
            ),
            steps.toList()
          )
        },
        enabled = steps.isNotEmpty(),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_macro_button")
      ) {
        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Save Macro", fontWeight = FontWeight.Bold)
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

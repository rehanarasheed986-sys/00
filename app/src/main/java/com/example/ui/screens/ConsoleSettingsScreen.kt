package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.data.device.DeviceTelemetry
import com.example.data.local.PerformanceMode
import com.example.data.local.TouchProfileEntity
import com.example.data.preferences.ConsolePreferences
import com.example.data.preferences.ThemePreference
import com.example.ui.components.formatTemp
import kotlin.math.roundToInt

@Composable
fun ConsoleSettingsScreen(
  telemetry: DeviceTelemetry,
  preferences: ConsolePreferences,
  touchProfiles: List<TouchProfileEntity>,
  isMacroServiceEnabled: Boolean,
  onDefaultModeChange: (PerformanceMode) -> Unit,
  onThermalAlertChange: (Float) -> Unit,
  onUseFahrenheitChange: (Boolean) -> Unit,
  onAutoDndChange: (Boolean) -> Unit,
  onThemeChange: (ThemePreference) -> Unit,
  onOpenDndSettings: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenDeveloperSettings: () -> Unit,
  onOpenShizuku: () -> Unit,
  onCommandCopied: (String) -> Unit,
  onDeleteTouchProfile: (TouchProfileEntity) -> Unit,
  modifier: Modifier = Modifier
) {
  val clipboardManager = LocalClipboardManager.current
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      Column {
        Text(
          text = "CONSOLE HUB",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground
        )
        Text(
          text = "System permissions, touch profiles & global preferences",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Security,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Focus & System Permissions", style = MaterialTheme.typography.titleMedium)
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Do Not Disturb Policy Access", style = MaterialTheme.typography.titleSmall)
              Text(
                text =
                  if (telemetry.isDndAccessGranted) "Granted — Focus Shield can silence alerts"
                  else "Required to toggle real system DND on launch",
                style = MaterialTheme.typography.bodySmall,
                color =
                  if (telemetry.isDndAccessGranted) MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            if (!telemetry.isDndAccessGranted) {
              Button(
                onClick = onOpenDndSettings,
                modifier = Modifier.height(48.dp).testTag("grant_dnd_button")
              ) {
                Text("Grant")
              }
            } else {
              Icon(
                imageVector = Icons.Filled.DoNotDisturbOn,
                contentDescription = "DND granted",
                tint = MaterialTheme.colorScheme.secondary
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Macro Accessibility Engine", style = MaterialTheme.typography.titleSmall)
              Text(
                text =
                  if (isMacroServiceEnabled) "Active — Touch macros can dispatch gestures"
                  else "Enable Zayon Macro Service for system-wide playback",
                style = MaterialTheme.typography.bodySmall,
                color =
                  if (isMacroServiceEnabled) MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            if (!isMacroServiceEnabled) {
              Button(
                onClick = onOpenAccessibilitySettings,
                modifier = Modifier.height(48.dp).testTag("grant_accessibility_button")
              ) {
                Text("Enable")
              }
            } else {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Macro accessibility active",
                tint = MaterialTheme.colorScheme.secondary
              )
            }
          }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Terminal,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Shizuku & Wireless ADB Guide", style = MaterialTheme.typography.titleMedium)
          }

          Text(
            text =
              "Pair Wireless Debugging with Shizuku or ADB for elevated display/telemetry diagnostics without root.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          HardwareSpecRow(
            label = "Developer Options",
            value = if (telemetry.isDeveloperOptionsEnabled) "Enabled" else "Off (Tap Build Number 7x)"
          )
          HardwareSpecRow(
            label = "Shizuku Service",
            value = if (telemetry.isShizukuInstalled) "Installed" else "Not installed"
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedButton(
              onClick = onOpenDeveloperSettings,
              modifier = Modifier.weight(1f).height(48.dp).testTag("open_dev_options_button")
            ) {
              Text("Dev Options")
            }
            Button(
              onClick = onOpenShizuku,
              modifier = Modifier.weight(1f).height(48.dp).testTag("open_shizuku_button")
            ) {
              Text(if (telemetry.isShizukuInstalled) "Open Shizuku" else "Check Shizuku")
            }
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Text(
                text = "Quick Pairing Steps",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
              )
              Text(
                text =
                  "1. Open Developer Options and enable Wireless Debugging.\n" +
                    "2. Open Shizuku -> Pairing -> Pair device with pairing code.\n" +
                    "3. Tap Start in Shizuku, or run the ADB commands below from PC/OTG:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          AdbCommandCopyRow(
            label = "Enable Wireless ADB port",
            command = "adb tcpip 5555",
            testTag = "copy_adb_tcpip_button",
            onCopy = { cmd ->
              clipboardManager.setText(AnnotatedString(cmd))
              onCommandCopied(cmd)
            }
          )
          AdbCommandCopyRow(
            label = "Grant DUMP diagnostic permission",
            command = "adb shell pm grant com.aistudio.zayonspace.kvrtxm android.permission.DUMP",
            testTag = "copy_adb_dump_button",
            onCopy = { cmd ->
              clipboardManager.setText(AnnotatedString(cmd))
              onCommandCopied(cmd)
            }
          )
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.Palette,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Console Tuning & Appearance", style = MaterialTheme.typography.titleMedium)
          }

          Text("Default Game Profile", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PerformanceMode.entries.forEach { mode ->
              FilterChip(
                selected = preferences.defaultPerformanceMode == mode,
                onClick = { onDefaultModeChange(mode) },
                label = { Text(mode.label) }
              )
            }
          }

          Text("Console Theme", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ThemePreference.entries) { theme ->
              FilterChip(
                selected = preferences.themePreference == theme,
                onClick = { onThemeChange(theme) },
                label = { Text(theme.label) }
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Auto-DND on Game Launch", style = MaterialTheme.typography.titleSmall)
              Text(
                "Automatically activate DND for games with Shield on",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Switch(checked = preferences.autoDndOnLaunch, onCheckedChange = onAutoDndChange)
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Use Fahrenheit (°F)", style = MaterialTheme.typography.titleSmall)
              Text(
                "Display battery & thermal metrics in °F",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Switch(checked = preferences.useFahrenheit, onCheckedChange = onUseFahrenheitChange)
          }

          Column {
            Text(
              text =
                "Thermal Alert Threshold: ${formatTemp(preferences.thermalAlertCelsius, preferences.useFahrenheit)}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.tertiary
            )
            Slider(
              value = preferences.thermalAlertCelsius,
              onValueChange = { onThermalAlertChange(it.roundToInt().toFloat()) },
              valueRange = 36f..48f,
              steps = 11
            )
          }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.TouchApp,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Saved Touch Profiles (${touchProfiles.size})", style = MaterialTheme.typography.titleMedium)
          }

          if (touchProfiles.isEmpty()) {
            Text(
              text = "No touch profiles saved yet. Run a test in Game Lab to save one.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else {
            touchProfiles.forEach { profile ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(profile.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                      text =
                        "${String.format("%.2f", profile.sensitivityScale)}x sens · ${profile.measuredSamplingHz}Hz · ${profile.edgeDeadZonePercent}% edge",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  IconButton(onClick = { onDeleteTouchProfile(profile) }) {
                    Icon(
                      imageVector = Icons.Filled.DeleteOutline,
                      contentDescription = "Delete ${profile.name}",
                      tint = MaterialTheme.colorScheme.error
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.DeveloperBoard,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Device Hardware Profile", style = MaterialTheme.typography.titleMedium)
          }
          HardwareSpecRow("Model", telemetry.deviceModel)
          HardwareSpecRow("OS", telemetry.androidVersion)
          HardwareSpecRow("CPU Threads", "${telemetry.cpuCores} logical cores")
          HardwareSpecRow("Total RAM", "${telemetry.totalRamMb} MB")
          HardwareSpecRow(
            "Display",
            "${telemetry.displayInfo.widthPx}x${telemetry.displayInfo.heightPx} @ ${telemetry.displayInfo.refreshRateHz}Hz"
          )
          HardwareSpecRow("Battery", "${telemetry.batteryPercent}% (${telemetry.batteryVoltageMv} mV)")
        }
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }
}

@Composable
private fun HardwareSpecRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}

@Composable
private fun AdbCommandCopyRow(
  label: String,
  command: String,
  testTag: String,
  onCopy: (String) -> Unit
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
          text = command,
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
          color = MaterialTheme.colorScheme.onSurface
        )
      }
      IconButton(
        onClick = { onCopy(command) },
        modifier = Modifier.testTag(testTag)
      ) {
        Icon(
          imageVector = Icons.Filled.ContentCopy,
          contentDescription = "Copy $label",
          tint = MaterialTheme.colorScheme.primary
        )
      }
    }
  }
}

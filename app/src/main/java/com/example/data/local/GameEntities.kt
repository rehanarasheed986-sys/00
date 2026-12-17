package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class PerformanceMode(val label: String, val tagline: String) {
  ECO("Eco", "Battery Saver"),
  BALANCED("Balanced", "Adaptive Power"),
  PRO_BOOST("Pro Boost", "Peak Frame Pacing")
}

enum class GraphicsPreset(val label: String, val summary: String) {
  NATIVE("Native", "Standard app visuals"),
  BALANCED("Balanced", "Steady 60Hz pacing"),
  SUPER_SMOOTH("Super Smooth", "Max Hz & low-heat pacing")
}

@Entity(tableName = "games")
data class GameEntryEntity(
  @PrimaryKey val packageName: String,
  val displayName: String,
  val isAutoDetectedGame: Boolean,
  val isPinnedToSpace: Boolean = true,
  val performanceMode: String = PerformanceMode.BALANCED.name,
  val targetFps: Int = 60,
  val dndEnabled: Boolean = true,
  val brightnessLockEnabled: Boolean = false,
  val brightnessLevel: Float = 0.8f,
  val touchProfileId: Int? = null,
  val crosshairEnabled: Boolean = false,
  val graphicsPreset: String = GraphicsPreset.BALANCED.name,
  val aimAssistEnabled: Boolean = false,
  val aimSensitivityBoost: Float = 1.0f,
  val totalPlaySeconds: Long = 0L,
  val sessionCount: Int = 0,
  val lastPlayedAt: Long = 0L,
  val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "touch_profiles")
data class TouchProfileEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val name: String,
  val sensitivityScale: Float = 1.0f,
  val responseSpeed: Int = 7,
  val edgeDeadZonePercent: Int = 4,
  val measuredSamplingHz: Int = 0,
  val maxTouchPoints: Int = 0,
  val createdAt: Long = System.currentTimeMillis()
)

enum class MacroActionType(val label: String) {
  TAP("Tap"),
  HOLD("Hold"),
  SWIPE("Swipe"),
  DELAY("Delay")
}

@Entity(tableName = "macros")
data class MacroEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val name: String,
  val targetPackageName: String? = null,
  val repeatCount: Int = 1,
  val speedMultiplier: Float = 1.0f,
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "macro_steps")
data class MacroStepEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val macroId: Int,
  val stepOrder: Int,
  val actionType: String,
  val startXRatio: Float = 0.5f,
  val startYRatio: Float = 0.5f,
  val endXRatio: Float = 0.5f,
  val endYRatio: Float = 0.5f,
  val durationMs: Long = 80L,
  val delayAfterMs: Long = 180L
)


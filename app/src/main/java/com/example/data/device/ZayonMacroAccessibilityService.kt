package com.example.data.device

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import com.example.data.local.MacroActionType
import com.example.data.local.MacroStepEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class ZayonMacroAccessibilityService : AccessibilityService() {
  override fun onServiceConnected() {
    super.onServiceConnected()
    activeInstance = this
    _isConnected.value = true
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    // Gesture-only macro engine; no event inspection required.
  }

  override fun onInterrupt() {
    // Nothing to interrupt.
  }

  override fun onDestroy() {
    super.onDestroy()
    if (activeInstance === this) {
      activeInstance = null
    }
    _isConnected.value = false
  }

  suspend fun executeStep(step: MacroStepEntity, speedMultiplier: Float): Boolean {
    val action = runCatching { MacroActionType.valueOf(step.actionType) }.getOrDefault(MacroActionType.TAP)
    if (action == MacroActionType.DELAY) return true

    val metrics = resources.displayMetrics
    val w = metrics.widthPixels.toFloat().coerceAtLeast(1f)
    val h = metrics.heightPixels.toFloat().coerceAtLeast(1f)

    val startX = (step.startXRatio * w).coerceIn(1f, w - 1f)
    val startY = (step.startYRatio * h).coerceIn(1f, h - 1f)
    val endX = (step.endXRatio * w).coerceIn(1f, w - 1f)
    val endY = (step.endYRatio * h).coerceIn(1f, h - 1f)

    val path = Path().apply {
      moveTo(startX, startY)
      if (action == MacroActionType.SWIPE) {
        lineTo(endX, endY)
      }
    }

    val scaledDuration =
      (step.durationMs / speedMultiplier.coerceIn(0.25f, 4f)).toLong().coerceIn(25L, 5000L)

    val stroke = GestureDescription.StrokeDescription(path, 0L, scaledDuration)
    val gesture = GestureDescription.Builder().addStroke(stroke).build()

    return suspendCancellableCoroutine { cont ->
      val dispatched =
        dispatchGesture(
          gesture,
          object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
              if (cont.isActive) cont.resume(true)
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
              if (cont.isActive) cont.resume(false)
            }
          },
          null
        )
      if (!dispatched && cont.isActive) {
        cont.resume(false)
      }
    }
  }

  companion object {
    @Volatile var activeInstance: ZayonMacroAccessibilityService? = null
      private set

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
  }
}

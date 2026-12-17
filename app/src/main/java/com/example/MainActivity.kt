package com.example

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.ui.ZayonApp
import com.example.ui.ZayonViewModel

class MainActivity : ComponentActivity() {
  private val viewModel: ZayonViewModel by viewModels()

  private val resumeObserver = LifecycleEventObserver { _, event ->
    if (event == Lifecycle.Event.ON_RESUME) {
      viewModel.refreshSystemStatus()
      viewModel.refreshInstalledApps()
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    lifecycle.addObserver(resumeObserver)

    setContent {
      ZayonApp(
        viewModel = viewModel,
        onApplyBrightness = { brightnessLevel ->
          val lp = window.attributes
          lp.screenBrightness =
            brightnessLevel ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
          val displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
          val maxMode =
            displayManager.getDisplay(Display.DEFAULT_DISPLAY)?.supportedModes?.maxByOrNull {
              it.refreshRate
            }
          if (maxMode != null) {
            lp.preferredDisplayModeId = maxMode.modeId
          }
          window.attributes = lp
        }
      )
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    lifecycle.removeObserver(resumeObserver)
  }
}

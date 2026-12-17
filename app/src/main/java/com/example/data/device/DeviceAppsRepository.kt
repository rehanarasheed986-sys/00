package com.example.data.device

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
  val packageName: String,
  val label: String,
  val isGameCategory: Boolean
)

class DeviceAppsRepository(private val context: Context) {
  private val pm: PackageManager = context.packageManager
  private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

  suspend fun getLaunchableApps(): List<InstalledAppInfo> =
    withContext(Dispatchers.IO) {
      val launchIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
      val resolveInfos =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.queryIntentActivities(launchIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
          @Suppress("DEPRECATION") pm.queryIntentActivities(launchIntent, 0)
        }

      resolveInfos
        .asSequence()
        .mapNotNull { info ->
          val activityInfo = info.activityInfo ?: return@mapNotNull null
          val pkg = activityInfo.packageName ?: return@mapNotNull null
          if (pkg == context.packageName) return@mapNotNull null
          val appInfo = activityInfo.applicationInfo ?: return@mapNotNull null
          val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
          val isGame = isAppGame(appInfo)
          InstalledAppInfo(packageName = pkg, label = label, isGameCategory = isGame)
        }
        .distinctBy { it.packageName }
        .sortedWith(compareByDescending<InstalledAppInfo> { it.isGameCategory }.thenBy { it.label.lowercase() })
        .toList()
    }

  private fun isAppGame(appInfo: ApplicationInfo): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo.category == ApplicationInfo.CATEGORY_GAME) {
      return true
    }
    @Suppress("DEPRECATION")
    return (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
  }

  suspend fun loadAppIcon(packageName: String): ImageBitmap? =
    withContext(Dispatchers.IO) {
      iconCache[packageName]?.let { return@withContext it }
      runCatching {
        val drawable = pm.getApplicationIcon(packageName)
        val bitmap = drawableToBitmap(drawable)
        val imageBitmap = bitmap.asImageBitmap()
        iconCache[packageName] = imageBitmap
        imageBitmap
      }.getOrNull()
    }

  fun launchApp(packageName: String): Boolean {
    val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  private fun drawableToBitmap(drawable: Drawable): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
      return drawable.bitmap
    }
    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 128
    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 128
    val bitmap = Bitmap.createBitmap(width.coerceAtMost(256), height.coerceAtMost(256), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
  }
}

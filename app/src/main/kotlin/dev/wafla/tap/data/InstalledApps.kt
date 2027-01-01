package dev.wafla.tap.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

/** Список всех приложений, которые можно запустить с рабочего стола. */
object InstalledApps {
    suspend fun load(context: Context): List<LaunchableApp> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }
        val collator = Collator.getInstance(Locale.getDefault())

        resolved.asSequence()
            .filter { it.activityInfo != null }
            .filter { it.activityInfo.packageName != appContext.packageName }
            // Одно приложение — одна строка, даже если у него несколько точек входа.
            .distinctBy { it.activityInfo.packageName }
            .map { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo
                val label = runCatching { resolveInfo.loadLabel(pm).toString() }
                    .getOrNull()
                    .orEmpty()
                    .ifBlank { activityInfo.packageName }
                val icon = runCatching {
                    resolveInfo.loadIcon(pm).toBitmap(128, 128, Bitmap.Config.ARGB_8888)
                }.getOrNull()
                LaunchableApp(
                    packageName = activityInfo.packageName,
                    activityName = activityInfo.name,
                    label = label,
                    icon = icon?.asImageBitmap(),
                )
            }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
            .toList()
    }
}

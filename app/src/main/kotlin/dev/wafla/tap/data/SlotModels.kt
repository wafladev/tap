package dev.wafla.tap.data

import android.content.ComponentName
import androidx.compose.ui.graphics.ImageBitmap

/** Сколько плиток приложение отдаёт шторке. Каждая плитка — отдельный сервис в манифесте. */
const val SLOT_COUNT = 8

/** Приложение, назначенное на слот. Хранится в SharedPreferences. */
data class SlotItem(
    val packageName: String,
    val activityName: String,
    val label: String,
) {
    val component: ComponentName
        get() = ComponentName(packageName, activityName)
}

/** Строка в списке выбора приложения. */
data class LaunchableApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: ImageBitmap?,
)

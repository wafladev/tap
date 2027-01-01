package dev.wafla.tap.data

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/** Загрузка иконки конкретной активности (у приложения их может быть несколько). */
object AppIcons {
    private const val RENDER_SIZE = 384
    private const val ALPHA_THRESHOLD = 8
    private const val CONTENT_PADDING = 1.12f

    /** Полноцветная иконка приложения — для списка выбора. */
    fun loadBitmap(context: Context, component: ComponentName, size: Int = 192): Bitmap? =
        runCatching {
            context.packageManager.getActivityIcon(component)
                .toBitmap(size, size, Bitmap.Config.ARGB_8888)
        }.getOrNull()

    /**
     * Монохромный белый силуэт на прозрачном фоне для плитки шторки.
     *
     * Android перекрашивает иконку плитки в один цвет, поэтому полноцветная
     * иконка с фоном превращается в залитый круг. Берём у адаптивной иконки
     * монохромный слой (Android 13+), а если его нет — передний план без фона,
     * приводим к «белый на альфе» и обрезаем по содержимому, чтобы значок
     * занимал плитку целиком.
     */
    fun loadTileBitmap(
        context: Context,
        component: ComponentName,
        size: Int = 192,
    ): Bitmap? {
        val icon = runCatching { context.packageManager.getActivityIcon(component) }
            .getOrNull()
            ?: return null
        val layer: Drawable? = if (icon is AdaptiveIconDrawable) {
            val monochrome = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runCatching { icon.monochrome }.getOrNull()
            } else {
                null
            }
            monochrome ?: runCatching { icon.foreground }.getOrNull()
        } else {
            icon
        }
        if (layer == null) return null
        return renderWhiteSilhouette(layer, RENDER_SIZE, size)
    }

    private fun renderWhiteSilhouette(
        layer: Drawable,
        renderSize: Int,
        outputSize: Int,
    ): Bitmap? = runCatching {
        val copy = layer.constantState?.newDrawable()?.mutate() ?: layer.mutate()
        val raw = Bitmap.createBitmap(renderSize, renderSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(raw)
        copy.setBounds(0, 0, renderSize, renderSize)
        copy.draw(canvas)

        val pixels = IntArray(renderSize * renderSize)
        raw.getPixels(pixels, 0, renderSize, 0, 0, renderSize, renderSize)
        var minX = renderSize
        var minY = renderSize
        var maxX = -1
        var maxY = -1
        for (index in pixels.indices) {
            val alpha = (pixels[index] ushr 24) and 0xFF
            if (alpha > ALPHA_THRESHOLD) {
                pixels[index] = Color.argb(alpha, 255, 255, 255)
                val x = index % renderSize
                val y = index / renderSize
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            } else {
                pixels[index] = 0
            }
        }
        if (maxX < minX || maxY < minY) return@runCatching null
        raw.setPixels(pixels, 0, renderSize, 0, 0, renderSize, renderSize)

        // Квадрат вокруг силуэта с небольшим полем, затем масштабируем под плитку.
        val contentSide = max(maxX - minX + 1, maxY - minY + 1)
        val cropSide = ceil(contentSide * CONTENT_PADDING)
            .toInt()
            .coerceIn(1, renderSize)
        val centerX = (minX + maxX) / 2f
        val centerY = (minY + maxY) / 2f
        val left = (centerX - cropSide / 2f).roundToInt()
            .coerceIn(0, renderSize - cropSide)
        val top = (centerY - cropSide / 2f).roundToInt()
            .coerceIn(0, renderSize - cropSide)
        val cropped = Bitmap.createBitmap(raw, left, top, cropSide, cropSide)
        val scaled = Bitmap.createScaledBitmap(cropped, outputSize, outputSize, true)
        if (scaled !== raw) raw.recycle()
        if (cropped !== raw && cropped !== scaled) cropped.recycle()
        scaled
    }.getOrNull()
}

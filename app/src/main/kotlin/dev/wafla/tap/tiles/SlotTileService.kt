package dev.wafla.tap.tiles

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import dev.wafla.tap.MainActivity
import dev.wafla.tap.R
import dev.wafla.tap.data.AppIcons
import dev.wafla.tap.data.SlotItem
import dev.wafla.tap.data.SlotStore

/**
 * Базовая плитка быстрого запуска. Наследники отличаются только номером слота.
 *
 * Плитки шторки нельзя создавать динамически, поэтому в манифесте объявлено
 * восемь сервисов, а приложение лишь выбирает, какое приложение показывать.
 */
abstract class SlotTileService : TileService() {

    protected abstract val slotIndex: Int

    override fun onTileAdded() {
        super.onTileAdded()
        refreshTile()
    }

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val slot = SlotStore.getSlot(this, slotIndex)
        val intent = if (slot != null) buildLaunchIntent(slot) else buildSelfIntent()
        if (intent == null) {
            // Приложение удалили — плитка вернётся к заглушке.
            refreshTile()
            return
        }
        if (slot == null) {
            Toast.makeText(this, R.string.toast_choose_app, Toast.LENGTH_SHORT).show()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                REQUEST_CODE_BASE + slotIndex,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            startLegacy(intent)
        }
    }

    /**
     * На Android 13 и ниже PendingIntent-перегрузки ещё нет, поэтому используется
     * старый метод. На Android 14+ приложение вызывает только новый API.
     */
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun startLegacy(intent: Intent) {
        @Suppress("DEPRECATION")
        startActivityAndCollapse(intent)
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val slot = SlotStore.getSlot(this, slotIndex)
        if (slot == null) {
            val name = getString(R.string.tile_slot_placeholder, slotIndex + 1)
            tile.label = name
            tile.contentDescription = name
            tile.icon = Icon.createWithResource(this, R.drawable.ic_tile_placeholder)
        } else {
            val label = slot.label.ifBlank { slot.packageName }
            tile.label = label
            tile.contentDescription = getString(R.string.tile_content_description, label)
            val bitmap = AppIcons.loadTileBitmap(this, slot.component, TILE_ICON_SIZE)
            tile.icon = if (bitmap != null) {
                Icon.createWithBitmap(bitmap)
            } else {
                Icon.createWithResource(this, R.drawable.ic_tile_placeholder)
            }
        }
        tile.state = Tile.STATE_INACTIVE
        tile.updateTile()
    }

    private fun buildLaunchIntent(slot: SlotItem): Intent? {
        val direct = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(slot.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        val resolved = runCatching { packageManager.resolveActivity(direct, 0) }.getOrNull()
        if (resolved != null) return direct

        // Если конкретная активность исчезла после обновления приложения,
        // пробуем запустить его обычным способом.
        return runCatching { packageManager.getLaunchIntentForPackage(slot.packageName) }
            .getOrNull()
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    }

    /** Пустая плитка открывает приложение, чтобы выбрать ей приложение. */
    private fun buildSelfIntent(): Intent =
        Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }

    private companion object {
        const val TILE_ICON_SIZE = 192
        const val REQUEST_CODE_BASE = 4200
    }
}

class TileSlot1 : SlotTileService() {
    override val slotIndex: Int get() = 0
}

class TileSlot2 : SlotTileService() {
    override val slotIndex: Int get() = 1
}

class TileSlot3 : SlotTileService() {
    override val slotIndex: Int get() = 2
}

class TileSlot4 : SlotTileService() {
    override val slotIndex: Int get() = 3
}

class TileSlot5 : SlotTileService() {
    override val slotIndex: Int get() = 4
}

class TileSlot6 : SlotTileService() {
    override val slotIndex: Int get() = 5
}

class TileSlot7 : SlotTileService() {
    override val slotIndex: Int get() = 6
}

class TileSlot8 : SlotTileService() {
    override val slotIndex: Int get() = 7
}

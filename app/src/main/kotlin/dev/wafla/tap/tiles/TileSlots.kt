package dev.wafla.tap.tiles

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.TileService
import dev.wafla.tap.R
import dev.wafla.tap.data.AppIcons
import dev.wafla.tap.data.SLOT_COUNT
import dev.wafla.tap.data.SlotItem

/** Соответствие «номер слота → сервис плитки». */
object TileSlots {
    private val tileClasses: List<Class<out SlotTileService>> = listOf(
        TileSlot1::class.java,
        TileSlot2::class.java,
        TileSlot3::class.java,
        TileSlot4::class.java,
        TileSlot5::class.java,
        TileSlot6::class.java,
        TileSlot7::class.java,
        TileSlot8::class.java,
    )

    init {
        require(tileClasses.size == SLOT_COUNT) {
            "Количество плиток (${tileClasses.size}) не совпадает с числом слотов ($SLOT_COUNT)"
        }
    }

    fun componentName(context: Context, slotIndex: Int): ComponentName {
        val tileClass = tileClasses.getOrNull(slotIndex)
            ?: error("Неизвестный слот плитки: $slotIndex")
        return ComponentName(context.applicationContext, tileClass)
    }

    /** Просит систему перечитать иконку и подпись плитки из хранилища. */
    fun refresh(context: Context, slotIndex: Int) {
        if (slotIndex !in tileClasses.indices) return
        runCatching {
            TileService.requestListeningState(
                context.applicationContext,
                componentName(context, slotIndex),
            )
        }
    }
}

/** Системный запрос «добавить плитку в шторку» (Android 13+). */
object TilePrompt {
    /**
     * @return false, если запрос не поддерживается или не удался —
     * тогда показываем пользователю ручную инструкцию.
     */
    fun requestAdd(
        context: Context,
        slotIndex: Int,
        item: SlotItem?,
        onResult: (Int) -> Unit,
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        return runCatching {
            val label = item?.label?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.tile_slot_placeholder, slotIndex + 1)
            val icon = item
                ?.let { AppIcons.loadTileBitmap(context, it.component, REQUEST_ICON_SIZE) }
                ?.let { Icon.createWithBitmap(it) }
                ?: Icon.createWithResource(context, R.drawable.ic_tile_placeholder)
            val statusBarManager = context.getSystemService(StatusBarManager::class.java)
            statusBarManager.requestAddTileService(
                TileSlots.componentName(context, slotIndex),
                label,
                icon,
                context.mainExecutor,
            ) { result -> onResult(result) }
        }.isSuccess
    }

    private const val REQUEST_ICON_SIZE = 192
}

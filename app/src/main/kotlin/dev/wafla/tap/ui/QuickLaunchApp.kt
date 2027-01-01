package dev.wafla.tap.ui

import android.app.StatusBarManager
import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import dev.wafla.tap.R
import dev.wafla.tap.data.SlotStore
import dev.wafla.tap.tiles.TilePrompt
import dev.wafla.tap.tiles.TileSlots
import kotlinx.coroutines.launch

/** StatusBarManager.TILE_ADD_REQUEST_RESULT_DIALOG_DISMISSED (скрыт в публичном SDK). */
private const val RESULT_DIALOG_DISMISSED = 3

@Composable
fun QuickLaunchApp() {
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var slots by remember { mutableStateOf(SlotStore.loadAll(context)) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var replaceSlot by rememberSaveable { mutableStateOf<Int?>(null) }
    var pendingPromptSlot by remember { mutableStateOf<Int?>(null) }
    var manualDialogSlot by remember { mutableStateOf<Int?>(null) }

    fun showMessage(
        message: String,
        actionLabel: String? = null,
        duration: SnackbarDuration = SnackbarDuration.Short,
        onAction: (() -> Unit)? = null,
    ) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = duration,
            )
            if (result == SnackbarResult.ActionPerformed) {
                onAction?.invoke()
            }
        }
    }

    fun handlePromptResult(slotIndex: Int, result: Int) {
        when (result) {
            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                showMessage(resources.getString(R.string.msg_tile_added))

            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                showMessage(resources.getString(R.string.msg_tile_already))

            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED,
            RESULT_DIALOG_DISMISSED ->
                showMessage(resources.getString(R.string.msg_tile_dismissed))

            else -> {
                manualDialogSlot = slotIndex
                showMessage(resources.getString(R.string.msg_tile_error))
            }
        }
    }

    fun openTilePrompt(slotIndex: Int) {
        val item = slots.getOrNull(slotIndex)
        val started = TilePrompt.requestAdd(context, slotIndex, item) { result ->
            handlePromptResult(slotIndex, result)
        }
        if (!started) {
            manualDialogSlot = slotIndex
        }
    }

    fun closePicker() {
        showPicker = false
        replaceSlot = null
    }

    BackHandler(enabled = showPicker) {
        closePicker()
    }

    // После выбора приложения ждём, пока вернётся главный экран,
    // и сразу показываем системный запрос «добавить плитку».
    LaunchedEffect(showPicker, pendingPromptSlot) {
        if (!showPicker) {
            val index = pendingPromptSlot ?: return@LaunchedEffect
            pendingPromptSlot = null
            openTilePrompt(index)
        }
    }

    if (showPicker) {
        AppPickerScreen(
            replacing = replaceSlot != null,
            currentPackage = replaceSlot?.let { slots.getOrNull(it)?.packageName },
            onBack = { closePicker() },
            onPick = { app ->
                val target = replaceSlot ?: slots.indexOfFirst { it == null }
                if (target in slots.indices) {
                    val hadApp = slots.getOrNull(target) != null
                    SlotStore.setSlot(context, target, app)
                    slots = SlotStore.loadAll(context)
                    TileSlots.refresh(context, target)
                    showPicker = false
                    replaceSlot = null
                    if (hadApp) {
                        showMessage(resources.getString(R.string.msg_replaced, app.label))
                    } else {
                        pendingPromptSlot = target
                        showMessage(resources.getString(R.string.msg_added, app.label))
                    }
                }
            },
        )
    } else {
        HomeScreen(
            slots = slots,
            snackbarHostState = snackbarHostState,
            onAdd = {
                replaceSlot = null
                showPicker = true
            },
            onReplace = { index ->
                replaceSlot = index
                showPicker = true
            },
            onRemove = { index ->
                val old = slots.getOrNull(index)
                if (old != null) {
                    SlotStore.clearSlot(context, index)
                    slots = SlotStore.loadAll(context)
                    TileSlots.refresh(context, index)
                    showMessage(
                        message = resources.getString(R.string.msg_removed, old.label),
                        actionLabel = resources.getString(R.string.action_undo),
                        duration = SnackbarDuration.Long,
                        onAction = {
                            val current = SlotStore.loadAll(context)
                            if (current.getOrNull(index) == null) {
                                SlotStore.setSlot(context, index, old)
                                slots = SlotStore.loadAll(context)
                                TileSlots.refresh(context, index)
                            }
                        },
                    )
                }
            },
            onOpenTile = { index -> openTilePrompt(index) },
        )
    }

    manualDialogSlot?.let { slotIndex ->
        ManualTileDialog(
            slotIndex = slotIndex,
            onDismiss = { manualDialogSlot = null },
        )
    }
}

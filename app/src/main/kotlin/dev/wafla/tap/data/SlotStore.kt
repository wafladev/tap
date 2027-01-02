package dev.wafla.tap.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** Хранилище соответствия «слот → приложение». */
object SlotStore {
    private const val PREFS_NAME = "tap_slots"
    private const val LEGACY_PREFS_NAME = "quick_launch_slots"
    private const val KEY_MIGRATED = "migrated_from_quick_launch"

    private fun prefs(context: Context): SharedPreferences {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_MIGRATED)) {
            val legacy = appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            val legacyValues = legacy.all
            prefs.edit {
                for ((key, value) in legacyValues) {
                    if (value is String) putString(key, value)
                }
                putBoolean(KEY_MIGRATED, true)
            }
            if (legacyValues.isNotEmpty()) {
                legacy.edit { clear() }
            }
        }
        return prefs
    }

    private fun keyPackage(index: Int) = "slot_${index}_package"
    private fun keyActivity(index: Int) = "slot_${index}_activity"
    private fun keyLabel(index: Int) = "slot_${index}_label"

    fun getSlot(context: Context, index: Int): SlotItem? {
        if (index !in 0 until SLOT_COUNT) return null
        val prefs = prefs(context)
        val packageName = prefs.getString(keyPackage(index), null) ?: return null
        val activityName = prefs.getString(keyActivity(index), null) ?: return null
        val label = prefs.getString(keyLabel(index), null)
            ?.takeIf { it.isNotBlank() }
            ?: packageName
        return SlotItem(packageName, activityName, label)
    }

    fun loadAll(context: Context): List<SlotItem?> =
        List(SLOT_COUNT) { index -> getSlot(context, index) }

    fun setSlot(context: Context, index: Int, app: LaunchableApp) {
        save(context, index, app.packageName, app.activityName, app.label)
    }

    fun setSlot(context: Context, index: Int, item: SlotItem) {
        save(context, index, item.packageName, item.activityName, item.label)
    }

    private fun save(
        context: Context,
        index: Int,
        packageName: String,
        activityName: String,
        label: String,
    ) {
        if (index !in 0 until SLOT_COUNT) return
        prefs(context).edit {
            putString(keyPackage(index), packageName)
            putString(keyActivity(index), activityName)
            putString(keyLabel(index), label)
        }
    }

    fun clearSlot(context: Context, index: Int) {
        if (index !in 0 until SLOT_COUNT) return
        prefs(context).edit {
            remove(keyPackage(index))
            remove(keyActivity(index))
            remove(keyLabel(index))
        }
    }
}

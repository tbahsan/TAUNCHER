package io.github.tbahsan.tauncher.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.tbahsan.tauncher.theming.WidgetBgOverride
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.homeDataStore by preferencesDataStore(name = "home_layout")

/** Persists the home grid layout, pinned dock, hidden apps, widget stack, and privacy PIN hash. */
class HomeLayoutRepository(private val context: Context) {

    val layout: Flow<HomeLayout> = context.homeDataStore.data.map { prefs ->
        val stack = HomeOrderLogic.decode(prefs[Keys.WIDGET_STACK])
            .ifEmpty { HomeLayout.DEFAULT_WIDGET_STACK }
        HomeLayout(
            custom = prefs[Keys.CUSTOM] ?: false,
            order = HomeOrderLogic.decode(prefs[Keys.ORDER]),
            dock = HomeOrderLogic.decode(prefs[Keys.DOCK]),
            hidden = HomeOrderLogic.decode(prefs[Keys.HIDDEN]).toSet(),
            hiddenPinHash = prefs[Keys.HIDDEN_PIN_HASH],
            folders = HomeOrderLogic.decodeFolders(prefs[Keys.FOLDERS]),
            widgetStack = stack,
            widgetBgOverrides = HomeOrderLogic.decodeOverrides(prefs[Keys.WIDGET_BG_OVERRIDES]),
            hostWidgetIds = HomeOrderLogic.decodeIntList(prefs[Keys.HOST_WIDGET_IDS]),
        )
    }

    suspend fun commitOrder(order: List<String>) {
        context.homeDataStore.edit { prefs ->
            prefs[Keys.CUSTOM] = true
            prefs[Keys.ORDER] = HomeOrderLogic.encode(order)
        }
    }

    suspend fun removeFromHome(pkg: String, currentKeys: List<String>) {
        context.homeDataStore.edit { prefs ->
            val custom = prefs[Keys.CUSTOM] ?: false
            val base = if (custom) HomeOrderLogic.decode(prefs[Keys.ORDER]) else currentKeys
            prefs[Keys.CUSTOM] = true
            prefs[Keys.ORDER] = HomeOrderLogic.encode(HomeOrderLogic.removeFrom(base, pkg))
        }
    }

    suspend fun addToHome(pkg: String, currentKeys: List<String>) {
        context.homeDataStore.edit { prefs ->
            val custom = prefs[Keys.CUSTOM] ?: false
            val base = if (custom) HomeOrderLogic.decode(prefs[Keys.ORDER]) else currentKeys
            prefs[Keys.CUSTOM] = true
            prefs[Keys.ORDER] = HomeOrderLogic.encode(HomeOrderLogic.addTo(base, pkg))
        }
    }

    suspend fun pinToDock(pkg: String, currentDock: List<String>, maxSlots: Int) {
        context.homeDataStore.edit { prefs ->
            val existing = HomeOrderLogic.decode(prefs[Keys.DOCK]).ifEmpty { currentDock }
            prefs[Keys.DOCK] = HomeOrderLogic.encode(HomeOrderLogic.pinToDock(existing, pkg, maxSlots))
        }
    }

    suspend fun unpinFromDock(pkg: String, currentDock: List<String>) {
        context.homeDataStore.edit { prefs ->
            val existing = HomeOrderLogic.decode(prefs[Keys.DOCK]).ifEmpty { currentDock }
            prefs[Keys.DOCK] = HomeOrderLogic.encode(HomeOrderLogic.unpinFromDock(existing, pkg))
        }
    }

    suspend fun hideApp(pkg: String) {
        context.homeDataStore.edit { prefs ->
            val next = HomeOrderLogic.hideApp(HomeOrderLogic.decode(prefs[Keys.HIDDEN]).toSet(), pkg)
            prefs[Keys.HIDDEN] = HomeOrderLogic.encode(next.sorted())
        }
    }

    suspend fun unhideApp(pkg: String) {
        context.homeDataStore.edit { prefs ->
            val next = HomeOrderLogic.unhideApp(HomeOrderLogic.decode(prefs[Keys.HIDDEN]).toSet(), pkg)
            prefs[Keys.HIDDEN] = HomeOrderLogic.encode(next.sorted())
        }
    }

    suspend fun setHiddenPin(pin: String?) {
        context.homeDataStore.edit { prefs ->
            if (pin.isNullOrBlank()) {
                prefs.remove(Keys.HIDDEN_PIN_HASH)
            } else {
                prefs[Keys.HIDDEN_PIN_HASH] = HomeOrderLogic.hashPin(pin)
            }
        }
    }

    suspend fun toggleStackWidget(kindName: String) {
        context.homeDataStore.edit { prefs ->
            val current = HomeOrderLogic.decode(prefs[Keys.WIDGET_STACK])
                .ifEmpty { HomeLayout.DEFAULT_WIDGET_STACK }
            prefs[Keys.WIDGET_STACK] = HomeOrderLogic.encode(
                HomeOrderLogic.toggleStackWidget(current, kindName),
            )
        }
    }

    suspend fun cycleWidgetBgOverride(kindName: String) {
        context.homeDataStore.edit { prefs ->
            val map = HomeOrderLogic.decodeOverrides(prefs[Keys.WIDGET_BG_OVERRIDES]).toMutableMap()
            val next = HomeOrderLogic.cycleBgOverride(map[kindName])
            if (next == WidgetBgOverride.INHERIT) map.remove(kindName) else map[kindName] = next
            if (map.isEmpty()) {
                prefs.remove(Keys.WIDGET_BG_OVERRIDES)
            } else {
                prefs[Keys.WIDGET_BG_OVERRIDES] = HomeOrderLogic.encodeOverrides(map)
            }
        }
    }

    suspend fun addHostWidgetId(widgetId: Int) {
        context.homeDataStore.edit { prefs ->
            val current = HomeOrderLogic.decodeIntList(prefs[Keys.HOST_WIDGET_IDS])
            if (widgetId !in current) {
                prefs[Keys.HOST_WIDGET_IDS] = HomeOrderLogic.encodeIntList(current + widgetId)
            }
        }
    }

    suspend fun removeHostWidgetId(widgetId: Int) {
        context.homeDataStore.edit { prefs ->
            val next = HomeOrderLogic.decodeIntList(prefs[Keys.HOST_WIDGET_IDS]).filterNot { it == widgetId }
            if (next.isEmpty()) {
                prefs.remove(Keys.HOST_WIDGET_IDS)
            } else {
                prefs[Keys.HOST_WIDGET_IDS] = HomeOrderLogic.encodeIntList(next)
            }
        }
    }

    suspend fun createFolder(name: String, pkg: String) {
        context.homeDataStore.edit { prefs ->
            val current = HomeOrderLogic.decodeFolders(prefs[Keys.FOLDERS])
            prefs[Keys.FOLDERS] = HomeOrderLogic.encodeFolders(HomeOrderLogic.createFolder(current, name, pkg))
        }
    }

    suspend fun addToFolder(folderId: String, pkg: String) {
        context.homeDataStore.edit { prefs ->
            val current = HomeOrderLogic.decodeFolders(prefs[Keys.FOLDERS])
            prefs[Keys.FOLDERS] = HomeOrderLogic.encodeFolders(HomeOrderLogic.addToFolder(current, folderId, pkg))
        }
    }

    suspend fun removeFromFolder(folderId: String, pkg: String) {
        context.homeDataStore.edit { prefs ->
            val next = HomeOrderLogic.removeFromFolder(HomeOrderLogic.decodeFolders(prefs[Keys.FOLDERS]), folderId, pkg)
            if (next.isEmpty()) prefs.remove(Keys.FOLDERS) else prefs[Keys.FOLDERS] = HomeOrderLogic.encodeFolders(next)
        }
    }

    suspend fun renameFolder(folderId: String, newName: String) {
        context.homeDataStore.edit { prefs ->
            val next = HomeOrderLogic.renameFolder(HomeOrderLogic.decodeFolders(prefs[Keys.FOLDERS]), folderId, newName)
            if (next.isEmpty()) prefs.remove(Keys.FOLDERS) else prefs[Keys.FOLDERS] = HomeOrderLogic.encodeFolders(next)
        }
    }

    /** Restore a full HomeLayout atomically (used by SAF backup restore). */
    suspend fun restore(layout: HomeLayout) {
        context.homeDataStore.edit { prefs ->
            prefs[Keys.CUSTOM] = layout.custom
            if (layout.order.isEmpty()) prefs.remove(Keys.ORDER) else prefs[Keys.ORDER] = HomeOrderLogic.encode(layout.order)
            if (layout.dock.isEmpty()) prefs.remove(Keys.DOCK) else prefs[Keys.DOCK] = HomeOrderLogic.encode(layout.dock)
            if (layout.hidden.isEmpty()) prefs.remove(Keys.HIDDEN) else prefs[Keys.HIDDEN] = HomeOrderLogic.encode(layout.hidden.sorted())
            val hash = layout.hiddenPinHash
            if (hash == null) prefs.remove(Keys.HIDDEN_PIN_HASH) else prefs[Keys.HIDDEN_PIN_HASH] = hash
            if (layout.folders.isEmpty()) prefs.remove(Keys.FOLDERS) else prefs[Keys.FOLDERS] = HomeOrderLogic.encodeFolders(layout.folders)
            val stack = layout.widgetStack.ifEmpty { HomeLayout.DEFAULT_WIDGET_STACK }
            prefs[Keys.WIDGET_STACK] = HomeOrderLogic.encode(stack)
            if (layout.widgetBgOverrides.isEmpty()) {
                prefs.remove(Keys.WIDGET_BG_OVERRIDES)
            } else {
                prefs[Keys.WIDGET_BG_OVERRIDES] = HomeOrderLogic.encodeOverrides(layout.widgetBgOverrides)
            }
        }
    }

    suspend fun resetToAuto() {
        context.homeDataStore.edit { prefs ->
            prefs[Keys.CUSTOM] = false
            prefs.remove(Keys.ORDER)
            prefs.remove(Keys.DOCK)
        }
    }

    private object Keys {
        val CUSTOM = booleanPreferencesKey("custom")
        val ORDER = stringPreferencesKey("order")
        val DOCK = stringPreferencesKey("dock")
        val HIDDEN = stringPreferencesKey("hidden")
        val HIDDEN_PIN_HASH = stringPreferencesKey("hidden_pin_hash")
        val FOLDERS = stringPreferencesKey("folders")
        val WIDGET_STACK = stringPreferencesKey("widget_stack")
        val WIDGET_BG_OVERRIDES = stringPreferencesKey("widget_bg_overrides")
        val HOST_WIDGET_IDS = stringPreferencesKey("host_widget_ids")
    }
}

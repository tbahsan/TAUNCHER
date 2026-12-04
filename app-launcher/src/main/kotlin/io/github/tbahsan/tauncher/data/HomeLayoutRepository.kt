package io.github.tbahsan.tauncher.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.homeDataStore by preferencesDataStore(name = "home_layout")

/** Persists the home grid layout, pinned dock, hidden apps, and privacy PIN hash. */
class HomeLayoutRepository(private val context: Context) {

    val layout: Flow<HomeLayout> = context.homeDataStore.data.map { prefs ->
        HomeLayout(
            custom = prefs[Keys.CUSTOM] ?: false,
            order = HomeOrderLogic.decode(prefs[Keys.ORDER]),
            dock = HomeOrderLogic.decode(prefs[Keys.DOCK]),
            hidden = HomeOrderLogic.decode(prefs[Keys.HIDDEN]).toSet(),
            hiddenPinHash = prefs[Keys.HIDDEN_PIN_HASH],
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

    /** Restore a full HomeLayout atomically (used by SAF backup restore). */
    suspend fun restore(layout: HomeLayout) {
        context.homeDataStore.edit { prefs ->
            prefs[Keys.CUSTOM] = layout.custom
            if (layout.order.isEmpty()) prefs.remove(Keys.ORDER) else prefs[Keys.ORDER] = HomeOrderLogic.encode(layout.order)
            if (layout.dock.isEmpty()) prefs.remove(Keys.DOCK) else prefs[Keys.DOCK] = HomeOrderLogic.encode(layout.dock)
            if (layout.hidden.isEmpty()) prefs.remove(Keys.HIDDEN) else prefs[Keys.HIDDEN] = HomeOrderLogic.encode(layout.hidden.sorted())
            val hash = layout.hiddenPinHash
            if (hash == null) prefs.remove(Keys.HIDDEN_PIN_HASH) else prefs[Keys.HIDDEN_PIN_HASH] = hash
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
    }
}

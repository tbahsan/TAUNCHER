package io.github.tbahsan.tauncher.data

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.tbahsan.tauncher.theming.WidgetBgOverride
import io.github.tbahsan.tauncher.theming.WidgetSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.homeDataStore by preferencesDataStore(name = "home_layout")

/** Persists the sparse home grid layout, pinned dock, folders, custom labels/icons, widgets, and PIN hash. */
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
            widgetSkinOverrides = HomeOrderLogic.decodeSkinOverrides(prefs[Keys.WIDGET_SKIN_OVERRIDES]),
            hostWidgetIds = HomeOrderLogic.decodeIntList(prefs[Keys.HOST_WIDGET_IDS]),
            placements = HomeOrderLogic.decodePlacements(prefs[Keys.PLACEMENTS]),
            pageCount = (prefs[Keys.PAGE_COUNT] ?: 2).coerceIn(1, 8),
            customLabels = HomeOrderLogic.decodeStringMap(prefs[Keys.CUSTOM_LABELS]),
            customIcons = HomeOrderLogic.decodeStringMap(prefs[Keys.CUSTOM_ICONS]),
            launchCounts = HomeOrderLogic.decodeIntMap(prefs[Keys.LAUNCH_COUNTS]),
            quickNote = prefs[Keys.QUICK_NOTE] ?: "",
            photoWidgetUris = HomeOrderLogic.decodeStringMap(prefs[Keys.PHOTO_WIDGET_URIS]),
            webShortcuts = HomeOrderLogic.decodeWebShortcuts(prefs[Keys.WEB_SHORTCUTS]),
            recentSearches = HomeOrderLogic.decodeRecentSearches(prefs[Keys.RECENT_SEARCHES]),
            categoryOverrides = HomeOrderLogic.decodeCategoryOverrides(prefs[Keys.CATEGORY_OVERRIDES]),
        )
    }

    suspend fun setPlacements(placements: List<GridPlacement>, pageCount: Int? = null) {
        context.homeDataStore.edit { prefs ->
            prefs[Keys.CUSTOM] = true
            writePlacements(prefs, placements)
            if (pageCount != null) prefs[Keys.PAGE_COUNT] = pageCount.coerceIn(1, 8)
        }
    }

    suspend fun setPageCount(count: Int) {
        context.homeDataStore.edit { prefs ->
            prefs[Keys.PAGE_COUNT] = count.coerceIn(1, 8)
        }
    }

    suspend fun removePlacement(id: String) {
        context.homeDataStore.edit { prefs ->
            val current = HomeOrderLogic.decodePlacements(prefs[Keys.PLACEMENTS])
            val removed = current.firstOrNull { it.id == id }
            val next = current.filterNot { it.id == id }
            prefs[Keys.CUSTOM] = true
            writePlacements(prefs, next)
            if (removed?.kind == PlacementKind.HOST_WIDGET) {
                val wid = removed.key.toIntOrNull()
                if (wid != null) {
                    val hostIds = HomeOrderLogic.decodeIntList(prefs[Keys.HOST_WIDGET_IDS]).filterNot { it == wid }
                    if (hostIds.isEmpty()) prefs.remove(Keys.HOST_WIDGET_IDS) else prefs[Keys.HOST_WIDGET_IDS] = HomeOrderLogic.encodeIntList(hostIds)
                }
            }
        }
    }

    suspend fun addPlacement(
        kind: PlacementKind,
        key: String,
        spanCols: Int,
        spanRows: Int,
        gridCols: Int,
        gridRows: Int,
        preferredPage: Int = 0,
        preferredCol: Int? = null,
        preferredRow: Int? = null,
    ) {
        context.homeDataStore.edit { prefs ->
            val current = HomeOrderLogic.decodePlacements(prefs[Keys.PLACEMENTS])
            val pageCount = (prefs[Keys.PAGE_COUNT] ?: 2).coerceIn(1, 8)
            val w = spanCols.coerceIn(1, gridCols)
            val h = spanRows.coerceIn(1, gridRows)
            val (page, col, row) = if (
                preferredCol != null && preferredRow != null &&
                HomeOrderLogic.canPlace(current, preferredPage, preferredCol, preferredRow, w, h, gridCols, gridRows)
            ) {
                Triple(preferredPage, preferredCol, preferredRow)
            } else {
                HomeOrderLogic.findFirstFreeSlot(current, w, h, gridCols, gridRows, pageCount, preferredPage)
            }
            val nextPages = maxOf(pageCount, page + 1).coerceAtMost(8)
            val id = "${kind.name.lowercase()}_${key}_${System.nanoTime()}"
            val next = current + GridPlacement(id, kind, key, page, col, row, w, h)
            prefs[Keys.CUSTOM] = true
            prefs[Keys.PAGE_COUNT] = nextPages
            writePlacements(prefs, next)
        }
    }

    suspend fun mergeGridAppsIntoFolder(
        sourceId: String,
        targetId: String,
        defaultFolderName: String,
    ) {
        context.homeDataStore.edit { prefs ->
            val currentPlacements = HomeOrderLogic.decodePlacements(prefs[Keys.PLACEMENTS])
            val src = currentPlacements.firstOrNull { it.id == sourceId } ?: return@edit
            val dst = currentPlacements.firstOrNull { it.id == targetId } ?: return@edit
            if (src.kind != PlacementKind.APP) return@edit
            var folders = HomeOrderLogic.decodeFolders(prefs[Keys.FOLDERS])
            val nextPlacements: List<GridPlacement>
            when (dst.kind) {
                PlacementKind.APP -> {
                    val (updatedFolders, folder) = HomeOrderLogic.createFolderWithPackages(
                        folders,
                        defaultFolderName,
                        listOf(dst.key, src.key),
                    )
                    folders = updatedFolders
                    nextPlacements = currentPlacements.mapNotNull {
                        when (it.id) {
                            src.id -> null
                            dst.id -> GridPlacement(
                                id = "fld_${folder.id}",
                                kind = PlacementKind.FOLDER,
                                key = folder.id,
                                page = dst.page,
                                col = dst.col,
                                row = dst.row,
                            )
                            else -> it
                        }
                    }
                }
                PlacementKind.FOLDER -> {
                    folders = HomeOrderLogic.addToFolder(folders, dst.key, src.key)
                    nextPlacements = currentPlacements.filterNot { it.id == src.id }
                }
                else -> return@edit
            }
            prefs[Keys.CUSTOM] = true
            writeFolders(prefs, folders)
            writePlacements(prefs, nextPlacements)
        }
    }

    suspend fun addAppToFolderPlacement(
        pkg: String,
        folderPlacementId: String,
    ) {
        context.homeDataStore.edit { prefs ->
            val currentPlacements = HomeOrderLogic.decodePlacements(prefs[Keys.PLACEMENTS])
            val dst = currentPlacements.firstOrNull { it.id == folderPlacementId } ?: return@edit
            if (dst.kind != PlacementKind.FOLDER) return@edit
            val folders = HomeOrderLogic.addToFolder(HomeOrderLogic.decodeFolders(prefs[Keys.FOLDERS]), dst.key, pkg)
            writeFolders(prefs, folders)
        }
    }

    suspend fun createFolderFromDockApps(
        sourcePkg: String,
        targetSlotKey: String,
        currentDock: List<String>,
        defaultFolderName: String,
    ) {
        context.homeDataStore.edit { prefs ->
            val dock = HomeOrderLogic.decode(prefs[Keys.DOCK]).ifEmpty { currentDock }.toMutableList()
            var folders = HomeOrderLogic.decodeFolders(prefs[Keys.FOLDERS])
            if (DockSlotCodec.isFolder(targetSlotKey)) {
                val fid = DockSlotCodec.folderId(targetSlotKey)
                folders = HomeOrderLogic.addToFolder(folders, fid, sourcePkg)
                dock.removeAll { it == sourcePkg }
            } else {
                val (updated, folder) = HomeOrderLogic.createFolderWithPackages(
                    folders,
                    defaultFolderName,
                    listOf(targetSlotKey, sourcePkg),
                )
                folders = updated
                val idx = dock.indexOf(targetSlotKey)
                if (idx >= 0) {
                    dock[idx] = DockSlotCodec.folderSlot(folder.id)
                    dock.removeAll { it == sourcePkg }
                }
            }
            writeFolders(prefs, folders)
            prefs[Keys.DOCK] = HomeOrderLogic.encode(dock)
        }
    }

    suspend fun setDock(dock: List<String>) {
        context.homeDataStore.edit { prefs ->
            prefs[Keys.DOCK] = HomeOrderLogic.encode(dock)
        }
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
            val nextPlacements = HomeOrderLogic.decodePlacements(prefs[Keys.PLACEMENTS])
                .filterNot { it.kind == PlacementKind.APP && it.key == pkg }
            writePlacements(prefs, nextPlacements)
        }
    }

    suspend fun addToHome(pkg: String, currentKeys: List<String>, gridCols: Int = 4, gridRows: Int = 5) {
        context.homeDataStore.edit { prefs ->
            val custom = prefs[Keys.CUSTOM] ?: false
            val base = if (custom) HomeOrderLogic.decode(prefs[Keys.ORDER]) else currentKeys
            prefs[Keys.CUSTOM] = true
            prefs[Keys.ORDER] = HomeOrderLogic.encode(HomeOrderLogic.addTo(base, pkg))

            val currentPlacements = HomeOrderLogic.decodePlacements(prefs[Keys.PLACEMENTS])
            if (currentPlacements.none { it.kind == PlacementKind.APP && it.key == pkg }) {
                val pageCount = (prefs[Keys.PAGE_COUNT] ?: 2).coerceIn(1, 8)
                val (page, col, row) = HomeOrderLogic.findFirstFreeSlot(currentPlacements, 1, 1, gridCols, gridRows, pageCount)
                val nextPages = maxOf(pageCount, page + 1).coerceAtMost(8)
                prefs[Keys.PAGE_COUNT] = nextPages
                writePlacements(prefs, currentPlacements + GridPlacement("app_$pkg", PlacementKind.APP, pkg, page, col, row))
            }
        }
    }

    suspend fun pinToDock(pkg: String, currentDock: List<String>, maxSlots: Int) {
        context.homeDataStore.edit { prefs ->
            val existing = HomeOrderLogic.decode(prefs[Keys.DOCK]).ifEmpty { currentDock }
            prefs[Keys.DOCK] = HomeOrderLogic.encode(HomeOrderLogic.pinToDock(existing, pkg, maxSlots))
        }
    }

    suspend fun unpinFromDock(key: String, currentDock: List<String>) {
        context.homeDataStore.edit { prefs ->
            val existing = HomeOrderLogic.decode(prefs[Keys.DOCK]).ifEmpty { currentDock }
            prefs[Keys.DOCK] = HomeOrderLogic.encode(HomeOrderLogic.unpinFromDock(existing, key))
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
            if (pin.isNullOrBlank()) prefs.remove(Keys.HIDDEN_PIN_HASH)
            else prefs[Keys.HIDDEN_PIN_HASH] = HomeOrderLogic.hashPin(pin)
        }
    }

    suspend fun toggleStackWidget(kindName: String) {
        context.homeDataStore.edit { prefs ->
            val current = HomeOrderLogic.decode(prefs[Keys.WIDGET_STACK])
                .ifEmpty { HomeLayout.DEFAULT_WIDGET_STACK }
            prefs[Keys.WIDGET_STACK] = HomeOrderLogic.encode(HomeOrderLogic.toggleStackWidget(current, kindName))
        }
    }

    suspend fun setWidgetBgOverride(widgetIdOrKind: String, override: WidgetBgOverride) {
        context.homeDataStore.edit { prefs ->
            val map = HomeOrderLogic.decodeOverrides(prefs[Keys.WIDGET_BG_OVERRIDES]).toMutableMap()
            if (override == WidgetBgOverride.INHERIT) map.remove(widgetIdOrKind) else map[widgetIdOrKind] = override
            if (map.isEmpty()) prefs.remove(Keys.WIDGET_BG_OVERRIDES)
            else prefs[Keys.WIDGET_BG_OVERRIDES] = HomeOrderLogic.encodeOverrides(map)
        }
    }

    suspend fun cycleWidgetBgOverride(kindName: String) {
        context.homeDataStore.edit { prefs ->
            val map = HomeOrderLogic.decodeOverrides(prefs[Keys.WIDGET_BG_OVERRIDES]).toMutableMap()
            val next = HomeOrderLogic.cycleBgOverride(map[kindName])
            if (next == WidgetBgOverride.INHERIT) map.remove(kindName) else map[kindName] = next
            if (map.isEmpty()) prefs.remove(Keys.WIDGET_BG_OVERRIDES)
            else prefs[Keys.WIDGET_BG_OVERRIDES] = HomeOrderLogic.encodeOverrides(map)
        }
    }

    suspend fun setWidgetSkinOverride(widgetId: String, skin: WidgetSkin?) {
        context.homeDataStore.edit { prefs ->
            val map = HomeOrderLogic.decodeSkinOverrides(prefs[Keys.WIDGET_SKIN_OVERRIDES]).toMutableMap()
            if (skin == null) map.remove(widgetId) else map[widgetId] = skin
            if (map.isEmpty()) prefs.remove(Keys.WIDGET_SKIN_OVERRIDES)
            else prefs[Keys.WIDGET_SKIN_OVERRIDES] = HomeOrderLogic.encodeSkinOverrides(map)
        }
    }

    suspend fun addHostWidgetId(widgetId: Int, gridCols: Int = 4, gridRows: Int = 5) {
        context.homeDataStore.edit { prefs ->
            val currentIds = HomeOrderLogic.decodeIntList(prefs[Keys.HOST_WIDGET_IDS])
            if (widgetId !in currentIds) {
                prefs[Keys.HOST_WIDGET_IDS] = HomeOrderLogic.encodeIntList(currentIds + widgetId)
            }
            val currentPlacements = HomeOrderLogic.decodePlacements(prefs[Keys.PLACEMENTS])
            if (currentPlacements.none { it.kind == PlacementKind.HOST_WIDGET && it.key == widgetId.toString() }) {
                val pageCount = (prefs[Keys.PAGE_COUNT] ?: 2).coerceIn(1, 8)
                val w = minOf(gridCols, 4)
                val (page, col, row) = HomeOrderLogic.findFirstFreeSlot(currentPlacements, w, 1, gridCols, gridRows, pageCount)
                prefs[Keys.CUSTOM] = true
                prefs[Keys.PAGE_COUNT] = maxOf(pageCount, page + 1).coerceAtMost(8)
                writePlacements(
                    prefs,
                    currentPlacements + GridPlacement("host_$widgetId", PlacementKind.HOST_WIDGET, widgetId.toString(), page, col, row, w, 1),
                )
            }
        }
    }

    suspend fun removeHostWidgetId(widgetId: Int) {
        context.homeDataStore.edit { prefs ->
            val next = HomeOrderLogic.decodeIntList(prefs[Keys.HOST_WIDGET_IDS]).filterNot { it == widgetId }
            if (next.isEmpty()) prefs.remove(Keys.HOST_WIDGET_IDS)
            else prefs[Keys.HOST_WIDGET_IDS] = HomeOrderLogic.encodeIntList(next)
            val nextPlacements = HomeOrderLogic.decodePlacements(prefs[Keys.PLACEMENTS])
                .filterNot { it.kind == PlacementKind.HOST_WIDGET && it.key == widgetId.toString() }
            writePlacements(prefs, nextPlacements)
        }
    }

    suspend fun createFolder(name: String, pkg: String, addToGrid: Boolean = true, gridCols: Int = 4, gridRows: Int = 5) {
        context.homeDataStore.edit { prefs ->
            val current = HomeOrderLogic.decodeFolders(prefs[Keys.FOLDERS])
            val (updated, folder) = HomeOrderLogic.createFolderWithPackages(current, name, listOf(pkg))
            writeFolders(prefs, updated)
            if (addToGrid) {
                val placements = HomeOrderLogic.decodePlacements(prefs[Keys.PLACEMENTS])
                val pageCount = (prefs[Keys.PAGE_COUNT] ?: 2).coerceIn(1, 8)
                val (page, col, row) = HomeOrderLogic.findFirstFreeSlot(placements, 1, 1, gridCols, gridRows, pageCount)
                prefs[Keys.CUSTOM] = true
                prefs[Keys.PAGE_COUNT] = maxOf(pageCount, page + 1).coerceAtMost(8)
                writePlacements(
                    prefs,
                    placements + GridPlacement("fld_${folder.id}", PlacementKind.FOLDER, folder.id, page, col, row),
                )
            }
        }
    }

    suspend fun addToFolder(folderId: String, pkg: String) {
        context.homeDataStore.edit { prefs ->
            val current = HomeOrderLogic.decodeFolders(prefs[Keys.FOLDERS])
            writeFolders(prefs, HomeOrderLogic.addToFolder(current, folderId, pkg))
        }
    }

    suspend fun removeFromFolder(folderId: String, pkg: String) {
        context.homeDataStore.edit { prefs ->
            val next = HomeOrderLogic.removeFromFolder(HomeOrderLogic.decodeFolders(prefs[Keys.FOLDERS]), folderId, pkg)
            writeFolders(prefs, next)
            if (next.none { it.id == folderId }) {
                val placements = HomeOrderLogic.decodePlacements(prefs[Keys.PLACEMENTS])
                    .filterNot { it.kind == PlacementKind.FOLDER && it.key == folderId }
                writePlacements(prefs, placements)
                val dock = HomeOrderLogic.decode(prefs[Keys.DOCK])
                    .filterNot { it == DockSlotCodec.folderSlot(folderId) }
                prefs[Keys.DOCK] = HomeOrderLogic.encode(dock)
            }
        }
    }

    suspend fun renameFolder(folderId: String, newName: String) {
        context.homeDataStore.edit { prefs ->
            val next = HomeOrderLogic.renameFolder(HomeOrderLogic.decodeFolders(prefs[Keys.FOLDERS]), folderId, newName)
            writeFolders(prefs, next)
        }
    }

    suspend fun reorderFolderApps(folderId: String, fromIndex: Int, toIndex: Int) {
        context.homeDataStore.edit { prefs ->
            val next = HomeOrderLogic.reorderFolderApps(HomeOrderLogic.decodeFolders(prefs[Keys.FOLDERS]), folderId, fromIndex, toIndex)
            writeFolders(prefs, next)
        }
    }

    suspend fun setCustomLabel(pkg: String, label: String?) {
        context.homeDataStore.edit { prefs ->
            val map = HomeOrderLogic.decodeStringMap(prefs[Keys.CUSTOM_LABELS]).toMutableMap()
            val clean = label?.trim()
            if (clean.isNullOrEmpty()) map.remove(pkg) else map[pkg] = clean
            if (map.isEmpty()) prefs.remove(Keys.CUSTOM_LABELS) else prefs[Keys.CUSTOM_LABELS] = HomeOrderLogic.encodeStringMap(map)
        }
    }

    suspend fun setCustomIcon(pkg: String, iconSpec: String?) {
        context.homeDataStore.edit { prefs ->
            val map = HomeOrderLogic.decodeStringMap(prefs[Keys.CUSTOM_ICONS]).toMutableMap()
            if (iconSpec.isNullOrBlank()) map.remove(pkg) else map[pkg] = iconSpec
            if (map.isEmpty()) prefs.remove(Keys.CUSTOM_ICONS) else prefs[Keys.CUSTOM_ICONS] = HomeOrderLogic.encodeStringMap(map)
        }
    }

    suspend fun recordAppLaunch(pkg: String) {
        context.homeDataStore.edit { prefs ->
            val map = HomeOrderLogic.decodeIntMap(prefs[Keys.LAUNCH_COUNTS]).toMutableMap()
            map[pkg] = (map[pkg] ?: 0) + 1
            prefs[Keys.LAUNCH_COUNTS] = HomeOrderLogic.encodeIntMap(map)
        }
    }

    suspend fun setQuickNote(note: String) {
        context.homeDataStore.edit { prefs ->
            if (note.isEmpty()) prefs.remove(Keys.QUICK_NOTE) else prefs[Keys.QUICK_NOTE] = note.take(400)
        }
    }

    suspend fun setPhotoWidgetUri(placementId: String, uri: String?) {
        context.homeDataStore.edit { prefs ->
            val map = HomeOrderLogic.decodeStringMap(prefs[Keys.PHOTO_WIDGET_URIS]).toMutableMap()
            if (uri.isNullOrBlank()) map.remove(placementId) else map[placementId] = uri
            if (map.isEmpty()) prefs.remove(Keys.PHOTO_WIDGET_URIS)
            else prefs[Keys.PHOTO_WIDGET_URIS] = HomeOrderLogic.encodeStringMap(map)
        }
    }

    suspend fun saveWebShortcuts(items: List<WebShortcut>) {
        context.homeDataStore.edit { prefs ->
            // Store empty string (not remove) so deleting all defaults stays empty across restarts.
            prefs[Keys.WEB_SHORTCUTS] = HomeOrderLogic.encodeWebShortcuts(items)
        }
    }

    suspend fun pushRecentSearch(query: String) {
        context.homeDataStore.edit { prefs ->
            val next = HomeOrderLogic.pushRecentSearch(
                HomeOrderLogic.decodeRecentSearches(prefs[Keys.RECENT_SEARCHES]),
                query,
            )
            if (next.isEmpty()) prefs.remove(Keys.RECENT_SEARCHES)
            else prefs[Keys.RECENT_SEARCHES] = HomeOrderLogic.encodeRecentSearches(next)
        }
    }

    suspend fun clearRecentSearches() {
        context.homeDataStore.edit { prefs ->
            prefs.remove(Keys.RECENT_SEARCHES)
        }
    }

    suspend fun setCategoryOverride(pkg: String, category: AppCategory?) {
        context.homeDataStore.edit { prefs ->
            val map = HomeOrderLogic.decodeCategoryOverrides(prefs[Keys.CATEGORY_OVERRIDES]).toMutableMap()
            if (category == null || category == AppCategory.ALL) map.remove(pkg) else map[pkg] = category
            if (map.isEmpty()) prefs.remove(Keys.CATEGORY_OVERRIDES)
            else prefs[Keys.CATEGORY_OVERRIDES] = HomeOrderLogic.encodeCategoryOverrides(map)
        }
    }

    suspend fun unhideAll() {
        context.homeDataStore.edit { prefs ->
            prefs.remove(Keys.HIDDEN)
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
            writeFolders(prefs, layout.folders)
            val stack = layout.widgetStack.ifEmpty { HomeLayout.DEFAULT_WIDGET_STACK }
            prefs[Keys.WIDGET_STACK] = HomeOrderLogic.encode(stack)
            if (layout.widgetBgOverrides.isEmpty()) prefs.remove(Keys.WIDGET_BG_OVERRIDES)
            else prefs[Keys.WIDGET_BG_OVERRIDES] = HomeOrderLogic.encodeOverrides(layout.widgetBgOverrides)
            if (layout.widgetSkinOverrides.isEmpty()) prefs.remove(Keys.WIDGET_SKIN_OVERRIDES)
            else prefs[Keys.WIDGET_SKIN_OVERRIDES] = HomeOrderLogic.encodeSkinOverrides(layout.widgetSkinOverrides)
            writePlacements(prefs, layout.placements)
            prefs[Keys.PAGE_COUNT] = layout.pageCount.coerceIn(1, 8)
            if (layout.customLabels.isEmpty()) prefs.remove(Keys.CUSTOM_LABELS)
            else prefs[Keys.CUSTOM_LABELS] = HomeOrderLogic.encodeStringMap(layout.customLabels)
            if (layout.customIcons.isEmpty()) prefs.remove(Keys.CUSTOM_ICONS)
            else prefs[Keys.CUSTOM_ICONS] = HomeOrderLogic.encodeStringMap(layout.customIcons)
            if (layout.launchCounts.isEmpty()) prefs.remove(Keys.LAUNCH_COUNTS)
            else prefs[Keys.LAUNCH_COUNTS] = HomeOrderLogic.encodeIntMap(layout.launchCounts)
            if (layout.quickNote.isEmpty()) prefs.remove(Keys.QUICK_NOTE) else prefs[Keys.QUICK_NOTE] = layout.quickNote
            prefs[Keys.WEB_SHORTCUTS] = HomeOrderLogic.encodeWebShortcuts(layout.webShortcuts)
            if (layout.recentSearches.isEmpty()) prefs.remove(Keys.RECENT_SEARCHES)
            else prefs[Keys.RECENT_SEARCHES] = HomeOrderLogic.encodeRecentSearches(layout.recentSearches)
            if (layout.categoryOverrides.isEmpty()) prefs.remove(Keys.CATEGORY_OVERRIDES)
            else prefs[Keys.CATEGORY_OVERRIDES] = HomeOrderLogic.encodeCategoryOverrides(layout.categoryOverrides)
        }
    }

    suspend fun resetToCurated(seedPackages: List<String>, gridCols: Int, gridRows: Int) {
        context.homeDataStore.edit { prefs ->
            val curated = HomeOrderLogic.seedCuratedHome(seedPackages, gridCols, gridRows)
            prefs[Keys.CUSTOM] = true
            prefs.remove(Keys.ORDER)
            prefs.remove(Keys.DOCK)
            prefs.remove(Keys.FOLDERS)
            prefs[Keys.PAGE_COUNT] = 2
            writePlacements(prefs, curated)
        }
    }

    suspend fun resetToAuto() {
        context.homeDataStore.edit { prefs ->
            prefs[Keys.CUSTOM] = false
            prefs.remove(Keys.ORDER)
            prefs.remove(Keys.DOCK)
            prefs.remove(Keys.PLACEMENTS)
            prefs.remove(Keys.FOLDERS)
            prefs[Keys.PAGE_COUNT] = 2
        }
    }

    private fun writePlacements(prefs: MutablePreferences, list: List<GridPlacement>) {
        if (list.isEmpty()) prefs.remove(Keys.PLACEMENTS)
        else prefs[Keys.PLACEMENTS] = HomeOrderLogic.encodePlacements(list)
    }

    private fun writeFolders(prefs: MutablePreferences, list: List<HomeFolder>) {
        if (list.isEmpty()) prefs.remove(Keys.FOLDERS)
        else prefs[Keys.FOLDERS] = HomeOrderLogic.encodeFolders(list)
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
        val WIDGET_SKIN_OVERRIDES = stringPreferencesKey("widget_skin_overrides")
        val HOST_WIDGET_IDS = stringPreferencesKey("host_widget_ids")
        val PLACEMENTS = stringPreferencesKey("placements")
        val PAGE_COUNT = intPreferencesKey("page_count")
        val CUSTOM_LABELS = stringPreferencesKey("custom_labels")
        val CUSTOM_ICONS = stringPreferencesKey("custom_icons")
        val LAUNCH_COUNTS = stringPreferencesKey("launch_counts")
        val QUICK_NOTE = stringPreferencesKey("quick_note")
        val PHOTO_WIDGET_URIS = stringPreferencesKey("photo_widget_uris")
        val WEB_SHORTCUTS = stringPreferencesKey("web_shortcuts")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val CATEGORY_OVERRIDES = stringPreferencesKey("category_overrides")
    }
}

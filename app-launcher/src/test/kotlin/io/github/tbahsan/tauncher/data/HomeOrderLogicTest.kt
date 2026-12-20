package io.github.tbahsan.tauncher.data

import io.github.tbahsan.tauncher.theming.DrawerSort
import io.github.tbahsan.tauncher.theming.WidgetBgOverride
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Golden tests for home ordering, dock pinning, hidden apps, drawer sorting,
 * and privacy PIN hashing (PROJECT.md §12 G6).
 */
class HomeOrderLogicTest {

    private data class FakeApp(val pkg: String, val label: String = pkg, val installedAt: Long = 0L)

    @Test
    fun autoLayoutRendersAllAppsInInputOrder() {
        val apps = listOf(FakeApp("a"), FakeApp("b"), FakeApp("c"))
        assertEquals(apps, HomeOrderLogic.resolve(apps, HomeLayout.AUTO) { it.pkg })
    }

    @Test
    fun customLayoutFollowsStoredOrder() {
        val apps = listOf(FakeApp("a"), FakeApp("b"), FakeApp("c"))
        val layout = HomeLayout(custom = true, order = listOf("c", "a", "b"))
        assertEquals(
            listOf("c", "a", "b"),
            HomeOrderLogic.resolve(apps, layout) { it.pkg }.map { it.pkg },
        )
    }

    @Test
    fun customLayoutSkipsStaleKeysAndHiddenApps() {
        val apps = listOf(FakeApp("a"), FakeApp("b"), FakeApp("c"))
        val layout = HomeLayout(custom = true, order = listOf("c", "gone", "b", "a"), hidden = setOf("b"))
        assertEquals(
            listOf("c", "a"),
            HomeOrderLogic.resolve(apps, layout) { it.pkg }.map { it.pkg },
        )
    }

    @Test
    fun customLayoutNeverAddsUnlistedApps() {
        val apps = listOf(FakeApp("a"), FakeApp("b"), FakeApp("c"))
        val layout = HomeLayout(custom = true, order = listOf("b"))
        assertEquals(
            listOf("b"),
            HomeOrderLogic.resolve(apps, layout) { it.pkg }.map { it.pkg },
        )
    }

    @Test
    fun dockAutoSeedsAndRespectsPinnedOrderAndLimit() {
        val apps = listOf(FakeApp("a"), FakeApp("b"), FakeApp("c"), FakeApp("d"), FakeApp("e"))
        val autoDock = HomeOrderLogic.resolveDock(apps, HomeLayout.AUTO, dockSize = 4) { it.pkg }
        assertEquals(listOf("a", "b", "c", "d"), autoDock.map { it.pkg })

        val pinned = HomeOrderLogic.pinToDock(listOf("e", "c", "a"), "b", maxSlots = 3)
        assertEquals(listOf("c", "a", "b"), pinned)

        val unpinned = HomeOrderLogic.unpinFromDock(pinned, "a")
        assertEquals(listOf("c", "b"), unpinned)
    }

    @Test
    fun moveKeyShiftsForwardAndBackward() {
        val order = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), HomeOrderLogic.moveKey(order, "a", 1))
        assertEquals(listOf("b", "c", "a"), HomeOrderLogic.moveKey(order, "a", 2))
    }

    @Test
    fun moveKeyNoopsForSameIndexOrUnknownKey() {
        val order = listOf("a", "b")
        assertEquals(order, HomeOrderLogic.moveKey(order, "a", 0))
        assertEquals(order, HomeOrderLogic.moveKey(order, "zz", 1))
    }

    @Test
    fun moveKeyClampsOutOfRange() {
        assertEquals(
            listOf("b", "c", "a"),
            HomeOrderLogic.moveKey(listOf("a", "b", "c"), "a", 99),
        )
    }

    @Test
    fun removeFromDropsKey() {
        assertEquals(listOf("b"), HomeOrderLogic.removeFrom(listOf("a", "b"), "a"))
    }

    @Test
    fun addToAppendsAndIsIdempotent() {
        assertEquals(listOf("b", "a", "c"), HomeOrderLogic.addTo(listOf("b", "a"), "c"))
        assertEquals(listOf("a"), HomeOrderLogic.addTo(listOf("a"), "a"))
    }

    @Test
    fun drawerSortingSupportsAlphabeticalAndRecentInstall() {
        val apps = listOf(
            FakeApp("p1", "Zebra", installedAt = 300L),
            FakeApp("p2", "Alpha", installedAt = 100L),
            FakeApp("p3", "Mango", installedAt = 200L),
        )
        assertEquals(
            listOf("Alpha", "Mango", "Zebra"),
            HomeOrderLogic.sortDrawer(apps, DrawerSort.ALPHABETICAL, { it.label }, { it.installedAt }).map { it.label },
        )
        assertEquals(
            listOf("Zebra", "Mango", "Alpha"),
            HomeOrderLogic.sortDrawer(apps, DrawerSort.RECENT_INSTALL, { it.label }, { it.installedAt }).map { it.label },
        )
    }

    @Test
    fun pinHashingAndVerificationWorkDeterministically() {
        val hash = HomeOrderLogic.hashPin("1234")
        assertTrue(HomeOrderLogic.verifyPin("1234", hash))
        assertFalse(HomeOrderLogic.verifyPin("4321", hash))
        assertFalse(HomeOrderLogic.verifyPin("1234", null))
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val order = listOf("com.a/.A", "com.b/.B")
        assertEquals(order, HomeOrderLogic.decode(HomeOrderLogic.encode(order)))
    }

    @Test
    fun decodeHandlesNullAndBlanks() {
        assertEquals(emptyList<String>(), HomeOrderLogic.decode(null))
        assertEquals(emptyList<String>(), HomeOrderLogic.decode(""))
        assertEquals(listOf("a"), HomeOrderLogic.decode("a\n\n"))
    }

    @Test
    fun seedFlipsToCustomWithTransformedOrder() {
        val seeded = HomeOrderLogic.seed(listOf("a", "b")) { HomeOrderLogic.removeFrom(it, "a") }
        assertEquals(HomeLayout(custom = true, order = listOf("b")), seeded)
    }

    @Test
    fun widgetStackToggleAndBgOverrideCycle() {
        val single = HomeOrderLogic.toggleStackWidget(listOf("BATTERY"), "BATTERY")
        assertEquals(listOf("BATTERY"), single)
        val added = HomeOrderLogic.toggleStackWidget(listOf("BATTERY"), "MOON_SUN")
        assertEquals(listOf("BATTERY", "MOON_SUN"), added)
        assertEquals(WidgetBgOverride.TRANSPARENT, HomeOrderLogic.cycleBgOverride(null))
        assertEquals(WidgetBgOverride.SOFT_SCRIM, HomeOrderLogic.cycleBgOverride(WidgetBgOverride.TRANSPARENT))
        assertEquals(WidgetBgOverride.SOLID_CARD, HomeOrderLogic.cycleBgOverride(WidgetBgOverride.SOFT_SCRIM))
        assertEquals(WidgetBgOverride.INHERIT, HomeOrderLogic.cycleBgOverride(WidgetBgOverride.SOLID_CARD))
        val encoded = HomeOrderLogic.encodeOverrides(mapOf("BATTERY" to WidgetBgOverride.SOLID_CARD))
        assertEquals(mapOf("BATTERY" to WidgetBgOverride.SOLID_CARD), HomeOrderLogic.decodeOverrides(encoded))
    }

    @Test
    fun foldersCrudAndEncodingRoundTrip() {
        val f1 = HomeOrderLogic.createFolder(emptyList(), "Social", "com.whatsapp")
        assertEquals(1, f1.size)
        val id1 = f1.first().id
        assertEquals(listOf("com.whatsapp"), f1.first().packages)

        val f2 = HomeOrderLogic.addToFolder(f1, id1, "org.telegram")
        assertEquals(listOf("com.whatsapp", "org.telegram"), f2.first().packages)

        // Adding same package again is idempotent.
        val f2Dup = HomeOrderLogic.addToFolder(f2, id1, "org.telegram")
        assertEquals(f2, f2Dup)

        val f3 = HomeOrderLogic.renameFolder(f2, id1, "Messaging")
        assertEquals("Messaging", f3.first().name)

        val encoded = HomeOrderLogic.encodeFolders(f3)
        assertEquals(f3, HomeOrderLogic.decodeFolders(encoded))

        val f4 = HomeOrderLogic.removeFromFolder(f3, id1, "com.whatsapp")
        assertEquals(listOf("org.telegram"), f4.first().packages)

        // Removing the last package drops the empty folder.
        val f5 = HomeOrderLogic.removeFromFolder(f4, id1, "org.telegram")
        assertTrue(f5.isEmpty())
    }

    @Test
    fun sparseGridPlacementMoveResizeAndCuratedSeedWork() {
        val curated = HomeOrderLogic.seedCuratedHome(listOf("a", "b", "c", "d", "e"), gridCols = 4, gridRows = 5)
        // 1 Home clock (4x1) + 1 calendar widget (4x1) + 4 apps on bottom row
        assertEquals(6, curated.size)
        val firstApp = curated.first { it.kind == PlacementKind.APP }
        assertEquals(4, firstApp.row)

        // Move app 'a' to empty slot (3, 2)
        val moved = HomeOrderLogic.movePlacement(curated, firstApp.id, 0, 3, 2, gridCols = 4, gridRows = 5)
        val movedA = moved.first { it.id == firstApp.id }
        assertEquals(3, movedA.col)
        assertEquals(2, movedA.row)

        // Resize calendar widget from 4x1 (row 1) to 2x2 (row 1..2)
        val resized = HomeOrderLogic.resizePlacement(moved, "w_cal_0", 2, 2, gridCols = 4, gridRows = 5)
        val cal = resized.first { it.id == "w_cal_0" }
        assertEquals(2, cal.spanCols)
        assertEquals(2, cal.spanRows)

        // Resize from left edge (col 0..2 -> col 1..2, spanCols 1)
        val edgeResized = HomeOrderLogic.resizePlacementFromEdge(resized, "w_cal_0", 1, 1, 1, 2, gridCols = 4, gridRows = 5)
        val calEdge = edgeResized.first { it.id == "w_cal_0" }
        assertEquals(1, calEdge.col)
        assertEquals(1, calEdge.spanCols)

        // Dragging a 4x1 widget onto a row occupied by 1x1 apps relocates those apps cleanly
        val pushed = HomeOrderLogic.movePlacement(curated, "w_cal_0", 0, 0, 4, gridCols = 4, gridRows = 5)
        val pushedCal = pushed.first { it.id == "w_cal_0" }
        assertEquals(4, pushedCal.row)
        assertTrue(pushed.filter { it.kind == PlacementKind.APP }.all { it.row != 4 })
    }

    @Test
    fun quickMathEvaluatorHandlesValidAndInvalidInputs() {
        assertEquals("360", HomeOrderLogic.evaluateQuickMath("24 * 15"))
        assertEquals("25.5", HomeOrderLogic.evaluateQuickMath("(100 + 2) / 4"))
        assertEquals("6.21 mi", HomeOrderLogic.evaluateQuickMath("10 km to mi"))
        assertEquals("86 f", HomeOrderLogic.evaluateQuickMath("30 c to f"))
        assertEquals("2048 mb", HomeOrderLogic.evaluateQuickMath("2 gb to mb"))
        assertEquals(null, HomeOrderLogic.evaluateQuickMath("whatsapp"))
        assertEquals(null, HomeOrderLogic.evaluateQuickMath("10 / 0"))
    }

    @Test
    fun webShortcutsRoundTripAndDistinguishNullFromEmpty() {
        assertEquals(WebShortcut.DEFAULTS, HomeOrderLogic.decodeWebShortcuts(null))
        assertTrue(HomeOrderLogic.decodeWebShortcuts("").isEmpty())
        val items = listOf(
            WebShortcut("w1", "F-Droid", "f-droid.org", 10L),
            WebShortcut("w2", "Docs", "https://example.com", 20L),
        )
        val encoded = HomeOrderLogic.encodeWebShortcuts(items)
        assertEquals(items, HomeOrderLogic.decodeWebShortcuts(encoded))
    }

    @Test
    fun recentSearchesDedupeTrimAndCapAtEight() {
        var list = emptyList<String>()
        for (i in 1..10) {
            list = HomeOrderLogic.pushRecentSearch(list, "  q$i ")
        }
        assertEquals(8, list.size)
        assertEquals("q10", list.first())
        assertEquals("q3", list.last())

        val deduped = HomeOrderLogic.pushRecentSearch(list, "Q5")
        assertEquals(8, deduped.size)
        assertEquals("Q5", deduped.first())
        assertEquals(deduped, HomeOrderLogic.decodeRecentSearches(HomeOrderLogic.encodeRecentSearches(deduped)))
    }

    @Test
    fun categoryOverridesRoundTripAndDropInvalidOrAll() {
        val map = mapOf(
            "com.chat" to AppCategory.COMMUNICATION,
            "com.game" to AppCategory.GAMES,
            "com.ignored" to AppCategory.ALL,
        )
        val encoded = HomeOrderLogic.encodeCategoryOverrides(map)
        val decoded = HomeOrderLogic.decodeCategoryOverrides(encoded)
        assertEquals(
            mapOf("com.chat" to AppCategory.COMMUNICATION, "com.game" to AppCategory.GAMES),
            decoded,
        )
        assertEquals(
            mapOf("com.ok" to AppCategory.MEDIA),
            HomeOrderLogic.decodeCategoryOverrides("com.ok\tMEDIA\ncom.bad\tUNKNOWN\ncom.all\tALL"),
        )
    }
}

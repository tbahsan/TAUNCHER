package io.github.tbahsan.tauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** JVM golden tests for Phase 3 [SearchLogic] ranking and fuzzy matching. */
class SearchLogicTest {

    @Test
    fun normalizesCaseAndWhitespace() {
        assertEquals("firefox", SearchLogic.normalize("  FireFox \t"))
        assertEquals("", SearchLogic.normalize("   "))
    }

    @Test
    fun ranksExactAboveWordPrefixAboveContainsAbovePackageAboveFuzzy() {
        val exact = SearchLogic.score("Maps", "com.google.android.apps.maps", "maps")
        val wordPrefix = SearchLogic.score("Google Maps", "com.google.android.apps.maps", "maps")
        val contains = SearchLogic.score("Bitmaps Editor", "org.example.editor", "maps")
        val pkgOnly = SearchLogic.score("Navigator", "org.osm.maps", "maps")
        val fuzzy = SearchLogic.score("My App Store", "org.example.store", "maps")
        val miss = SearchLogic.score("Calculator", "com.android.calculator2", "maps")

        assertTrue(exact > wordPrefix)
        assertTrue(wordPrefix > contains)
        assertTrue(contains > pkgOnly)
        assertTrue(pkgOnly > fuzzy)
        assertTrue(fuzzy > 0f)
        assertEquals(0f, miss, 0.0001f)
    }

    @Test
    fun emptyQueryScoresZeroAndMatchesFalse() {
        assertEquals(0f, SearchLogic.score("Camera", "com.android.camera", ""), 0.0001f)
        assertFalse(SearchLogic.matches("Camera", "   "))
    }

    @Test
    fun fuzzySubsequenceMatchesInOrder() {
        assertTrue(SearchLogic.matches("Telegram", "tlg"))
        assertFalse(SearchLogic.matches("Telegram", "glt"))
    }
}

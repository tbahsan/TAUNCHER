package io.github.tbahsan.tauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** JVM golden tests for Phase 3 [WebShortcut] URL normalization & list helpers. */
class WebShortcutTest {

    @Test
    fun normalizesUrlsToHttps() {
        assertEquals("https://github.com", WebShortcut.normalizedOpenUrl("github.com"))
        assertEquals("https://github.com", WebShortcut.normalizedOpenUrl("http://github.com"))
        assertEquals("https://example.org/docs", WebShortcut.normalizedOpenUrl("  https://example.org/docs  "))
        assertEquals("", WebShortcut.normalizedOpenUrl("   "))
        assertEquals("", WebShortcut.normalizedOpenUrl("https://"))
    }

    @Test
    fun validatesPlausibleUrls() {
        assertTrue(WebShortcut.isPlausibleUrl("github.com"))
        assertTrue(WebShortcut.isPlausibleUrl("https://f-droid.org/packages/"))
        assertFalse(WebShortcut.isPlausibleUrl(""))
        assertFalse(WebShortcut.isPlausibleUrl("localhost"))
        assertFalse(WebShortcut.isPlausibleUrl("not a url.com"))
    }

    @Test
    fun stableIdSlugification() {
        assertEquals("web_my_docs_42", WebShortcut.newId("  My Docs! ", now = 42L))
        assertEquals("web_site_9", WebShortcut.newId("!!!", now = 9L))
    }

    @Test
    fun addUpdateRemoveAndSearchHelpers() {
        val a = WebShortcut("web_a", "GitHub", "github.com", 1L)
        val b = WebShortcut("web_b", "My Git Mirror", "git.example.org", 2L)
        val c = WebShortcut("web_c", "Git", "git-scm.com", 3L)

        var list = WebShortcuts.add(emptyList(), a)
        list = WebShortcuts.add(list, b)
        list = WebShortcuts.add(list, c)
        assertEquals(3, list.size)

        // Exact "Git" ranks first, then starts-with "GitHub", then contains "My Git Mirror".
        val ranked = WebShortcuts.search("git", list)
        assertEquals(listOf("web_c", "web_a", "web_b"), ranked.map { it.id })

        list = WebShortcuts.rename(list, "web_b", "Codeberg", "codeberg.org")
        assertEquals("Codeberg", list.first { it.id == "web_b" }.name)

        list = WebShortcuts.remove(list, "web_a")
        assertEquals(listOf("web_b", "web_c"), list.map { it.id })
    }
}

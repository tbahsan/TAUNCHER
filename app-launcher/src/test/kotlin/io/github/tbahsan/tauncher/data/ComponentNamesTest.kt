package io.github.tbahsan.tauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Golden tests for icon-pack component-name matching (PROJECT.md §12 G6):
 * pure string logic, no Android classes, runs on the JVM in CI. The real
 * appfilter.xml parsing and drawable loading are verified on-device.
 */
class ComponentNamesTest {

    @Test
    fun relativeClassIsQualified() {
        assertEquals("com.x.MainActivity", ComponentNames.fullyQualified("com.x", ".MainActivity"))
    }

    @Test
    fun absoluteClassPassesThrough() {
        assertEquals("com.x.Y", ComponentNames.fullyQualified("com.x", "com.x.Y"))
    }

    @Test
    fun keyCombinesPackageAndClass() {
        assertEquals("com.x/com.x.Y", ComponentNames.key("com.x", ".Y"))
    }

    @Test
    fun parseAbsoluteComponent() {
        assertEquals(
            "com.whatsapp/com.whatsapp.Main",
            ComponentNames.parseComponentInfo("ComponentInfo{com.whatsapp/com.whatsapp.Main}"),
        )
    }

    @Test
    fun parseRelativeComponent() {
        assertEquals(
            "org.mozilla.firefox/org.mozilla.firefox.App",
            ComponentNames.parseComponentInfo("ComponentInfo{org.mozilla.firefox/.App}"),
        )
    }

    @Test
    fun emptyClassBecomesWildcard() {
        assertEquals("com.x/*", ComponentNames.parseComponentInfo("ComponentInfo{com.x/}"))
        assertEquals("com.x/*", ComponentNames.wildcardKey("com.x"))
    }

    @Test
    fun garbageReturnsNull() {
        assertNull(ComponentNames.parseComponentInfo("not a component"))      // no braces
        assertNull(ComponentNames.parseComponentInfo("ComponentInfo{nopackage}")) // no slash
        assertNull(ComponentNames.parseComponentInfo("ComponentInfo{/cls}"))    // empty package
        assertNull(ComponentNames.parseComponentInfo("ComponentInfo{pkg/cls"))   // unclosed
    }
}

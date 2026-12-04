package io.github.tbahsan.tauncher.data

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import org.xmlpull.v1.XmlPullParser
import java.util.concurrent.ConcurrentHashMap

/** An installed icon pack, as discovered through a standard theme action. */
data class InstalledIconPack(val label: String, val packageName: String)

/**
 * Icon-pack resolution for the launcher (increment #2, 2026-12-04).
 *
 * Discovery: packs announce themselves with the de-facto standard actions
 * `org.adw.launcher.THEMES` (ADW lineage — our own pack uses it) and
 * `com.novalauncher.THEME` (Nova). Both are declared in the launcher's
 * <queries>, so Android 11+ package visibility lets us see them.
 *
 * Resolution: a pack may ship res/xml/appfilter.xml mapping
 * `ComponentInfo{pkg/class}` → one of ITS drawables. We parse that map
 * (cached per pack), look the app's component up (exact key first, then the
 * package-level wildcard our generator emits), and load the drawable from
 * the pack's own Resources (cached per component).
 *
 * Original artwork is the permanent fallback: every failure path here
 * returns null and the caller keeps the app's own icon. A pack can never
 * blank, restyle wrongly, or crash the launcher — and an uninstall mid-
 * session degrades to Original on the next resolution.
 */
class IconPackRepository(private val context: Context) {

    companion object {
        /** De-facto standard "I am an icon pack" actions (extend carefully). */
        val PACK_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
        )
    }

    /** component key → drawable name, parsed from the pack's appfilter.xml. */
    private val filterCache = ConcurrentHashMap<String, Map<String, String>>()

    /** "pack#component" → drawable. Successes only; misses stay cheap. */
    private val drawableCache = ConcurrentHashMap<String, Drawable>()

    /** Clear cached pack filters and drawables (e.g. after pack update/uninstall). */
    fun clearCache() {
        filterCache.clear()
        drawableCache.clear()
    }

    /** Every installed pack (label = the pack's own app label), sorted. */
    fun installedPacks(): List<InstalledIconPack> {
        val pm = context.packageManager
        val found = LinkedHashMap<String, String>()
        for (action in PACK_ACTIONS) {
            runCatching {
                pm.queryIntentActivities(Intent(action), 0).forEach { ri ->
                    val pkg = ri.activityInfo.packageName
                    if (pkg != context.packageName) {
                        found.putIfAbsent(pkg, ri.loadLabel(pm).toString())
                    }
                }
            }
        }
        return found.entries
            .sortedBy { it.value.lowercase() }
            .map { (pkg, label) -> InstalledIconPack(label = label, packageName = pkg) }
    }

    /** The pack's icon for [app], or null → caller keeps the original. */
    fun resolve(app: AppInfo, packPackage: String?): Drawable? {
        if (packPackage == null) return null
        val cacheKey = "$packPackage#${app.packageName}/${app.activityName}"
        drawableCache[cacheKey]?.let { return it }

        val filter = appFilterFor(packPackage)
        val drawableName = filter[ComponentNames.key(app.packageName, app.activityName)]
            ?: filter[ComponentNames.wildcardKey(app.packageName)]
            ?: return null

        val drawable = runCatching {
            val pm = context.packageManager
            val resources = pm.getResourcesForApplication(pm.getApplicationInfo(packPackage, 0))
            val resId = resources.getIdentifier(drawableName, "drawable", packPackage)
            if (resId == 0) null else resources.getDrawable(resId, null)
        }.getOrNull() ?: return null

        drawableCache[cacheKey] = drawable
        return drawable
    }

    /** Substitute pack icons where mappings exist; leave everything else alone. */
    fun applyTo(apps: List<AppInfo>, packPackage: String?): List<AppInfo> {
        if (packPackage == null) return apps
        return apps.map { app -> resolve(app, packPackage)?.let { app.copy(icon = it) } ?: app }
    }

    /** Parse (once per pack) the pack's appfilter.xml into a key→drawable map. */
    private fun appFilterFor(packPackage: String): Map<String, String> =
        filterCache.getOrPut(packPackage) {
            runCatching {
                val pm = context.packageManager
                val resources = pm.getResourcesForApplication(pm.getApplicationInfo(packPackage, 0))
                val xmlId = resources.getIdentifier("appfilter", "xml", packPackage)
                if (xmlId == 0) return@runCatching emptyMap()

                val parser = resources.getXml(xmlId)
                val map = mutableMapOf<String, String>()
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name == "item") {
                        val component = parser.getAttributeValue(null, "component")
                        val drawable = parser.getAttributeValue(null, "drawable")
                        if (component != null && drawable != null) {
                            ComponentNames.parseComponentInfo(component)?.let { map[it] = drawable }
                        }
                    }
                    event = parser.next()
                }
                map
            }.getOrDefault(emptyMap())
        }
}

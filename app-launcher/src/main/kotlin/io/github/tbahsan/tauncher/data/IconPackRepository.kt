package io.github.tbahsan.tauncher.data

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import io.github.tbahsan.tauncher.theming.BuiltInIconStyle
import org.xmlpull.v1.XmlPullParser
import java.util.concurrent.ConcurrentHashMap

/** An installed external icon pack, discovered through ADW/Nova actions. */
data class InstalledIconPack(val label: String, val packageName: String)

/** One drawable entry exposed by an external pack for per-app manual icon picking. */
data class PackDrawableOption(val packPackage: String, val drawableName: String, val drawable: Drawable)

/**
 * Unified icon resolution for Tauncher (v0.4.0):
 * 1. Per-app custom override (`customIcons[pkg]`, either `"packPkg:drawableName"` or `"builtin:STYLE"`).
 * 2. External ADW/Nova pack (`packPackage != null`) via `res/xml/appfilter.xml`.
 * 3. Built-in universal Tauncher icon style (`BuiltInIconRenderer`), theming 100% of apps cleanly.
 * 4. Permanent fallback to the app's original artwork.
 */
class IconPackRepository(private val context: Context) {

    companion object {
        val PACK_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
        )
    }

    private val filterCache = ConcurrentHashMap<String, Map<String, String>>()
    private val drawableCache = ConcurrentHashMap<String, Drawable>()

    fun clearCache() {
        filterCache.clear()
        drawableCache.clear()
        BuiltInIconRenderer.clearCache()
    }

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

    /** Load sample distinct drawables from an installed pack for the per-app icon picker. */
    fun listPackDrawables(packPackage: String, limit: Int = 48): List<PackDrawableOption> {
        val filter = appFilterFor(packPackage)
        val distinctNames = filter.values.distinct().take(limit)
        val pm = context.packageManager
        val resources = runCatching {
            pm.getResourcesForApplication(pm.getApplicationInfo(packPackage, 0))
        }.getOrNull() ?: return emptyList()

        return distinctNames.mapNotNull { name ->
            val resId = resources.getIdentifier(name, "drawable", packPackage)
            if (resId == 0) null
            else runCatching { resources.getDrawable(resId, null) }.getOrNull()?.let { d ->
                PackDrawableOption(packPackage, name, d)
            }
        }
    }

    fun resolveFromPack(app: AppInfo, packPackage: String?): Drawable? {
        if (packPackage == null) return null
        val cacheKey = "$packPackage#${app.packageName}/${app.activityName}"
        drawableCache[cacheKey]?.let { return it }

        val filter = appFilterFor(packPackage)
        val drawableName = filter[ComponentNames.key(app.packageName, app.activityName)]
            ?: filter[ComponentNames.wildcardKey(app.packageName)]
            ?: return null

        val drawable = loadPackDrawable(packPackage, drawableName) ?: return null
        drawableCache[cacheKey] = drawable
        return drawable
    }

    private fun loadPackDrawable(packPackage: String, drawableName: String): Drawable? = runCatching {
        val pm = context.packageManager
        val resources = pm.getResourcesForApplication(pm.getApplicationInfo(packPackage, 0))
        val resId = resources.getIdentifier(drawableName, "drawable", packPackage)
        if (resId == 0) null else resources.getDrawable(resId, null)
    }.getOrNull()

    fun applyAll(
        apps: List<AppInfo>,
        packPackage: String?,
        iconStyle: BuiltInIconStyle,
        darkTheme: Boolean,
        customLabels: Map<String, String>,
        customIcons: Map<String, String>,
    ): List<AppInfo> {
        return apps.map { app ->
            val updatedLabel = customLabels[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
            val customSpec = customIcons[app.packageName]
            val resolvedIcon: Drawable = when {
                customSpec != null && customSpec.startsWith("builtin:") -> {
                    val styleName = customSpec.removePrefix("builtin:")
                    val style = BuiltInIconStyle.entries.firstOrNull { it.name == styleName } ?: iconStyle
                    BuiltInIconRenderer.render(context, app.packageName, app.icon, style, darkTheme)
                }
                customSpec != null && ':' in customSpec -> {
                    val idx = customSpec.indexOf(':')
                    val pPkg = customSpec.substring(0, idx)
                    val dName = customSpec.substring(idx + 1)
                    loadPackDrawable(pPkg, dName) ?: app.icon
                }
                packPackage != null -> resolveFromPack(app, packPackage) ?: app.icon
                iconStyle != BuiltInIconStyle.ORIGINAL -> {
                    BuiltInIconRenderer.render(context, app.packageName, app.icon, iconStyle, darkTheme)
                }
                else -> app.icon
            }
            app.copy(label = updatedLabel, icon = resolvedIcon)
        }
    }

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

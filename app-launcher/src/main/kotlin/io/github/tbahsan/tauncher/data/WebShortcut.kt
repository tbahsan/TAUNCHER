package io.github.tbahsan.tauncher.data

/**
 * A user-defined web shortcut (Phase 3): name + URL persisted in
 * [HomeLayout.webShortcuts] so it rides along with the existing
 * `taunch/1` backup instead of a second, invisible store.
 *
 * Pure Kotlin — URL handling here is string-only; the UI layer turns
 * [openUrl] into an ACTION_VIEW intent.
 */
data class WebShortcut(
    val id: String,
    val name: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis(),
) {
    /** Canonical URL to open (always carries an http(s) scheme). */
    val openUrl: String get() = normalizedOpenUrl(url)

    companion object {
        /** Seed shortcuts shown on first run (user can delete / edit them). */
        val DEFAULTS: List<WebShortcut> = listOf(
            WebShortcut(id = "web_github", name = "GitHub", url = "github.com"),
            WebShortcut(id = "web_google", name = "Google", url = "google.com"),
            WebShortcut(id = "web_wikipedia", name = "Wikipedia", url = "wikipedia.org"),
        )

        /**
         * Trim, strip a single leading scheme/host separators, and guarantee
         * an `https://` prefix. Returns "" for blank input.
         */
        fun normalizedOpenUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            val noScheme = trimmed
                .removePrefix("https://")
                .removePrefix("http://")
                .trimStart('/')
            if (noScheme.isEmpty()) return ""
            return "https://$noScheme"
        }

        /** True when [normalizedOpenUrl] yields a plausible host (contains a dot, no spaces). */
        fun isPlausibleUrl(raw: String): Boolean {
            val open = normalizedOpenUrl(raw)
            if (open.isEmpty() || open.contains(' ') || open.contains('\n')) return false
            val host = open.removePrefix("https://").substringBefore('/').substringBefore('?')
            return host.contains('.') && host.none { it.isWhitespace() }
        }

        /** Stable id from a name + timestamp (no randomness → testable). */
        fun newId(name: String, now: Long = System.currentTimeMillis()): String {
            val slug = name.trim().lowercase().replace(WHITESPACE, "_").replace(NON_SLUG, "")
            val base = if (slug.isEmpty()) "site" else slug.take(24)
            return "web_${base}_$now"
        }

        private val WHITESPACE = Regex("\\s+")
        private val NON_SLUG = Regex("[^a-z0-9_]")
    }
}

/** Pure list operations for web shortcuts (add / remove / rename), JVM-testable. */
object WebShortcuts {
    fun add(list: List<WebShortcut>, shortcut: WebShortcut): List<WebShortcut> =
        if (list.any { it.id == shortcut.id }) list.map { if (it.id == shortcut.id) shortcut else it }
        else list + shortcut

    fun remove(list: List<WebShortcut>, id: String): List<WebShortcut> =
        list.filterNot { it.id == id }

    fun rename(list: List<WebShortcut>, id: String, name: String, url: String): List<WebShortcut> =
        list.map { if (it.id == id) it.copy(name = name.trim(), url = url.trim()) else it }

    /** Ranked name/URL contains search, input order preserved for ties. */
    fun search(query: String, list: List<WebShortcut>): List<WebShortcut> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return list
        return list
            .filter {
                it.name.lowercase().contains(q) || it.url.lowercase().contains(q)
            }
            .sortedByDescending {
                when {
                    it.name.lowercase() == q -> 2
                    it.name.lowercase().startsWith(q) -> 1
                    else -> 0
                }
            }
    }
}

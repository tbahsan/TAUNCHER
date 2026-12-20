package io.github.tbahsan.tauncher.data

/**
 * Pure-Kotlin instant local search over installed apps (Phase 3).
 *
 * No UI / Android dependencies so the ranking can be golden-tested on the JVM.
 * Ranking: exact label > word-prefix > label-prefix > label-contains >
 * package-contains > subsequence (fuzzy) match. Launch counts act as an
 * alphabetical tie-breaker boost so frequently used apps surface first among
 * equal-quality matches.
 */
object SearchLogic {

    data class ScoredApp(
        val app: AppInfo,
        val score: Float,
    )

    private const val MAX_QUERY_LENGTH = 64

    fun normalize(raw: String): String = raw.trim().lowercase()

    /**
     * Score one app against an already-normalized, non-blank query.
     * Returns 0f when there is no match.
     */
    fun score(label: String, packageName: String, query: String): Float {
        if (query.isEmpty()) return 0f
        val name = normalize(label)
        val pkg = packageName.lowercase()
        return when {
            name == query -> 1.00f
            name.split(WHITESPACE).any { it.startsWith(query) } -> 0.90f
            name.startsWith(query) -> 0.85f
            name.contains(query) -> 0.70f
            pkg.contains(query) -> 0.55f
            isSubsequence(query, name) -> 0.40f
            else -> 0f
        }
    }

    private val WHITESPACE = Regex("\\s+")

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        if (needle.isEmpty()) return false
        var i = 0
        for (ch in haystack) {
            if (i < needle.length && ch == needle[i]) i++
            if (i == needle.length) return true
        }
        return i == needle.length
    }

    /**
     * Ranked instant search. Blank query returns the input unchanged so the
     * drawer keeps its configured A–Z / Recent / Most-used order.
     */
    fun search(
        query: String,
        apps: List<AppInfo>,
        launchCounts: Map<String, Int> = emptyMap(),
    ): List<AppInfo> {
        val q = normalize(query)
        if (q.isEmpty() || q.length > MAX_QUERY_LENGTH) return apps
        return apps
            .map { app -> ScoredApp(app, score(app.label, app.packageName, q)) }
            .filter { it.score > 0f }
            .sortedWith(
                compareByDescending<ScoredApp> { it.score }
                    .thenByDescending { launchCounts[it.app.packageName] ?: 0 }
                    .thenBy { it.app.label.lowercase() },
            )
            .map { it.app }
    }

    /**
     * Split a ranked result list into the real `AppInfo`s plus the subset the
     * user actually typed as a subsequence, so UI highlight code stays simple.
     */
    fun matches(label: String, query: String): Boolean =
        score(label, "", normalize(query)) > 0f
}

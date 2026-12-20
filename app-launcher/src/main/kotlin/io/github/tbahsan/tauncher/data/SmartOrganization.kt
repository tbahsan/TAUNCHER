package io.github.tbahsan.tauncher.data

/**
 * Smart organization helpers (Phase 3) built on the real [AppCategory] +
 * launch-count state that already powers the drawer. Pure Kotlin / JVM
 * testable — no Android types beyond the existing [AppInfo] model.
 */
object SmartOrganization {

    /** One category bucket with its display order (ALL first, UTILITIES last). */
    data class CategoryGroup(
        val category: AppCategory,
        val apps: List<AppInfo>,
    )

    /** Fixed friendly order for category chips / groups. */
    private val CATEGORY_ORDER = listOf(
        AppCategory.ALL,
        AppCategory.COMMUNICATION,
        AppCategory.MEDIA,
        AppCategory.PRODUCTIVITY,
        AppCategory.GAMES,
        AppCategory.UTILITIES,
    )

    /** Group apps by system category in friendly order, skipping empty buckets. */
    fun groupByCategory(apps: List<AppInfo>): List<CategoryGroup> =
        CATEGORY_ORDER
            .filter { it != AppCategory.ALL }
            .mapNotNull { cat ->
                val inCat = apps.filter { it.category == cat }
                if (inCat.isEmpty()) null else CategoryGroup(cat, inCat)
            }

    /**
     * Most-used apps first (launch counts), then most recently installed.
     * Used for the drawer "Suggested & recent" row.
     */
    fun mostUsed(
        apps: List<AppInfo>,
        launchCounts: Map<String, Int>,
        limit: Int = 5,
    ): List<AppInfo> =
        apps.sortedWith(
            compareByDescending<AppInfo> { launchCounts[it.packageName] ?: 0 }
                .thenByDescending { it.firstInstallTime }
                .thenBy { it.label.lowercase() },
        ).take(limit.coerceAtLeast(0))

    /** Filter to a single category (ALL / null category = everything). */
    fun filterByCategory(apps: List<AppInfo>, category: AppCategory?): List<AppInfo> {
        if (category == null || category == AppCategory.ALL) return apps
        return apps.filter { it.category == category }
    }

    /** Group by first letter of the label (A–Z index rail buckets). */
    fun groupByLetter(apps: List<AppInfo>): Map<Char, List<AppInfo>> =
        apps.groupBy { app ->
            val ch = app.label.firstOrNull()?.uppercaseChar() ?: '#'
            if (ch in 'A'..'Z') ch else '#'
        }.toSortedMap()

    /** Categories actually present in [apps], in friendly order (for chips). */
    fun presentCategories(apps: List<AppInfo>): List<AppCategory> {
        val present = apps.map { it.category }.toSet()
        return CATEGORY_ORDER.filter { it in present }
    }
}

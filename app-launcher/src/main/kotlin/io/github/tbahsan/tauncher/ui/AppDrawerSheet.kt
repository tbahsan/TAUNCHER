package io.github.tbahsan.tauncher.ui

import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.view.ViewConfiguration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.AppCategory
import io.github.tbahsan.tauncher.data.AppInfo
import io.github.tbahsan.tauncher.data.AppShortcutItem
import io.github.tbahsan.tauncher.data.HomeFolder
import io.github.tbahsan.tauncher.data.HomeOrderLogic
import io.github.tbahsan.tauncher.data.InstalledIconPack
import io.github.tbahsan.tauncher.data.PackDrawableOption
import io.github.tbahsan.tauncher.data.SearchLogic
import io.github.tbahsan.tauncher.data.SmartOrganization
import io.github.tbahsan.tauncher.data.WebShortcut
import io.github.tbahsan.tauncher.data.WebShortcuts
import io.github.tbahsan.tauncher.service.NotificationPreview
import io.github.tbahsan.tauncher.theming.DesignTokens
import io.github.tbahsan.tauncher.theming.DrawerMotionEffect
import io.github.tbahsan.tauncher.theming.DrawerSort
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.SearchPlacement
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Interactive Frosted App Drawer Overlay (v0.4.0):
 * - Smooth finger-tracking transition (`openFraction` 0f..1f)
 * - Smart Suggested/Recent row + App Category filter chips
 * - Configurable Search bar (Top / Bottom / Hidden) with inline quick-math & Enter-to-launch
 * - Tactile A–Z touch-and-drag scrubber rail with floating letter bubble + haptics
 * - Long-press to drag directly onto the Home grid OR anchored AppContextPopover
 */
@Composable
fun AppDrawerOverlay(
    openFraction: Float,
    apps: List<AppInfo>,
    recentApps: List<AppInfo>,
    hiddenApps: List<AppInfo>,
    folders: List<HomeFolder>,
    installedPacks: List<InstalledIconPack>,
    customLabels: Map<String, String>,
    customIcons: Map<String, String>,
    launchCounts: Map<String, Int> = emptyMap(),
    recentSearches: List<String> = emptyList(),
    webShortcuts: List<WebShortcut> = emptyList(),
    categoryOverrides: Map<String, AppCategory> = emptyMap(),
    notificationCounts: StateFlow<Map<String, Int>>,
    notificationPreviews: StateFlow<Map<String, NotificationPreview>>,
    hasHiddenPin: Boolean,
    homeKeys: Set<String>,
    dockKeys: Set<String>,
    settings: LauncherSettings,
    focusSearchImmediately: Boolean = false,
    onDismiss: () -> Unit,
    onAppClick: (String) -> Unit,
    onDragOutToHome: (AppInfo, Offset) -> Unit,
    onChangeSort: (DrawerSort) -> Unit,
    onAddToHome: (AppInfo) -> Unit,
    onRemoveFromHome: (AppInfo) -> Unit,
    onPinDock: (AppInfo) -> Unit,
    onUnpinDock: (AppInfo) -> Unit,
    onHideApp: (AppInfo) -> Unit,
    onUnhideApp: (AppInfo) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onCreateFolder: (String, String) -> Unit,
    onAddToFolder: (String, String) -> Unit,
    onSaveAppEdits: (String, String?, String?) -> Unit,
    onSetCategoryOverride: (String, AppCategory?) -> Unit = { _, _ -> },
    onPushRecentSearch: (String) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    onOpenWebShortcut: (WebShortcut) -> Unit = {},
    loadPackDrawables: (String) -> List<PackDrawableOption>,
    onAppInfo: (AppInfo) -> Unit,
    onUninstall: (AppInfo) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenControlCenter: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val liveCounts by notificationCounts.collectAsStateWithLifecycle()
    val livePreviews by notificationPreviews.collectAsStateWithLifecycle()
    val searchFocusRequester = remember { FocusRequester() }

    var popoverApp by remember { mutableStateOf<Pair<AppInfo, Offset?>?>(null) }
    var editingApp by remember { mutableStateOf<AppInfo?>(null) }
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }
    var showingHidden by remember { mutableStateOf(false) }
    var showPinPrompt by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    LaunchedEffect(settings.drawerAutoFocusSearch, focusSearchImmediately) {
        if ((settings.drawerAutoFocusSearch || focusSearchImmediately) &&
            settings.drawerSearchPlacement != SearchPlacement.NONE
        ) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(gridState.isScrollInProgress) {
        if (gridState.isScrollInProgress) focusManager.clearFocus()
    }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val effectiveColumns = if (screenWidthDp >= 600) maxOf(settings.drawerGridColumns, 6) else settings.drawerGridColumns
    val iconDp = settings.iconSize.drawerDp.dp
    val touchSlopPx = remember(context, density) {
        maxOf(ViewConfiguration.get(context).scaledTouchSlop.toFloat(), with(density) { 12.dp.toPx() })
    }

    val sourceList = if (showingHidden) hiddenApps else apps
    val presentCats = remember(sourceList) { SmartOrganization.presentCategories(sourceList) }
    val categoryFiltered = remember(sourceList, selectedCategory, showingHidden, query) {
        if (showingHidden || selectedCategory == AppCategory.ALL || query.isNotBlank()) {
            sourceList
        } else {
            SmartOrganization.filterByCategory(sourceList, selectedCategory)
        }
    }
    val filtered = remember(categoryFiltered, query, launchCounts) {
        SearchLogic.search(query, categoryFiltered, launchCounts)
    }
    val showCategoryGroups = settings.drawerCategoryGroups && !showingHidden && query.isBlank() && selectedCategory == AppCategory.ALL
    val groupedByCategory = remember(filtered, showCategoryGroups) {
        if (showCategoryGroups) SmartOrganization.groupByCategory(filtered) else emptyList()
    }
    val matchedShortcuts = remember(query, webShortcuts) {
        if (query.isBlank()) emptyList() else WebShortcuts.search(query, webShortcuts).take(3)
    }
    val mathAnswer = remember(query) { HomeOrderLogic.evaluateQuickMath(query) }

    val settingsLabel = stringResource(R.string.action_open_settings)
    val studioLabel = stringResource(R.string.cc_live_studio)
    val ccLabel = stringResource(R.string.action_open_cc)
    val wifiLabel = stringResource(R.string.action_open_wifi)
    val btLabel = stringResource(R.string.action_open_bluetooth)
    val dispLabel = stringResource(R.string.action_open_display)

    val matchedActions = remember(query, settingsLabel, studioLabel, ccLabel, wifiLabel, btLabel, dispLabel) {
        if (query.isBlank()) {
            emptyList()
        } else {
            val allActions = listOf(
                studioLabel to { onDismiss(); onOpenCustomize() },
                settingsLabel to { onDismiss(); onOpenSettings() },
                ccLabel to { onDismiss(); onOpenControlCenter() },
                wifiLabel to {
                    onDismiss()
                    runCatching { context.startActivity(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                },
                btLabel to {
                    onDismiss()
                    runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                },
                dispLabel to {
                    onDismiss()
                    runCatching { context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                },
            )
            allActions.filter { (label, _) -> label.contains(query, ignoreCase = true) }
        }
    }

    val indexBuckets = remember(filtered, settings.showDrawerIndexRail, showingHidden, settings.drawerSort, query) {
        if (!settings.showDrawerIndexRail || showingHidden || settings.drawerSort != DrawerSort.ALPHABETICAL || query.isNotBlank()) {
            emptyList()
        } else {
            val seen = LinkedHashMap<Char, Int>()
            filtered.forEachIndexed { idx, app ->
                val ch = app.label.firstOrNull()?.uppercaseChar() ?: '#'
                val key = if (ch in 'A'..'Z') ch else '#'
                seen.putIfAbsent(key, idx)
            }
            seen.entries.toList()
        }
    }

    var scrubbedLetter by remember { mutableStateOf<Char?>(null) }
    var scrubOffsetY by remember { mutableFloatStateOf(0f) }

    val surfaceAlpha = if (settings.frostedGlass) DesignTokens.FrostedSurfaceAlpha else 0.96f
    val clampedFrac = openFraction.coerceIn(0f, 1f)
    val motionAlpha = when (settings.drawerEffect) {
        DrawerMotionEffect.NONE -> 1f
        DrawerMotionEffect.FADE, DrawerMotionEffect.SLIDE -> clampedFrac
    }
    val motionTranslateY = when (settings.drawerEffect) {
        DrawerMotionEffect.SLIDE -> (1f - clampedFrac) * screenHeightPx * 0.45f
        DrawerMotionEffect.FADE, DrawerMotionEffect.NONE -> 0f
    }

    val searchBox: @Composable () -> Unit = {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(searchFocusRequester),
            label = { Text(stringResource(R.string.search_apps)) },
            leadingIcon = { TauncherIcon(TauncherGlyph.SEARCH, tint = cs.onSurfaceVariant, size = 16.dp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = cs.surfaceContainerHigh.copy(alpha = DesignTokens.StudioSurfaceAlpha),
                unfocusedContainerColor = cs.surfaceContainerHigh.copy(alpha = DesignTokens.StudioSurfaceAlpha),
                focusedBorderColor = cs.primary,
                unfocusedBorderColor = cs.outlineVariant,
                cursorColor = cs.primary,
            ),
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    val q = query.trim()
                    if (q.isNotEmpty()) onPushRecentSearch(q)
                    focusManager.clearFocus()
                    filtered.firstOrNull()?.let { onAppClick(it.packageName) }
                        ?: matchedShortcuts.firstOrNull()?.let {
                            onDismiss()
                            onOpenWebShortcut(it)
                        }
                        ?: matchedActions.firstOrNull()?.second?.invoke()
                },
            ),
            trailingIcon = {
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { query = "" }
                            .padding(8.dp),
                    ) {
                        TauncherIcon(TauncherGlyph.CLOSE, tint = cs.onSurfaceVariant, size = 16.dp)
                    }
                }
            },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = motionAlpha
                translationY = motionTranslateY
            }
            .background(cs.surface.copy(alpha = surfaceAlpha))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            // Drag handle + close bar (swipe down on handle closes drawer)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var dy = 0f
                        detectVerticalDragGestures(
                            onDragStart = { dy = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                dy += dragAmount
                                if (dy > with(density) { 56.dp.toPx() }) onDismiss()
                            },
                        )
                    }
                    .clickable {
                        focusManager.clearFocus()
                        onDismiss()
                    }
                    .padding(top = 10.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(cs.onSurfaceVariant),
                )
            }

            if (settings.drawerSearchPlacement == SearchPlacement.TOP) {
                searchBox()
                Spacer(Modifier.height(8.dp))
            }

            // Recent searches chips (Phase 3.2)
            if (settings.drawerSearchPlacement != SearchPlacement.NONE && !showingHidden && query.isBlank() && recentSearches.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                ) {
                    items(recentSearches, key = { "rs_$it" }) { term ->
                        TauncherOptionPill(
                            label = term,
                            selected = false,
                            onClick = { query = term },
                        )
                    }
                    item {
                        TextButton(onClick = onClearRecentSearches) {
                            Text(stringResource(R.string.recent_searches_clear), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Inline Quick-Math result chip
            if (mathAnswer != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(query.trim(), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        Text(
                            text = "= $mathAnswer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface,
                        )
                    }
                }
            }

            // Smart Suggested / Recent row
            if (settings.drawerSmartFeatures && !showingHidden && query.isBlank() && recentApps.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.drawer_suggested_heading),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurface,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                ) {
                    items(recentApps, key = { "rec_${it.packageName}" }) { app ->
                        Column(
                            modifier = Modifier
                                .width(56.dp)
                                .clickable { onAppClick(app.packageName) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AppIconWithBadge(
                                app = app,
                                size = iconDp,
                                shape = settings.iconShape,
                                badgeCount = if (settings.notificationBadgesEnabled) liveCounts[app.packageName] ?: 0 else 0,
                                badgeStyle = settings.badgeStyle,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Sort + Category + Hidden chips row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            ) {
                items(DrawerSort.entries) { sort ->
                    TauncherOptionPill(
    label = sort.label,
    selected = !showingHidden && settings.drawerSort == sort,
    onClick = {
                            showingHidden = false
                            onChangeSort(sort)
                        },
)
                }
                if (settings.drawerSmartFeatures && !showingHidden && query.isBlank()) {
                    items(presentCats.filter { it != AppCategory.ALL }) { cat ->
                        TauncherOptionPill(
                            label = stringResource(cat.labelRes()),
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = if (selectedCategory == cat) AppCategory.ALL else cat
                            },
                        )
                    }
                }
                if (hiddenApps.isNotEmpty() || showingHidden) {
                    item {
                        TauncherOptionPill(
                            label = stringResource(R.string.drawer_hidden_count, hiddenApps.size),
                            selected = showingHidden,
                            onClick = {
                                if (showingHidden) {
                                    showingHidden = false
                                } else if (hasHiddenPin) {
                                    pinInput = ""
                                    pinError = false
                                    showPinPrompt = true
                                } else {
                                    showingHidden = true
                                }
                            },
                        )
                    }
                }
            }

            if (matchedActions.isNotEmpty() || matchedShortcuts.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(matchedShortcuts, key = { "ws_${it.id}" }) { sc ->
                        TauncherOptionPill(
                            label = sc.name,
                            selected = false,
                            onClick = {
                                val q = query.trim()
                                if (q.isNotEmpty()) onPushRecentSearch(q)
                                focusManager.clearFocus()
                                onDismiss()
                                onOpenWebShortcut(sc)
                            },
                        )
                    }
                    items(matchedActions.take(3), key = { "act_${it.first}" }) { (label, action) ->
                        TauncherOptionPill(
                            label = label,
                            selected = false,
                            onClick = {
                                val q = query.trim()
                                if (q.isNotEmpty()) onPushRecentSearch(q)
                                focusManager.clearFocus()
                                action()
                            },
                        )
                    }
                }
            }

            // Grid + tactile A-Z scrub rail
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Row(modifier = Modifier.fillMaxSize()) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(effectiveColumns),
                        state = gridState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val renderAppCell: @Composable (AppInfo) -> Unit = { app ->
                            var cellWindow by remember { mutableStateOf<Offset?>(null) }
                            var lastLongPressAt by remember { mutableStateOf(0L) }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        val p = coords.positionInWindow()
                                        cellWindow = Offset(p.x + coords.size.width / 2f, p.y)
                                    }
                                    .pointerInput(app.packageName, showingHidden) {
                                        var startPtr = Offset.Zero
                                        var ptr = Offset.Zero
                                        var draggedOut = false
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { localOffset ->
                                                lastLongPressAt = SystemClock.elapsedRealtime()
                                                if (settings.hapticsEnabled) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                                startPtr = (cellWindow ?: Offset.Zero) + localOffset
                                                ptr = startPtr
                                                draggedOut = false
                                            },
                                            onDrag = { _, amount ->
                                                ptr += amount
                                                if (!draggedOut && !showingHidden && (ptr - startPtr).getDistance() > touchSlopPx) {
                                                    draggedOut = true
                                                    onDragOutToHome(app, ptr)
                                                }
                                            },
                                            onDragEnd = {
                                                if (!draggedOut) {
                                                    popoverApp = app to cellWindow
                                                }
                                            },
                                        )
                                    }
                                    .clickable {
                                        if (SystemClock.elapsedRealtime() - lastLongPressAt > 400L) {
                                            val q = query.trim()
                                            if (q.isNotEmpty()) onPushRecentSearch(q)
                                            focusManager.clearFocus()
                                            onAppClick(app.packageName)
                                        }
                                    }
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                val badge = if (settings.notificationBadgesEnabled) liveCounts[app.packageName] ?: 0 else 0
                                AppIconWithBadge(
                                    app = app,
                                    size = iconDp,
                                    shape = settings.iconShape,
                                    badgeCount = badge,
                                    badgeStyle = settings.badgeStyle,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        if (showCategoryGroups && groupedByCategory.isNotEmpty()) {
                            groupedByCategory.forEach { group ->
                                item(
                                    key = "cat_hdr_${group.category.name}",
                                    span = { GridItemSpan(maxLineSpan) },
                                ) {
                                    Text(
                                        text = stringResource(group.category.labelRes()),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp),
                                    )
                                }
                                items(group.apps, key = { "grp_${group.category.name}_${it.packageName}" }) { app ->
                                    renderAppCell(app)
                                }
                            }
                        } else {
                            items(filtered, key = { it.packageName }) { app ->
                                renderAppCell(app)
                            }
                        }
                    }

                    // Tactile A-Z touch & drag scrubber rail
                    if (indexBuckets.isNotEmpty()) {
                        var railHeightPx by remember { mutableFloatStateOf(1f) }
                        fun jumpToY(y: Float) {
                            val frac = (y / railHeightPx).coerceIn(0f, 0.999f)
                            val idx = (frac * indexBuckets.size).toInt().coerceIn(0, indexBuckets.lastIndex)
                            val entry = indexBuckets[idx]
                            if (scrubbedLetter != entry.key) {
                                scrubbedLetter = entry.key
                                if (settings.hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                scope.launch { gridState.scrollToItem(entry.value) }
                            }
                            scrubOffsetY = y
                        }

                        Column(
                            modifier = Modifier
                                .width(26.dp)
                                .fillMaxHeight()
                                .padding(vertical = 8.dp)
                                .onSizeChanged { railHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                                .pointerInput(indexBuckets) {
                                    detectTapGestures { offset ->
                                        jumpToY(offset.y)
                                        scrubbedLetter = null
                                    }
                                }
                                .pointerInput(indexBuckets) {
                                    detectVerticalDragGestures(
                                        onDragStart = { offset -> jumpToY(offset.y) },
                                        onVerticalDrag = { change, _ ->
                                            change.consume()
                                            jumpToY(change.position.y)
                                        },
                                        onDragEnd = { scrubbedLetter = null },
                                        onDragCancel = { scrubbedLetter = null },
                                    )
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            for (entry in indexBuckets) {
                                Text(
                                    text = entry.key.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = if (scrubbedLetter == entry.key) FontWeight.Bold else FontWeight.Normal,
                                    color = cs.onSurface,
                                )
                            }
                        }
                    }
                }

                // Floating letter preview bubble while scrubbing A-Z rail
                scrubbedLetter?.let { ch ->
                    Surface(
                        shape = CircleShape,
                        color = cs.onSurface,
                        contentColor = cs.surface,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset {
                                IntOffset(-with(density) { 44.dp.roundToPx() }, (scrubOffsetY - with(density) { 20.dp.toPx() }).roundToInt().coerceAtLeast(0))
                            }
                            .size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = ch.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            if (settings.drawerSearchPlacement == SearchPlacement.BOTTOM) {
                Spacer(Modifier.height(6.dp))
                searchBox()
                Spacer(Modifier.height(8.dp))
            }
        }

        // Anchored context popover
        popoverApp?.let { (app, anchor) ->
            val onHome = app.packageName in homeKeys
            val onDock = app.packageName in dockKeys
            AppContextPopover(
                app = app,
                anchorWindow = anchor,
                onHome = onHome,
                onDock = onDock,
                isHidden = showingHidden,
                showHideAction = true,
                frosted = settings.frostedGlass,
                notificationPreview = if (settings.showNotificationPreview) livePreviews[app.packageName] else null,
                folders = folders,
                categoryOverride = categoryOverrides[app.packageName],
                onSetCategoryOverride = { cat ->
                    onSetCategoryOverride(app.packageName, cat)
                },
                onDismiss = { popoverApp = null },
                onLaunchShortcut = { item ->
                    popoverApp = null
                    onLaunchShortcut(item)
                },
                onToggleHome = {
                    if (onHome) onRemoveFromHome(app) else onAddToHome(app)
                    popoverApp = null
                },
                onToggleDock = {
                    if (onDock) onUnpinDock(app) else onPinDock(app)
                    popoverApp = null
                },
                onToggleHidden = {
                    if (showingHidden) onUnhideApp(app) else onHideApp(app)
                    popoverApp = null
                },
                onCreateFolder = { name ->
                    onCreateFolder(name, app.packageName)
                    popoverApp = null
                },
                onAddToFolder = { fid ->
                    onAddToFolder(fid, app.packageName)
                    popoverApp = null
                },
                onEditApp = {
                    popoverApp = null
                    editingApp = app
                },
                onAppInfo = {
                    popoverApp = null
                    onAppInfo(app)
                },
                onUninstall = {
                    popoverApp = null
                    onUninstall(app)
                },
            )
        }

        editingApp?.let { app ->
            EditAppDialog(
                app = app,
                currentCustomLabel = customLabels[app.packageName],
                currentCustomIcon = customIcons[app.packageName],
                installedPacks = installedPacks,
                loadPackDrawables = loadPackDrawables,
                onDismiss = { editingApp = null },
                onSave = { lbl, ic -> onSaveAppEdits(app.packageName, lbl, ic) },
            )
        }

        if (showPinPrompt) {
            AlertDialog(
                onDismissRequest = { showPinPrompt = false },
                title = { Text(stringResource(R.string.hidden_pin_prompt_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = {
                                pinInput = it.filter(Char::isDigit).take(6)
                                pinError = false
                            },
                            label = { Text(stringResource(R.string.hidden_pin_label)) },
                            visualTransformation = PasswordVisualTransformation(),
                            isError = pinError,
                            singleLine = true,
                        )
                        if (pinError) {
                            Text(
                                text = stringResource(R.string.hidden_pin_wrong),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.error,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (onVerifyPin(pinInput)) {
                            showPinPrompt = false
                            showingHidden = true
                        } else {
                            pinError = true
                        }
                    }) { Text(stringResource(R.string.unlock)) }
                },
                dismissButton = {
                    TextButton(onClick = { showPinPrompt = false }) { Text(stringResource(R.string.cancel)) }
                },
            )
        }
    }
}

internal fun AppCategory.labelRes(): Int = when (this) {
    AppCategory.ALL -> R.string.cat_all
    AppCategory.COMMUNICATION -> R.string.cat_comm
    AppCategory.MEDIA -> R.string.cat_media
    AppCategory.PRODUCTIVITY -> R.string.cat_work
    AppCategory.GAMES -> R.string.cat_games
    AppCategory.UTILITIES -> R.string.cat_tools
}

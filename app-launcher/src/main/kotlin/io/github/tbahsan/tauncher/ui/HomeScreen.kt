package io.github.tbahsan.tauncher.ui

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.view.ViewConfiguration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.AppInfo
import io.github.tbahsan.tauncher.data.AppShortcutItem
import io.github.tbahsan.tauncher.data.BatteryState
import io.github.tbahsan.tauncher.data.HomeFolder
import io.github.tbahsan.tauncher.data.HomeLayout
import io.github.tbahsan.tauncher.data.HomeOrderLogic
import io.github.tbahsan.tauncher.data.NetworkKind
import io.github.tbahsan.tauncher.data.ShortcutHelper
import io.github.tbahsan.tauncher.theming.CalendarSystem
import io.github.tbahsan.tauncher.theming.ClockStyle
import io.github.tbahsan.tauncher.theming.DesignTokens
import io.github.tbahsan.tauncher.theming.DoubleTapAction
import io.github.tbahsan.tauncher.theming.GirihLayer
import io.github.tbahsan.tauncher.theming.GirihWeight
import io.github.tbahsan.tauncher.theming.IconShape
import io.github.tbahsan.tauncher.theming.IconShapes
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.MotionTokens
import io.github.tbahsan.tauncher.theming.WallpaperSource
import io.github.tbahsan.tauncher.theming.calendar.CalendarEngine
import io.github.tbahsan.tauncher.theming.calendar.PrayerSolarEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

private const val MIN_PAGE_COUNT = 3

/**
 * The home screen: swipable pages over the wallpaper + procedural girih layer,
 * Clock Studio (Hero / Mono / Halo / Plate), single or triple-calendar strip,
 * opt-in Prayer & Qibla line, drag-and-drop home layout, floating pinned dock,
 * swipe-up drawer, swipe-down control center, and long-press for settings.
 */
@Composable
fun HomeScreen(
    homeApps: StateFlow<List<AppInfo>>,
    dockApps: StateFlow<List<AppInfo>>,
    allApps: StateFlow<List<AppInfo>>,
    notificationCounts: StateFlow<Map<String, Int>>,
    battery: StateFlow<BatteryState>,
    network: StateFlow<NetworkKind>,
    settings: LauncherSettings,
    layout: HomeLayout,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onAppClick: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onReorderHome: (List<String>) -> Unit,
    onRemoveFromHome: (String) -> Unit,
    onPinToDock: (String) -> Unit,
    onUnpinDock: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onCreateFolder: (String, String) -> Unit,
    onAddToFolder: (String, String) -> Unit,
    onRemoveFromFolder: (String, String) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onDoubleTapLock: () -> Unit,
    onCycleWidgetBg: (String) -> Unit,
    onRemoveHostWidget: (Int) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val liveHome: List<AppInfo> by homeApps.collectAsStateWithLifecycle()
    val liveDock: List<AppInfo> by dockApps.collectAsStateWithLifecycle()
    val liveAll: List<AppInfo> by allApps.collectAsStateWithLifecycle()
    val liveCounts: Map<String, Int> by notificationCounts.collectAsStateWithLifecycle()
    val liveBattery: BatteryState by battery.collectAsStateWithLifecycle()
    val liveNetwork: NetworkKind by network.collectAsStateWithLifecycle()
    val timeFormatter = rememberClockFormatter(settings.clockTimeFormat)
    val locale = Locale.getDefault()

    // Live clock. HH:mm does not need per-second updates; 15 s is plenty.
    var now by remember { mutableStateOf(LocalTime.now()) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            now = LocalTime.now()
            today = LocalDate.now()
        }
    }

    val todayLabel = remember(settings.calendarSystem, today, locale) {
        CalendarEngine.format(settings.calendarSystem, today, locale)
    }
    val tripleLabels = remember(settings.tripleCalendarStrip, today, locale) {
        if (!settings.tripleCalendarStrip) {
            emptyList()
        } else {
            listOf(
                CalendarEngine.format(CalendarSystem.GREGORIAN, today, locale),
                CalendarEngine.format(CalendarSystem.HIJRI, today, locale),
                CalendarEngine.format(CalendarSystem.BANGLA, today, locale),
            )
        }
    }

    // Opt-in offline Prayer & Qibla line (hidden by default per PROJECT.md §2 row 13).
    val prayerCityTimes = remember(
        settings.prayerTimesEnabled,
        settings.prayerCityId,
        settings.prayerMethod,
        settings.hanafiAsr,
        today,
    ) {
        if (!settings.prayerTimesEnabled) {
            null
        } else {
            val city = PrayerSolarEngine.cityById(settings.prayerCityId)
            val times = PrayerSolarEngine.compute(today, city, settings.prayerMethod, settings.hanafiAsr)
            val qibla = PrayerSolarEngine.qibla(city.latitude, city.longitude)
            Triple(city.name, times, qibla)
        }
    }
    val prayerNext = remember(prayerCityTimes, now) {
        prayerCityTimes?.let { (cityName, times, qibla) ->
            val (nextId, nextTime) = PrayerSolarEngine.nextPrayerId(times, now)
            Triple(cityName, nextId to nextTime, "${qibla.bearingDegrees}° ${qibla.cardinal}")
        }
    }
    val prayerSummary = prayerNext?.let { (cityName, nextPair, qiblaStr) ->
        val nextLabel = localizedPrayerName(nextPair.first)
        Triple(cityName, "$nextLabel ${nextPair.second.format(timeFormatter)}", qiblaStr)
    }

    val userPhoto = rememberUserWallpaper(
        if (settings.wallpaperSource == WallpaperSource.USER_PHOTO) settings.wallpaperUri else null,
    )

    val context = LocalContext.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val effectiveColumns = when {
        screenWidthDp >= 840 -> maxOf(settings.gridColumns, 6)
        screenWidthDp >= 600 -> maxOf(settings.gridColumns, 5)
        else -> settings.gridColumns
    }
    val widgetsActive = settings.showWidgets || layout.hostWidgetIds.isNotEmpty()
    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val pageSnapMs = MotionTokens.durationMs(MotionTokens.PAGE_SNAP_MS, settings.motionScale, reduceMotion)
    val liftMs = MotionTokens.durationMs(MotionTokens.ICON_TAP_MS, settings.motionScale, reduceMotion)

    val perPage = effectiveColumns * if (widgetsActive) 3 else 4
    val iconDp = settings.iconSize.homeDp.dp

    // --- Drag & drop state ---
    val density = LocalDensity.current
    val gridStates = remember { mutableStateMapOf<Int, LazyGridState>() }
    val gridOrigins = remember { mutableStateMapOf<Int, Offset>() }
    val dragScope = rememberCoroutineScope()

    var dragPkg by remember { mutableStateOf<String?>(null) }
    var dragPointer by remember { mutableStateOf<Offset?>(null) }
    var dragStartPointer by remember { mutableStateOf<Offset?>(null) }
    var dragMovedBeyondSlop by remember { mutableStateOf(false) }
    var previewKeys by remember { mutableStateOf<List<String>?>(null) }
    var removeArmed by remember { mutableStateOf(false) }
    var contextApp by remember { mutableStateOf<AppInfo?>(null) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var rootOrigin by remember { mutableStateOf<Offset?>(null) }
    var rootSize by remember { mutableStateOf<IntSize?>(null) }
    var lastHopAt by remember { mutableLongStateOf(0L) }
    val touchSlopPx = remember(context, density) {
        maxOf(ViewConfiguration.get(context).scaledTouchSlop.toFloat(), with(density) { 12.dp.toPx() })
    }

    val displayed: List<AppInfo> = previewKeys?.let { keys ->
        val byKey = liveHome.associateBy { it.packageName }
        keys.mapNotNull { byKey[it] }
    } ?: liveHome

    val pageCount = maxOf(MIN_PAGE_COUNT, (displayed.size + perPage - 1) / perPage)
    val pagerState = rememberPagerState(pageCount = { pageCount })

    fun handleDrag(phase: DragPhase, dragged: AppInfo, pointerWindow: Offset) {
        when (phase) {
            DragPhase.START -> {
                dragPkg = dragged.packageName
                dragStartPointer = pointerWindow
                dragPointer = pointerWindow
                dragMovedBeyondSlop = false
                previewKeys = liveHome.map { it.packageName }
                removeArmed = false
            }

            DragPhase.MOVE -> {
                dragPointer = pointerWindow
                if (!dragMovedBeyondSlop) {
                    val start = dragStartPointer ?: pointerWindow
                    if ((pointerWindow - start).getDistance() < touchSlopPx) return
                    dragMovedBeyondSlop = true
                }
                val page = pagerState.currentPage
                val gridState = gridStates[page] ?: return
                val origin = gridOrigins[page] ?: return

                val localY = pointerWindow.y - origin.y
                removeArmed = localY > gridState.layoutInfo.viewportEndOffset +
                    with(density) { 40.dp.toPx() }

                val ro = rootOrigin
                val rs = rootSize
                val nowMs = SystemClock.elapsedRealtime()
                if (ro != null && rs != null && nowMs - lastHopAt > 700) {
                    val edge = with(density) { 56.dp.toPx() }
                    when {
                        pointerWindow.x < ro.x + edge && page > 0 -> {
                            lastHopAt = nowMs
                            dragScope.launch {
                                pagerState.animateScrollToPage(page - 1, animationSpec = tween(pageSnapMs))
                            }
                        }

                        pointerWindow.x > ro.x + rs.width - edge && page < pageCount - 1 -> {
                            lastHopAt = nowMs
                            dragScope.launch {
                                pagerState.animateScrollToPage(page + 1, animationSpec = tween(pageSnapMs))
                            }
                        }
                    }
                }

                if (removeArmed) return

                val visible = gridState.layoutInfo.visibleItemsInfo
                val bestIndex = if (visible.isEmpty()) {
                    0
                } else {
                    val localX = pointerWindow.x - origin.x
                    var best = -1
                    var bestDist = Float.MAX_VALUE
                    for (item in visible) {
                        val dx = localX - (item.offset.x + item.size.width / 2f)
                        val dy = localY - (item.offset.y + item.size.height / 2f)
                        val dist = dx * dx + dy * dy
                        if (dist < bestDist) {
                            bestDist = dist
                            best = item.index
                        }
                    }
                    best
                }
                if (bestIndex < 0) return

                val keys = previewKeys ?: return
                val globalIndex = page * perPage + bestIndex
                previewKeys = HomeOrderLogic.moveKey(keys, dragged.packageName, globalIndex)
            }

            DragPhase.END -> {
                if (!dragMovedBeyondSlop) {
                    contextApp = displayed.firstOrNull { it.packageName == dragPkg }
                } else if (removeArmed) {
                    dragPkg?.let { onRemoveFromHome(it) }
                } else {
                    val keys = previewKeys
                    if (keys != null && keys != liveHome.map { it.packageName }) {
                        onReorderHome(keys)
                    }
                }
                dragPkg = null
                dragPointer = null
                dragStartPointer = null
                dragMovedBeyondSlop = false
                previewKeys = null
                removeArmed = false
            }

            DragPhase.CANCEL -> {
                dragPkg = null
                dragPointer = null
                dragStartPointer = null
                dragMovedBeyondSlop = false
                previewKeys = null
                removeArmed = false
            }
        }
    }

    val swipeThresholdPx = with(density) { 64.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            // Swipe up anywhere → App Drawer; swipe down → Control Center.
            .pointerInput(dragPkg) {
                if (dragPkg != null) return@pointerInput
                var totalDy = 0f
                var triggered = false
                detectVerticalDragGestures(
                    onDragStart = {
                        totalDy = 0f
                        triggered = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (triggered) return@detectVerticalDragGestures
                        totalDy += dragAmount
                        if (totalDy < -swipeThresholdPx) {
                            triggered = true
                            onOpenDrawer()
                        } else if (totalDy > swipeThresholdPx) {
                            triggered = true
                            onOpenControlCenter()
                        }
                    },
                )
            }
            // Long-press empty space = settings; configurable double-tap on empty space.
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = onOpenSettings,
                onDoubleClick = when (settings.doubleTapAction) {
                    DoubleTapAction.NONE -> null
                    DoubleTapAction.LOCK_SCREEN -> onDoubleTapLock
                    DoubleTapAction.OPEN_DRAWER -> onOpenDrawer
                    DoubleTapAction.CONTROL_CENTER -> onOpenControlCenter
                    DoubleTapAction.SETTINGS -> onOpenSettings
                },
            )
            .onGloballyPositioned { coords ->
                val p = coords.positionInWindow()
                rootOrigin = Offset(p.x, p.y)
                rootSize = coords.size
            },
    ) {
        // --- Layer 0/1: wallpaper ---
        when (settings.wallpaperSource) {
            WallpaperSource.BUNDLED_GIRIH -> GirihLayer(
                modifier = Modifier.fillMaxSize(),
                ink = colorScheme.onSurface,
                alpha = 0.08f,
                pattern = settings.girihPattern,
                starRadius = 46.dp,
                spacing = 120.dp,
            )

            WallpaperSource.USER_PHOTO -> userPhoto?.let { photo ->
                Image(
                    bitmap = photo,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }

        // --- Layer 2: girih overlay (opt-out; 4 patterns × weight) ---
        if (settings.geometryEnabled && settings.girihWeight != GirihWeight.OFF) {
            GirihLayer(
                modifier = Modifier.fillMaxSize(),
                ink = colorScheme.onSurface,
                alpha = settings.girihWeight.alpha,
                pattern = settings.girihPattern,
                spacing = 96.dp,
            )
        }

        // --- Pages ---
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = dragPkg == null,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val pageGridState = rememberLazyGridState()
            DisposableEffect(page, pageGridState) {
                gridStates[page] = pageGridState
                onDispose {
                    gridStates.remove(page)
                    gridOrigins.remove(page)
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .systemBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = if (liveDock.isNotEmpty()) 140.dp else 84.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (page == 0) {
                    Spacer(Modifier.height(28.dp))
                    ClockHero(
                        timeText = now.format(timeFormatter),
                        dateLabel = todayLabel,
                        tripleLabels = tripleLabels,
                        style = settings.clockStyle,
                    )
                    if (prayerSummary != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${prayerSummary.first} · ${prayerSummary.second} · ${stringResource(R.string.qibla_short, prayerSummary.third)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (widgetsActive) {
                        Spacer(Modifier.height(14.dp))
                        WidgetStackShelf(
                            layout = layout,
                            settings = settings,
                            now = now,
                            today = today,
                            battery = liveBattery,
                            network = liveNetwork,
                            reduceMotion = reduceMotion,
                            appWidgetHost = appWidgetHost,
                            appWidgetManager = appWidgetManager,
                            onCycleBgOverride = onCycleWidgetBg,
                            onRemoveHostWidget = onRemoveHostWidget,
                        )
                    }
                    if (layout.folders.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        HomeFoldersStrip(
                            folders = layout.folders,
                            allApps = liveAll,
                            shape = settings.iconShape,
                            onOpenFolder = { openFolderId = it },
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                } else {
                    Spacer(Modifier.height(120.dp))
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(effectiveColumns),
                    state = pageGridState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .onGloballyPositioned { coords ->
                            val p = coords.positionInWindow()
                            gridOrigins[page] = Offset(p.x, p.y)
                        },
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    userScrollEnabled = false,
                ) {
                    items(
                        items = displayed.drop(page * perPage).take(perPage),
                        key = { it.packageName },
                    ) { app ->
                        val badge = if (settings.notificationBadgesEnabled) {
                            liveCounts[app.packageName] ?: 0
                        } else {
                            0
                        }
                        HomeGridCell(
                            app = app,
                            iconSize = iconDp,
                            iconShape = settings.iconShape,
                            showLabel = settings.showLabels,
                            badgeCount = badge,
                            isDragging = dragPkg == app.packageName,
                            modifier = Modifier.animateItem(),
                            onClick = { onAppClick(app.packageName) },
                            onDrag = { phase, dragged, pointerWindow ->
                                handleDrag(phase, dragged, pointerWindow)
                            },
                        )
                    }
                }
            }
        }

        // --- Status strip (top-right) ---
        if (settings.showStatusStrip) {
            StatusStrip(
                battery = battery,
                network = network,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 6.dp, end = 20.dp)
                    .clickable(onClick = onOpenControlCenter),
            )
        }

        // --- Bottom chrome: remove hint, page dots, All apps pill, floating Dock ---
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (removeArmed) {
                Text(
                    text = stringResource(R.string.release_to_remove),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }

            // Page indicator dots
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(pageCount) { index ->
                    val active = index == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .size(if (active) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                colorScheme.onSurface.copy(alpha = if (active) 0.9f else 0.3f),
                            ),
                    )
                }
            }

            // Quiet "All apps" affordance (tap or swipe up)
            Text(
                text = stringResource(R.string.all_apps),
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onOpenDrawer)
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            )

            // Floating monochrome dock (PROJECT.md §11: DockCorner = 26 dp)
            if (liveDock.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(DesignTokens.DockCorner),
                    color = colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (app in liveDock) {
                            val badge = if (settings.notificationBadgesEnabled) {
                                liveCounts[app.packageName] ?: 0
                            } else {
                                0
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = { onAppClick(app.packageName) },
                                        onLongClick = { contextApp = app },
                                    )
                                    .padding(4.dp),
                            ) {
                                AppIconWithBadge(
                                    app = app,
                                    size = 44.dp,
                                    shape = settings.iconShape,
                                    badgeCount = badge,
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- Lifted drag icon ---
        val dragApp = if (dragMovedBeyondSlop) {
            dragPkg?.let { pkg -> displayed.firstOrNull { it.packageName == pkg } }
        } else {
            null
        }
        val dragScale by animateFloatAsState(
            targetValue = if (dragApp != null) 1.2f else 1f,
            animationSpec = tween(durationMillis = liftMs),
            label = "dragLiftScale",
        )
        val pointer = dragPointer
        val rootAt = rootOrigin
        if (dragApp != null && pointer != null && rootAt != null) {
            val half = with(density) { (iconDp / 2).toPx() }
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = pointer.x - rootAt.x - half
                        translationY = pointer.y - rootAt.y - half
                        scaleX = dragScale
                        scaleY = dragScale
                        shadowElevation = 10.dp.toPx()
                    }
                    .zIndex(20f),
            ) {
                AppIcon(app = dragApp, size = iconDp, shape = settings.iconShape)
            }
        }

        // --- Home icon context menu & shortcuts ---
        contextApp?.let { app ->
            val onHome = liveHome.any { it.packageName == app.packageName }
            val onDock = liveDock.any { it.packageName == app.packageName }
            AppActionDialog(
                app = app,
                onHome = onHome,
                onDock = onDock,
                isHidden = false,
                showHideAction = false,
                folders = layout.folders,
                onDismiss = { contextApp = null },
                onLaunchShortcut = { item ->
                    contextApp = null
                    onLaunchShortcut(item)
                },
                onToggleHome = {
                    if (onHome) onRemoveFromHome(app.packageName)
                    contextApp = null
                },
                onToggleDock = {
                    if (onDock) onUnpinDock(app.packageName) else onPinToDock(app.packageName)
                    contextApp = null
                },
                onToggleHidden = { contextApp = null },
                onCreateFolder = { folderName ->
                    onCreateFolder(folderName, app.packageName)
                    contextApp = null
                },
                onAddToFolder = { folderId ->
                    onAddToFolder(folderId, app.packageName)
                    contextApp = null
                },
                onAppInfo = {
                    contextApp = null
                    onOpenAppInfo(app.packageName)
                },
                onUninstall = {
                    contextApp = null
                    onUninstallApp(app.packageName)
                },
            )
        }

        // --- Open Home Folder dialog ---
        openFolderId?.let { id ->
            val folder = layout.folders.firstOrNull { it.id == id }
            if (folder == null) {
                openFolderId = null
            } else {
                HomeFolderDialog(
                    folder = folder,
                    allApps = liveAll,
                    iconSize = iconDp,
                    iconShape = settings.iconShape,
                    counts = if (settings.notificationBadgesEnabled) liveCounts else emptyMap(),
                    onDismiss = { openFolderId = null },
                    onAppClick = { pkg ->
                        openFolderId = null
                        onAppClick(pkg)
                    },
                    onRemoveApp = { pkg -> onRemoveFromFolder(folder.id, pkg) },
                    onRename = { newName -> onRenameFolder(folder.id, newName) },
                )
            }
        }
    }
}

/**
 * Clock Studio renderer — 2 normal (Hero, Mono) + 2 statement (Halo, Plate),
 * per PROJECT.md §11.
 */
@Composable
private fun ClockHero(
    timeText: String,
    dateLabel: String,
    tripleLabels: List<String>,
    style: ClockStyle,
) {
    val colorScheme = MaterialTheme.colorScheme
    val dateBlock: @Composable () -> Unit = {
        if (tripleLabels.isNotEmpty()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                for (line in tripleLabels) {
                    Text(
                        text = line,
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }

    when (style) {
        ClockStyle.HERO -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = colorScheme.onSurface,
                )
                dateBlock()
            }
        }

        ClockStyle.MONO -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 4.sp,
                        fontWeight = FontWeight.Light,
                    ),
                    color = colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                dateBlock()
            }
        }

        ClockStyle.HALO -> {
            // Outlined statement digits (monochrome stroke).
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 68.sp,
                        fontWeight = FontWeight.Bold,
                        drawStyle = Stroke(width = 3.5f),
                    ),
                    color = colorScheme.onSurface,
                )
                dateBlock()
            }
        }

        ClockStyle.PLATE -> {
            // Architectural hairline plate framing time + calendar badge.
            Column(
                modifier = Modifier
                    .border(
                        width = 1.dp,
                        color = colorScheme.outline.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(DesignTokens.SmallWidgetCorner),
                    )
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 2.sp),
                    color = colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                dateBlock()
            }
        }
    }
}

@Composable
private fun HomeGridCell(
    app: AppInfo,
    iconSize: Dp,
    iconShape: IconShape,
    showLabel: Boolean,
    badgeCount: Int,
    isDragging: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    onDrag: (DragPhase, AppInfo, Offset) -> Unit,
) {
    var cellWindow by remember { mutableStateOf<Offset?>(null) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isDragging) 0.25f else 1f)
            .onGloballyPositioned { coords ->
                val p = coords.positionInWindow()
                cellWindow = Offset(p.x, p.y)
            }
            .pointerInput(app.packageName) {
                var pointer = Offset.Zero
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        pointer = (cellWindow ?: Offset.Zero) + offset
                        onDrag(DragPhase.START, app, pointer)
                    },
                    onDrag = { _, amount ->
                        pointer += amount
                        onDrag(DragPhase.MOVE, app, pointer)
                    },
                    onDragEnd = { onDrag(DragPhase.END, app, pointer) },
                    onDragCancel = { onDrag(DragPhase.CANCEL, app, pointer) },
                )
            },
    ) {
        AppIconCell(
            app = app,
            iconSize = iconSize,
            iconShape = iconShape,
            showLabel = showLabel,
            badgeCount = badgeCount,
            onClick = onClick,
        )
    }
}

private enum class DragPhase { START, MOVE, END, CANCEL }

@Composable
private fun AppIconCell(
    app: AppInfo,
    iconSize: Dp,
    iconShape: IconShape,
    showLabel: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIconWithBadge(app = app, size = iconSize, shape = iconShape, badgeCount = badgeCount)
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Wraps [AppIcon] with an optional monochrome notification badge pill.
 */
@Composable
internal fun AppIconWithBadge(
    app: AppInfo,
    size: Dp,
    shape: IconShape = IconShape.Adaptive,
    badgeCount: Int = 0,
) {
    Box {
        AppIcon(app = app, size = size, shape = shape)
        if (badgeCount > 0) {
            val text = if (badgeCount > 99) "99+" else badgeCount.toString()
            val badgeDesc = stringResource(R.string.notification_badge_cd, badgeCount)
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .semantics { contentDescription = badgeDesc },
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeFoldersStrip(
    folders: List<HomeFolder>,
    allApps: List<AppInfo>,
    shape: IconShape,
    onOpenFolder: (String) -> Unit,
) {
    val byPkg = remember(allApps) { allApps.associateBy { it.packageName } }
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(folders.size, key = { idx -> folders[idx].id }) { idx ->
            val folder = folders[idx]
            val resolved = folder.packages.mapNotNull { byPkg[it] }
            val folderCd = stringResource(R.string.folder_open_cd, folder.name, resolved.size)
            Surface(
                shape = RoundedCornerShape(DesignTokens.SmallWidgetCorner),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier
                    .semantics { contentDescription = folderCd }
                    .clickable { onOpenFolder(folder.id) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    resolved.firstOrNull()?.let { firstApp ->
                        AppIcon(app = firstApp, size = 18.dp, shape = shape)
                    }
                    Text(
                        text = "${folder.name} (${resolved.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeFolderDialog(
    folder: HomeFolder,
    allApps: List<AppInfo>,
    iconSize: Dp,
    iconShape: IconShape,
    counts: Map<String, Int>,
    onDismiss: () -> Unit,
    onAppClick: (String) -> Unit,
    onRemoveApp: (String) -> Unit,
    onRename: (String) -> Unit,
) {
    val byPkg = remember(allApps) { allApps.associateBy { it.packageName } }
    val folderApps = remember(folder.packages, byPkg) { folder.packages.mapNotNull { byPkg[it] } }
    var renaming by remember(folder.id) { mutableStateOf(false) }
    var draftName by remember(folder.id, folder.name) { mutableStateOf(folder.name) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            if (renaming) {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.folder_name_label)) },
                )
            } else {
                Text(folder.name)
            }
        },
        text = {
            if (folderApps.isEmpty()) {
                Text(
                    text = stringResource(R.string.folder_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                ) {
                    items(folderApps, key = { it.packageName }) { app ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onAppClick(app.packageName) },
                                    onLongClick = { onRemoveApp(app.packageName) },
                                )
                                .padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AppIconWithBadge(
                                app = app,
                                size = iconSize,
                                shape = iconShape,
                                badgeCount = counts[app.packageName] ?: 0,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (renaming) {
                TextButton(onClick = {
                    val clean = draftName.trim()
                    if (clean.isNotEmpty()) onRename(clean)
                    renaming = false
                }) { Text(stringResource(R.string.save)) }
            } else {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
            }
        },
        dismissButton = {
            if (!renaming) {
                TextButton(onClick = { renaming = true }) {
                    Text(stringResource(R.string.folder_rename))
                }
            } else {
                TextButton(onClick = { renaming = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        },
    )
}

/**
 * Shared context menu dialog for app icons across Home, Dock, and App Drawer:
 * shows dynamic Android app shortcuts (`ShortcutHelper`), pin/home/folder controls,
 * App info, and Uninstall.
 */
@Composable
internal fun AppActionDialog(
    app: AppInfo,
    onHome: Boolean,
    onDock: Boolean,
    isHidden: Boolean,
    showHideAction: Boolean,
    folders: List<HomeFolder>,
    onDismiss: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onToggleHome: () -> Unit,
    onToggleDock: () -> Unit,
    onToggleHidden: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onAddToFolder: (String) -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    val context = LocalContext.current
    var shortcuts by remember(app.packageName) { mutableStateOf<List<AppShortcutItem>>(emptyList()) }
    var pickingFolder by remember(app.packageName) { mutableStateOf(false) }
    var creatingNewFolder by remember(app.packageName) { mutableStateOf(false) }
    var newFolderName by remember(app.packageName) { mutableStateOf("") }

    LaunchedEffect(app.packageName) {
        shortcuts = withContext(Dispatchers.IO) {
            ShortcutHelper.loadShortcuts(context, app.packageName, maxCount = 4)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(app.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (creatingNewFolder) {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        label = { Text(stringResource(R.string.folder_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else if (pickingFolder) {
                    for (folder in folders) {
                        TextButton(
                            onClick = { onAddToFolder(folder.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(folder.name)
                        }
                    }
                    TextButton(
                        onClick = { creatingNewFolder = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.folder_new))
                    }
                } else {
                    if (shortcuts.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.shortcuts_header),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                        )
                        for (shortcut in shortcuts) {
                            TextButton(
                                onClick = { onLaunchShortcut(shortcut) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(shortcut.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }
                    if (!isHidden) {
                        TextButton(onClick = onToggleHome, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(if (onHome) R.string.remove_from_home else R.string.add_to_home))
                        }
                        TextButton(onClick = onToggleDock, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(if (onDock) R.string.unpin_from_dock else R.string.pin_to_dock))
                        }
                        TextButton(
                            onClick = {
                                if (folders.isEmpty()) creatingNewFolder = true else pickingFolder = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.folder_add_app))
                        }
                    }
                    if (showHideAction) {
                        TextButton(onClick = onToggleHidden, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(if (isHidden) R.string.unhide_app else R.string.hide_app))
                        }
                    }
                    TextButton(onClick = onAppInfo, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.app_info))
                    }
                    TextButton(onClick = onUninstall, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.uninstall_app))
                    }
                }
            }
        },
        confirmButton = {
            if (creatingNewFolder) {
                TextButton(onClick = {
                    val clean = newFolderName.trim()
                    if (clean.isNotEmpty()) onCreateFolder(clean)
                }) { Text(stringResource(R.string.save)) }
            } else {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
            }
        },
        dismissButton = if (creatingNewFolder || pickingFolder) {
            {
                TextButton(onClick = {
                    creatingNewFolder = false
                    pickingFolder = false
                }) { Text(stringResource(R.string.cancel)) }
            }
        } else {
            null
        },
    )
}

/**
 * Renders an app's icon (original or pack-resolved) inside Compose, clipped to
 * the user's chosen [shape] mask without altering its artwork colors (§11).
 */
@Composable
fun AppIcon(app: AppInfo, size: Dp, shape: IconShape = IconShape.Adaptive) {
    val image = remember(app.icon) { app.icon.toBitmap().asImageBitmap() }
    val clipShape = remember(shape) { IconShapes.forSetting(shape) }
    val modifier = if (shape == IconShape.Adaptive) {
        Modifier.size(size)
    } else {
        Modifier.size(size).clip(clipShape)
    }
    Image(
        bitmap = image,
        contentDescription = app.label,
        modifier = modifier,
        contentScale = ContentScale.Crop,
    )
}

@Composable
private fun rememberUserWallpaper(uriString: String?): ImageBitmap? {
    val context = LocalContext.current
    var bitmap by remember(uriString) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uriString) {
        bitmap = if (uriString == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(uriString)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    }
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    var sample = 1
                    while (maxDim / sample > 2048) sample *= 2
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, opts)
                    }?.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    return bitmap
}

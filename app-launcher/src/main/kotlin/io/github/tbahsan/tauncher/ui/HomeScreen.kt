package io.github.tbahsan.tauncher.ui

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import io.github.tbahsan.tauncher.data.BatteryState
import io.github.tbahsan.tauncher.data.HomeLayout
import io.github.tbahsan.tauncher.data.HomeOrderLogic
import io.github.tbahsan.tauncher.data.NetworkKind
import io.github.tbahsan.tauncher.theming.CalendarSystem
import io.github.tbahsan.tauncher.theming.ClockStyle
import io.github.tbahsan.tauncher.theming.DesignTokens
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
import java.time.format.DateTimeFormatter

private const val MIN_PAGE_COUNT = 3
private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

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
    onUnpinDock: (String) -> Unit,
    onCycleWidgetBg: (String) -> Unit,
    onRemoveHostWidget: (Int) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val liveHome: List<AppInfo> by homeApps.collectAsStateWithLifecycle()
    val liveDock: List<AppInfo> by dockApps.collectAsStateWithLifecycle()
    val liveBattery: BatteryState by battery.collectAsStateWithLifecycle()
    val liveNetwork: NetworkKind by network.collectAsStateWithLifecycle()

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

    val todayLabel = remember(settings.calendarSystem, today) {
        CalendarEngine.format(settings.calendarSystem, today)
    }
    val tripleLabels = remember(settings.tripleCalendarStrip, today) {
        if (!settings.tripleCalendarStrip) {
            emptyList()
        } else {
            listOf(
                CalendarEngine.format(CalendarSystem.GREGORIAN, today),
                CalendarEngine.format(CalendarSystem.HIJRI, today),
                CalendarEngine.format(CalendarSystem.BANGLA, today),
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
    val prayerSummary = remember(prayerCityTimes, now) {
        prayerCityTimes?.let { (cityName, times, qibla) ->
            val (nextName, nextTime) = PrayerSolarEngine.nextPrayer(times, now)
            Triple(cityName, "$nextName ${nextTime.format(TIME_FORMAT)}", "${qibla.bearingDegrees}° ${qibla.cardinal}")
        }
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
    var previewKeys by remember { mutableStateOf<List<String>?>(null) }
    var removeArmed by remember { mutableStateOf(false) }
    var rootOrigin by remember { mutableStateOf<Offset?>(null) }
    var rootSize by remember { mutableStateOf<IntSize?>(null) }
    var lastHopAt by remember { mutableLongStateOf(0L) }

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
                dragPointer = pointerWindow
                previewKeys = liveHome.map { it.packageName }
                removeArmed = false
            }

            DragPhase.MOVE -> {
                dragPointer = pointerWindow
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
                if (removeArmed) {
                    dragPkg?.let { onRemoveFromHome(it) }
                } else {
                    val keys = previewKeys
                    if (keys != null && keys != liveHome.map { it.packageName }) {
                        onReorderHome(keys)
                    }
                }
                dragPkg = null
                dragPointer = null
                previewKeys = null
                removeArmed = false
            }

            DragPhase.CANCEL -> {
                dragPkg = null
                dragPointer = null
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
            // Long-press empty space = settings (launcher convention, no full-screen tap ripple).
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = onOpenSettings,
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
                        timeText = now.format(TIME_FORMAT),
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
                        HomeGridCell(
                            app = app,
                            iconSize = iconDp,
                            iconShape = settings.iconShape,
                            showLabel = settings.showLabels,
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
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = { onAppClick(app.packageName) },
                                        onLongClick = { onUnpinDock(app.packageName) },
                                    )
                                    .padding(4.dp),
                            ) {
                                AppIcon(app = app, size = 44.dp, shape = settings.iconShape)
                            }
                        }
                    }
                }
            }
        }

        // --- Lifted drag icon ---
        val dragApp = dragPkg?.let { pkg -> displayed.firstOrNull { it.packageName == pkg } }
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
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(app = app, size = iconSize, shape = iconShape)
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

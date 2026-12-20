package io.github.tbahsan.tauncher.ui

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.view.ViewConfiguration
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.AppCategory
import io.github.tbahsan.tauncher.data.AppInfo
import io.github.tbahsan.tauncher.data.AppShortcutItem
import io.github.tbahsan.tauncher.data.BatteryState
import io.github.tbahsan.tauncher.data.DockSlotCodec
import io.github.tbahsan.tauncher.data.GridPlacement
import io.github.tbahsan.tauncher.data.HomeFolder
import io.github.tbahsan.tauncher.data.HomeLayout
import io.github.tbahsan.tauncher.data.HomeOrderLogic
import io.github.tbahsan.tauncher.data.InstalledIconPack
import io.github.tbahsan.tauncher.data.NetworkKind
import io.github.tbahsan.tauncher.data.PackDrawableOption
import io.github.tbahsan.tauncher.data.PlacementKind
import io.github.tbahsan.tauncher.data.SimSlotStatus
import io.github.tbahsan.tauncher.service.NotificationPreview
import io.github.tbahsan.tauncher.theming.BadgeStyle
import io.github.tbahsan.tauncher.theming.BuiltInWidgetKind
import io.github.tbahsan.tauncher.theming.DesignTokens
import io.github.tbahsan.tauncher.theming.DoubleTapAction
import io.github.tbahsan.tauncher.theming.FolderMotionEffect
import io.github.tbahsan.tauncher.theming.GirihLayer
import io.github.tbahsan.tauncher.theming.GirihWeight
import io.github.tbahsan.tauncher.theming.IconShape
import io.github.tbahsan.tauncher.theming.IconShapes
import io.github.tbahsan.tauncher.theming.IconSwipeAction
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.MotionTokens
import io.github.tbahsan.tauncher.theming.PageMotionEffect
import io.github.tbahsan.tauncher.theming.TapMotionEffect
import io.github.tbahsan.tauncher.theming.WallpaperSource
import io.github.tbahsan.tauncher.theming.WidgetBackground
import io.github.tbahsan.tauncher.theming.WidgetBgOverride
import io.github.tbahsan.tauncher.theming.WidgetSkin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Sparse-Grid Home Workspace (v0.4.0):
 * - Explicit (page, col, row, spanCols, spanRows) grid slots for apps, 2x2 folders, and widgets
 * - Tactile drag & drop with immediate haptic lift, cross-page hops, and drag-onto-icon folder merge
 * - Interactive dock supporting drag reorder & dock folders + optional dock search pill
 * - Home Edit Mode (long-press empty space or pinch-in) + Widget Picker + Live Customize Studio
 * - Finger-tracking swipe-up into frosted App Drawer + configurable swipe-down
 */
@Composable
fun HomeScreen(
    placements: StateFlow<List<GridPlacement>>,
    dockSlotKeys: StateFlow<List<String>>,
    homeApps: StateFlow<List<AppInfo>>,
    allApps: StateFlow<List<AppInfo>>,
    installedPacks: StateFlow<List<InstalledIconPack>>,
    notificationCounts: StateFlow<Map<String, Int>>,
    notificationPreviews: StateFlow<Map<String, NotificationPreview>>,
    battery: StateFlow<BatteryState>,
    network: StateFlow<NetworkKind>,
    simSlots: StateFlow<List<SimSlotStatus>>,
    hasPhonePermission: StateFlow<Boolean>,
    settings: LauncherSettings,
    layout: HomeLayout,
    editMode: Boolean,
    studioActive: Boolean,
    overlayActive: Boolean,
    drawerPullFraction: Float,
    externalDragApp: Pair<AppInfo, Offset>?,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onSetEditMode: (Boolean) -> Unit,
    onRequestPhonePermission: () -> Unit,
    onDrawerPullDelta: (Float) -> Unit,
    onDrawerPullRelease: () -> Unit,
    onConsumeExternalDrag: () -> Unit,
    onAppClick: (String) -> Unit,
    onOpenDrawer: (focusSearch: Boolean) -> Unit,
    onSwipeDown: () -> Unit,
    onOpenCustomizeStudio: (initialTab: Int) -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onOpenAdvancedSettings: () -> Unit,
    onMovePlacement: (id: String, page: Int, col: Int, row: Int) -> Unit,
    onResizePlacement: (id: String, col: Int, row: Int, spanCols: Int, spanRows: Int) -> Unit,
    onRemovePlacement: (id: String) -> Unit,
    onAddAppAtSlot: (pkg: String, page: Int, col: Int, row: Int) -> Unit,
    onMergeGridIntoFolder: (sourceId: String, targetId: String, defaultName: String) -> Unit,
    onAddToFolderPlacement: (pkg: String, folderPlacementId: String) -> Unit,
    onCreateFolderFromDock: (sourcePkg: String, targetSlotKey: String, defaultName: String) -> Unit,
    onMoveDockSlot: (slotKey: String, toIndex: Int) -> Unit,
    onSetPageCount: (Int) -> Unit,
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
    onReorderFolderApps: (String, Int, Int) -> Unit,
    onSaveAppEdits: (String, String?, String?) -> Unit,
    onSetCategoryOverride: (String, AppCategory?) -> Unit = { _, _ -> },
    loadPackDrawables: (String) -> List<PackDrawableOption>,
    onDoubleTapAction: () -> Unit,
    onSetWidgetBgOverride: (String, WidgetBgOverride) -> Unit,
    onSetWidgetSkinOverride: (String, WidgetSkin?) -> Unit,
    onSaveQuickNote: (String) -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onPickPhotoForWidget: (String) -> Unit,
    onOpenNotificationAccess: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val density = LocalDensity.current

    val livePlacements by placements.collectAsStateWithLifecycle()
    val liveDockSlots by dockSlotKeys.collectAsStateWithLifecycle()
    val liveHomeApps by homeApps.collectAsStateWithLifecycle()
    val liveAll by allApps.collectAsStateWithLifecycle()
    val livePacks by installedPacks.collectAsStateWithLifecycle()
    val liveCounts by notificationCounts.collectAsStateWithLifecycle()
    val livePreviews by notificationPreviews.collectAsStateWithLifecycle()
    val liveBattery by battery.collectAsStateWithLifecycle()
    val liveNetwork by network.collectAsStateWithLifecycle()

    val byPkg = remember(liveAll) { liveAll.associateBy { it.packageName } }
    val folderById = remember(layout.folders) { layout.folders.associateBy { it.id } }

    var now by remember { mutableStateOf(LocalTime.now()) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(settings.showClockSeconds) {
        val tickMs = if (settings.showClockSeconds) 1_000L else 15_000L
        while (true) {
            delay(tickMs)
            now = LocalTime.now()
            today = LocalDate.now()
        }
    }

    val userPhoto = rememberUserWallpaper(
        if (settings.wallpaperSource == WallpaperSource.USER_PHOTO) settings.wallpaperUri else null,
    )

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val effectiveColumns = when {
        screenWidthDp >= 840 -> maxOf(settings.gridColumns, 6)
        screenWidthDp >= 600 -> maxOf(settings.gridColumns, 5)
        else -> settings.gridColumns
    }
    val effectiveRows = settings.gridRows.coerceIn(4, 6)
    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val pageSnapMs = MotionTokens.durationMs(MotionTokens.PAGE_SNAP_MS, settings.motionScale, reduceMotion)
    val liftMs = MotionTokens.durationMs(MotionTokens.ICON_TAP_MS, settings.motionScale, reduceMotion)

    val maxPageFromPlacements = livePlacements.maxOfOrNull { it.page } ?: 0
    val pageCount = maxOf(layout.pageCount, maxPageFromPlacements + 1, 1)
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val scope = rememberCoroutineScope()

    val iconDp = settings.iconSize.homeDp.dp
    val defaultFolderName = stringResource(R.string.folder_default_name)

    // --- Drag & Popover State ---
    var rootOrigin by remember { mutableStateOf<Offset?>(null) }
    var rootSize by remember { mutableStateOf<IntSize?>(null) }
    val gridBoxes = remember { mutableStateMapOf<Int, Pair<Offset, IntSize>>() }
    var dockBox by remember { mutableStateOf<Pair<Offset, IntSize>?>(null) }

    var activeDrag by remember { mutableStateOf<ActiveDrag?>(null) }
    var hoverCell by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) } // page, col, row
    var hoverMergeTarget by remember { mutableStateOf<GridPlacement?>(null) }
    var hoverDockIdx by remember { mutableStateOf<Int?>(null) }
    var removeZoneArmed by remember { mutableStateOf(false) }
    var lastHopAt by remember { mutableLongStateOf(0L) }

    var popoverTarget by remember { mutableStateOf<Pair<AppInfo, Offset?>?>(null) }
    var editingApp by remember { mutableStateOf<AppInfo?>(null) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var selectedWidgetId by remember { mutableStateOf<String?>(null) }

    val touchSlopPx = remember(context, density) {
        maxOf(ViewConfiguration.get(context).scaledTouchSlop.toFloat(), with(density) { 12.dp.toPx() })
    }

    // Handle drag started straight out of App Drawer!
    LaunchedEffect(externalDragApp) {
        if (externalDragApp != null) {
            val (app, ptr) = externalDragApp
            activeDrag = ActiveDrag(
                sourceKind = DragSource.DRAWER_APP,
                placement = null,
                app = app,
                dockSlotKey = null,
                startPointer = ptr,
                pointer = ptr,
                movedBeyondSlop = true,
            )
            onConsumeExternalDrag()
        }
    }

    fun updateHoverTargets(drag: ActiveDrag, pointer: Offset) {
        val ro = rootOrigin
        val rs = rootSize
        val page = pagerState.currentPage
        val nowMs = SystemClock.elapsedRealtime()

        // Remove zone near very top of screen
        removeZoneArmed = if (ro != null && drag.sourceKind != DragSource.DRAWER_APP) {
            pointer.y < ro.y + with(density) { 82.dp.toPx() }
        } else false

        // Edge page hop
        if (ro != null && rs != null && nowMs - lastHopAt > 700) {
            val edge = with(density) { 46.dp.toPx() }
            when {
                pointer.x < ro.x + edge && page > 0 -> {
                    lastHopAt = nowMs
                    scope.launch { pagerState.animateScrollToPage(page - 1, animationSpec = tween(pageSnapMs)) }
                }
                pointer.x > ro.x + rs.width - edge && page < pageCount - 1 -> {
                    lastHopAt = nowMs
                    scope.launch { pagerState.animateScrollToPage(page + 1, animationSpec = tween(pageSnapMs)) }
                }
            }
        }

        // Check dock hit
        val db = dockBox
        if (db != null && settings.showDock && drag.app != null &&
            pointer.y >= db.first.y - with(density) { 14.dp.toPx() } &&
            pointer.y <= db.first.y + db.second.height + with(density) { 20.dp.toPx() } &&
            liveDockSlots.isNotEmpty()
        ) {
            val slotW = db.second.width.toFloat() / liveDockSlots.size.coerceAtLeast(1)
            val idx = ((pointer.x - db.first.x) / slotW).toInt().coerceIn(0, liveDockSlots.lastIndex)
            hoverDockIdx = idx
            hoverCell = null
            hoverMergeTarget = null
            return
        }
        hoverDockIdx = null

        val gb = gridBoxes[page] ?: return
        val cellW = gb.second.width.toFloat() / effectiveColumns
        val cellH = gb.second.height.toFloat() / effectiveRows
        val spanC = drag.placement?.spanCols ?: 1
        val spanR = drag.placement?.spanRows ?: 1
        val col = ((pointer.x - gb.first.x) / cellW).toInt().coerceIn(0, (effectiveColumns - spanC).coerceAtLeast(0))
        val row = ((pointer.y - gb.first.y) / cellH).toInt().coerceIn(0, (effectiveRows - spanR).coerceAtLeast(0))

        hoverCell = Triple(page, col, row)

        // Check if dragging an app onto another 1x1 app or folder for folder merge!
        if (drag.app != null && (drag.placement == null || drag.placement.kind == PlacementKind.APP)) {
            val hit = livePlacements.firstOrNull {
                it.page == page &&
                    it.id != drag.placement?.id &&
                    (it.kind == PlacementKind.APP || it.kind == PlacementKind.FOLDER) &&
                    col >= it.col && col < it.col + it.spanCols &&
                    row >= it.row && row < it.row + it.spanRows
            }
            hoverMergeTarget = hit
        } else {
            hoverMergeTarget = null
        }
    }

    fun finishDrag() {
        val drag = activeDrag ?: return
        val hapticsAllowed = settings.hapticsEnabled
        if (!drag.movedBeyondSlop && drag.app != null) {
            // Long-press app without drag -> anchored floating popover
            popoverTarget = drag.app to drag.startPointer
        } else if (!drag.movedBeyondSlop && drag.placement != null &&
            (drag.placement.kind == PlacementKind.BUILT_IN_WIDGET || drag.placement.kind == PlacementKind.HOST_WIDGET)
        ) {
            // Long-press widget without drag -> select directly on home for edge resize + floating action pill
            selectedWidgetId = drag.placement.id
        } else if (removeZoneArmed) {
            if (hapticsAllowed) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            drag.placement?.let { onRemovePlacement(it.id) }
            drag.dockSlotKey?.let { onUnpinDock(it) }
        } else if (hoverDockIdx != null && drag.app != null) {
            val dIdx = hoverDockIdx!!
            if (drag.sourceKind == DragSource.DOCK) {
                drag.dockSlotKey?.let { onMoveDockSlot(it, dIdx) }
            } else {
                val targetSlot = liveDockSlots.getOrNull(dIdx)
                if (targetSlot != null && liveDockSlots.size >= settings.dockSize) {
                    if (hapticsAllowed) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCreateFolderFromDock(drag.app.packageName, targetSlot, defaultFolderName)
                } else {
                    onPinToDock(drag.app.packageName)
                }
            }
        } else if (hoverMergeTarget != null && drag.app != null) {
            if (hapticsAllowed) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            val target = hoverMergeTarget!!
            if (drag.placement != null && drag.placement.kind == PlacementKind.APP) {
                onMergeGridIntoFolder(drag.placement.id, target.id, defaultFolderName)
            } else if (target.kind == PlacementKind.FOLDER) {
                onAddToFolderPlacement(drag.app.packageName, target.id)
            } else {
                onAddAppAtSlot(drag.app.packageName, target.page, target.col, target.row)
            }
        } else if (hoverCell != null) {
            val (p, c, r) = hoverCell!!
            when (drag.sourceKind) {
                DragSource.GRID -> drag.placement?.let { onMovePlacement(it.id, p, c, r) }
                DragSource.DRAWER_APP, DragSource.DOCK -> drag.app?.let { onAddAppAtSlot(it.packageName, p, c, r) }
            }
        }

        activeDrag = null
        hoverCell = null
        hoverMergeTarget = null
        hoverDockIdx = null
        removeZoneArmed = false
    }

    // Animated home blur & scale for frosted glass & interactive drawer / studio
    val blurDp by animateDpAsState(
        targetValue = if (settings.frostedGlass && (overlayActive || openFolderId != null || drawerPullFraction > 0.08f)) 16.dp else 0.dp,
        animationSpec = tween(220),
        label = "backdropBlur",
    )
    val studioScale by animateFloatAsState(
        targetValue = when {
            studioActive -> 0.50f
            editMode -> 0.86f
            else -> 1f - 0.07f * drawerPullFraction.coerceIn(0f, 1f)
        },
        animationSpec = tween(240),
        label = "homeScale",
    )
    val studioShiftY by animateFloatAsState(
        targetValue = if (studioActive) with(density) { (-145).dp.toPx() } else 0f,
        animationSpec = tween(240),
        label = "homeShiftY",
    )

    val swipeThresholdPx = with(density) { 56.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .onGloballyPositioned { coords ->
                val p = coords.positionInWindow()
                rootOrigin = Offset(p.x, p.y)
                rootSize = coords.size
            }
            // Pinch-in enters Home Edit Mode
            .pointerInput(editMode) {
                detectTransformGestures { _, _, zoom, _ ->
                    if (!editMode && zoom < 0.86f) {
                        if (settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSetEditMode(true)
                    } else if (editMode && zoom > 1.12f) {
                        onSetEditMode(false)
                    }
                }
            }
            // Interactive finger-tracking vertical swipe: up -> drawer, down -> swipeDownAction
            .pointerInput(activeDrag, editMode) {
                if (activeDrag != null || editMode) return@pointerInput
                var totalDy = 0f
                var swipingUp = false
                var downTriggered = false
                detectVerticalDragGestures(
                    onDragStart = {
                        totalDy = 0f
                        swipingUp = false
                        downTriggered = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        totalDy += dragAmount
                        if (totalDy < -12f) {
                            swipingUp = true
                            onDrawerPullDelta(-dragAmount)
                        } else if (!swipingUp && !downTriggered && totalDy > swipeThresholdPx) {
                            downTriggered = true
                            onSwipeDown()
                        }
                    },
                    onDragEnd = {
                        if (swipingUp) onDrawerPullRelease()
                    },
                    onDragCancel = {
                        if (swipingUp) onDrawerPullRelease()
                    },
                )
            }
            // Long-press empty space -> Home Edit Mode; double-tap -> configured action
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (selectedWidgetId != null) selectedWidgetId = null
                    else if (editMode) onSetEditMode(false)
                },
                onLongClick = {
                    selectedWidgetId = null
                    if (settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSetEditMode(!editMode)
                },
                onDoubleClick = when (settings.doubleTapAction) {
                    DoubleTapAction.NONE -> null
                    else -> onDoubleTapAction
                },
            ),
    ) {
        // --- Layer 0/1/2: Wallpaper + Girih + Contrast Scrim (blurred behind frosted sheets) ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blur(blurDp),
        ) {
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
                    if (settings.autoWallpaperScrim) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to colorScheme.background.copy(alpha = 0.52f),
                                            0.32f to Color.Transparent,
                                            0.68f to Color.Transparent,
                                            1.0f to colorScheme.background.copy(alpha = 0.58f),
                                        ),
                                    ),
                                ),
                        )
                    }
                }
            }

            if (settings.geometryEnabled && settings.girihWeight != GirihWeight.OFF) {
                GirihLayer(
                    modifier = Modifier.fillMaxSize(),
                    ink = colorScheme.onSurface,
                    alpha = settings.girihWeight.alpha,
                    pattern = settings.girihPattern,
                    spacing = 96.dp,
                )
            }
        }

        // --- Scaled Home Content (tracks drawer pull / edit mode / live studio preview) ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blur(blurDp)
                .graphicsLayer {
                    scaleX = studioScale
                    scaleY = studioScale
                    translationY = studioShiftY
                    alpha = (1f - 0.45f * drawerPullFraction.coerceIn(0f, 1f)).coerceIn(0.4f, 1f)
                },
        ) {
            val pageFlingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                snapAnimationSpec = if (settings.pageEffect == PageMotionEffect.SPRING && pageSnapMs > 0) {
                    spring<Float>(dampingRatio = 0.72f, stiffness = 380f)
                } else {
                    tween<Float>(durationMillis = pageSnapMs)
                },
            )
            HorizontalPager(
                state = pagerState,
                flingBehavior = pageFlingBehavior,
                userScrollEnabled = activeDrag == null,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val pageModifier = if (editMode) {
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                } else {
                    Modifier.fillMaxSize()
                }

                Column(
                    modifier = pageModifier
                        .widthIn(max = 680.dp)
                        .systemBarsPadding()
                        .padding(horizontal = 18.dp)
                        .padding(bottom = if (settings.showDock && !editMode) 128.dp else 90.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(if (settings.showStatusStrip && !editMode) 38.dp else 14.dp))

                    // --- Sparse Grid Canvas for this Page ---
                    val pageItems = remember(livePlacements, page, settings.showHomeClock) {
                        livePlacements.filter { it.page == page }
                            .filterNot { !settings.showHomeClock && it.kind == PlacementKind.BUILT_IN_WIDGET && it.key == BuiltInWidgetKind.HERO_CLOCK.name }
                    }
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                val p = coords.positionInWindow()
                                gridBoxes[page] = Offset(p.x, p.y) to coords.size
                            },
                    ) {
                        val cellW = maxWidth / effectiveColumns
                        val cellH = maxHeight / effectiveRows

                        // Subtle grid dots in Edit Mode so empty slots are visible
                        if (editMode) {
                            for (r in 0 until effectiveRows) {
                                for (c in 0 until effectiveColumns) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = cellW * c + cellW / 2 - 2.dp, y = cellH * r + cellH / 2 - 2.dp)
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(colorScheme.onSurfaceVariant),
                                    )
                                }
                            }
                        }

                        // Highlight drop slot when dragging
                        hoverCell?.let { (hp, hc, hr) ->
                            if (hp == page && activeDrag?.movedBeyondSlop == true) {
                                val spanC = activeDrag?.placement?.spanCols ?: 1
                                val spanR = activeDrag?.placement?.spanRows ?: 1
                                val isMerge = hoverMergeTarget != null
                                Box(
                                    modifier = Modifier
                                        .offset(x = cellW * hc + 4.dp, y = cellH * hr + 4.dp)
                                        .size(width = cellW * spanC - 8.dp, height = cellH * spanR - 8.dp)
                                        .border(
                                            width = if (isMerge) 2.dp else 1.5.dp,
                                            color = if (isMerge) colorScheme.onSurface else colorScheme.primary,
                                            shape = RoundedCornerShape(if (isMerge) 22.dp else 16.dp),
                                        ),
                                )
                            }
                        }

                        for (item in pageItems) {
                            val isDraggingThis = activeDrag?.placement?.id == item.id && activeDrag?.movedBeyondSlop == true
                            val itemMod = Modifier
                                .offset(x = cellW * item.col, y = cellH * item.row)
                                .size(width = cellW * item.spanCols, height = cellH * item.spanRows)
                                .padding(4.dp)
                                .alpha(if (isDraggingThis) 0.22f else 1f)

                            when (item.kind) {
                                PlacementKind.APP -> {
                                    val app = byPkg[item.key]
                                    if (app != null && app.packageName !in layout.hidden) {
                                        var cellWin by remember { mutableStateOf<Offset?>(null) }
                                        var lastLongPressAt by remember { mutableLongStateOf(0L) }
                                        Box(
                                            modifier = itemMod
                                                .onGloballyPositioned { coords ->
                                                    val p = coords.positionInWindow()
                                                    cellWin = Offset(p.x + coords.size.width / 2f, p.y + coords.size.height / 2f)
                                                }
                                                .pointerInput(item.id, app.packageName, settings.iconSwipeAction) {
                                                    if (settings.iconSwipeAction == IconSwipeAction.NONE) return@pointerInput
                                                    var swipeDy = 0f
                                                    var swipedUp = false
                                                    detectVerticalDragGestures(
                                                        onDragStart = {
                                                            swipeDy = 0f
                                                            swipedUp = false
                                                        },
                                                        onVerticalDrag = { _, dragAmount ->
                                                            if (activeDrag != null) return@detectVerticalDragGestures
                                                            swipeDy += dragAmount
                                                            if (!swipedUp && swipeDy < -with(density) { 28.dp.toPx() }) {
                                                                swipedUp = true
                                                                if (settings.hapticsEnabled) {
                                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                }
                                                                when (settings.iconSwipeAction) {
                                                                    IconSwipeAction.POPUP -> popoverTarget = app to cellWin
                                                                    IconSwipeAction.APP_INFO -> onOpenAppInfo(app.packageName)
                                                                    IconSwipeAction.NONE -> Unit
                                                                }
                                                            }
                                                        },
                                                    )
                                                }
                                                .pointerInput(item.id, app.packageName) {
                                                    var ptr = Offset.Zero
                                                    detectDragGesturesAfterLongPress(
                                                        onDragStart = { _ ->
                                                            lastLongPressAt = SystemClock.elapsedRealtime()
                                                            if (settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            val p = (cellWin ?: Offset.Zero)
                                                            ptr = p
                                                            activeDrag = ActiveDrag(
                                                                sourceKind = DragSource.GRID,
                                                                placement = item,
                                                                app = app,
                                                                dockSlotKey = null,
                                                                startPointer = p,
                                                                pointer = p,
                                                                movedBeyondSlop = false,
                                                            )
                                                        },
                                                        onDrag = { _, amount ->
                                                            ptr += amount
                                                            val cur = activeDrag ?: return@detectDragGesturesAfterLongPress
                                                            val moved = cur.movedBeyondSlop || (ptr - cur.startPointer).getDistance() > touchSlopPx
                                                            val updated = cur.copy(pointer = ptr, movedBeyondSlop = moved)
                                                            activeDrag = updated
                                                            if (moved) updateHoverTargets(updated, ptr)
                                                        },
                                                        onDragEnd = { finishDrag() },
                                                        onDragCancel = {
                                                            activeDrag = null
                                                            hoverCell = null
                                                            hoverMergeTarget = null
                                                            hoverDockIdx = null
                                                            removeZoneArmed = false
                                                        },
                                                    )
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            AppIconCell(
                                                app = app,
                                                iconSize = iconDp,
                                                iconShape = settings.iconShape,
                                                showLabel = settings.showLabels,
                                                badgeCount = if (settings.notificationBadgesEnabled) liveCounts[app.packageName] ?: 0 else 0,
                                                badgeStyle = settings.badgeStyle,
                                                tapEffect = settings.iconTapEffect,
                                                tapMs = liftMs,
                                                onClick = {
                                                    if (SystemClock.elapsedRealtime() - lastLongPressAt > 400L) {
                                                        onAppClick(app.packageName)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }

                                PlacementKind.FOLDER -> {
                                    val folder = folderById[item.key]
                                    if (folder != null) {
                                        var cellWin by remember { mutableStateOf<Offset?>(null) }
                                        Box(
                                            modifier = itemMod
                                                .onGloballyPositioned { coords ->
                                                    val p = coords.positionInWindow()
                                                    cellWin = Offset(p.x + coords.size.width / 2f, p.y + coords.size.height / 2f)
                                                }
                                                .pointerInput(item.id) {
                                                    var ptr = Offset.Zero
                                                    detectDragGesturesAfterLongPress(
                                                        onDragStart = {
                                                            if (settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            val p = cellWin ?: Offset.Zero
                                                            ptr = p
                                                            activeDrag = ActiveDrag(
                                                                sourceKind = DragSource.GRID,
                                                                placement = item,
                                                                app = null,
                                                                dockSlotKey = null,
                                                                startPointer = p,
                                                                pointer = p,
                                                                movedBeyondSlop = true,
                                                            )
                                                        },
                                                        onDrag = { _, amount ->
                                                            ptr += amount
                                                            val cur = activeDrag ?: return@detectDragGesturesAfterLongPress
                                                            val updated = cur.copy(pointer = ptr, movedBeyondSlop = true)
                                                            activeDrag = updated
                                                            updateHoverTargets(updated, ptr)
                                                        },
                                                        onDragEnd = { finishDrag() },
                                                        onDragCancel = { activeDrag = null },
                                                    )
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            GridFolderTile(
                                                folder = folder,
                                                byPkg = byPkg,
                                                iconSize = iconDp,
                                                iconShape = settings.iconShape,
                                                showLabel = settings.showLabels,
                                                counts = if (settings.notificationBadgesEnabled) liveCounts else emptyMap(),
                                                badgeStyle = settings.badgeStyle,
                                                onClick = { openFolderId = folder.id },
                                            )
                                        }
                                    }
                                }

                                PlacementKind.BUILT_IN_WIDGET, PlacementKind.HOST_WIDGET -> {
                                    if (settings.showWidgets || item.kind == PlacementKind.HOST_WIDGET) {
                                        var cellWin by remember { mutableStateOf<Offset?>(null) }
                                        val isSelectedWidget = selectedWidgetId == item.id
                                        Box(
                                            modifier = itemMod
                                                .onGloballyPositioned { coords ->
                                                    val p = coords.positionInWindow()
                                                    cellWin = Offset(p.x + coords.size.width / 2f, p.y + coords.size.height / 2f)
                                                }
                                                .pointerInput(item.id) {
                                                    var ptr = Offset.Zero
                                                    detectDragGesturesAfterLongPress(
                                                        onDragStart = {
                                                            selectedWidgetId = null
                                                            if (settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            val p = cellWin ?: Offset.Zero
                                                            ptr = p
                                                            activeDrag = ActiveDrag(
                                                                sourceKind = DragSource.GRID,
                                                                placement = item,
                                                                app = null,
                                                                dockSlotKey = null,
                                                                startPointer = p,
                                                                pointer = p,
                                                                movedBeyondSlop = false,
                                                            )
                                                        },
                                                        onDrag = { _, amount ->
                                                            ptr += amount
                                                            val cur = activeDrag ?: return@detectDragGesturesAfterLongPress
                                                            val moved = cur.movedBeyondSlop || (ptr - cur.startPointer).getDistance() > touchSlopPx
                                                            val updated = cur.copy(pointer = ptr, movedBeyondSlop = moved)
                                                            activeDrag = updated
                                                            if (moved) updateHoverTargets(updated, ptr)
                                                        },
                                                        onDragEnd = { finishDrag() },
                                                        onDragCancel = {
                                                            activeDrag = null
                                                            hoverCell = null
                                                            hoverMergeTarget = null
                                                            hoverDockIdx = null
                                                            removeZoneArmed = false
                                                        },
                                                    )
                                                },
                                        ) {
                                            GridWidgetCard(
                                                placement = item,
                                                layout = layout,
                                                settings = settings,
                                                now = now,
                                                today = today,
                                                battery = liveBattery,
                                                network = liveNetwork,
                                                reduceMotion = reduceMotion,
                                                editMode = editMode,
                                                selected = isSelectedWidget,
                                                appWidgetHost = appWidgetHost,
                                                appWidgetManager = appWidgetManager,
                                                onSelect = { selectedWidgetId = item.id },
                                                onOpenSearchDrawer = { onOpenDrawer(true) },
                                                onOpenCustomizeStudio = onOpenCustomizeStudio,
                                                onSaveQuickNote = onSaveQuickNote,
                                                onRequestCalendarPermission = onRequestCalendarPermission,
                                                onPickPhotoForWidget = onPickPhotoForWidget,
                                                onOpenNotificationAccess = onOpenNotificationAccess,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // --- Direct On-Home Widget Resize Handles & Floating Pill Toolbar ---
                        val selWidget = pageItems.firstOrNull {
                            it.id == selectedWidgetId &&
                                (it.kind == PlacementKind.BUILT_IN_WIDGET || it.kind == PlacementKind.HOST_WIDGET)
                        }
                        if (selWidget != null) {
                            WidgetOnHomeResizeOverlay(
                                placement = selWidget,
                                allPlacements = livePlacements,
                                layout = layout,
                                settings = settings,
                                gridCols = effectiveColumns,
                                gridRows = effectiveRows,
                                cellW = cellW,
                                cellH = cellH,
                                hapticsEnabled = settings.hapticsEnabled,
                                onResizeCommit = { c, r, w, h -> onResizePlacement(selWidget.id, c, r, w, h) },
                                onCycleBg = {
                                    val cur = layout.widgetBgOverrides[selWidget.id] ?: WidgetBgOverride.INHERIT
                                    val next = when (cur) {
                                        WidgetBgOverride.INHERIT -> if (settings.widgetBackground == WidgetBackground.TRANSPARENT) WidgetBgOverride.SOFT_SCRIM else WidgetBgOverride.TRANSPARENT
                                        WidgetBgOverride.TRANSPARENT -> WidgetBgOverride.SOFT_SCRIM
                                        WidgetBgOverride.SOFT_SCRIM -> WidgetBgOverride.SOLID_CARD
                                        WidgetBgOverride.SOLID_CARD -> WidgetBgOverride.TRANSPARENT
                                    }
                                    onSetWidgetBgOverride(selWidget.id, next)
                                },
                                onCycleSkin = {
                                    val cur = layout.widgetSkinOverrides[selWidget.id]
                                    val order = listOf<WidgetSkin?>(null) + WidgetSkin.entries
                                    val idx = order.indexOf(cur)
                                    val next = order[(idx + 1) % order.size]
                                    onSetWidgetSkinOverride(selWidget.id, next)
                                },
                                onCustomize = {
                                    if (selWidget.key == BuiltInWidgetKind.PHOTOS.name) {
                                        onPickPhotoForWidget(selWidget.id)
                                    } else {
                                        selectedWidgetId = null
                                        onOpenCustomizeStudio(1)
                                    }
                                },
                                onRemove = {
                                    selectedWidgetId = null
                                    onRemovePlacement(selWidget.id)
                                },
                                onDone = { selectedWidgetId = null },
                            )
                        }
                    }
                }
            }

            // Full-width Dual-SIM Status Topbar
            if (settings.showStatusStrip && !editMode) {
                StatusStrip(
                    battery = battery,
                    network = network,
                    simSlots = simSlots,
                    hasPhonePermission = hasPhonePermission,
                    showSimStatus = settings.showStatusSim,
                    showClock = settings.showStatusClock,
                    showNetworkSpeed = settings.showStatusNetworkSpeed,
                    clockTimeFormat = settings.clockTimeFormat,
                    onRequestPhonePermission = onRequestPhonePermission,
                    onOpenControlCenter = onSwipeDown,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 6.dp, start = 20.dp, end = 20.dp),
                )
            }

            // Bottom chrome: Page Dots + Opt-in All Apps Pill + Optional Dock Search + Interactive Dock
            if (!editMode) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (pageCount > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(pageCount) { index ->
                                val active = index == pagerState.currentPage
                                Box(
                                    modifier = Modifier
                                        .size(if (active) 8.dp else 5.dp)
                                        .clip(CircleShape)
                                        .background(if (active) colorScheme.onSurface else colorScheme.onSurfaceVariant),
                                )
                            }
                        }
                    }

                    if (settings.showAllAppsButton) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.surfaceContainerHigh.copy(alpha = if (settings.frostedGlass) DesignTokens.FrostedSurfaceAlpha else 0.96f),
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onOpenDrawer(false) },
                        ) {
                            Text(
                                text = stringResource(R.string.all_apps),
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            )
                        }
                    }

                    if (settings.showDock && settings.dockSearchBar) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colorScheme.surfaceContainerHigh.copy(alpha = if (settings.frostedGlass) DesignTokens.FrostedSurfaceAlpha else 0.96f),
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenDrawer(true) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                TauncherIcon(TauncherGlyph.SEARCH, tint = colorScheme.onSurfaceVariant, size = 16.dp)
                                Text(
                                    text = stringResource(R.string.search_apps),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (settings.showDock && liveDockSlots.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(DesignTokens.DockCorner),
                            color = colorScheme.surfaceContainerHigh.copy(alpha = if (settings.frostedGlass) DesignTokens.FrostedSurfaceAlpha else 0.96f),
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coords ->
                                    val p = coords.positionInWindow()
                                    dockBox = Offset(p.x, p.y) to coords.size
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                liveDockSlots.forEachIndexed { idx, slotKey ->
                                    val isHoverSlot = hoverDockIdx == idx
                                    val slotMod = Modifier
                                        .clip(CircleShape)
                                        .then(
                                            if (isHoverSlot) Modifier.border(1.5.dp, colorScheme.onSurface, CircleShape) else Modifier,
                                        )
                                        .padding(4.dp)

                                    if (DockSlotCodec.isFolder(slotKey)) {
                                        val fid = DockSlotCodec.folderId(slotKey)
                                        val folder = folderById[fid]
                                        if (folder != null) {
                                            Box(
                                                modifier = slotMod.clickable { openFolderId = folder.id },
                                            ) {
                                                FolderPreviewIcon(
                                                    folder = folder,
                                                    byPkg = byPkg,
                                                    size = 44.dp,
                                                    shape = settings.iconShape,
                                                )
                                            }
                                        }
                                    } else {
                                        val app = byPkg[slotKey]
                                        if (app != null) {
                                            var slotWin by remember { mutableStateOf<Offset?>(null) }
                                            var dockLongPressAt by remember { mutableLongStateOf(0L) }
                                            Box(
                                                modifier = slotMod
                                                    .onGloballyPositioned { coords ->
                                                        val p = coords.positionInWindow()
                                                        slotWin = Offset(p.x + coords.size.width / 2f, p.y)
                                                    }
                                                    .pointerInput(slotKey, settings.iconSwipeAction) {
                                                        if (settings.iconSwipeAction == IconSwipeAction.NONE) return@pointerInput
                                                        var swipeDy = 0f
                                                        var swipedUp = false
                                                        detectVerticalDragGestures(
                                                            onDragStart = {
                                                                swipeDy = 0f
                                                                swipedUp = false
                                                            },
                                                            onVerticalDrag = { _, dragAmount ->
                                                                if (activeDrag != null) return@detectVerticalDragGestures
                                                                swipeDy += dragAmount
                                                                if (!swipedUp && swipeDy < -with(density) { 28.dp.toPx() }) {
                                                                    swipedUp = true
                                                                    if (settings.hapticsEnabled) {
                                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                    }
                                                                    when (settings.iconSwipeAction) {
                                                                        IconSwipeAction.POPUP -> popoverTarget = app to slotWin
                                                                        IconSwipeAction.APP_INFO -> onOpenAppInfo(app.packageName)
                                                                        IconSwipeAction.NONE -> Unit
                                                                    }
                                                                }
                                                            },
                                                        )
                                                    }
                                                    .pointerInput(slotKey) {
                                                        var ptr = Offset.Zero
                                                        detectDragGesturesAfterLongPress(
                                                            onDragStart = {
                                                                dockLongPressAt = SystemClock.elapsedRealtime()
                                                                if (settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                val p = slotWin ?: Offset.Zero
                                                                ptr = p
                                                                activeDrag = ActiveDrag(
                                                                    sourceKind = DragSource.DOCK,
                                                                    placement = null,
                                                                    app = app,
                                                                    dockSlotKey = slotKey,
                                                                    startPointer = p,
                                                                    pointer = p,
                                                                    movedBeyondSlop = false,
                                                                )
                                                            },
                                                            onDrag = { _, amount ->
                                                                ptr += amount
                                                                val cur = activeDrag ?: return@detectDragGesturesAfterLongPress
                                                                val moved = cur.movedBeyondSlop || (ptr - cur.startPointer).getDistance() > touchSlopPx
                                                                val updated = cur.copy(pointer = ptr, movedBeyondSlop = moved)
                                                                activeDrag = updated
                                                                if (moved) updateHoverTargets(updated, ptr)
                                                            },
                                                            onDragEnd = { finishDrag() },
                                                            onDragCancel = { activeDrag = null },
                                                        )
                                                    }
                                                    .clickable {
                                                        if (SystemClock.elapsedRealtime() - dockLongPressAt > 400L) {
                                                            onAppClick(app.packageName)
                                                        }
                                                    },
                                            ) {
                                                AppIconWithBadge(
                                                    app = app,
                                                    size = 44.dp,
                                                    shape = settings.iconShape,
                                                    badgeCount = if (settings.notificationBadgesEnabled) liveCounts[app.packageName] ?: 0 else 0,
                                                    badgeStyle = settings.badgeStyle,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- Drag Remove Zone Top Pill ---
        if (activeDrag?.movedBeyondSlop == true && activeDrag?.sourceKind != DragSource.DRAWER_APP) {
            Surface(
                shape = CircleShape,
                color = if (removeZoneArmed) colorScheme.errorContainer else colorScheme.surfaceContainerHigh.copy(alpha = if (settings.frostedGlass) 0.94f else 0.98f),
                contentColor = if (removeZoneArmed) colorScheme.onErrorContainer else colorScheme.onSurface,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp)
                    .zIndex(25f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TauncherIcon(TauncherGlyph.TRASH, tint = if (removeZoneArmed) colorScheme.onErrorContainer else colorScheme.onSurface, size = 15.dp)
                    Text(stringResource(R.string.release_to_remove), style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // --- Lifted Drag Floating Preview (fires IMMEDIATELY on long-press!) ---
        val dragState = activeDrag
        val rootAt = rootOrigin
        if (dragState != null && rootAt != null) {
            val dragScale by animateFloatAsState(
                targetValue = 1.18f,
                animationSpec = if (liftMs == 0) tween(0) else spring(dampingRatio = 0.72f, stiffness = 520f),
                label = "dragLift",
            )
            val half = with(density) { (iconDp / 2).toPx() }
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = dragState.pointer.x - rootAt.x - half
                        translationY = dragState.pointer.y - rootAt.y - half
                        scaleX = dragScale
                        scaleY = dragScale
                        shadowElevation = 12.dp.toPx()
                    }
                    .zIndex(30f),
            ) {
                when {
                    dragState.app != null -> AppIcon(app = dragState.app, size = iconDp, shape = settings.iconShape)
                    dragState.placement?.kind == PlacementKind.FOLDER -> {
                        folderById[dragState.placement.key]?.let {
                            FolderPreviewIcon(it, byPkg, iconDp, settings.iconShape)
                        }
                    }
                    dragState.placement != null -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Box(modifier = Modifier.padding(12.dp)) {
                                TauncherIcon(TauncherGlyph.WIDGETS, tint = colorScheme.onSurface, size = 24.dp)
                            }
                        }
                    }
                }
            }
        }

        // --- Home Edit Mode Top Page Bar + Bottom Quick Bar ---
        if (editMode && !studioActive) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (pageCount > 1) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surfaceContainerHigh,
                        modifier = Modifier.clickable { onSetPageCount(pageCount - 1) },
                    ) {
                        Text(stringResource(R.string.edit_remove_page), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / $pageCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                if (pageCount < 8) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surfaceContainerHigh,
                        modifier = Modifier.clickable { onSetPageCount(pageCount + 1) },
                    ) {
                        Text(stringResource(R.string.edit_add_page), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(26.dp),
                color = colorScheme.surface.copy(alpha = if (settings.frostedGlass) DesignTokens.StudioSurfaceAlpha else 0.97f),
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EditBarAction(TauncherGlyph.WIDGETS, stringResource(R.string.edit_widgets)) { onOpenWidgetPicker() }
                    EditBarAction(TauncherGlyph.CUSTOMIZE, stringResource(R.string.edit_studio)) { onOpenCustomizeStudio(0) }
                    EditBarAction(TauncherGlyph.WALLPAPER, stringResource(R.string.settings_wallpaper)) { onOpenWallpaperPicker() }
                    EditBarAction(TauncherGlyph.SETTINGS, stringResource(R.string.edit_advanced)) { onOpenAdvancedSettings() }
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.onSurface,
                        contentColor = colorScheme.surface,
                        modifier = Modifier.clickable { onSetEditMode(false) },
                    ) {
                        Text(
                            text = stringResource(R.string.done),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        // --- Anchored App Context Popover ---
        popoverTarget?.let { (app, anchor) ->
            val onHome = liveHomeApps.any { it.packageName == app.packageName }
            val onDock = liveDockSlots.any { it == app.packageName }
            AppContextPopover(
                app = app,
                anchorWindow = anchor,
                onHome = onHome,
                onDock = onDock,
                isHidden = false,
                showHideAction = false,
                frosted = settings.frostedGlass,
                notificationPreview = if (settings.showNotificationPreview) livePreviews[app.packageName] else null,
                folders = layout.folders,
                categoryOverride = layout.categoryOverrides[app.packageName],
                onSetCategoryOverride = { cat ->
                    onSetCategoryOverride(app.packageName, cat)
                },
                onDismiss = { popoverTarget = null },
                onLaunchShortcut = { item ->
                    popoverTarget = null
                    onLaunchShortcut(item)
                },
                onToggleHome = {
                    if (onHome) onRemoveFromHome(app.packageName)
                    popoverTarget = null
                },
                onToggleDock = {
                    if (onDock) onUnpinDock(app.packageName) else onPinToDock(app.packageName)
                    popoverTarget = null
                },
                onToggleHidden = { popoverTarget = null },
                onCreateFolder = { name ->
                    onCreateFolder(name, app.packageName)
                    popoverTarget = null
                },
                onAddToFolder = { fid ->
                    onAddToFolder(fid, app.packageName)
                    popoverTarget = null
                },
                onEditApp = {
                    popoverTarget = null
                    editingApp = app
                },
                onAppInfo = {
                    popoverTarget = null
                    onOpenAppInfo(app.packageName)
                },
                onUninstall = {
                    popoverTarget = null
                    onUninstallApp(app.packageName)
                },
            )
        }

        // --- Per-App Edit Dialog ---
        editingApp?.let { app ->
            EditAppDialog(
                app = app,
                currentCustomLabel = layout.customLabels[app.packageName],
                currentCustomIcon = layout.customIcons[app.packageName],
                installedPacks = livePacks,
                loadPackDrawables = loadPackDrawables,
                onDismiss = { editingApp = null },
                onSave = { lbl, ic -> onSaveAppEdits(app.packageName, lbl, ic) },
            )
        }

        // --- Frosted Home Folder Overlay ---
        openFolderId?.let { id ->
            val folder = folderById[id]
            if (folder == null) {
                openFolderId = null
            } else {
                HomeFolderOverlay(
                    folder = folder,
                    allApps = liveAll,
                    iconSize = iconDp,
                    iconShape = settings.iconShape,
                    frosted = settings.frostedGlass,
                    folderEffect = settings.folderEffect,
                    folderAnimMs = MotionTokens.durationMs(MotionTokens.FOLDER_MS, settings.motionScale, reduceMotion),
                    counts = if (settings.notificationBadgesEnabled) liveCounts else emptyMap(),
                    badgeStyle = settings.badgeStyle,
                    onDismiss = { openFolderId = null },
                    onAppClick = { pkg ->
                        openFolderId = null
                        onAppClick(pkg)
                    },
                    onRemoveApp = { pkg -> onRemoveFromFolder(folder.id, pkg) },
                    onRename = { newName -> onRenameFolder(folder.id, newName) },
                    onReorder = { fromIdx, toIdx -> onReorderFolderApps(folder.id, fromIdx, toIdx) },
                )
            }
        }
    }
}

@Composable
private fun WidgetOnHomeResizeOverlay(
    placement: GridPlacement,
    allPlacements: List<GridPlacement>,
    layout: HomeLayout,
    settings: LauncherSettings,
    gridCols: Int,
    gridRows: Int,
    cellW: Dp,
    cellH: Dp,
    hapticsEnabled: Boolean,
    onResizeCommit: (col: Int, row: Int, spanCols: Int, spanRows: Int) -> Unit,
    onCycleBg: () -> Unit,
    onCycleSkin: () -> Unit,
    onCustomize: () -> Unit,
    onRemove: () -> Unit,
    onDone: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val cellWPx = with(density) { cellW.toPx() }.coerceAtLeast(1f)
    val cellHPx = with(density) { cellH.toPx() }.coerceAtLeast(1f)

    var previewCol by remember(placement.id, placement.col) { mutableStateOf(placement.col) }
    var previewRow by remember(placement.id, placement.row) { mutableStateOf(placement.row) }
    var previewSpanC by remember(placement.id, placement.spanCols) { mutableStateOf(placement.spanCols) }
    var previewSpanR by remember(placement.id, placement.spanRows) { mutableStateOf(placement.spanRows) }

    fun tryUpdate(nc: Int, nr: Int, nw: Int, nh: Int) {
        val w = nw.coerceIn(1, gridCols)
        val h = nh.coerceIn(1, gridRows)
        val c = nc.coerceIn(0, (gridCols - w).coerceAtLeast(0))
        val r = nr.coerceIn(0, (gridRows - h).coerceAtLeast(0))
        if (c == previewCol && r == previewRow && w == previewSpanC && h == previewSpanR) return
        if (HomeOrderLogic.canPlace(allPlacements, placement.page, c, r, w, h, gridCols, gridRows, ignoreId = placement.id)) {
            previewCol = c
            previewRow = r
            previewSpanC = w
            previewSpanR = h
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val boxOffsetX = cellW * previewCol
    val boxOffsetY = cellH * previewRow
    val boxW = cellW * previewSpanC
    val boxH = cellH * previewSpanR

    Box(
        modifier = Modifier
            .offset(x = boxOffsetX, y = boxOffsetY)
            .size(width = boxW, height = boxH)
            .padding(2.dp)
            .border(1.8.dp, cs.onSurface, RoundedCornerShape(DesignTokens.WidgetCorner))
            .zIndex(20f),
    ) {
        // Right edge handle
        ResizeHandlePill(
            horizontal = false,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 8.dp)
                .pointerInput(placement.id, placement.col, placement.spanCols) {
                    var acc = 0f
                    detectDragGestures(
                        onDragStart = { acc = 0f },
                        onDrag = { _, dragAmount ->
                            acc += dragAmount.x
                            val dc = (acc / cellWPx).roundToInt()
                            tryUpdate(previewCol, previewRow, placement.spanCols + dc, previewSpanR)
                        },
                        onDragEnd = { onResizeCommit(previewCol, previewRow, previewSpanC, previewSpanR) },
                    )
                },
        )
        // Left edge handle
        ResizeHandlePill(
            horizontal = false,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-8).dp)
                .pointerInput(placement.id, placement.col, placement.spanCols) {
                    var acc = 0f
                    detectDragGestures(
                        onDragStart = { acc = 0f },
                        onDrag = { _, dragAmount ->
                            acc += dragAmount.x
                            val dc = (acc / cellWPx).roundToInt()
                            val rightEdge = placement.col + placement.spanCols
                            val nextCol = (placement.col + dc).coerceIn(0, rightEdge - 1)
                            tryUpdate(nextCol, previewRow, rightEdge - nextCol, previewSpanR)
                        },
                        onDragEnd = { onResizeCommit(previewCol, previewRow, previewSpanC, previewSpanR) },
                    )
                },
        )
        // Bottom edge handle
        ResizeHandlePill(
            horizontal = true,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 8.dp)
                .pointerInput(placement.id, placement.row, placement.spanRows) {
                    var acc = 0f
                    detectDragGestures(
                        onDragStart = { acc = 0f },
                        onDrag = { _, dragAmount ->
                            acc += dragAmount.y
                            val dr = (acc / cellHPx).roundToInt()
                            tryUpdate(previewCol, previewRow, previewSpanC, placement.spanRows + dr)
                        },
                        onDragEnd = { onResizeCommit(previewCol, previewRow, previewSpanC, previewSpanR) },
                    )
                },
        )
        // Top edge handle
        ResizeHandlePill(
            horizontal = true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-8).dp)
                .pointerInput(placement.id, placement.row, placement.spanRows) {
                    var acc = 0f
                    detectDragGestures(
                        onDragStart = { acc = 0f },
                        onDrag = { _, dragAmount ->
                            acc += dragAmount.y
                            val dr = (acc / cellHPx).roundToInt()
                            val bottomEdge = placement.row + placement.spanRows
                            val nextRow = (placement.row + dr).coerceIn(0, bottomEdge - 1)
                            tryUpdate(previewCol, nextRow, previewSpanC, bottomEdge - nextRow)
                        },
                        onDragEnd = { onResizeCommit(previewCol, previewRow, previewSpanC, previewSpanR) },
                    )
                },
        )
    }

    // Floating quick-action toolbar right above or below the selected widget
    val placeBelow = previewRow == 0
    val toolbarY = if (placeBelow) (boxOffsetY + boxH + 10.dp) else (boxOffsetY - 46.dp).coerceAtLeast(0.dp)
    val bgOverride = layout.widgetBgOverrides[placement.id] ?: WidgetBgOverride.INHERIT
    val effectiveBg = when (bgOverride) {
        WidgetBgOverride.INHERIT -> settings.widgetBackground
        WidgetBgOverride.TRANSPARENT -> WidgetBackground.TRANSPARENT
        WidgetBgOverride.SOFT_SCRIM -> WidgetBackground.SOFT_SCRIM
        WidgetBgOverride.SOLID_CARD -> WidgetBackground.SOLID_CARD
    }
    val bgText = when (effectiveBg) {
        WidgetBackground.TRANSPARENT -> stringResource(R.string.widget_bg_off_short)
        WidgetBackground.SOFT_SCRIM -> stringResource(R.string.widget_bg_soft_short)
        WidgetBackground.SOLID_CARD -> stringResource(R.string.widget_bg_solid_short)
    }
    val skinText = (layout.widgetSkinOverrides[placement.id] ?: settings.widgetSkin).label

    Surface(
        shape = CircleShape,
        color = cs.surface.copy(alpha = if (settings.frostedGlass) DesignTokens.StudioSurfaceAlpha else 0.97f),
        border = BorderStroke(1.dp, cs.outlineVariant),
        shadowElevation = 6.dp,
        modifier = Modifier
            .offset(x = 4.dp, y = toolbarY)
            .zIndex(25f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = cs.surfaceContainerHigh,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onCycleBg),
            ) {
                Text(
                    text = bgText,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            if (placement.kind == PlacementKind.BUILT_IN_WIDGET) {
                Surface(
                    shape = CircleShape,
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onCycleSkin),
                ) {
                    Text(
                        text = skinText,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Box(modifier = Modifier.clip(CircleShape).clickable(onClick = onCustomize).padding(4.dp)) {
                TauncherIcon(TauncherGlyph.EDIT, tint = cs.onSurface, size = 15.dp)
            }
            Box(modifier = Modifier.clip(CircleShape).clickable(onClick = onRemove).padding(4.dp)) {
                TauncherIcon(TauncherGlyph.TRASH, tint = cs.onSurface, size = 15.dp)
            }
            Surface(
                shape = CircleShape,
                color = cs.onSurface,
                contentColor = cs.surface,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onDone),
            ) {
                Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) {
                    TauncherIcon(TauncherGlyph.CHECK, tint = cs.surface, size = 14.dp)
                }
            }
        }
    }
}

@Composable
private fun ResizeHandlePill(
    horizontal: Boolean,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = modifier.size(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = cs.onSurface,
            border = BorderStroke(1.5.dp, cs.surface),
            modifier = Modifier.size(
                width = if (horizontal) 22.dp else 7.dp,
                height = if (horizontal) 7.dp else 22.dp,
            ),
        ) {}
    }
}

private enum class DragSource { GRID, DOCK, DRAWER_APP }

private data class ActiveDrag(
    val sourceKind: DragSource,
    val placement: GridPlacement?,
    val app: AppInfo?,
    val dockSlotKey: String?,
    val startPointer: Offset,
    val pointer: Offset,
    val movedBeyondSlop: Boolean,
)

@Composable
private fun EditBarAction(glyph: TauncherGlyph, label: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TauncherIcon(glyph, tint = cs.onSurface, size = 20.dp)
        Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
    }
}

@Composable
private fun GridFolderTile(
    folder: HomeFolder,
    byPkg: Map<String, AppInfo>,
    iconSize: Dp,
    iconShape: IconShape,
    showLabel: Boolean,
    counts: Map<String, Int>,
    badgeStyle: BadgeStyle,
    onClick: () -> Unit,
) {
    val totalBadge = folder.packages.sumOf { counts[it] ?: 0 }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            FolderPreviewIcon(folder = folder, byPkg = byPkg, size = iconSize, shape = iconShape)
            if (totalBadge > 0) {
                BadgeOverlay(
                    count = totalBadge,
                    style = badgeStyle,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FolderPreviewIcon(
    folder: HomeFolder,
    byPkg: Map<String, AppInfo>,
    size: Dp,
    shape: IconShape,
) {
    val cs = MaterialTheme.colorScheme
    val previewApps = remember(folder.packages, byPkg) {
        folder.packages.mapNotNull { byPkg[it] }.take(4)
    }
    val miniSize = (size - 12.dp) / 2f
    Surface(
        shape = RoundedCornerShape(DesignTokens.IconCorner),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier.size(size),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                previewApps.getOrNull(0)?.let { AppIcon(it, miniSize, shape) } ?: Spacer(Modifier.size(miniSize))
                previewApps.getOrNull(1)?.let { AppIcon(it, miniSize, shape) } ?: Spacer(Modifier.size(miniSize))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                previewApps.getOrNull(2)?.let { AppIcon(it, miniSize, shape) } ?: Spacer(Modifier.size(miniSize))
                previewApps.getOrNull(3)?.let { AppIcon(it, miniSize, shape) } ?: Spacer(Modifier.size(miniSize))
            }
        }
    }
}

@Composable
private fun HomeFolderOverlay(
    folder: HomeFolder,
    allApps: List<AppInfo>,
    iconSize: Dp,
    iconShape: IconShape,
    frosted: Boolean,
    folderEffect: FolderMotionEffect,
    folderAnimMs: Int,
    counts: Map<String, Int>,
    badgeStyle: BadgeStyle,
    onDismiss: () -> Unit,
    onAppClick: (String) -> Unit,
    onRemoveApp: (String) -> Unit,
    onRename: (String) -> Unit,
    onReorder: (Int, Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val byPkg = remember(allApps) { allApps.associateBy { it.packageName } }
    val folderApps = remember(folder.packages, byPkg) { folder.packages.mapNotNull { byPkg[it] } }
    var renaming by remember(folder.id) { mutableStateOf(false) }
    var draftName by remember(folder.id, folder.name) { mutableStateOf(folder.name) }
    var entered by remember(folder.id) { mutableStateOf(folderAnimMs == 0) }
    LaunchedEffect(folder.id) { entered = true }
    val animFrac by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (folderAnimMs == 0) tween(0) else spring(dampingRatio = 0.82f, stiffness = 380f),
        label = "folderEnter",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.scrim.copy(alpha = 0.38f * animFrac))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = cs.surface.copy(alpha = if (frosted) DesignTokens.StudioSurfaceAlpha else 0.96f),
            border = BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .graphicsLayer {
                    alpha = animFrac
                    if (folderEffect == FolderMotionEffect.SCALE) {
                        val s = 0.86f + 0.14f * animFrac
                        scaleX = s
                        scaleY = s
                    }
                }
                .clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (renaming) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draftName,
                            onValueChange = { draftName = it },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = {
                            val clean = draftName.trim()
                            if (clean.isNotEmpty()) onRename(clean)
                            renaming = false
                        }) { Text(stringResource(R.string.save)) }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.weight(1f).clickable { renaming = true },
                        )
                        TauncherIcon(
                            glyph = TauncherGlyph.EDIT,
                            tint = cs.onSurfaceVariant,
                            size = 18.dp,
                            modifier = Modifier.clickable { renaming = true },
                        )
                    }
                }

                if (folderApps.isEmpty()) {
                    Text(
                        text = stringResource(R.string.folder_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().height(230.dp),
                    ) {
                        itemsIndexed(folderApps, key = { _, a -> a.packageName }) { idx, app ->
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
                                    badgeStyle = badgeStyle,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                if (folderApps.size > 1) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        if (idx > 0) {
                                            Text("‹", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, modifier = Modifier.clickable { onReorder(idx, idx - 1) })
                                        }
                                        if (idx < folderApps.lastIndex) {
                                            Text("›", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, modifier = Modifier.clickable { onReorder(idx, idx + 1) })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.folder_longpress_remove_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AppIconCell(
    app: AppInfo,
    iconSize: Dp,
    iconShape: IconShape,
    showLabel: Boolean,
    badgeCount: Int,
    badgeStyle: BadgeStyle,
    tapEffect: TapMotionEffect = TapMotionEffect.BOUNCE,
    tapMs: Int = 180,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && tapEffect == TapMotionEffect.BOUNCE) 0.88f else 1f,
        animationSpec = tween(durationMillis = tapMs.coerceAtMost(140)),
        label = "iconTapBounce",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (tapEffect == TapMotionEffect.RIPPLE) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    )
                },
            )
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIconWithBadge(
            app = app,
            size = iconSize,
            shape = iconShape,
            badgeCount = badgeCount,
            badgeStyle = badgeStyle,
        )
        if (showLabel) {
            Spacer(Modifier.height(3.dp))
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

@Composable
internal fun AppIconWithBadge(
    app: AppInfo,
    size: Dp,
    shape: IconShape = IconShape.Adaptive,
    badgeCount: Int = 0,
    badgeStyle: BadgeStyle = BadgeStyle.COUNT,
) {
    Box {
        AppIcon(app = app, size = size, shape = shape)
        if (badgeCount > 0) {
            BadgeOverlay(
                count = badgeCount,
                style = badgeStyle,
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }
    }
}

@Composable
internal fun BadgeOverlay(
    count: Int,
    style: BadgeStyle,
    modifier: Modifier = Modifier,
) {
    val badgeDesc = stringResource(R.string.notification_badge_cd, count)
    val cs = MaterialTheme.colorScheme
    when (style) {
        BadgeStyle.DOT -> {
            Surface(
                shape = CircleShape,
                color = cs.onSurface,
                border = BorderStroke(1.5.dp, cs.surface),
                modifier = modifier
                    .size(10.dp)
                    .semantics { contentDescription = badgeDesc },
            ) {}
        }

        BadgeStyle.COUNT, BadgeStyle.PILL -> {
            val text = if (count > 99) "99+" else count.toString()
            val label = if (style == BadgeStyle.PILL) "• $text" else text
            Surface(
                shape = CircleShape,
                color = cs.onSurface,
                contentColor = cs.surface,
                border = BorderStroke(1.dp, cs.surface),
                modifier = modifier.semantics { contentDescription = badgeDesc },
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
        }
    }
}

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

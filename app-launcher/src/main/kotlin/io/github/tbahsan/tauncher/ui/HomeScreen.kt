package io.github.tbahsan.tauncher.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.AppInfo
import io.github.tbahsan.tauncher.data.BatteryState
import io.github.tbahsan.tauncher.data.NetworkKind
import io.github.tbahsan.tauncher.theming.DesignTokens
import io.github.tbahsan.tauncher.theming.GirihLayer
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.WallpaperSource
import io.github.tbahsan.tauncher.theming.calendar.CalendarEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Home pages. Three for now; making this user-controlled is a later decision. */
private const val PAGE_COUNT = 3

private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")

/**
 * The home screen: swipable pages of apps, a live clock on the first page,
 * page-indicator dots, and the drawer button.
 *
 * Wallpaper layers (decision 2026-12-04):
 *  - Layer 0/1: bundled procedural girih, or the user's own photo;
 *  - Layer 2: the girih overlay at ~6% opacity, on top of either, opt-out.
 *
 * Long-pressing empty space opens settings — the launcher convention.
 */
@Composable
fun HomeScreen(
    apps: StateFlow<List<AppInfo>>,
    battery: StateFlow<BatteryState>,
    network: StateFlow<NetworkKind>,
    settings: LauncherSettings,
    onAppClick: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    // The app list arrives asynchronously (Dispatchers.IO in the ViewModel);
    // the UI recomposes the moment it does. Collection pauses while the app
    // is backgrounded — launcher-grade lifecycle hygiene.
    val liveApps: List<AppInfo> by apps.collectAsStateWithLifecycle()

    // Live clock. HH:mm does not need per-second updates; 15 s is plenty.
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            delay(15_000)
        }
    }
    val today = LocalDate.now()
    // Decision 2026-12-04: the user picks the calendar system; the engine is
    // fully offline (PROJECT.md §11). Today's date string comes from it.
    val todayLabel = remember(today, settings.calendarSystem) {
        CalendarEngine.format(settings.calendarSystem, today)
    }

    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val perPage = settings.gridColumns * 5

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            // Long-press empty space = settings (launcher convention).
            .combinedClickable(onClick = {}, onLongClick = onOpenSettings),
    ) {
        // --- Layer 0/1: the wallpaper ---
        when (settings.wallpaperSource) {
            WallpaperSource.BUNDLED_GIRIH -> GirihLayer(
                modifier = Modifier.fillMaxSize(),
                ink = colorScheme.onSurface,
                alpha = 0.10f,
                spacing = 112.dp,
            )
            WallpaperSource.USER_PHOTO -> {
                val photo = rememberUserWallpaper(settings.wallpaperUri)
                if (photo != null) {
                    Image(
                        bitmap = photo,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
        }

        // --- Layer 2: the girih overlay, on top of any wallpaper ---
        if (settings.geometryEnabled) {
            GirihLayer(
                modifier = Modifier.fillMaxSize(),
                ink = colorScheme.onSurface,
                alpha = DesignTokens.GeometryOpacity,
                spacing = 96.dp,
            )
        }

        // --- Pages ---
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (page == 0) {
                    Spacer(Modifier.height(48.dp))
                    Text(
                        text = now.format(TIME_FORMAT),
                        style = MaterialTheme.typography.displayLarge,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = todayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(32.dp))
                } else {
                    // Keep grids baseline-aligned with page 0's clock block.
                    Spacer(Modifier.height(180.dp))
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(settings.gridColumns),
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    // The home page must fit the screen — scrolling lives in the drawer.
                    userScrollEnabled = false,
                ) {
                    items(
                        items = liveApps.drop(page * perPage).take(perPage),
                        key = { it.packageName },
                    ) { app ->
                        AppIconCell(
                            app = app,
                            showLabel = settings.showLabels,
                            onClick = { onAppClick(app.packageName) },
                        )
                    }
                }
            }
        }

        // --- Status strip: network type + battery (top-right, unobtrusive) ---
        if (settings.showStatusStrip) {
            StatusStrip(
                battery = battery,
                network = network,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 6.dp, end = 20.dp),
            )
        }

        // --- Page indicator dots ---
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 84.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(PAGE_COUNT) { index ->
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

        FilledTonalButton(
            onClick = onOpenDrawer,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
        ) {
            Text(stringResource(R.string.all_apps))
        }
    }
}

@Composable
private fun AppIconCell(
    app: AppInfo,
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
        // TODO (icon pack layer): clip the icon to the user-selected shape
        // (circle / squircle / rounded square / teardrop).
        AppIcon(app = app, size = 48.dp)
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

/** Renders an app's system icon (a Drawable) inside Compose. The single shared
 *  icon composable — the drawer and the home grid both use it. The Phase 2
 *  icon-pack layer will replace this implementation in one place. */
@Composable
fun AppIcon(app: AppInfo, size: Dp) {
    val image = remember(app.icon) { app.icon.toBitmap().asImageBitmap() }
    Image(
        bitmap = image,
        contentDescription = app.label,
        modifier = Modifier.size(size),
        contentScale = ContentScale.Fit,
    )
}

/**
 * Loads the user's wallpaper photo off the main thread.
 * Returns null while loading or on failure — the wallpaper slot then simply
 * stays empty over the background colour; a bad URI must never crash home.
 */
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
                    context.contentResolver.openInputStream(Uri.parse(uriString))
                        ?.use { BitmapFactory.decodeStream(it) }
                        ?.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    return bitmap
}
package io.github.tbahsan.tauncher.ui

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.AppCategory
import io.github.tbahsan.tauncher.data.AppInfo
import io.github.tbahsan.tauncher.data.AppShortcutItem
import io.github.tbahsan.tauncher.data.HomeFolder
import io.github.tbahsan.tauncher.data.InstalledIconPack
import io.github.tbahsan.tauncher.data.PackDrawableOption
import io.github.tbahsan.tauncher.data.ShortcutHelper
import io.github.tbahsan.tauncher.service.NotificationPreview
import io.github.tbahsan.tauncher.theming.BuiltInIconStyle
import io.github.tbahsan.tauncher.theming.DesignTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Anchored floating context popover (v0.4.0) positioned right beside the tapped icon:
 * shows optional live notification preview, Android dynamic/manifest shortcuts with icons,
 * and compact Edit / Home / Dock / Folder / App Info / Uninstall controls.
 */
@Composable
fun AppContextPopover(
    app: AppInfo,
    anchorWindow: Offset?,
    onHome: Boolean,
    onDock: Boolean,
    isHidden: Boolean,
    showHideAction: Boolean,
    frosted: Boolean,
    notificationPreview: NotificationPreview?,
    folders: List<HomeFolder>,
    categoryOverride: AppCategory? = null,
    onSetCategoryOverride: ((AppCategory?) -> Unit)? = null,
    onDismiss: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onToggleHome: () -> Unit,
    onToggleDock: () -> Unit,
    onToggleHidden: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onAddToFolder: (String) -> Unit,
    onEditApp: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    var shortcuts by remember(app.packageName) { mutableStateOf<List<Pair<AppShortcutItem, Drawable?>>>(emptyList()) }
    var pickingFolder by remember(app.packageName) { mutableStateOf(false) }
    var pickingCategory by remember(app.packageName) { mutableStateOf(false) }
    var creatingNewFolder by remember(app.packageName) { mutableStateOf(false) }
    var newFolderName by remember(app.packageName) { mutableStateOf("") }

    LaunchedEffect(app.packageName) {
        shortcuts = withContext(Dispatchers.IO) {
            val la = context.getSystemService(LauncherApps::class.java)
            ShortcutHelper.loadShortcuts(context, app.packageName, maxCount = 4).map { item ->
                val icon = runCatching {
                    la?.getShortcutIconDrawable(item.info, context.resources.displayMetrics.densityDpi)
                }.getOrNull()
                item to icon
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.scrim.copy(alpha = 0.32f))
            .clickable(onClick = onDismiss),
    ) {
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val popW = with(density) { 268.dp.toPx() }
        val estH = with(density) { 320.dp.toPx() }

        val targetX = if (anchorWindow != null) {
            (anchorWindow.x - popW / 2f).coerceIn(with(density) { 16.dp.toPx() }, (maxW - popW - with(density) { 16.dp.toPx() }).coerceAtLeast(16f))
        } else {
            (maxW - popW) / 2f
        }
        val targetY = if (anchorWindow != null) {
            val above = anchorWindow.y - estH - with(density) { 18.dp.toPx() }
            if (above > with(density) { 48.dp.toPx() }) above
            else (anchorWindow.y + with(density) { 36.dp.toPx() }).coerceAtMost((maxH - estH - 40f).coerceAtLeast(48f))
        } else {
            (maxH - estH) / 2f
        }

        Surface(
            shape = RoundedCornerShape(DesignTokens.PopoverCorner),
            color = cs.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, cs.outlineVariant),
            shadowElevation = 10.dp,
            modifier = Modifier
                .width(268.dp)
                .offset { IntOffset(targetX.roundToInt(), targetY.roundToInt()) }
                .clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Header: icon + name + quick icon buttons (Edit, Info, Uninstall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppIcon(app = app, size = 30.dp)
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    PopoverIconBtn(TauncherGlyph.EDIT, stringResource(R.string.app_edit_action)) {
                        onEditApp()
                    }
                    PopoverIconBtn(TauncherGlyph.INFO, stringResource(R.string.app_info)) {
                        onAppInfo()
                    }
                    PopoverIconBtn(TauncherGlyph.TRASH, stringResource(R.string.uninstall_app)) {
                        onUninstall()
                    }
                }

                // Optional notification preview snippet
                if (notificationPreview != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            if (notificationPreview.title.isNotEmpty()) {
                                Text(
                                    text = notificationPreview.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (notificationPreview.text.isNotEmpty()) {
                                Text(
                                    text = notificationPreview.text,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if (creatingNewFolder) {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        label = { Text(stringResource(R.string.folder_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { creatingNewFolder = false }) { Text(stringResource(R.string.cancel)) }
                        TextButton(onClick = {
                            val clean = newFolderName.trim()
                            if (clean.isNotEmpty()) onCreateFolder(clean)
                        }) { Text(stringResource(R.string.save)) }
                    }
                } else if (pickingCategory && onSetCategoryOverride != null) {
                    PopoverRow(TauncherGlyph.CLOSE, stringResource(R.string.cat_auto_default)) {
                        onSetCategoryOverride(null)
                        pickingCategory = false
                    }
                    for (cat in AppCategory.entries) {
                        if (cat != AppCategory.ALL) {
                            val selected = categoryOverride == cat
                            PopoverRow(
                                glyph = if (selected) TauncherGlyph.CHECK else TauncherGlyph.GRID,
                                label = stringResource(cat.labelRes()),
                            ) {
                                onSetCategoryOverride(cat)
                                pickingCategory = false
                            }
                        }
                    }
                } else if (pickingFolder) {
                    for (folder in folders) {
                        PopoverRow(TauncherGlyph.FOLDER, folder.name) { onAddToFolder(folder.id) }
                    }
                    PopoverRow(TauncherGlyph.PLUS, stringResource(R.string.folder_new)) { creatingNewFolder = true }
                } else {
                    if (shortcuts.isNotEmpty()) {
                        HorizontalDivider(color = cs.outlineVariant)
                        for ((sc, drawable) in shortcuts) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onLaunchShortcut(sc) }
                                    .padding(horizontal = 6.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (drawable != null) {
                                    val bmp = remember(drawable) { drawable.toBitmap().asImageBitmap() }
                                    Image(bmp, contentDescription = null, modifier = Modifier.size(18.dp).clip(CircleShape))
                                } else {
                                    TauncherIcon(TauncherGlyph.COMPASS, tint = cs.onSurface, size = 16.dp)
                                }
                                Text(
                                    text = sc.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = cs.outlineVariant)
                    if (!isHidden) {
                        PopoverRow(
                            glyph = if (onHome) TauncherGlyph.MINUS else TauncherGlyph.PLUS,
                            label = stringResource(if (onHome) R.string.remove_from_home else R.string.add_to_home),
                            onClick = onToggleHome,
                        )
                        PopoverRow(
                            glyph = TauncherGlyph.PIN,
                            label = stringResource(if (onDock) R.string.unpin_from_dock else R.string.pin_to_dock),
                            onClick = onToggleDock,
                        )
                        PopoverRow(
                            glyph = TauncherGlyph.FOLDER,
                            label = stringResource(R.string.folder_add_app),
                            onClick = { if (folders.isEmpty()) creatingNewFolder = true else pickingFolder = true },
                        )
                        if (onSetCategoryOverride != null) {
                            PopoverRow(
                                glyph = TauncherGlyph.GRID,
                                label = stringResource(R.string.popover_category_label, stringResource((categoryOverride ?: app.category).labelRes())),
                                onClick = { pickingCategory = true },
                            )
                        }
                    }
                    if (showHideAction) {
                        PopoverRow(
                            glyph = TauncherGlyph.CLOSE,
                            label = stringResource(if (isHidden) R.string.unhide_app else R.string.hide_app),
                            onClick = onToggleHidden,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PopoverIconBtn(glyph: TauncherGlyph, cd: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = cs.surfaceContainerHigh,
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            TauncherIcon(glyph, tint = cs.onSurface, size = 14.dp)
        }
    }
}

@Composable
private fun PopoverRow(glyph: TauncherGlyph, label: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TauncherIcon(glyph, tint = cs.onSurface, size = 16.dp)
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Per-app customization dialog (Round 2 #11): rename label + override icon style or
 * pick an individual drawable from any installed ADW/Nova pack.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditAppDialog(
    app: AppInfo,
    currentCustomLabel: String?,
    currentCustomIcon: String?,
    installedPacks: List<InstalledIconPack>,
    loadPackDrawables: (String) -> List<PackDrawableOption>,
    onDismiss: () -> Unit,
    onSave: (customLabel: String?, customIconSpec: String?) -> Unit,
) {
    var draftLabel by remember(app.packageName) { mutableStateOf(currentCustomLabel ?: app.label) }
    var draftIcon by remember(app.packageName) { mutableStateOf(currentCustomIcon) }
    var selectedPack by remember { mutableStateOf(installedPacks.firstOrNull()?.packageName) }
    var packDrawables by remember(selectedPack) { mutableStateOf<List<PackDrawableOption>>(emptyList()) }

    LaunchedEffect(selectedPack) {
        packDrawables = if (selectedPack == null) emptyList() else withContext(Dispatchers.IO) {
            loadPackDrawables(selectedPack!!)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = draftLabel,
                    onValueChange = { draftLabel = it },
                    label = { Text(stringResource(R.string.app_edit_label_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(stringResource(R.string.app_edit_icon_style), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TauncherOptionPill(
                        label = stringResource(R.string.widget_bg_inherit),
                        selected = draftIcon == null,
                        onClick = { draftIcon = null },
                    )
                    for (st in BuiltInIconStyle.entries) {
                        val spec = "builtin:${st.name}"
                        TauncherOptionPill(
    label = st.label,
    selected = draftIcon == spec,
    onClick = { draftIcon = spec },
)
                    }
                }

                if (installedPacks.isNotEmpty()) {
                    Text(stringResource(R.string.app_edit_from_pack), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (pack in installedPacks) {
                            TauncherOptionPill(
    label = pack.label,
    selected = selectedPack == pack.packageName,
    onClick = { selectedPack = pack.packageName },
)
                        }
                    }
                    if (packDrawables.isNotEmpty()) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(5),
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(packDrawables, key = { "${it.packPackage}:${it.drawableName}" }) { opt ->
                                val spec = "${opt.packPackage}:${opt.drawableName}"
                                val bmp = remember(opt.drawable) { opt.drawable.toBitmap().asImageBitmap() }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    border = if (draftIcon == spec) BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface) else null,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clickable { draftIcon = spec },
                                ) {
                                    Image(bmp, contentDescription = opt.drawableName, modifier = Modifier.padding(4.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val finalLabel = draftLabel.trim().takeIf { it.isNotEmpty() && it != app.label }
                onSave(finalLabel, draftIcon)
                onDismiss()
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

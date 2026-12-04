package io.github.tbahsan.tauncher.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.AppInfo
import io.github.tbahsan.tauncher.theming.DrawerSort
import io.github.tbahsan.tauncher.theming.LauncherSettings
import kotlinx.coroutines.launch

/**
 * Multi-column app drawer honoring `settings.drawerGridColumns` (4..7),
 * search, sort (A–Z / Recent), hidden apps with optional local privacy PIN
 * (PROJECT.md §2 row 25), and rich long-press actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDrawerSheet(
    apps: List<AppInfo>,
    hiddenApps: List<AppInfo>,
    hasHiddenPin: Boolean,
    homeKeys: Set<String>,
    dockKeys: Set<String>,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onAppClick: (String) -> Unit,
    onChangeSort: (DrawerSort) -> Unit,
    onAddToHome: (AppInfo) -> Unit,
    onRemoveFromHome: (AppInfo) -> Unit,
    onPinDock: (AppInfo) -> Unit,
    onUnpinDock: (AppInfo) -> Unit,
    onHideApp: (AppInfo) -> Unit,
    onUnhideApp: (AppInfo) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onAppInfo: (AppInfo) -> Unit,
    onUninstall: (AppInfo) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenControlCenter: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var dialogApp by remember { mutableStateOf<AppInfo?>(null) }
    var query by remember { mutableStateOf("") }
    var showingHidden by remember { mutableStateOf(false) }
    var showPinPrompt by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val effectiveColumns = if (screenWidthDp >= 600) maxOf(settings.drawerGridColumns, 6) else settings.drawerGridColumns

    val sourceList = if (showingHidden) hiddenApps else apps
    val filtered = remember(sourceList, query) {
        if (query.isBlank()) sourceList else sourceList.filter { it.label.contains(query, ignoreCase = true) }
    }
    val iconDp = settings.iconSize.drawerDp.dp

    // Apps + launcher/system actions only (PROJECT.md §2 row 25 — no web/contacts).
    val settingsLabel = stringResource(R.string.action_open_settings)
    val ccLabel = stringResource(R.string.action_open_cc)
    val wifiLabel = stringResource(R.string.action_open_wifi)
    val btLabel = stringResource(R.string.action_open_bluetooth)
    val dispLabel = stringResource(R.string.action_open_display)
    val matchedActions = remember(query, settingsLabel, ccLabel, wifiLabel, btLabel, dispLabel) {
        if (query.isBlank()) {
            emptyList()
        } else {
            val allActions = listOf(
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(horizontal = 16.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                label = { Text(stringResource(R.string.search_apps)) },
                singleLine = true,
            )

            // Sort + Hidden-apps toggle bar.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (sort in DrawerSort.entries) {
                    FilterChip(
                        selected = !showingHidden && settings.drawerSort == sort,
                        onClick = {
                            showingHidden = false
                            onChangeSort(sort)
                        },
                        label = {
                            Text(
                                stringResource(
                                    when (sort) {
                                        DrawerSort.ALPHABETICAL -> R.string.drawer_sort_az
                                        DrawerSort.RECENT_INSTALL -> R.string.drawer_sort_recent
                                    },
                                ),
                            )
                        },
                    )
                }
                if (hiddenApps.isNotEmpty() || showingHidden) {
                    FilterChip(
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
                        label = {
                            Text(stringResource(R.string.drawer_hidden_count, hiddenApps.size))
                        },
                    )
                }
            }

            if (matchedActions.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.drawer_actions_heading),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for ((label, action) in matchedActions.take(3)) {
                        FilterChip(
                            selected = false,
                            onClick = { action() },
                            label = { Text(label) },
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(effectiveColumns),
                    state = gridState,
                    modifier = Modifier
                        .weight(1f)
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        Column(
                            modifier = Modifier
                                .animateItem()
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onAppClick(app.packageName) },
                                    onLongClick = { dialogApp = app },
                                )
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AppIcon(app = app, size = iconDp, shape = settings.iconShape)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                if (indexBuckets.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .width(22.dp)
                            .navigationBarsPadding()
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        for (entry in indexBuckets) {
                            Text(
                                text = entry.key.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clickable {
                                        scope.launch { gridState.animateScrollToItem(entry.value) }
                                    }
                                    .padding(vertical = 1.dp),
                            )
                        }
                    }
                }
            }

            // Rich long-press action menu (PROJECT.md §2 row 25).
            dialogApp?.let { app ->
                val onHome = app.packageName in homeKeys
                val onDock = app.packageName in dockKeys
                val isHidden = showingHidden
                AlertDialog(
                    onDismissRequest = { dialogApp = null },
                    title = { Text(app.label) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!isHidden) {
                                TextButton(
                                    onClick = {
                                        if (onHome) onRemoveFromHome(app) else onAddToHome(app)
                                        dialogApp = null
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(if (onHome) R.string.remove_from_home else R.string.add_to_home))
                                }
                                TextButton(
                                    onClick = {
                                        if (onDock) onUnpinDock(app) else onPinDock(app)
                                        dialogApp = null
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(if (onDock) R.string.unpin_from_dock else R.string.pin_to_dock))
                                }
                            }
                            TextButton(
                                onClick = {
                                    if (isHidden) onUnhideApp(app) else onHideApp(app)
                                    dialogApp = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(if (isHidden) R.string.unhide_app else R.string.hide_app))
                            }
                            TextButton(
                                onClick = {
                                    dialogApp = null
                                    onAppInfo(app)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.app_info))
                            }
                            TextButton(
                                onClick = {
                                    dialogApp = null
                                    onUninstall(app)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.uninstall_app))
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { dialogApp = null }) {
                            Text(stringResource(R.string.cancel))
                        }
                    },
                )
            }

            // Local privacy PIN gate for hidden apps (PROJECT.md §11 honesty note).
            if (showPinPrompt) {
                AlertDialog(
                    onDismissRequest = { showPinPrompt = false },
                    title = { Text(stringResource(R.string.hidden_pin_prompt_title)) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.hidden_pin_honesty_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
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
                        }) {
                            Text(stringResource(R.string.unlock))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showPinPrompt = false }) {
                            Text(stringResource(R.string.cancel))
                        }
                    },
                )
            }
        }
    }
}

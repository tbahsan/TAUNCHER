package io.github.tbahsan.tauncher.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.AppInfo
import io.github.tbahsan.tauncher.data.WebShortcut
import io.github.tbahsan.tauncher.service.NotificationBadgeStore
import io.github.tbahsan.tauncher.service.TauncherLockService
import io.github.tbahsan.tauncher.theming.DoubleTapAction
import io.github.tbahsan.tauncher.theming.IconSwipeAction
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.SearchPlacement

/**
 * Advanced Settings Screen (v0.4.0):
 * Houses non-visual utility controls (App Drawer tuning, Privacy & Special Access,
 * JSON Backup & Restore, QS Tiles, Crash Triage, Onboarding, Reset & About),
 * while visual customization lives in the Live Customize Studio.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    settings: LauncherSettings,
    homeCustom: Boolean,
    hasHiddenPin: Boolean,
    hiddenApps: List<AppInfo> = emptyList(),
    hasCrashLog: Boolean,
    webShortcuts: List<WebShortcut>,
    onDismiss: () -> Unit,
    onSave: (LauncherSettings) -> Unit,
    onOpenCustomizeStudio: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onAddQsTile: () -> Unit,
    onAddCcTile: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onSetHiddenPin: (String?) -> Unit,
    onUnhideApp: (String) -> Unit = {},
    onUnhideAll: () -> Unit = {},
    onVerifyPin: (String) -> Boolean = { true },
    onCopyCrash: () -> Unit,
    onRerunOnboarding: () -> Unit,
    onResetHome: () -> Unit,
    onAddWebShortcut: (name: String, url: String) -> Unit,
    onUpdateWebShortcut: (id: String, name: String, url: String) -> Unit,
    onRemoveWebShortcut: (id: String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onSetIconSwipeAction: (IconSwipeAction) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showPinDialog by remember { mutableStateOf(false) }
    var newPin by remember { mutableStateOf("") }
    var showHiddenDialog by remember { mutableStateOf(false) }
    var showHiddenPinPrompt by remember { mutableStateOf(false) }
    var verifyPinInput by remember { mutableStateOf("") }
    var verifyPinError by remember { mutableStateOf(false) }
    val versionName = remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "0.4.0"
    }
    val lockServiceEnabled = remember(settings.doubleTapAction, context) {
        TauncherLockService.isEnabled(context)
    }
    val notifAccessEnabled = remember(settings.notificationBadgesEnabled, context) {
        NotificationBadgeStore.isListenerEnabled(context)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.advanced_settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    onDismiss()
                    onOpenCustomizeStudio()
                }) {
                    Text(stringResource(R.string.cc_live_studio))
                }
            }

            // --- Drawer Configuration ---
            Section(stringResource(R.string.settings_drawer_grid)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (cols in 4..7) {
                        TauncherOptionPill(
    label = "$cols",
    selected = settings.drawerGridColumns == cols,
    onClick = { onSave(settings.copy(drawerGridColumns = cols)) },
)
                    }
                }
            }

            Section(stringResource(R.string.settings_drawer_search_pos)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (pos in SearchPlacement.entries) {
                        TauncherOptionPill(
    label = pos.label,
    selected = settings.drawerSearchPlacement == pos,
    onClick = { onSave(settings.copy(drawerSearchPlacement = pos)) },
)
                    }
                }
            }

            SwitchRow(stringResource(R.string.settings_drawer_smart), settings.drawerSmartFeatures) {
                onSave(settings.copy(drawerSmartFeatures = it))
            }
            SwitchRow(stringResource(R.string.settings_drawer_category_groups), settings.drawerCategoryGroups) {
                onSave(settings.copy(drawerCategoryGroups = it))
            }
            SwitchRow(stringResource(R.string.settings_drawer_index_rail), settings.showDrawerIndexRail) {
                onSave(settings.copy(showDrawerIndexRail = it))
            }
            SwitchRow(stringResource(R.string.settings_drawer_autofocus), settings.drawerAutoFocusSearch) {
                onSave(settings.copy(drawerAutoFocusSearch = it))
            }

            HorizontalDivider()

            // --- Opt-in Special Access ---
            SwitchRow(stringResource(R.string.settings_notification_badges), settings.notificationBadgesEnabled) {
                onSave(settings.copy(notificationBadgesEnabled = it))
            }
            if (settings.notificationBadgesEnabled && !notifAccessEnabled) {
                Text(
                    text = stringResource(R.string.settings_notification_access_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onOpenNotificationAccess) {
                    Text(stringResource(R.string.settings_grant_notification_access))
                }
            }

            if (settings.doubleTapAction == DoubleTapAction.LOCK_SCREEN && !lockServiceEnabled) {
                Text(
                    text = stringResource(R.string.settings_lock_service_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onOpenAccessibilitySettings) {
                    Text(stringResource(R.string.settings_enable_lock_service))
                }
            }

            HorizontalDivider()

            // --- Backup & Restore ---
            Section(stringResource(R.string.settings_backup_title)) {
                Text(
                    text = stringResource(R.string.settings_backup_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onExportBackup) { Text(stringResource(R.string.backup_export)) }
                    OutlinedButton(onClick = onImportBackup) { Text(stringResource(R.string.backup_import)) }
                }
            }

            // --- Tools & Privacy ---
            Section(stringResource(R.string.settings_tools_title)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onAddQsTile) { Text(stringResource(R.string.settings_add_qs_tile)) }
                    OutlinedButton(onClick = onAddCcTile) { Text(stringResource(R.string.settings_add_cc_tile)) }
                    OutlinedButton(onClick = {
                        newPin = ""
                        showPinDialog = true
                    }) {
                        Text(stringResource(if (hasHiddenPin) R.string.settings_change_pin else R.string.settings_set_pin))
                    }
                    if (hiddenApps.isNotEmpty()) {
                        OutlinedButton(onClick = {
                            if (hasHiddenPin) {
                                verifyPinInput = ""
                                verifyPinError = false
                                showHiddenPinPrompt = true
                            } else {
                                showHiddenDialog = true
                            }
                        }) {
                            Text(stringResource(R.string.settings_manage_hidden, hiddenApps.size))
                        }
                    }
                    OutlinedButton(onClick = {
                        onDismiss()
                        onRerunOnboarding()
                    }) {
                        Text(stringResource(R.string.settings_rerun_onboarding))
                    }
                    if (hasCrashLog) {
                        OutlinedButton(onClick = onCopyCrash) { Text(stringResource(R.string.settings_copy_crash)) }
                    }
                }
            }

            if (homeCustom) {
                TextButton(onClick = onResetHome) {
                    Text(stringResource(R.string.reset_home_layout))
                }
            }

            HorizontalDivider()

            Section(stringResource(R.string.settings_shortcuts_title)) {
                ShortcutsStudioTab(
                    shortcuts = webShortcuts,
                    onAdd = { name, url ->
                        onAddWebShortcut(name, url)
                    },
                    onUpdate = { id, name, url ->
                        onUpdateWebShortcut(id, name, url)
                    },
                    onRemove = { id ->
                        onRemoveWebShortcut(id)
                    },
                )
            }

            Section(stringResource(R.string.settings_recent_searches)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_recent_searches),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = onClearRecentSearches) {
                        Text(stringResource(R.string.recent_searches_clear))
                    }
                }
            }

            Section(stringResource(R.string.settings_icon_swipe)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (act in IconSwipeAction.entries) {
                        TauncherOptionPill(
                            label = act.label,
                            selected = settings.iconSwipeAction == act,
                            onClick = { onSetIconSwipeAction(act) },
                        )
                    }
                }
            }

            Section(stringResource(R.string.settings_about_title)) {
                Text(text = stringResource(R.string.settings_about_version, versionName), style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = stringResource(R.string.settings_about_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SwitchRow(
                        title = stringResource(R.string.settings_material_you),
                        checked = settings.materialYouEnabled,
                        onChange = { onSave(settings.copy(materialYouEnabled = it)) },
                    )
                    Text(
                        text = stringResource(R.string.settings_material_you_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider()

            Section(stringResource(R.string.settings_support_title)) {
                Text(
                    text = stringResource(R.string.settings_support_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.settings_donate_trc20_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "TSfCz3WpHhA9EXYTkt3BhrnwGaKGcGSjcs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard?.setPrimaryClip(ClipData.newPlainText("USDT TRC20", "TSfCz3WpHhA9EXYTkt3BhrnwGaKGcGSjcs"))
                    Toast.makeText(context, context.getString(R.string.settings_donate_copied), Toast.LENGTH_SHORT).show()
                }) {
                    Text(stringResource(R.string.settings_donate_copy))
                }
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(stringResource(R.string.settings_pin_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.hidden_pin_honesty_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter(Char::isDigit).take(6) },
                        label = { Text(stringResource(R.string.hidden_pin_label)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newPin.length >= 4,
                    onClick = {
                        onSetHiddenPin(newPin)
                        showPinDialog = false
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                Row {
                    if (hasHiddenPin) {
                        TextButton(onClick = {
                            onSetHiddenPin(null)
                            showPinDialog = false
                        }) { Text(stringResource(R.string.clear_pin)) }
                    }
                    TextButton(onClick = { showPinDialog = false }) { Text(stringResource(R.string.cancel)) }
                }
            },
        )
    }

    if (showHiddenPinPrompt) {
        AlertDialog(
            onDismissRequest = { showHiddenPinPrompt = false },
            title = { Text(stringResource(R.string.hidden_pin_prompt_title)) },
            text = {
                OutlinedTextField(
                    value = verifyPinInput,
                    onValueChange = {
                        verifyPinInput = it.filter(Char::isDigit).take(6)
                        verifyPinError = false
                    },
                    label = { Text(stringResource(R.string.hidden_pin_label)) },
                    isError = verifyPinError,
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (onVerifyPin(verifyPinInput)) {
                        showHiddenPinPrompt = false
                        showHiddenDialog = true
                    } else {
                        verifyPinError = true
                    }
                }) { Text(stringResource(R.string.unlock)) }
            },
            dismissButton = {
                TextButton(onClick = { showHiddenPinPrompt = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (showHiddenDialog) {
        AlertDialog(
            onDismissRequest = { showHiddenDialog = false },
            title = { Text(stringResource(R.string.settings_hidden_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.hidden_pin_honesty_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (hiddenApps.isEmpty()) {
                        Text(
                            text = stringResource(R.string.settings_hidden_empty),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    } else {
                        for (app in hiddenApps) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onUnhideApp(app.packageName) }) {
                                    Text(stringResource(R.string.unhide_app))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (hiddenApps.isNotEmpty()) {
                    TextButton(onClick = {
                        onUnhideAll()
                        showHiddenDialog = false
                    }) { Text(stringResource(R.string.settings_unhide_all)) }
                } else {
                    TextButton(onClick = { showHiddenDialog = false }) { Text(stringResource(R.string.done)) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showHiddenDialog = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

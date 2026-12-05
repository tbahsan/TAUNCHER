package io.github.tbahsan.tauncher.ui

import android.app.role.RoleManager
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.AppInfo
import io.github.tbahsan.tauncher.theming.BuiltInIconStyle
import io.github.tbahsan.tauncher.theming.DesignTokens
import io.github.tbahsan.tauncher.theming.GirihPattern
import io.github.tbahsan.tauncher.theming.LauncherSettings
import io.github.tbahsan.tauncher.theming.ThemeMode

/**
 * 30-second first-run welcome flow (Round 2 #10):
 * Step 1: Theme & Girih geometry
 * Step 2: Built-in Universal Icon Style (live preview of actual apps!)
 * Step 3: Curated Page 0 essentials + one-tap Set as Default Launcher prompt
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingOverlay(
    settings: LauncherSettings,
    allApps: List<AppInfo>,
    onSaveSettings: (LauncherSettings) -> Unit,
    onFinish: (selectedSeedPackages: List<String>) -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var step by remember { mutableIntStateOf(0) }
    var selectedPkgs by remember(allApps) {
        mutableStateOf(allApps.take(4).map { it.packageName }.toSet())
    }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { _ -> }

    fun requestDefaultHome() {
        val rm = context.getSystemService(RoleManager::class.java)
        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
            runCatching {
                roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                return
            }
        }
        runCatching {
            context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background.copy(alpha = 0.88f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = cs.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, cs.outline.copy(alpha = DesignTokens.HairlineAlpha)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(22.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Step progress header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) { i ->
                            Box(
                                modifier = Modifier
                                    .size(width = if (i == step) 22.dp else 8.dp, height = 6.dp)
                                    .clip(CircleShape)
                                    .background(cs.onSurface.copy(alpha = if (i == step) 0.9f else 0.25f)),
                            )
                        }
                    }
                    TextButton(onClick = { onFinish(selectedPkgs.toList()) }) {
                        Text(stringResource(R.string.onboarding_skip))
                    }
                }

                // Body per step
                Column(
                    modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (step) {
                        0 -> {
                            Text(
                                text = stringResource(R.string.onboarding_welcome_title),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.onboarding_welcome_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                            Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (mode in ThemeMode.entries) {
                                    TauncherOptionPill(
    label = mode.label,
    selected = settings.themeMode == mode,
    onClick = { onSaveSettings(settings.copy(themeMode = mode)) },
)
                                }
                            }
                            Text(stringResource(R.string.settings_girih_pattern), style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (pat in GirihPattern.entries) {
                                    TauncherOptionPill(
    label = pat.label,
    selected = settings.girihPattern == pat,
    onClick = { onSaveSettings(settings.copy(girihPattern = pat, geometryEnabled = true)) },
)
                                }
                            }
                        }

                        1 -> {
                            Text(
                                text = stringResource(R.string.onboarding_icons_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.onboarding_icons_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                            // Live sample row of user's own installed apps
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                for (app in allApps.take(4)) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        AppIcon(app = app, size = 48.dp, shape = settings.iconShape)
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
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (st in BuiltInIconStyle.entries) {
                                    TauncherOptionPill(
    label = st.label,
    selected = settings.iconStyle == st && settings.iconPackPackage == null,
    onClick = { onSaveSettings(settings.copy(iconPackPackage = null, iconStyle = st)) },
)
                                }
                            }
                        }

                        else -> {
                            Text(
                                text = stringResource(R.string.onboarding_home_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.onboarding_home_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(4),
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(allApps.take(24), key = { it.packageName }) { app ->
                                    val chosen = app.packageName in selectedPkgs
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (chosen) cs.onSurface.copy(alpha = 0.14f) else cs.surfaceVariant.copy(alpha = 0.35f),
                                        border = if (chosen) BorderStroke(1.2.dp, cs.onSurface) else null,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                selectedPkgs = if (chosen) selectedPkgs - app.packageName else selectedPkgs + app.packageName
                                            },
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            AppIcon(app = app, size = 38.dp, shape = settings.iconShape)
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

                            OutlinedButton(
                                onClick = { requestDefaultHome() },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.onboarding_set_default))
                            }
                        }
                    }
                }

                // Bottom navigation buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (step > 0) {
                        TextButton(onClick = { step-- }) { Text(stringResource(R.string.onboarding_back)) }
                    } else {
                        Spacer(Modifier.size(1.dp))
                    }
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = cs.onSurface, contentColor = cs.surface),
                        onClick = {
                            if (step < 2) step++ else onFinish(selectedPkgs.toList())
                        },
                    ) {
                        Text(
                            stringResource(
                                if (step < 2) R.string.onboarding_next else R.string.onboarding_finish,
                            ),
                        )
                    }
                }
            }
        }
    }
}

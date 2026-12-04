package io.github.tbahsan.tauncher.tile

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.BatteryMath

/**
 * Tauncher Quick Settings battery tile (PROJECT.md §9 — Tier 0, zero permissions).
 *
 * Android's SystemUI status bar is privileged, so no app can restyle it;
 * however, any app may legally contribute up to ~2 tiles to the real Quick
 * Settings shade. This tile shows live battery percentage + charging state in
 * Tauncher's monochrome outlined style.
 */
class BatteryTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val sticky = ContextCompat.registerReceiver(
            applicationContext,
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        val level = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val percent = BatteryMath.percent(level, scale)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        tile.label = getString(R.string.battery_percent, percent)
        tile.subtitle = getString(
            if (charging) R.string.qs_battery_charging else R.string.qs_battery_discharging,
        )
        tile.state = if (charging) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}

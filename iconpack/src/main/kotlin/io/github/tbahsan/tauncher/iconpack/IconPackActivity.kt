package io.github.tbahsan.tauncher.iconpack

import android.app.Activity
import android.os.Bundle

/**
 * An icon pack is *detected* via the THEMES intent filter in the manifest —
 * this activity exists only to satisfy that declaration. It is never really
 * shown, so it finishes immediately.
 *
 * Phase 3 may add a proper configuration activity (preview grid, "apply"
 * button) — many packs include one for discoverability.
 */
class IconPackActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        finish()
    }
}

package io.github.tbahsan.tauncher.iconpack

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Lightweight zero-dependency preview screen for Tauncher Icons.
 * Launchers discover this pack via org.adw.launcher.THEMES / com.novalauncher.THEME;
 * opening it shows the 16 self-drawn girih vector motifs.
 */
class IconPackActivity : Activity() {

    private val motifs = listOf(
        R.drawable.ic_girih_star to "Star",
        R.drawable.ic_girih_octagon to "Octagon",
        R.drawable.ic_girih_interlace to "Interlace",
        R.drawable.ic_girih_compass to "Compass",
        R.drawable.ic_girih_arch to "Arch",
        R.drawable.ic_girih_rosette to "Rosette",
        R.drawable.ic_girih_lattice to "Lattice",
        R.drawable.ic_girih_tile to "Tile",
        R.drawable.ic_girih_book to "Book",
        R.drawable.ic_girih_calc to "Calc",
        R.drawable.ic_girih_clock to "Clock",
        R.drawable.ic_girih_lens to "Lens",
        R.drawable.ic_girih_mail to "Mail",
        R.drawable.ic_girih_note to "Note",
        R.drawable.ic_girih_shield to "Shield",
        R.drawable.ic_girih_wave to "Wave",
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val dp = resources.displayMetrics.density
        val pad = (20 * dp).toInt()
        val iconPx = (48 * dp).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        root.addView(
            TextView(this).apply {
                text = getString(R.string.iconpack_name)
                textSize = 24f
            },
        )
        root.addView(
            TextView(this).apply {
                text = getString(R.string.iconpack_subtitle)
                textSize = 13f
                setPadding(0, (4 * dp).toInt(), 0, (8 * dp).toInt())
            },
        )
        root.addView(
            TextView(this).apply {
                text = getString(R.string.iconpack_hint)
                textSize = 13f
                setPadding(0, 0, 0, (16 * dp).toInt())
            },
        )

        val grid = GridLayout(this).apply {
            columnCount = 4
        }
        for ((resId, label) in motifs) {
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding((8 * dp).toInt(), (10 * dp).toInt(), (8 * dp).toInt(), (10 * dp).toInt())
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
            }
            cell.addView(
                ImageView(this).apply {
                    setImageResource(resId)
                    layoutParams = LinearLayout.LayoutParams(iconPx, iconPx)
                },
            )
            cell.addView(
                TextView(this).apply {
                    text = label
                    textSize = 11f
                    gravity = Gravity.CENTER
                    setPadding(0, (4 * dp).toInt(), 0, 0)
                },
            )
            grid.addView(cell)
        }
        root.addView(grid)

        setContentView(ScrollView(this).apply { addView(root) })
    }
}

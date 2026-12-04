# Keep manifest-declared launcher components explicitly for R8 full mode.
-keep class io.github.tbahsan.tauncher.MainActivity { *; }
-keep class io.github.tbahsan.tauncher.tile.* extends android.service.quicksettings.TileService { *; }
-keep class io.github.tbahsan.tauncher.widget.* extends android.appwidget.AppWidgetProvider { *; }
-keep class io.github.tbahsan.tauncher.service.* { *; }

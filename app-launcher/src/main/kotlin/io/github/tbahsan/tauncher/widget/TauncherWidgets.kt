package io.github.tbahsan.tauncher.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import io.github.tbahsan.tauncher.R
import io.github.tbahsan.tauncher.data.BatteryMath
import io.github.tbahsan.tauncher.theming.CalendarSystem
import io.github.tbahsan.tauncher.theming.calendar.CalendarEngine
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val PROVIDER_TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Lock-screen-ready digital clock + calendar AppWidgetProvider
 * (PROJECT.md §9, §11).
 */
class TauncherClockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val now = LocalTime.now().format(PROVIDER_TIME_FMT)
        val date = CalendarEngine.format(CalendarSystem.GREGORIAN, LocalDate.now())
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_clock).apply {
                setTextViewText(R.id.widget_clock_time, now)
                setTextViewText(R.id.widget_clock_date, date)
            }
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}

/**
 * Triple-Calendar AppWidgetProvider (Gregorian · Hijri · Bangla), computed
 * offline via CalendarEngine (PROJECT.md §11).
 */
class TauncherCalendarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val today = LocalDate.now()
        val g = CalendarEngine.format(CalendarSystem.GREGORIAN, today)
        val h = CalendarEngine.format(CalendarSystem.HIJRI, today)
        val b = CalendarEngine.format(CalendarSystem.BANGLA, today)
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_calendar).apply {
                setTextViewText(R.id.widget_cal_gregorian, g)
                setTextViewText(R.id.widget_cal_hijri, h)
                setTextViewText(R.id.widget_cal_bangla, b)
            }
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}

/**
 * Battery AppWidgetProvider reading the sticky ACTION_BATTERY_CHANGED broadcast
 * with zero permissions (PROJECT.md §9 Tier 0).
 */
class TauncherBatteryWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val sticky = ContextCompat.registerReceiver(
            context.applicationContext,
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

        val pctText = context.getString(R.string.battery_percent, percent)
        val stateText = context.getString(
            if (charging) R.string.qs_battery_charging else R.string.qs_battery_discharging,
        )
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_battery).apply {
                setTextViewText(R.id.widget_battery_percent, pctText)
                setTextViewText(R.id.widget_battery_state, stateText)
            }
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}

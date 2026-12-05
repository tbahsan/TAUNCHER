package io.github.tbahsan.tauncher.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AgendaEvent(
    val title: String,
    val timeLabel: String,
)

/**
 * Reads the next 3 upcoming calendar events ONLY when the user has placed the
 * Agenda widget and granted READ_CALENDAR (PROJECT.md §2 row 22).
 */
object CalendarAgendaRepository {

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun loadUpcoming(context: Context, maxCount: Int = 3): List<AgendaEvent> {
        if (!hasPermission(context)) return emptyList()
        return runCatching {
            val now = System.currentTimeMillis()
            val end = now + 7L * 24L * 60L * 60L * 1000L
            val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(uriBuilder, now)
            ContentUris.appendId(uriBuilder, end)

            val projection = arrayOf(
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.ALL_DAY,
            )
            val fmt = SimpleDateFormat("EEE · HH:mm", Locale.getDefault())
            val dayFmt = SimpleDateFormat("EEE · All day", Locale.getDefault())
            val out = mutableListOf<AgendaEvent>()

            context.contentResolver.query(
                uriBuilder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                while (cursor.moveToNext() && out.size < maxCount) {
                    val title = cursor.getString(titleIdx)?.trim().orEmpty()
                    if (title.isEmpty()) continue
                    val begin = cursor.getLong(beginIdx)
                    val allDay = cursor.getInt(allDayIdx) == 1
                    val label = if (allDay) dayFmt.format(Date(begin)) else fmt.format(Date(begin))
                    out += AgendaEvent(title, label)
                }
            }
            out
        }.getOrDefault(emptyList())
    }
}

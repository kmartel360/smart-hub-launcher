package com.smarthub.launcher.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.smarthub.launcher.data.model.CalendarEventItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Reads upcoming events natively from Android's [CalendarContract], which automatically
 * includes synced Google Calendar accounts on the tablet with zero OAuth setup.
 */
class CalendarRepository(private val context: Context) {

    private val _events = MutableStateFlow<List<CalendarEventItem>>(emptyList())
    val events: StateFlow<List<CalendarEventItem>> = _events.asStateFlow()

    private val _hasPermission = MutableStateFlow(checkPermission())
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    fun checkPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR,
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun refreshUpcomingEvents(maxItems: Int = 5) {
        val granted = checkPermission()
        _hasPermission.value = granted
        if (!granted) {
            _events.value = emptyList()
            return
        }

        val loaded = withContext(Dispatchers.IO) { queryInstances(maxItems) }
        _events.value = loaded
    }

    private fun queryInstances(maxItems: Int): List<CalendarEventItem> {
        val now = System.currentTimeMillis()
        val windowEnd = now + 48L * 60L * 60L * 1000L // next 48 hours

        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, now)
        ContentUris.appendId(builder, windowEnd)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.DISPLAY_COLOR,
        )

        val selection = "${CalendarContract.Instances.VISIBLE} = 1"
        val sortOrder = "${CalendarContract.Instances.BEGIN} ASC"

        return runCatching {
            val items = mutableListOf<CalendarEventItem>()
            context.contentResolver.query(
                builder.build(),
                projection,
                selection,
                null,
                sortOrder,
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val locIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)
                val colorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DISPLAY_COLOR)

                while (cursor.moveToNext() && items.size < maxItems) {
                    val endMillis = cursor.getLong(endIdx)
                    if (endMillis < now) continue
                    val title = cursor.getString(titleIdx)?.trim().orEmpty().ifEmpty { "(Untitled event)" }
                    items.add(
                        CalendarEventItem(
                            id = cursor.getLong(idIdx),
                            title = title,
                            startMillis = cursor.getLong(beginIdx),
                            endMillis = endMillis,
                            isAllDay = cursor.getInt(allDayIdx) == 1,
                            location = cursor.getString(locIdx).orEmpty().trim(),
                            colorArgb = cursor.getInt(colorIdx),
                        ),
                    )
                }
            }
            items
        }.getOrDefault(emptyList())
    }
}

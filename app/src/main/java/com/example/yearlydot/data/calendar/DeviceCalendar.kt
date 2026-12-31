package com.example.yearlydot.data.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import android.provider.CalendarContract.Instances
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** 휴대폰의 캘린더(계정) 하나 */
data class DeviceCalendarInfo(
    val id: Long,
    val name: String,
    val accountName: String,
    val color: Int
)

/** 휴대폰 캘린더 일정 한 회차. 매년 반복 같은 반복 일정은 회차마다 따로 나온다. */
data class DeviceEvent(
    val eventId: Long,
    val title: String,
    val beginMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val color: Int,
    val calendarName: String
)

/**
 * Android 캘린더 제공자(CalendarContract) 접근. 네트워크 없이 기기 안에서만 읽고 쓰며,
 * Google 캘린더 등과의 동기화는 휴대폰의 계정 동기화가 맡는다.
 * 권한이 없으면 읽기는 빈 결과, 쓰기는 아무것도 하지 않는다.
 */
class DeviceCalendar(context: Context) {

    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    fun canRead(): Boolean = granted(Manifest.permission.READ_CALENDAR)

    fun canWrite(): Boolean = granted(Manifest.permission.WRITE_CALENDAR) && canRead()

    private fun granted(permission: String) =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    /** 캘린더 데이터가 바뀔 때마다(다른 앱에서 일정 추가 등) 신호를 보낸다 */
    fun changes(): Flow<Unit> = callbackFlow {
        trySend(Unit)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        resolver.registerContentObserver(CalendarContract.CONTENT_URI, true, observer)
        awaitClose { resolver.unregisterContentObserver(observer) }
    }

    /** 일정을 추가할 수 있는 캘린더 목록 */
    suspend fun writableCalendars(): List<DeviceCalendarInfo> = withContext(Dispatchers.IO) {
        if (!canRead()) return@withContext emptyList()
        val projection = arrayOf(
            Calendars._ID,
            Calendars.CALENDAR_DISPLAY_NAME,
            Calendars.ACCOUNT_NAME,
            Calendars.CALENDAR_COLOR
        )
        val selection = "${Calendars.VISIBLE} = 1 AND ${Calendars.CALENDAR_ACCESS_LEVEL} >= ${Calendars.CAL_ACCESS_CONTRIBUTOR}"
        runCatching {
            resolver.query(Calendars.CONTENT_URI, projection, selection, null, "${Calendars.ACCOUNT_NAME}, ${Calendars.CALENDAR_DISPLAY_NAME}")
                ?.use { c ->
                    buildList {
                        while (c.moveToNext()) {
                            add(
                                DeviceCalendarInfo(
                                    id = c.getLong(0),
                                    name = c.getString(1).orEmpty(),
                                    accountName = c.getString(2).orEmpty(),
                                    color = c.getInt(3)
                                )
                            )
                        }
                    }
                }
        }.getOrNull().orEmpty()
    }

    /** [start]..[end] 사이 일정을 날짜별로. 여러 날에 걸친 일정은 걸친 날마다 넣는다 */
    suspend fun events(start: LocalDate, end: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Map<LocalDate, List<DeviceEvent>> =
        withContext(Dispatchers.IO) {
            if (!canRead()) return@withContext emptyMap()
            // 종일 일정은 UTC 자정 기준으로 저장되므로 앞뒤로 하루씩 넉넉히 가져온 뒤 날짜로 거른다
            val begin = start.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val finish = end.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()
            val uri = Instances.CONTENT_URI.buildUpon().also {
                ContentUris.appendId(it, begin)
                ContentUris.appendId(it, finish)
            }.build()
            val projection = arrayOf(
                Instances.EVENT_ID,
                Instances.TITLE,
                Instances.BEGIN,
                Instances.END,
                Instances.ALL_DAY,
                Instances.DISPLAY_COLOR,
                Instances.CALENDAR_DISPLAY_NAME
            )
            val events = runCatching {
                resolver.query(uri, projection, "${Instances.VISIBLE} = 1", null, "${Instances.BEGIN} ASC")?.use { c ->
                    buildList {
                        while (c.moveToNext()) {
                            add(
                                DeviceEvent(
                                    eventId = c.getLong(0),
                                    title = c.getString(1).orEmpty(),
                                    beginMillis = c.getLong(2),
                                    endMillis = c.getLong(3),
                                    allDay = c.getInt(4) == 1,
                                    color = c.getInt(5),
                                    calendarName = c.getString(6).orEmpty()
                                )
                            )
                        }
                    }
                }
            }.getOrNull().orEmpty()
            groupByDay(events, start, end, zone)
        }

    /**
     * 종일 일정을 추가하거나, [existingEventId]가 아직 있으면 그 일정을 고친다. 실패하면 null.
     * 매년 반복은 RRULE로 넣는다(2/29 반복은 캘린더 규칙상 윤년에만 나온다).
     */
    suspend fun upsertAllDayEvent(
        calendarId: Long,
        existingEventId: Long?,
        date: LocalDate,
        title: String,
        description: String,
        yearly: Boolean
    ): Long? = withContext(Dispatchers.IO) {
        if (!canWrite()) return@withContext null
        val values = allDayValues(date, title, description, yearly)
        runCatching {
            if (existingEventId != null &&
                resolver.update(ContentUris.withAppendedId(Events.CONTENT_URI, existingEventId), values, null, null) > 0
            ) {
                return@runCatching existingEventId
            }
            values.put(Events.CALENDAR_ID, calendarId)
            resolver.insert(Events.CONTENT_URI, values)?.let(ContentUris::parseId)
        }.getOrNull()
    }

    /** 앱에서 이미 내보낸 일정의 내용만 고친다(앱에서 수정했을 때) */
    suspend fun updateAllDayEvent(eventId: Long, date: LocalDate, title: String, description: String, yearly: Boolean) {
        withContext(Dispatchers.IO) {
            if (!canWrite()) return@withContext
            runCatching {
                resolver.update(
                    ContentUris.withAppendedId(Events.CONTENT_URI, eventId),
                    allDayValues(date, title, description, yearly),
                    null,
                    null
                )
            }
        }
    }

    suspend fun deleteEvent(eventId: Long) {
        withContext(Dispatchers.IO) {
            if (!canWrite()) return@withContext
            runCatching { resolver.delete(ContentUris.withAppendedId(Events.CONTENT_URI, eventId), null, null) }
        }
    }

    private fun allDayValues(date: LocalDate, title: String, description: String, yearly: Boolean) = ContentValues().apply {
        val startUtc = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        put(Events.TITLE, title)
        put(Events.DESCRIPTION, description)
        put(Events.DTSTART, startUtc)
        put(Events.ALL_DAY, 1)
        put(Events.EVENT_TIMEZONE, "UTC")
        if (yearly) {
            // 반복 일정은 DTEND 대신 DURATION을 쓴다
            put(Events.RRULE, "FREQ=YEARLY")
            put(Events.DURATION, "P1D")
            putNull(Events.DTEND)
        } else {
            put(Events.DTEND, date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
            putNull(Events.RRULE)
            putNull(Events.DURATION)
        }
    }
}

/** 일정 회차를 걸친 날짜마다 나눠 담는다. 종일 일정은 UTC, 시간 일정은 기기 시간대 기준 */
internal fun groupByDay(
    events: List<DeviceEvent>,
    start: LocalDate,
    end: LocalDate,
    zone: ZoneId
): Map<LocalDate, List<DeviceEvent>> {
    val result = sortedMapOf<LocalDate, MutableList<DeviceEvent>>()
    events.forEach { event ->
        val eventZone = if (event.allDay) ZoneOffset.UTC else zone
        val first = Instant.ofEpochMilli(event.beginMillis).atZone(eventZone).toLocalDate()
        // 끝 시각은 포함하지 않는다(종일 하루짜리는 다음날 0시에 끝남)
        val lastMillis = maxOf(event.beginMillis, event.endMillis - 1)
        val last = Instant.ofEpochMilli(lastMillis).atZone(eventZone).toLocalDate()
        var day = maxOf(first, start)
        while (!day.isAfter(minOf(last, end))) {
            result.getOrPut(day) { mutableListOf() }.add(event)
            day = day.plusDays(1)
        }
    }
    // 하루 안에서는 종일 일정을 먼저, 그다음 시작 시각 순
    return result.mapValues { (_, list) -> list.sortedWith(compareBy({ !it.allDay }, { it.beginMillis })) }
}

package com.example.yearlydot.data.repository

import com.example.yearlydot.data.calendar.CalendarEventText
import com.example.yearlydot.data.calendar.DeviceCalendar
import com.example.yearlydot.data.calendar.DeviceCalendarInfo
import com.example.yearlydot.data.calendar.DeviceEvent
import com.example.yearlydot.data.db.DayEntryDao
import com.example.yearlydot.data.db.SpecialDayDao
import com.example.yearlydot.data.prefs.AppPrefs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** 내보내기 결과 */
data class ExportResult(val exported: Int, val failed: Int)

/** 휴대폰 캘린더 가져오기(달력 탭 표시)·내보내기 */
@OptIn(ExperimentalCoroutinesApi::class)
class CalendarRepository(
    private val dayEntryDao: DayEntryDao,
    private val specialDayDao: SpecialDayDao,
    private val deviceCalendar: DeviceCalendar,
    private val appPrefs: AppPrefs
) {
    val showDeviceEvents: Flow<Boolean> = appPrefs.showDeviceEvents

    suspend fun setShowDeviceEvents(show: Boolean) = appPrefs.setShowDeviceEvents(show)

    fun canRead() = deviceCalendar.canRead()

    fun canWrite() = deviceCalendar.canWrite()

    // 이 앱이 내보낸 일정. 앱의 특별한 날·기록과 겹쳐 두 번 보이지 않도록 가져오기에서 뺀다
    private val exportedEventIds: Flow<Set<Long>> = combine(
        dayEntryDao.observeCalendarEventIds(),
        specialDayDao.observeCalendarEventIds()
    ) { memoIds, specialIds -> (memoIds + specialIds).toSet() }

    /**
     * [start]..[end] 휴대폰 일정. 표시를 껐거나 권한이 없으면 빈 Map.
     * [refresh]가 값을 내보내면(화면 복귀 등 권한이 바뀌었을 수 있을 때) 다시 읽는다.
     */
    fun observeDeviceEvents(start: LocalDate, end: LocalDate, refresh: Flow<Any>): Flow<Map<LocalDate, List<DeviceEvent>>> =
        combine(showDeviceEvents, refresh) { show, _ -> show }
            .flatMapLatest { show ->
                if (!show || !deviceCalendar.canRead()) {
                    flowOf(emptyMap())
                } else {
                    combine(deviceCalendar.changes().conflate(), exportedEventIds) { _, exported -> exported }
                        .map { exported ->
                            deviceCalendar.events(start, end)
                                .mapValues { (_, events) -> events.filter { it.eventId !in exported } }
                                .filterValues { it.isNotEmpty() }
                        }
                }
            }

    suspend fun writableCalendars(): List<DeviceCalendarInfo> = deviceCalendar.writableCalendars()

    suspend fun lastExportCalendarId(): Long? = appPrefs.exportCalendarId()

    /** 특별한 날 하나를 [calendarId]에 일정으로 넣고 연결한다(편집 화면의 "휴대폰 캘린더에도 추가"). 성공하면 true */
    suspend fun linkSpecialDay(dayId: Long, calendarId: Long): Boolean {
        val day = specialDayDao.get(dayId) ?: return false
        val eventId = deviceCalendar.upsertAllDayEvent(calendarId, day.calendarEventId, day.date, day.title, "", day.repeatYearly)
            ?: return false
        specialDayDao.setCalendarEventId(dayId, eventId)
        appPrefs.setExportCalendarId(calendarId)
        return true
    }

    /** 연결을 끊고 휴대폰 캘린더에서 그 일정을 지운다. 앱의 특별한 날은 그대로 둔다 */
    suspend fun unlinkSpecialDay(dayId: Long) {
        val day = specialDayDao.get(dayId) ?: return
        day.calendarEventId?.let { deviceCalendar.deleteEvent(it) }
        specialDayDao.setCalendarEventId(dayId, null)
    }

    /**
     * 특별한 날(매년 반복 포함)·기록을 [calendarId]에 종일 일정으로 넣는다.
     * 이미 내보낸 항목은 새로 만들지 않고 그 일정을 고치므로 여러 번 눌러도 중복되지 않는다.
     */
    suspend fun export(calendarId: Long, includeSpecialDays: Boolean, includeMemos: Boolean): ExportResult {
        appPrefs.setExportCalendarId(calendarId)
        var exported = 0
        var failed = 0
        if (includeSpecialDays) {
            specialDayDao.getAll().forEach { day ->
                val id = deviceCalendar.upsertAllDayEvent(calendarId, day.calendarEventId, day.date, day.title, "", day.repeatYearly)
                if (id != null) {
                    if (id != day.calendarEventId) specialDayDao.setCalendarEventId(day.id, id)
                    exported++
                } else {
                    failed++
                }
            }
        }
        if (includeMemos) {
            dayEntryDao.getAll().forEach { entry ->
                val id = deviceCalendar.upsertAllDayEvent(
                    calendarId, entry.calendarEventId, entry.date,
                    CalendarEventText.memoTitle(entry.memo), entry.memo, yearly = false
                )
                if (id != null) {
                    if (id != entry.calendarEventId) dayEntryDao.setCalendarEventId(entry.date, id)
                    exported++
                } else {
                    failed++
                }
            }
        }
        return ExportResult(exported, failed)
    }
}

package com.example.yearlydot.ui.calendar

import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.provider.CalendarContract.Events
import android.widget.Toast
import com.example.yearlydot.R
import com.example.yearlydot.data.calendar.DeviceEvent
import java.time.LocalDate
import java.time.ZoneId

/*
 * 휴대폰 일정 수정·삭제·추가는 휴대폰 캘린더 앱에 맡긴다.
 * 반복 일정 범위, 알림, 참석자, 읽기 전용 캘린더 같은 경우를 캘린더 앱이 처리하고,
 * 돌아오면 DeviceCalendar.changes()가 변경을 감지해 달력에 바로 반영된다.
 */

/** 그 일정의 상세 화면(수정·삭제 가능)을 연다. 반복 일정은 누른 회차의 시각을 함께 넘긴다 */
fun Context.openDeviceEvent(event: DeviceEvent) {
    val intent = Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(Events.CONTENT_URI, event.eventId))
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.beginMillis)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endMillis)
    startCalendarApp(intent)
}

/** [date] 오전 9시~10시로 채운 새 일정 입력 화면을 연다(시간·종일 여부는 캘린더 앱에서 바꾼다) */
fun Context.addDeviceEvent(date: LocalDate, zone: ZoneId = ZoneId.systemDefault()) {
    val begin = date.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
    val intent = Intent(Intent.ACTION_INSERT, Events.CONTENT_URI)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, begin + 60 * 60 * 1000)
    startCalendarApp(intent)
}

private fun Context.startCalendarApp(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, R.string.calendar_app_missing, Toast.LENGTH_LONG).show()
    }
}

package com.example.yearlydot.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "day_entry")
data class DayEntry(
    @PrimaryKey val date: LocalDate,
    val memo: String,
    val updatedAt: Long = System.currentTimeMillis(),
    // 휴대폰 캘린더로 내보낸 일정의 Events._ID. 내보낸 적 없으면 null (DB v2에서 추가)
    val calendarEventId: Long? = null
)

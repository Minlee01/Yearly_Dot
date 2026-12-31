package com.example.yearlydot.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * 새 특별한 날의 처음 테두리 색. 테마와 관계없다.
 * 예전 버전에서 색 없이(null) 저장된 날도 이 색으로 표시한다.
 */
const val DEFAULT_SPECIAL_BORDER_COLOR: Int = 0xFFC2C2C2.toInt()

@Entity(tableName = "special_day")
data class SpecialDay(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val title: String,
    val colorArgb: Int? = null,        // null이면 DEFAULT_SPECIAL_BORDER_COLOR
    val repeatYearly: Boolean = false,
    // 휴대폰 캘린더로 내보낸 일정의 Events._ID. 내보낸 적 없으면 null (DB v2에서 추가)
    val calendarEventId: Long? = null
)

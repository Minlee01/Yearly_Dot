package com.example.yearlydot.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.yearlydot.data.model.SpecialDay
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface SpecialDayDao {
    @Query("SELECT * FROM special_day ORDER BY date")
    fun observeAll(): Flow<List<SpecialDay>>

    // 매년 반복 항목은 연도와 무관하게 모두 가져와 Repository에서 월/일로 매칭한다
    @Query("SELECT * FROM special_day WHERE date BETWEEN :start AND :end OR repeatYearly = 1 ORDER BY date")
    fun observeInRangeOrRepeating(start: LocalDate, end: LocalDate): Flow<List<SpecialDay>>

    @Query("SELECT * FROM special_day ORDER BY date")
    suspend fun getAll(): List<SpecialDay>

    @Query("SELECT COUNT(*) FROM special_day")
    suspend fun count(): Int

    @Query("SELECT calendarEventId FROM special_day WHERE calendarEventId IS NOT NULL")
    fun observeCalendarEventIds(): Flow<List<Long>>

    @Query("UPDATE special_day SET calendarEventId = :eventId WHERE id = :id")
    suspend fun setCalendarEventId(id: Long, eventId: Long?)

    @Query("SELECT * FROM special_day WHERE id = :id")
    suspend fun get(id: Long): SpecialDay?

    @Insert
    suspend fun insert(day: SpecialDay): Long

    @Update
    suspend fun update(day: SpecialDay)

    @Delete
    suspend fun delete(day: SpecialDay)
}

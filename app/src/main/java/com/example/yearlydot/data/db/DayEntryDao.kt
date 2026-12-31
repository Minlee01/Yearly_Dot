package com.example.yearlydot.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.yearlydot.data.model.DayEntry
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface DayEntryDao {
    @Query("SELECT * FROM day_entry WHERE date = :date")
    fun observe(date: LocalDate): Flow<DayEntry?>

    @Query("SELECT * FROM day_entry WHERE date = :date")
    suspend fun get(date: LocalDate): DayEntry?

    @Query("SELECT * FROM day_entry ORDER BY date")
    suspend fun getAll(): List<DayEntry>

    @Query("SELECT COUNT(*) FROM day_entry")
    suspend fun count(): Int

    @Query("SELECT * FROM day_entry WHERE date BETWEEN :start AND :end ORDER BY date")
    fun observeInRange(start: LocalDate, end: LocalDate): Flow<List<DayEntry>>

    @Query("SELECT calendarEventId FROM day_entry WHERE calendarEventId IS NOT NULL")
    fun observeCalendarEventIds(): Flow<List<Long>>

    @Query("UPDATE day_entry SET calendarEventId = :eventId WHERE date = :date")
    suspend fun setCalendarEventId(date: LocalDate, eventId: Long?)

    @Query("SELECT date FROM day_entry WHERE date BETWEEN :start AND :end")
    fun observeDatesInRange(start: LocalDate, end: LocalDate): Flow<List<LocalDate>>

    @Query("SELECT * FROM day_entry WHERE date BETWEEN :start AND :end ORDER BY date")
    suspend fun getInRange(start: LocalDate, end: LocalDate): List<DayEntry>

    @Upsert
    suspend fun upsert(entry: DayEntry)

    @Query("DELETE FROM day_entry WHERE date = :date")
    suspend fun delete(date: LocalDate)
}

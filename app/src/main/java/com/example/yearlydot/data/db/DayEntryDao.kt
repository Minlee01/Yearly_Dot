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

    @Query("SELECT date FROM day_entry WHERE date BETWEEN :start AND :end")
    fun observeDatesInRange(start: LocalDate, end: LocalDate): Flow<List<LocalDate>>

    @Upsert
    suspend fun upsert(entry: DayEntry)

    @Query("DELETE FROM day_entry WHERE date = :date")
    suspend fun delete(date: LocalDate)
}

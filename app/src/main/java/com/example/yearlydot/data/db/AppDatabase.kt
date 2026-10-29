package com.example.yearlydot.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.yearlydot.data.model.DayEntry
import com.example.yearlydot.data.model.SpecialDay

@Database(entities = [DayEntry::class, SpecialDay::class], version = 1)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dayEntryDao(): DayEntryDao
    abstract fun specialDayDao(): SpecialDayDao

    companion object {
        const val NAME = "year_dots.db"
    }
}

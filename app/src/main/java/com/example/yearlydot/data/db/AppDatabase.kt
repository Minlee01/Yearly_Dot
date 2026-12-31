package com.example.yearlydot.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.yearlydot.data.model.DayEntry
import com.example.yearlydot.data.model.SpecialDay

@Database(entities = [DayEntry::class, SpecialDay::class], version = AppDatabase.VERSION)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dayEntryDao(): DayEntryDao
    abstract fun specialDayDao(): SpecialDayDao

    companion object {
        const val NAME = "year_dots.db"

        // 엔티티를 바꾸면 VERSION을 올리고 Migrations.kt에 변환 코드를 함께 추가한다(docs/claude.md)
        const val VERSION = 2
    }
}

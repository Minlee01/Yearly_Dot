package com.example.yearlydot.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "day_entry")
data class DayEntry(
    @PrimaryKey val date: LocalDate,
    val memo: String,
    val updatedAt: Long = System.currentTimeMillis()
)

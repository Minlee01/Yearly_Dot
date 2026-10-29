package com.example.yearlydot.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "special_day")
data class SpecialDay(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val title: String,
    val colorArgb: Int? = null,
    val repeatYearly: Boolean = false
)

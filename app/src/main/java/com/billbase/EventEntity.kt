package com.billbase

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val name: String,

    val description: String = "",

    val startDate: Long = LocalDate.now().toEpochDay(),

    val endDate: Long = LocalDate.now().toEpochDay(),

    val closed: Boolean = false,

    val createdAt: Long = System.currentTimeMillis()
)
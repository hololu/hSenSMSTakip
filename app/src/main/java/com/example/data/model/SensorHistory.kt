package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sensor_history")
data class SensorHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceName: String,
    val temperature: Double,
    val humidity: Double,
    val uptime: Long,
    val timestamp: Long = System.currentTimeMillis()
)

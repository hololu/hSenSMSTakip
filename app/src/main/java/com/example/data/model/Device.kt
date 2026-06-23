package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "devices")
data class Device(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val deviceName: String, // Girişte sorulan cihaz adı örn: hSenSMS-c007dd
    val alias: String,      // Kullanıcı dostu adı örn: Depo-A
    val location: String,   // Konum tanımı örn: Ankara Deposu
    val groupName: String,  // Gruplama için örn: Gıda Bölümü
    val tempMin: Double = 15.0,
    val tempMax: Double = 30.0,
    val humMin: Double = 30.0,
    val humMax: Double = 70.0,
    val alarmEnabled: Boolean = true,
    val isFav: Boolean = false,
    val lastTemperature: Double? = null,
    val lastHumidity: Double? = null,
    val lastUpdated: Long? = null
)

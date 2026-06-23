package com.example.data.db

import androidx.room.*
import com.example.data.model.Device
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceDao {
    @Query("SELECT * FROM devices ORDER BY id DESC")
    fun getAllDevices(): Flow<List<Device>>

    @Query("SELECT * FROM devices WHERE deviceName = :deviceName LIMIT 1")
    suspend fun getDeviceByName(deviceName: String): Device?

    @Query("SELECT * FROM devices WHERE id = :id LIMIT 1")
    suspend fun getDeviceById(id: Int): Device?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDevice(device: Device): Long

    @Update
    suspend fun updateDevice(device: Device)

    @Delete
    suspend fun deleteDevice(device: Device)

    @Query("UPDATE devices SET lastTemperature = :temp, lastHumidity = :hum, lastUpdated = :timestamp WHERE deviceName = :deviceName")
    suspend fun updateLastReadings(deviceName: String, temp: Double, hum: Double, timestamp: Long)
}

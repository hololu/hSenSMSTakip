package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.SensorHistory
import kotlinx.coroutines.flow.Flow

@Dao
interface SensorHistoryDao {
    @Query("SELECT * FROM sensor_history WHERE deviceName = :deviceName ORDER BY timestamp DESC")
    fun getHistoryForDevice(deviceName: String): Flow<List<SensorHistory>>

    @Query("SELECT * FROM sensor_history WHERE deviceName = :deviceName AND timestamp >= :sinceTimestamp ORDER BY timestamp ASC")
    fun getHistorySince(deviceName: String, sinceTimestamp: Long): Flow<List<SensorHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: SensorHistory)

    @Query("DELETE FROM sensor_history WHERE timestamp < :limitTimestamp")
    suspend fun deleteOldRecords(limitTimestamp: Long)
}

package com.example.data.repository

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.data.db.DeviceDao
import com.example.data.db.SensorHistoryDao
import com.example.data.model.Device
import com.example.data.model.SensorHistory
import com.example.data.mqtt.MqttManager
import com.example.data.mqtt.MqttStatus
import com.example.data.mqtt.SensorMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

data class AlarmEvent(
    val deviceName: String,
    val alias: String,
    val message: String,
    val temperature: Double,
    val humidity: Double,
    val isTempBreached: Boolean,
    val isHumBreached: Boolean
)

class SensorRepository(
    private val context: Context,
    private val deviceDao: DeviceDao,
    private val sensorHistoryDao: SensorHistoryDao,
    private val mqttManager: MqttManager
) {
    private val scope = CoroutineScope(Dispatchers.IO)
    
    val allDevices: Flow<List<Device>> = deviceDao.getAllDevices().flowOn(Dispatchers.IO)
    val mqttStatus: Flow<MqttStatus> = mqttManager.connectionStatus
    
    // Throttled notification times (DeviceName -> Timestamp) to avoid alert fatigue (e.g. 2 minutes threshold)
    private val lastNotificationTime = ConcurrentHashMap<String, Long>()
    private val notificationThrottleMs = 120 * 1000L // 2 dakika

    private val _alarmEvents = MutableSharedFlow<AlarmEvent>(
        extraBufferCapacity = 50,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val alarmEvents: SharedFlow<AlarmEvent> = _alarmEvents

    init {
        createNotificationChannel()
        
        // Listen to active live MQTT updates and save them/report alarms
        scope.launch {
            mqttManager.sensorUpdates.collect { message ->
                processSensorMessage(message)
            }
        }

        // Auto-register existing devices when app loads
        scope.launch {
            allDevices.collect { devices ->
                devices.forEach { device ->
                    mqttManager.registerDevice(device.deviceName)
                }
            }
        }
    }

    suspend fun addDevice(deviceName: String, alias: String, location: String, groupName: String): Boolean {
        // Check if device already exists
        val existing = deviceDao.getDeviceByName(deviceName)
        if (existing != null) {
            return false
        }
        
        val newDevice = Device(
            deviceName = deviceName.trim(),
            alias = alias.trim().ifEmpty { deviceName },
            location = location.trim().ifEmpty { "Tanımsız Konum" },
            groupName = groupName.trim().ifEmpty { "Genel" }
        )
        
        deviceDao.insertDevice(newDevice)
        mqttManager.registerDevice(newDevice.deviceName)
        return true
    }

    suspend fun updateDevice(device: Device) {
        deviceDao.updateDevice(device)
    }

    suspend fun deleteDevice(device: Device) {
        deviceDao.deleteDevice(device)
        mqttManager.unregisterDevice(device.deviceName)
        lastNotificationTime.remove(device.deviceName)
    }

    fun getHistorySince24Hours(deviceName: String): Flow<List<SensorHistory>> {
        val since = System.currentTimeMillis() - (24 * 60 * 60 * 1000L)
        return sensorHistoryDao.getHistorySince(deviceName, since).flowOn(Dispatchers.IO)
    }

    private suspend fun processSensorMessage(message: SensorMessage) {
        val device = deviceDao.getDeviceByName(message.deviceName) ?: return
        
        val now = System.currentTimeMillis()
        
        // Update device current readings in DB block
        deviceDao.updateLastReadings(message.deviceName, message.temperature, message.humidity, now)

        // Save history in historical table
        val historyRecord = SensorHistory(
            deviceName = message.deviceName,
            temperature = message.temperature,
            humidity = message.humidity,
            uptime = message.uptime,
            timestamp = now
        )
        sensorHistoryDao.insertRecord(historyRecord)

        // Prune old history entries (retention of 24 hours)
        val cutoff = now - (24 * 60 * 60 * 1000L)
        sensorHistoryDao.deleteOldRecords(cutoff)

        // Check alarm status
        if (device.alarmEnabled) {
            val isTempMinBreached = message.temperature < device.tempMin
            val isTempMaxBreached = message.temperature > device.tempMax
            val isHumMinBreached = message.humidity < device.humMin
            val isHumMaxBreached = message.humidity > device.humMax

            val isTempBreached = isTempMinBreached || isTempMaxBreached
            val isHumBreached = isHumMinBreached || isHumMaxBreached

            if (isTempBreached || isHumBreached) {
                val tempMsg = when {
                    isTempMinBreached -> "Düşük Sıcaklık Uyarısı (Min: ${device.tempMin}°C, Ölçülen: ${message.temperature}°C)"
                    isTempMaxBreached -> "Yüksek Sıcaklık Uyarısı (Max: ${device.tempMax}°C, Ölçülen: ${message.temperature}°C)"
                    else -> ""
                }

                val humMsg = when {
                    isHumMinBreached -> "Düşük Nem Uyarısı (Min: ${device.humMin}%, Ölçülen: ${message.humidity}%)"
                    isHumMaxBreached -> "Yüksek Nem Uyarısı (Max: ${device.humMax}%, Ölçülen: ${message.humidity}%)"
                    else -> ""
                }

                val fullAlertMessage = listOf(tempMsg, humMsg).filter { it.isNotEmpty() }.joinToString(", ")
                
                // Construct and emit alarm event to trigger visual beep alarm in foreground
                val alarmEvent = AlarmEvent(
                    deviceName = device.deviceName,
                    alias = device.alias,
                    message = fullAlertMessage,
                    temperature = message.temperature,
                    humidity = message.humidity,
                    isTempBreached = isTempBreached,
                    isHumBreached = isHumBreached
                )
                _alarmEvents.emit(alarmEvent)

                // Trigger Android notification system with throttle
                val lastAlert = lastNotificationTime[device.deviceName] ?: 0L
                if (now - lastAlert >= notificationThrottleMs) {
                    showLocalNotification(device, fullAlertMessage)
                    lastNotificationTime[device.deviceName] = now
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "hSenSMS Limit Alarmları"
            val descriptionText = "Sıcaklık ve nem limit aşım bildirimleri"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel("hsensms_alerts", name, importance).apply {
                description = descriptionText
                enableLights(true)
                enableVibration(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun showLocalNotification(device: Device, alarmMessage: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        // Use a unique ID based on the device name hash code
        val notificationId = device.deviceName.hashCode()

        val builder = NotificationCompat.Builder(context, "hsensms_alerts")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("🚨 KRİTİK SEVİYE: ${device.alias}")
            .setContentText(alarmMessage)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVibrate(longArrayOf(0, 500, 250, 500))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)

        notificationManager.notify(notificationId, builder.build())
    }
}

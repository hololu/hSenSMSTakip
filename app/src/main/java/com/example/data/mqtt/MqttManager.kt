package com.example.data.mqtt

import android.content.Context
import android.util.Log
import com.example.data.model.SensorHistory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.eclipse.paho.client.mqttv3.*
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONObject
import java.util.UUID

enum class MqttStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class SensorMessage(
    val deviceName: String,
    val temperature: Double,
    val humidity: Double,
    val sensor: String,
    val uptime: Long,
    val timestamp: Long = System.currentTimeMillis()
)

class MqttManager private constructor(context: Context) {

    private val appContext = context.applicationContext
    private var mqttClient: MqttClient? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _connectionStatus = MutableStateFlow(MqttStatus.DISCONNECTED)
    val connectionStatus: StateFlow<MqttStatus> = _connectionStatus

    private val _sensorUpdates = MutableSharedFlow<SensorMessage>(extraBufferCapacity = 100)
    val sensorUpdates: SharedFlow<SensorMessage> = _sensorUpdates

    private val activeSubscribedDevices = mutableSetOf<String>()

    companion object {
        private const val TAG = "MqttManager"
        private const val SERVER_URI = "tcp://mqtt.mustafaozkaya.tr:1883"
        private const val USERNAME = "mqtt01"
        private const val PASSWORD = "1q2w3e4r"

        @Volatile
        private var INSTANCE: MqttManager? = null

        fun getInstance(context: Context): MqttManager {
            return INSTANCE ?: synchronized(this) {
                val instance = MqttManager(context)
                INSTANCE = instance
                instance
            }
        }
    }

    fun connect() {
        if (_connectionStatus.value == MqttStatus.CONNECTED || _connectionStatus.value == MqttStatus.CONNECTING) {
            return
        }

        scope.launch {
            _connectionStatus.value = MqttStatus.CONNECTING
            try {
                val clientId = "hSen_Android_" + UUID.randomUUID().toString().take(6)
                mqttClient = MqttClient(SERVER_URI, clientId, MemoryPersistence())

                val options = MqttConnectOptions().apply {
                    userName = USERNAME
                    password = PASSWORD.toCharArray()
                    isAutomaticReconnect = true
                    isCleanSession = true
                    connectionTimeout = 15
                    keepAliveInterval = 60
                }

                mqttClient?.setCallback(object : MqttCallbackExtended {
                    override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                        Log.d(TAG, "MQTT baglantisi tamamlandi. Reconnect: $reconnect")
                        _connectionStatus.value = MqttStatus.CONNECTED
                        // Re-subscribe to all active devices when connection is established
                        resubscribeAll()
                    }

                    override fun connectionLost(cause: Throwable?) {
                        Log.e(TAG, "MQTT baglantisi koptu!", cause)
                        _connectionStatus.value = MqttStatus.DISCONNECTED
                    }

                    override fun messageArrived(topic: String?, message: MqttMessage?) {
                        topic ?: return
                        message ?: return
                        try {
                            val payload = String(message.payload)
                            Log.d(TAG, "Mesaş geldi [$topic]: $payload")
                            parseAndEmit(payload)
                        } catch (e: Exception) {
                            Log.e(TAG, "Gelen mesaj islenirken hata olustu", e)
                        }
                    }

                    override fun deliveryComplete(token: IMqttDeliveryToken?) {
                        // Publish edilmedigi icin bos kalabilir
                    }
                })

                mqttClient?.connect(options)
                _connectionStatus.value = MqttStatus.CONNECTED
                Log.d(TAG, "MQTT Broker baglantisi basarili.")
            } catch (e: Exception) {
                Log.e(TAG, "MQTT Broker baglantisinda hata!", e)
                _connectionStatus.value = MqttStatus.ERROR
            }
        }
    }

    fun disconnect() {
        scope.launch {
            try {
                mqttClient?.disconnect()
                mqttClient?.close()
                mqttClient = null
                _connectionStatus.value = MqttStatus.DISCONNECTED
                Log.d(TAG, "MQTT baglantisi kapatildi.")
            } catch (e: Exception) {
                Log.e(TAG, "MQTT disconnected fails", e)
            }
        }
    }

    fun registerDevice(deviceName: String) {
        synchronized(activeSubscribedDevices) {
            if (activeSubscribedDevices.add(deviceName)) {
                subscribeToDeviceTopic(deviceName)
            }
        }
    }

    fun unregisterDevice(deviceName: String) {
        synchronized(activeSubscribedDevices) {
            if (activeSubscribedDevices.remove(deviceName)) {
                unsubscribeFromDeviceTopic(deviceName)
            }
        }
    }

    private fun subscribeToDeviceTopic(deviceName: String) {
        val topic = "hsensms/$deviceName/sensor"
        if (_connectionStatus.value == MqttStatus.CONNECTED) {
            scope.launch {
                try {
                    mqttClient?.subscribe(topic, 1)
                    Log.i(TAG, "Topige abone olundu: $topic")
                } catch (e: Exception) {
                    Log.e(TAG, "Abone olunurken hata ($topic)", e)
                }
            }
        }
    }

    private fun unsubscribeFromDeviceTopic(deviceName: String) {
        val topic = "hsensms/$deviceName/sensor"
        if (_connectionStatus.value == MqttStatus.CONNECTED) {
            scope.launch {
                try {
                    mqttClient?.unsubscribe(topic)
                    Log.i(TAG, "Abonelik iptal edildi: $topic")
                } catch (e: Exception) {
                    Log.e(TAG, "Abonelik iptali sirasinda hata ($topic)", e)
                }
            }
        }
    }

    private fun resubscribeAll() {
        synchronized(activeSubscribedDevices) {
            for (device in activeSubscribedDevices) {
                subscribeToDeviceTopic(device)
            }
        }
    }

    private fun parseAndEmit(payload: String) {
        try {
            val json = JSONObject(payload)
            // Ornek veri: {"temperature":19.09,"humidity":59.31,"sensor":"AHT10","unit_temp":"celsius","unit_hum":"percent","uptime":40350,"device":"hSenSMS-c007dd"}
            val device = json.optString("device", "")
            val temp = json.optDouble("temperature", Double.NaN)
            val hum = json.optDouble("humidity", Double.NaN)

            if (device.isNotEmpty() && !temp.isNaN() && !hum.isNaN()) {
                val sensor = json.optString("sensor", "AHT10")
                val uptime = json.optLong("uptime", 0L)

                val msg = SensorMessage(
                    deviceName = device,
                    temperature = temp,
                    humidity = hum,
                    sensor = sensor,
                    uptime = uptime
                )

                scope.launch {
                    _sensorUpdates.emit(msg)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "JSON parse hatasi. Payload: $payload", e)
        }
    }
}

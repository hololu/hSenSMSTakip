package com.example.ui.viewmodel

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.Device
import com.example.data.model.SensorHistory
import com.example.data.mqtt.MqttManager
import com.example.data.mqtt.MqttStatus
import com.example.data.repository.AlarmEvent
import com.example.data.repository.SensorRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SensorViewModel(private val repository: SensorRepository) : ViewModel() {

    private val TAG = "SensorViewModel"
    private var toneGenerator: ToneGenerator? = null

    // Real-time alarm flow for heads-up notifications
    val alarmEvents = repository.alarmEvents

    // Filter states
    private val _selectedLocationFilter = MutableStateFlow("Tümü")
    val selectedLocationFilter: StateFlow<String> = _selectedLocationFilter.asStateFlow()

    private val _selectedGroupFilter = MutableStateFlow("Tümü")
    val selectedGroupFilter: StateFlow<String> = _selectedGroupFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Connection Info
    val mqttStatus: StateFlow<MqttStatus> = repository.mqttStatus.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MqttStatus.DISCONNECTED
    )

    // Devices & filtered list
    val allDevices = repository.allDevices.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val filteredDevices: StateFlow<List<Device>> = combine(
        allDevices,
        _selectedLocationFilter,
        _selectedGroupFilter,
        _searchQuery
    ) { devices, location, group, query ->
        devices.filter { device ->
            val matchesLocation = location == "Tümü" || device.location.equals(location, ignoreCase = true)
            val matchesGroup = group == "Tümü" || device.groupName.equals(group, ignoreCase = true)
            val matchesSearch = query.isEmpty() ||
                    device.alias.contains(query, ignoreCase = true) ||
                    device.deviceName.contains(query, ignoreCase = true) ||
                    device.location.contains(query, ignoreCase = true)
            
            matchesLocation && matchesGroup && matchesSearch
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Extract dynamic locations and groups for the filtering UI list
    val dynamicLocationsInDb: StateFlow<List<String>> = allDevices.combine(flowOf(Unit)) { devices, _ ->
        val list = devices.map { it.location }.filter { it.isNotEmpty() }.distinct().sorted()
        listOf("Tümü") + list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("Tümü"))

    val dynamicGroupsInDb: StateFlow<List<String>> = allDevices.combine(flowOf(Unit)) { devices, _ ->
        val list = devices.map { it.groupName }.filter { it.isNotEmpty() }.distinct().sorted()
        listOf("Tümü") + list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("Tümü"))

    // Selected Device Details (History and editing)
    private val _selectedDevice = MutableStateFlow<Device?>(null)
    val selectedDevice: StateFlow<Device?> = _selectedDevice.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedDeviceHistory: StateFlow<List<SensorHistory>> = _selectedDevice
        .flatMapLatest { device ->
            if (device != null) {
                repository.getHistorySince24Hours(device.deviceName)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Active live alarms state
    private val _activeAlarms = MutableStateFlow<Map<String, AlarmEvent>>(emptyMap())
    val activeAlarms: StateFlow<Map<String, AlarmEvent>> = _activeAlarms.asStateFlow()

    init {
        // Initialize simple hardware tone generator for safety warnings/audible alarms
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 85)
        } catch (e: Exception) {
            Log.e(TAG, "ToneGenerator baslatilamadi", e)
        }

        // Collect repository alarm events live to update state and beep
        viewModelScope.launch {
            repository.alarmEvents.collect { alarm ->
                // Add or update active alarm
                val updatedMap = _activeAlarms.value.toMutableMap()
                updatedMap[alarm.deviceName] = alarm
                _activeAlarms.value = updatedMap

                // Play custom local audible alarm warning
                triggerAlarmBeep()
            }
        }
    }

    private fun triggerAlarmBeep() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Double high pitched warning pip
                toneGenerator?.startTone(ToneGenerator.TONE_CDMA_PIP, 400)
            } catch (e: Exception) {
                Log.e(TAG, "Buzzer beeper fails", e)
            }
        }
    }

    fun dismissAlarm(deviceName: String) {
        val updatedMap = _activeAlarms.value.toMutableMap()
        updatedMap.remove(deviceName)
        _activeAlarms.value = updatedMap
    }

    fun setLocationFilter(loc: String) {
        _selectedLocationFilter.value = loc
    }

    fun setGroupFilter(grp: String) {
        _selectedGroupFilter.value = grp
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectDevice(device: Device?) {
        _selectedDevice.value = device
    }

    fun addDevice(deviceName: String, alias: String, location: String, groupName: String, onResult: (Boolean, String) -> Unit) {
        if (deviceName.trim().isEmpty()) {
            onResult(false, "Cihaz adı boş bırakılamaz")
            return
        }
        viewModelScope.launch {
            val success = repository.addDevice(deviceName, alias, location, groupName)
            if (success) {
                onResult(true, "Cihaz başarıyla eklendi")
            } else {
                onResult(false, "Bu cihaz zaten kayıtlı")
            }
        }
    }

    fun updateDeviceLimits(
        device: Device,
        alias: String,
        location: String,
        groupName: String,
        tempMin: Double,
        tempMax: Double,
        humMin: Double,
        humMax: Double,
        alarmEnabled: Boolean
    ) {
        viewModelScope.launch {
            val updated = device.copy(
                alias = alias,
                location = location,
                groupName = groupName,
                tempMin = tempMin,
                tempMax = tempMax,
                humMin = humMin,
                humMax = humMax,
                alarmEnabled = alarmEnabled
            )
            repository.updateDevice(updated)
            // If currently selected device matches, update selected model state
            if (_selectedDevice.value?.id == device.id) {
                _selectedDevice.value = updated
            }
        }
    }

    fun toggleDeviceFav(device: Device) {
        viewModelScope.launch {
            val updated = device.copy(isFav = !device.isFav)
            repository.updateDevice(updated)
            if (_selectedDevice.value?.id == device.id) {
                _selectedDevice.value = updated
            }
        }
    }

    fun deleteDevice(device: Device) {
        viewModelScope.launch {
            repository.deleteDevice(device)
            if (_selectedDevice.value?.id == device.id) {
                _selectedDevice.value = null
            }
            // Clear any active alarms for this deleted device
            dismissAlarm(device.deviceName)
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            toneGenerator?.release()
        } catch (e: Exception) {
            // Safe ignore
        }
    }
}

class SensorViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SensorViewModel::class.java)) {
            val db = AppDatabase.getDatabase(context)
            val mqtt = MqttManager.getInstance(context)
            val repo = SensorRepository(context, db.deviceDao(), db.sensorHistoryDao(), mqtt)
            @Suppress("UNCHECKED_CAST")
            return SensorViewModel(repo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

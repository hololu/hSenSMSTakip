package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Device
import com.example.data.mqtt.MqttStatus
import com.example.data.repository.AlarmEvent
import com.example.ui.viewmodel.SensorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboard(
    viewModel: SensorViewModel,
    onDeviceSelected: (Device) -> Unit,
    onAddDeviceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val devices by viewModel.filteredDevices.collectAsState()
    val mqttStatus by viewModel.mqttStatus.collectAsState()
    val activeAlarms by viewModel.activeAlarms.collectAsState()
    
    val locations by viewModel.dynamicLocationsInDb.collectAsState()
    val groups by viewModel.dynamicGroupsInDb.collectAsState()
    
    val selectedLocation by viewModel.selectedLocationFilter.collectAsState()
    val selectedGroup by viewModel.selectedGroupFilter.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    
    var showLocationDropdown by remember { mutableStateOf(false) }
    var showGroupDropdown by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            text = "hSenSMS Panel",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 24.sp,
                            color = Color(0xFF1B1B1F),
                            letterSpacing = (-0.5).sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            val dotColor = when (mqttStatus) {
                                MqttStatus.CONNECTED -> Color(0xFF4CAF50)
                                MqttStatus.CONNECTING -> Color(0xFFFFC107)
                                else -> Color(0xFFBA1A1A)
                            }
                            val statusText = when (mqttStatus) {
                                MqttStatus.CONNECTED -> "MQTT Sunucusu Bağlı"
                                MqttStatus.CONNECTING -> "Sunucuya Bağlanıyor..."
                                else -> "Bağlantı Yok"
                            }
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Text(
                                text = statusText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF44474E)
                            )
                        }
                    }
                },
                actions = {
                    // Modern Minimalist header button from design markup
                    IconButton(
                        onClick = onAddDeviceClick,
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFD6E3FF))
                            .testTag("add_header_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Cihaz Ekle",
                            tint = Color(0xFF001B3D),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF3F4F9),
                    titleContentColor = Color(0xFF1B1B1F)
                ),
                modifier = Modifier.testTag("main_top_app_bar")
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddDeviceClick,
                containerColor = Color(0xFFD6E3FF),
                contentColor = Color(0xFF001B3D),
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_device_fab"),
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Cihaz Ekle",
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Active Critical Emergency Banner Display
            ActiveAlarmsBanner(activeAlarms = activeAlarms, onDismiss = { viewModel.dismissAlarm(it) })

            // Search and Filters Bar Layout (Clean Minimalism layout)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(32.dp),
                border = BorderStroke(1.dp, Color(0xFFE1E2EC)),
                elevation = CardDefaults.cardElevation(0.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Search bar text entry
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Cihaz adı veya konum ara...", fontSize = 14.sp, color = Color(0xFF74777F)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Ara", tint = Color(0xFF74777F)) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Temizle", tint = Color(0xFF74777F))
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFF3F4F9),
                            unfocusedContainerColor = Color(0xFFF3F4F9),
                            focusedBorderColor = Color(0xFF005FB0),
                            unfocusedBorderColor = Color.Transparent
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Location Filter Dropdown Button
                        Box(modifier = Modifier.weight(1f)) {
                            Button(
                                onClick = { showLocationDropdown = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("location_filter_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFF3F4F9),
                                    contentColor = Color(0xFF1B1B1F)
                                )
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF005FB0))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Konum: $selectedLocation",
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            DropdownMenu(
                                expanded = showLocationDropdown,
                                onDismissRequest = { showLocationDropdown = false },
                                modifier = Modifier.testTag("location_filter_dropdown")
                            ) {
                                locations.forEach { loc ->
                                    DropdownMenuItem(
                                        text = { Text(loc) },
                                        onClick = {
                                            viewModel.setLocationFilter(loc)
                                            showLocationDropdown = false
                                        }
                                    )
                                }
                            }
                        }

                        // Group Filter Dropdown Button
                        Box(modifier = Modifier.weight(1f)) {
                            Button(
                                onClick = { showGroupDropdown = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("group_filter_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFF3F4F9),
                                    contentColor = Color(0xFF1B1B1F)
                                )
                            ) {
                                Icon(Icons.Default.List, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF005FB0))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Grup: $selectedGroup",
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            DropdownMenu(
                                expanded = showGroupDropdown,
                                onDismissRequest = { showGroupDropdown = false },
                                modifier = Modifier.testTag("group_filter_dropdown")
                            ) {
                                groups.forEach { grp ->
                                    DropdownMenuItem(
                                        text = { Text(grp) },
                                        onClick = {
                                            viewModel.setGroupFilter(grp)
                                            showGroupDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Central Device Lists Render Area
            if (devices.isEmpty()) {
                EmptyStateView(
                    searchQuery = searchQuery,
                    selectedLocation = selectedLocation,
                    selectedGroup = selectedGroup,
                    onClearFilters = {
                        viewModel.setSearchQuery("")
                        viewModel.setLocationFilter("Tümü")
                        viewModel.setGroupFilter("Tümü")
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(
                        items = devices,
                        key = { it.id }
                    ) { device ->
                        DeviceCard(
                            device = device,
                            onCardClick = { onDeviceSelected(device) },
                            onFavToggle = { viewModel.toggleDeviceFav(device) },
                            isActiveAlarm = activeAlarms.containsKey(device.deviceName)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MqttStatusBadge(status: MqttStatus) {
    val (bgColor, textColor, text, icon) = when (status) {
        MqttStatus.CONNECTED -> Quadruple(
            Color(0xFFE8F5E9),
            Color(0xFF2E7D32),
            "Sunucu Bağlı",
            Icons.Default.Check
        )
        MqttStatus.CONNECTING -> Quadruple(
            Color(0xFFFFFDE7),
            Color(0xFFF57F17),
            "Bağlanıyor...",
            Icons.Default.Refresh
        )
        MqttStatus.DISCONNECTED -> Quadruple(
            Color(0xFFFFEBEE),
            Color(0xFFC62828),
            "Bağlantı Yok",
            Icons.Default.Warning
        )
        MqttStatus.ERROR -> Quadruple(
            Color(0xFFFFEBEE),
            Color(0xFFC62828),
            "Sunucu Hatası",
            Icons.Default.Warning
        )
    }

    Row(
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            color = textColor,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
    }
}

// 4-tuple utility
private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun ActiveAlarmsBanner(
    activeAlarms: Map<String, AlarmEvent>,
    onDismiss: (String) -> Unit
) {
    if (activeAlarms.isNotEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            activeAlarms.values.forEach { alarm ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFFDAD6)
                    ),
                    elevation = CardDefaults.cardElevation(0.dp),
                    border = BorderStroke(1.dp, Color(0xFFBA1A1A).copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left alarm badge
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFBA1A1A)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Alarm",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Text fields inside
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "KRİTİK DURUM: ${alarm.alias}",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF410002),
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = alarm.message,
                                color = Color(0xFF410002).copy(alpha = 0.8f),
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Close trigger button matching the markup class style
                        Button(
                            onClick = { onDismiss(alarm.deviceName) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFBA1A1A),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("dismiss_alarm_${alarm.deviceName}")
                        ) {
                            Text(
                                text = "KAPAT",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeviceCard(
    device: Device,
    onCardClick: () -> Unit,
    onFavToggle: () -> Unit,
    isActiveAlarm: Boolean
) {
    val df = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    
    // Check alarm state
    val isTempMinBreached = device.lastTemperature != null && device.lastTemperature < device.tempMin
    val isTempMaxBreached = device.lastTemperature != null && device.lastTemperature > device.tempMax
    val isHumMinBreached = device.lastHumidity != null && device.lastHumidity < device.humMin
    val isHumMaxBreached = device.lastHumidity != null && device.lastHumidity > device.humMax

    val isTempBreached = device.alarmEnabled && (isTempMinBreached || isTempMaxBreached)
    val isHumBreached = device.alarmEnabled && (isHumMinBreached || isHumMaxBreached)
    val isAnyBreachValue = isTempBreached || isHumBreached

    // Flashing red card background if alarm is actively triggered
    val cardBg = if (isAnyBreachValue) {
        val infiniteTransition = rememberInfiniteTransition(label = "CardBlink")
        val flashColor by infiniteTransition.animateColor(
            initialValue = Color(0xFFFFDAD6).copy(alpha = 0.6f),
            targetValue = Color(0xFFFFDAD6),
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = EaseInOut),
                repeatMode = RepeatMode.Reverse
            ),
            label = "CardFlashingColor"
        )
        flashColor
    } else {
        Color.White
    }

    val cardBorder = if (isAnyBreachValue) {
        BorderStroke(1.5.dp, Color(0xFFBA1A1A))
    } else {
        BorderStroke(1.dp, Color(0xFFE1E2EC))
    }

    OutlinedCard(
        onClick = onCardClick,
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = cardBg),
        border = cardBorder,
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("device_card_${device.deviceName}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            // Header: Alias, Device ID, Favorite star
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = device.alias,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            color = Color(0xFF1B1B1F),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (device.isFav) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Favori",
                                tint = Color(0xFFFFB300),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = device.deviceName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF74777F)
                    )
                }
                
                IconButton(
                    onClick = onFavToggle,
                    modifier = Modifier.testTag("fav_btn_${device.deviceName}")
                ) {
                    Icon(
                        imageVector = if (device.isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorilere Ekle/Çıkar",
                        tint = if (device.isFav) Color(0xFFBA1A1A) else Color(0xFF74777F)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Middle: Location & Group Tags styled with Material 3 light container colors
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = Color(0xFFD6E3FF),
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = device.location.uppercase(Locale.getDefault()),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF005FB0),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        letterSpacing = 0.5.sp
                    )
                }

                Surface(
                    color = Color(0xFFE1E2EC),
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = device.groupName.uppercase(Locale.getDefault()),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF44474E),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Body: High Polish Temp and Hum Sensor Displays Side-by-Side (Clean Minimalism layout)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Temperature Box
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            if (isTempBreached) Color(0xFFFFDAD6)
                            else Color(0xFFF3F4F9)
                        )
                        .padding(16.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = if (isTempBreached) Color(0xFFBA1A1A) else Color(0xFF005FB0),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SICAKLIK",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isTempBreached) Color(0xFF410002) else Color(0xFF44474E),
                                letterSpacing = 0.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val tempVal = device.lastTemperature
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = if (tempVal != null) String.format(Locale.US, "%.2f", tempVal) else "--.--",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Light,
                                color = if (isTempBreached) Color(0xFF410002) else Color(0xFF1B1B1F)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "°C",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isTempBreached) Color(0xFF410002) else Color(0xFF44474E),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Limit: ${device.tempMin}°C - ${device.tempMax}°C",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isTempBreached) Color(0xFFBA1A1A) else Color(0xFF74777F)
                        )
                    }
                }

                // Humidity Box
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            if (isHumBreached) Color(0xFFFFDAD6)
                            else Color(0xFFF3F4F9)
                        )
                        .padding(16.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = if (isHumBreached) Color(0xFFBA1A1A) else Color(0xFF005FB0),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "NEM",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isHumBreached) Color(0xFF410002) else Color(0xFF44474E),
                                letterSpacing = 0.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val humVal = device.lastHumidity
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = if (humVal != null) String.format(Locale.US, "%.2f", humVal) else "--.--",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Light,
                                color = if (isHumBreached) Color(0xFF410002) else Color(0xFF1B1B1F)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "%",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isHumBreached) Color(0xFF410002) else Color(0xFF44474E),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Limit: %${device.humMin} - %${device.humMax}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isHumBreached) Color(0xFFBA1A1A) else Color(0xFF74777F)
                        )
                    }
                }
            }

            // Footer: Last sync/uptime
            if (device.lastUpdated != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = Color(0xFF74777F),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Son Güncelleme: ${df.format(Date(device.lastUpdated))}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF74777F)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateView(
    searchQuery: String,
    selectedLocation: String,
    selectedGroup: String,
    onClearFilters: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val hasFilters = searchQuery.isNotEmpty() || selectedLocation != "Tümü" || selectedGroup != "Tümü"
        
        Icon(
            imageVector = if (hasFilters) Icons.Default.Search else Icons.Default.Settings,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
            modifier = Modifier.size(100.dp)
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = if (hasFilters) "Sonuç Bulunamadı" else "Henüz Cihaz Eklenmedi",
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = if (hasFilters) {
                "Seçilen filtrelere uyan cihaz bulunamadı. Filtreleri temizleyerek tekrar deneyebilirsiniz."
            } else {
                "Isı ve nem takibi yapabilmek için sağ alttaki '+' butonuna tıklayarak cihaz kodunuzu (örn: hSenSMS-c007dd) girebilirsiniz."
            },
            textAlign = TextAlign.Center,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(0.9f)
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        if (hasFilters) {
            Button(
                onClick = onClearFilters,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Filtreleri Temizle")
            }
        } else {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "💡 Bağlantı Bilgileri:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "1. Broker Sunucu: mqtt.mustafaozkaya.tr",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "2. Port: 1883 | Kullanıcı: mqtt01",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "3. Topic Yapısı: hsensms/<Cihaz_Adi>/sensor",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Device
import com.example.data.model.SensorHistory
import com.example.ui.viewmodel.SensorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceDetailScreen(
    viewModel: SensorViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val device by viewModel.selectedDevice.collectAsState()
    val history by viewModel.selectedDeviceHistory.collectAsState()

    if (device == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Cihaz bulunamadı.")
        }
        return
    }

    val currentDevice = device!!

    // Local form states initiated with current device values
    var alias by remember(currentDevice.id) { mutableStateOf(currentDevice.alias) }
    var location by remember(currentDevice.id) { mutableStateOf(currentDevice.location) }
    var groupName by remember(currentDevice.id) { mutableStateOf(currentDevice.groupName) }
    var alarmEnabled by remember(currentDevice.id) { mutableStateOf(currentDevice.alarmEnabled) }

    var tempMinText by remember(currentDevice.id) { mutableStateOf(currentDevice.tempMin.toString()) }
    var tempMaxText by remember(currentDevice.id) { mutableStateOf(currentDevice.tempMax.toString()) }
    var humMinText by remember(currentDevice.id) { mutableStateOf(currentDevice.humMin.toString()) }
    var humMaxText by remember(currentDevice.id) { mutableStateOf(currentDevice.humMax.toString()) }

    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Cihazı Sil", fontWeight = FontWeight.Bold) },
            text = { Text("${currentDevice.alias} (${currentDevice.deviceName}) isimli cihazı silmek istediğinize emin misiniz? Bu işlem geri alınamaz.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteDevice(currentDevice)
                        showDeleteDialog = false
                        onBack()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Evet, Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(currentDevice.alias, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = Color(0xFF1B1B1F)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri Dön", tint = Color(0xFF1B1B1F))
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.testTag("btn_delete_device_top")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Cihazı Sil",
                            tint = Color(0xFFBA1A1A)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF3F4F9),
                    titleContentColor = Color(0xFF1B1B1F)
                ),
                modifier = Modifier.testTag("device_detail_top_bar")
            )
        },
        containerColor = Color(0xFFF3F4F9),
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Real-time Values Display Frame (Clean layout with stacked vertical metric blocks and visual alert status)
            Card(
                shape = RoundedCornerShape(32.dp),
                border = BorderStroke(1.dp, Color(0xFFE1E2EC)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "ANLIK SENSÖR DEĞERLERİ",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF005FB0),
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // --- TEMPERATURE CARD BLOCK (Stacked vertically under headers) ---
                        val isTempMinBreached = currentDevice.lastTemperature != null && currentDevice.lastTemperature!! < currentDevice.tempMin
                        val isTempMaxBreached = currentDevice.lastTemperature != null && currentDevice.lastTemperature!! > currentDevice.tempMax
                        val isTempBreached = currentDevice.alarmEnabled && (isTempMinBreached || isTempMaxBreached)

                        val tempBgColor = if (isTempBreached) Color(0xFFFFDAD6) else Color(0xFFF3F4F9)
                        val tempBorderColor = if (isTempBreached) Color(0xFFBA1A1A) else Color(0xFFE1E2EC)
                        val tempTextColor = if (isTempBreached) Color(0xFF410002) else Color(0xFF1B1B1F)
                        val tempIconColor = if (isTempBreached) Color(0xFFBA1A1A) else Color(0xFF005FB0)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(tempBgColor)
                                .border(BorderStroke(if (isTempBreached) 1.5.dp else 1.dp, tempBorderColor), RoundedCornerShape(24.dp))
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isTempBreached) Color(0xFFFFB4AB).copy(alpha = 0.6f) else Color(0xFFD6E3FF)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isTempBreached) Icons.Default.Warning else Icons.Default.Info,
                                            contentDescription = "Sıcaklık Durumu",
                                            tint = tempIconColor,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = if (isTempBreached) "🚨 KRİTİK SICAKLIK" else "SICAKLIK",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = tempIconColor,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (isTempBreached) {
                                                if (isTempMinBreached) "Limit Altında!" else "Limit Üstünde!"
                                            } else {
                                                "Sıcaklık Seviyesi Normal"
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tempTextColor.copy(alpha = 0.8f)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Limit: ${currentDevice.tempMin}°C - ${currentDevice.tempMax}°C",
                                            fontSize = 10.sp,
                                            color = tempTextColor.copy(alpha = 0.6f),
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.Bottom) {
                                    val tempVal = currentDevice.lastTemperature
                                    Text(
                                        text = if (tempVal != null) String.format(Locale.US, "%.2f", tempVal) else "--.--",
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tempTextColor
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "°C",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tempTextColor.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                }
                            }
                        }

                        // --- HUMIDITY CARD BLOCK ---
                        val isHumMinBreached = currentDevice.lastHumidity != null && currentDevice.lastHumidity!! < currentDevice.humMin
                        val isHumMaxBreached = currentDevice.lastHumidity != null && currentDevice.lastHumidity!! > currentDevice.humMax
                        val isHumBreached = currentDevice.alarmEnabled && (isHumMinBreached || isHumMaxBreached)

                        val humBgColor = if (isHumBreached) Color(0xFFFFDAD6) else Color(0xFFF3F4F9)
                        val humBorderColor = if (isHumBreached) Color(0xFFBA1A1A) else Color(0xFFE1E2EC)
                        val humTextColor = if (isHumBreached) Color(0xFF410002) else Color(0xFF1B1B1F)
                        val humIconColor = if (isHumBreached) Color(0xFFBA1A1A) else Color(0xFF005FB0)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(humBgColor)
                                .border(BorderStroke(if (isHumBreached) 1.5.dp else 1.dp, humBorderColor), RoundedCornerShape(24.dp))
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isHumBreached) Color(0xFFFFB4AB).copy(alpha = 0.6f) else Color(0xFFD6E3FF)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isHumBreached) Icons.Default.Warning else Icons.Default.Build,
                                            contentDescription = "Nem Oranı Durumu",
                                            tint = humIconColor,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = if (isHumBreached) "🚨 KRİTİK NEM" else "NEM ORANI",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = humIconColor,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (isHumBreached) {
                                                if (isHumMinBreached) "Limit Altında!" else "Limit Üstünde!"
                                            } else {
                                                "Nem Seviyesi Normal"
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = humTextColor.copy(alpha = 0.8f)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Limit: %${currentDevice.humMin} - %${currentDevice.humMax}",
                                            fontSize = 10.sp,
                                            color = humTextColor.copy(alpha = 0.6f),
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.Bottom) {
                                    val humVal = currentDevice.lastHumidity
                                    Text(
                                        text = if (humVal != null) String.format(Locale.US, "%.2f", humVal) else "--.--",
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = humTextColor
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "%",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = humTextColor.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 2: Last 24 Hours Metrics Graph with Canvas
            Card(
                shape = RoundedCornerShape(32.dp),
                border = BorderStroke(1.dp, Color(0xFFE1E2EC)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = "SON 24 SAAT ANALİZ GRAFİKLERİ",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    if (history.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .background(Color(0xFFF3F4F9), RoundedCornerShape(24.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Yerel geçmiş verisi henüz yok.\nVeri toplandıktan sonra grafik burada belirecektir.",
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                color = Color(0xFF74777F)
                            )
                        }
                    } else {
                        // Chart 1: Temperature (Sıcaklık) with limit lines
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Sıcaklık Grafiği (°C)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFF7043)
                                )
                                Text(
                                    text = "Limitler: ${currentDevice.tempMin}°C - ${currentDevice.tempMax}°C",
                                    fontSize = 11.sp,
                                    color = Color(0xFF74777F),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            HistoricalLineChart(
                                historyList = history,
                                mode = 0,
                                limitMin = currentDevice.tempMin,
                                limitMax = currentDevice.tempMax,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                        Divider(color = Color(0xFFE1E2EC))
                        Spacer(modifier = Modifier.height(24.dp))

                        // Chart 2: Humidity (Nem) with limit lines
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Nem Grafiği (%)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF29B6F6)
                                )
                                Text(
                                    text = "Limitler: %${currentDevice.humMin} - %${currentDevice.humMax}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF74777F),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            HistoricalLineChart(
                                historyList = history,
                                mode = 1,
                                limitMin = currentDevice.humMin,
                                limitMax = currentDevice.humMax,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                            )
                        }
                    }
                }
            }

            // Section 3: Configuration Forms (Editable fields & Threshold Adjuster)
            Card(
                shape = RoundedCornerShape(32.dp),
                border = BorderStroke(1.dp, Color(0xFFE1E2EC)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "CİHAZ AYARLARI VE LİMİTLERİ",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF005FB0),
                        letterSpacing = 0.5.sp
                    )

                    // Editable Device Name (Disabled - user has to use exact topic identifier name)
                    OutlinedTextField(
                        value = currentDevice.deviceName,
                        onValueChange = {},
                        enabled = false,
                        label = { Text("Sistem Cihaz Kodu (Değiştirilemez)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledContainerColor = Color(0xFFF3F4F9),
                            disabledBorderColor = Color(0xFFE1E2EC),
                            disabledLabelColor = Color(0xFF74777F),
                            disabledTextColor = Color(0xFF1B1B1F)
                        )
                    )

                    // Alias Input
                    OutlinedTextField(
                        value = alias,
                        onValueChange = { alias = it },
                        label = { Text("Gösterim Takma Adı", color = Color(0xFF74777F)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_alias_input"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color(0xFF005FB0),
                            unfocusedBorderColor = Color(0xFFE1E2EC)
                        )
                    )

                    // Location Input
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Konum Tanımı", color = Color(0xFF74777F)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_location_input"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color(0xFF005FB0),
                            unfocusedBorderColor = Color(0xFFE1E2EC)
                        )
                    )

                    // Group Input
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("Gruplama", color = Color(0xFF74777F)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_group_input"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color(0xFF005FB0),
                            unfocusedBorderColor = Color(0xFFE1E2EC)
                        )
                    )

                    Divider(color = Color(0xFFE1E2EC))

                    // Alarm Toggle Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = Color(0xFFBA1A1A))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Alarm Bildirimleri", fontWeight = FontWeight.Medium, fontSize = 14.sp, color = Color(0xFF1B1B1F))
                                Text("Limitler aşıldığında alarm verir", fontSize = 11.sp, color = Color(0xFF74777F))
                            }
                        }
                        Switch(
                            checked = alarmEnabled,
                            onCheckedChange = { alarmEnabled = it },
                            modifier = Modifier.testTag("alarm_switch")
                        )
                    }

                    if (alarmEnabled) {
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        // Limit forms: Temperature Min Max
                        Text(
                            text = "Kritik Sıcaklık Toleransı (°C)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B1B1F)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = tempMinText,
                                onValueChange = { tempMinText = it },
                                label = { Text("Alt Limit", color = Color(0xFF74777F)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("temp_min_input"),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedBorderColor = Color(0xFF005FB0),
                                    unfocusedBorderColor = Color(0xFFE1E2EC)
                                )
                            )
                            OutlinedTextField(
                                value = tempMaxText,
                                onValueChange = { tempMaxText = it },
                                label = { Text("Üst Limit", color = Color(0xFF74777F)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("temp_max_input"),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedBorderColor = Color(0xFF005FB0),
                                    unfocusedBorderColor = Color(0xFFE1E2EC)
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Limit forms: Humidity Min Max
                        Text(
                            text = "Kritik Bağıl Nem Toleransı (%)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B1B1F)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = humMinText,
                                onValueChange = { humMinText = it },
                                label = { Text("Alt Limit", color = Color(0xFF74777F)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hum_min_input"),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedBorderColor = Color(0xFF005FB0),
                                    unfocusedBorderColor = Color(0xFFE1E2EC)
                                )
                            )
                            OutlinedTextField(
                                value = humMaxText,
                                onValueChange = { humMaxText = it },
                                label = { Text("Üst Limit", color = Color(0xFF74777F)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hum_max_input"),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedBorderColor = Color(0xFF005FB0),
                                    unfocusedBorderColor = Color(0xFFE1E2EC)
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Trigger Save settings button
                    Button(
                        onClick = {
                            val tMin = tempMinText.toDoubleOrNull()
                            val tMax = tempMaxText.toDoubleOrNull()
                            val hMin = humMinText.toDoubleOrNull()
                            val hMax = humMaxText.toDoubleOrNull()

                            if (alias.trim().isEmpty()) {
                                Toast.makeText(context, "Gösterim adı boş bırakılamaz!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            if (alarmEnabled && (tMin == null || tMax == null || hMin == null || hMax == null)) {
                                Toast.makeText(context, "Sayısal limit değerlerini hatalı girdiniz!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            viewModel.updateDeviceLimits(
                                device = currentDevice,
                                alias = alias.trim(),
                                location = location.trim(),
                                groupName = groupName.trim(),
                                tempMin = tMin ?: currentDevice.tempMin,
                                tempMax = tMax ?: currentDevice.tempMax,
                                humMin = hMin ?: currentDevice.humMin,
                                humMax = hMax ?: currentDevice.humMax,
                                alarmEnabled = alarmEnabled
                            )

                            Toast.makeText(context, "Ayarlar başarıyla güncellendi", Toast.LENGTH_SHORT).show()
                            onBack()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF005FB0),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("btn_save_settings"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Değişiklikleri Kaydet", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun HistoricalLineChart(
    historyList: List<SensorHistory>,
    mode: Int, // 0: Temp, 1: Hum
    limitMin: Double,
    limitMax: Double,
    modifier: Modifier = Modifier
) {
    val list = remember(historyList, mode) {
        historyList.sortedBy { it.timestamp }
    }

    val pointValues = remember(list, mode) {
        list.map { if (mode == 0) it.temperature else it.humidity }
    }

    val minVal = remember(pointValues, limitMin) {
        val minPoint = pointValues.minOrNull() ?: 0.0
        minOf(minPoint, limitMin) - 3.0
    }
    val maxVal = remember(pointValues, limitMax) {
        val maxPoint = pointValues.maxOrNull() ?: 100.0
        maxOf(maxPoint, limitMax) + 3.0
    }
    val valueDiff = remember(minVal, maxVal) { (maxVal - minVal).coerceAtLeast(1.0) }

    val minTime = remember(list) { list.firstOrNull()?.timestamp ?: 0L }
    val maxTime = remember(list) { list.lastOrNull()?.timestamp ?: 1L }
    val timeDiff = remember(minTime, maxTime) { (maxTime - minTime).coerceAtLeast(1L) }

    val primaryColor = if (mode == 0) Color(0xFFFF7043) else Color(0xFF29B6F6)
    val gridColor = Color.LightGray.copy(alpha = 0.4f)

    Column(modifier = modifier) {
        Canvas(modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .border(1.dp, Color.LightGray.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.15f))
        ) {
            val width = size.width
            val height = size.height

            // Draw horizontal metrics lines
            val divisions = 4
            for (i in 0..divisions) {
                val y = height * i / divisions
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(width, y),
                    strokeWidth = 1f
                )
            }

            // Draw limits thresholds dynamically on the graph context (Crimson warning colored)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)

            val yMinLimitRatio = ((limitMin - minVal) / valueDiff).toFloat()
            val yMinLimit = height - (yMinLimitRatio * (height - 40.dp.toPx()) + 20.dp.toPx())
            if (yMinLimit in 0f..height) {
                drawLine(
                    color = Color(0xFFBA1A1A).copy(alpha = 0.65f),
                    start = Offset(0f, yMinLimit),
                    end = Offset(width, yMinLimit),
                    strokeWidth = 3f,
                    pathEffect = dashEffect
                )
                
                drawContext.canvas.nativeCanvas.apply {
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.parseColor("#BA1A1A")
                        textSize = 9.dp.toPx()
                        isAntiAlias = true
                        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                    }
                    drawText("Alt Limit: $limitMin${if (mode == 0) "°C" else "%"}", 12.dp.toPx(), yMinLimit - 5.dp.toPx(), paint)
                }
            }

            val yMaxLimitRatio = ((limitMax - minVal) / valueDiff).toFloat()
            val yMaxLimit = height - (yMaxLimitRatio * (height - 40.dp.toPx()) + 20.dp.toPx())
            if (yMaxLimit in 0f..height) {
                drawLine(
                    color = Color(0xFFBA1A1A).copy(alpha = 0.65f),
                    start = Offset(0f, yMaxLimit),
                    end = Offset(width, yMaxLimit),
                    strokeWidth = 3f,
                    pathEffect = dashEffect
                )
                
                drawContext.canvas.nativeCanvas.apply {
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.parseColor("#BA1A1A")
                        textSize = 9.dp.toPx()
                        isAntiAlias = true
                        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                    }
                    drawText("Üst Limit: $limitMax${if (mode == 0) "°C" else "%"}", 12.dp.toPx(), yMaxLimit - 5.dp.toPx(), paint)
                }
            }

            // Draw points path line
            if (list.size >= 2) {
                val path = Path()
                
                list.forEachIndexed { idx, log ->
                    val xRatio = (log.timestamp - minTime).toFloat() / timeDiff.toFloat()
                    val sensorVal = if (mode == 0) log.temperature else log.humidity
                    val yRatio = (sensorVal - minVal).toFloat() / valueDiff.toFloat()

                    // Padding inside canvas
                    val px = xRatio * (width - 40.dp.toPx()) + 20.dp.toPx()
                    val py = height - (yRatio * (height - 40.dp.toPx()) + 20.dp.toPx())

                    if (idx == 0) {
                        path.moveTo(px, py)
                    } else {
                        path.lineTo(px, py)
                    }
                }

                drawPath(
                    path = path,
                    color = primaryColor,
                    style = Stroke(width = 6f)
                )

                // Fill area under path with solid aesthetic gradient
                val fillPath = Path().apply {
                    addPath(path)
                    // close path by dropping to bottom-right and bottom-left
                    val lastXRatio = (list.last().timestamp - minTime).toFloat() / timeDiff.toFloat()
                    val lastPx = lastXRatio * (width - 40.dp.toPx()) + 20.dp.toPx()
                    lineTo(lastPx, height)
                    
                    val firstXRatio = (list.first().timestamp - minTime).toFloat() / timeDiff.toFloat()
                    val firstPx = firstXRatio * (width - 40.dp.toPx()) + 20.dp.toPx()
                    lineTo(firstPx, height)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.3f), Color.Transparent),
                        startY = 0f,
                        endY = height
                    )
                )

                // Draw circles on top of each node for design polish
                list.forEach { log ->
                    val xRatio = (log.timestamp - minTime).toFloat() / timeDiff.toFloat()
                    val sensorVal = if (mode == 0) log.temperature else log.humidity
                    val yRatio = (sensorVal - minVal).toFloat() / valueDiff.toFloat()

                    val px = xRatio * (width - 40.dp.toPx()) + 20.dp.toPx()
                    val py = height - (yRatio * (height - 40.dp.toPx()) + 20.dp.toPx())

                    drawCircle(color = Color.White, radius = 8f, center = Offset(px, py))
                    drawCircle(color = primaryColor, radius = 5f, center = Offset(px, py))
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Bottom Axis Labels Row detailing range
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val format = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
            Text(
                text = "Min: " + String.format(Locale.US, "%.1f", minVal) + (if (mode == 0) "°C" else "%"),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Text(
                text = "Zaman: " + format.format(Date(minTime)) + " - " + format.format(Date(maxTime)),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )

            Text(
                text = "Max: " + String.format(Locale.US, "%.1f", maxVal) + (if (mode == 0) "°C" else "%"),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.SensorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDeviceScreen(
    viewModel: SensorViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var deviceName by remember { mutableStateOf("") }
    var alias by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var groupName by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Yeni Cihaz Ekle", fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = Color(0xFF1B1B1F)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri Dön", tint = Color(0xFF1B1B1F))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF3F4F9),
                    titleContentColor = Color(0xFF1B1B1F)
                ),
                modifier = Modifier.testTag("add_device_top_bar")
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = Color(0xFF005FB0),
                modifier = Modifier.size(54.dp)
            )

            Text(
                text = "Mobil cihaz izlemesi ve canlı sensor takibi için cihaz bilginizi kaydedin.",
                fontSize = 14.sp,
                color = Color(0xFF44474E),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            // Dynamic Tip Box (Clean Minimalism layout style)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFD6E3FF))
                    .padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = Color(0xFF001B3D)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Cihaz adını girdiğinizde MQTT sunucusuna otomatik olarak abone olunacaktır.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF001B3D)
                    )
                }
            }

            // Input parameters grouped inside a beautiful styled white card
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
                        text = "BAĞLANTI DETAYLARI",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF005FB0),
                        letterSpacing = 0.5.sp
                    )

                    // Input: DeviceName (Cihaz Adi)
                    OutlinedTextField(
                        value = deviceName,
                        onValueChange = { deviceName = it },
                        label = { Text("MQTT Cihaz ID (Gerekli)", color = Color(0xFF74777F)) },
                        placeholder = { Text("Örn: hSenSMS-c007dd") },
                        leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, tint = Color(0xFF74777F)) },
                        singleLine = true,
                        isError = deviceName.trim().isEmpty() && isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_device_name"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color(0xFF005FB0),
                            unfocusedBorderColor = Color(0xFFE1E2EC)
                        )
                    )

                    // Input: Alias (Görünür Cihaz Adı)
                    OutlinedTextField(
                        value = alias,
                        onValueChange = { alias = it },
                        label = { Text("Gösterim Takma Adı", color = Color(0xFF74777F)) },
                        placeholder = { Text("Örn: Depo 1, Laboratuvar Birimi") },
                        leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, tint = Color(0xFF74777F)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_alias"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color(0xFF005FB0),
                            unfocusedBorderColor = Color(0xFFE1E2EC)
                        )
                    )

                    // Input: Location (Konum)
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Konum Tanımı / Şehir", color = Color(0xFF74777F)) },
                        placeholder = { Text("Örn: Fabrika Merkez, Ev") },
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF74777F)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_location"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color(0xFF005FB0),
                            unfocusedBorderColor = Color(0xFFE1E2EC)
                        )
                    )

                    // Input: GroupName (Grup)
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("Gruplama Tanımı", color = Color(0xFF74777F)) },
                        placeholder = { Text("Örn: Zemin Kat, Sunucu Odaları") },
                        leadingIcon = { Icon(Icons.Default.List, contentDescription = null, tint = Color(0xFF74777F)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_group"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color(0xFF005FB0),
                            unfocusedBorderColor = Color(0xFFE1E2EC)
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Confirm Button
                    Button(
                        onClick = {
                            isSubmitting = true
                            if (deviceName.trim().isEmpty()) {
                                Toast.makeText(context, "Lütfen cihaz adını girin!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            viewModel.addDevice(
                                deviceName = deviceName.trim(),
                                alias = alias.trim(),
                                location = location.trim(),
                                groupName = groupName.trim()
                            ) { success, message ->
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                if (success) {
                                    onBack()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF005FB0),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("btn_save_device"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "Cihazı Kaydet ve İzle",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }
}

// Quick Material 3 compatibility extensions for colors
@Composable
fun ColorScheme.infoContainer(): Color = Color(0xFFE3F2FD)

@Composable
fun ColorScheme.infoIconColor(): Color = Color(0xFF1976D2)

package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.mqtt.MqttManager
import com.example.data.repository.AlarmEvent
import com.example.ui.screens.AddDeviceScreen
import com.example.ui.screens.DeviceDetailScreen
import com.example.ui.screens.MainDashboard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.SensorViewModel
import com.example.ui.viewmodel.SensorViewModelFactory
import kotlinx.coroutines.delay

enum class AppScreen {
    DASHBOARD,
    ADD_DEVICE,
    DETAIL
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Establish basic connection to MQTT broker on startup
        MqttManager.getInstance(applicationContext).connect()

        setContent {
            MyApplicationTheme {
                val context = LocalContext.current
                val viewModel: SensorViewModel by viewModels {
                    SensorViewModelFactory(context.applicationContext)
                }

                var currentScreen by remember { mutableStateOf(AppScreen.DASHBOARD) }
                var activeHeadsUpAlarm by remember { mutableStateOf<AlarmEvent?>(null) }

                // Keep app navigation synced if ViewModel's selection is cleared out of detail screen
                val selectedDevice by viewModel.selectedDevice.collectAsStateWithLifecycle()
                LaunchedEffect(selectedDevice) {
                    if (selectedDevice == null && currentScreen == AppScreen.DETAIL) {
                        currentScreen = AppScreen.DASHBOARD
                    }
                }

                // Handle real-time incoming alarms to trigger highly visible Toast and on-screen HUD Popups
                LaunchedEffect(viewModel) {
                    viewModel.alarmEvents.collect { alarm ->
                        // 1. Native Toast Notification ("TOST")
                        Toast.makeText(
                            context.applicationContext,
                            "🚨 KRİTİK SEVİYE: ${alarm.alias}\n${alarm.message}",
                            Toast.LENGTH_LONG
                        ).show()

                        // 2. Heads-up Push Alert Overlay ("PuSh")
                        activeHeadsUpAlarm = alarm
                    }
                }

                // Automatically clear the heads-up alert banner after 6 seconds of inactivity
                LaunchedEffect(activeHeadsUpAlarm) {
                    if (activeHeadsUpAlarm != null) {
                        delay(6000)
                        activeHeadsUpAlarm = null
                    }
                }

                // Root Container
                Box(modifier = Modifier.fillMaxSize()) {
                    // Full Screen Material Surface containing screens
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        AnimatedContent(
                            targetState = currentScreen,
                            transitionSpec = {
                                fadeIn() togetherWith fadeOut()
                            },
                            label = "ScreenTransition"
                        ) { screen ->
                            when (screen) {
                                AppScreen.DASHBOARD -> {
                                    MainDashboard(
                                        viewModel = viewModel,
                                        onDeviceSelected = { device ->
                                            viewModel.selectDevice(device)
                                            currentScreen = AppScreen.DETAIL
                                        },
                                        onAddDeviceClick = {
                                            currentScreen = AppScreen.ADD_DEVICE
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                AppScreen.ADD_DEVICE -> {
                                    AddDeviceScreen(
                                        viewModel = viewModel,
                                        onBack = {
                                            currentScreen = AppScreen.DASHBOARD
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                AppScreen.DETAIL -> {
                                    DeviceDetailScreen(
                                        viewModel = viewModel,
                                        onBack = {
                                            viewModel.selectDevice(null)
                                            currentScreen = AppScreen.DASHBOARD
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    // Gorgeous sliding heads-up push-notification bar (Floats securely above all other app components)
                    AnimatedVisibility(
                        visible = activeHeadsUpAlarm != null,
                        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .zIndex(999f)
                    ) {
                        activeHeadsUpAlarm?.let { alarm ->
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFFA80710) // Eye-catching high contrast warning crimson
                                ),
                                elevation = CardDefaults.cardElevation(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        // Auto-focus the triggering device and jump directly to device details
                                        val parentDeviceList = viewModel.allDevices.value
                                        val match = parentDeviceList.find { it.deviceName == alarm.deviceName }
                                        if (match != null) {
                                            viewModel.selectDevice(match)
                                            currentScreen = AppScreen.DETAIL
                                        }
                                        activeHeadsUpAlarm = null
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = "Yeni Alarm",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "🚨 LİMİT AŞILDI UYARISI!",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            color = Color.White.copy(alpha = 0.9f),
                                            letterSpacing = 1.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = alarm.alias,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = alarm.message,
                                            fontSize = 13.sp,
                                            color = Color.White.copy(alpha = 0.85f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    IconButton(
                                        onClick = { activeHeadsUpAlarm = null },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Kapat",
                                            tint = Color.White.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Clean disconnect when activity is destroyed to release resources
        MqttManager.getInstance(applicationContext).disconnect()
    }
}

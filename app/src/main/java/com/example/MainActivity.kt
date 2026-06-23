package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.mqtt.MqttManager
import com.example.ui.screens.AddDeviceScreen
import com.example.ui.screens.DeviceDetailScreen
import com.example.ui.screens.MainDashboard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.SensorViewModel
import com.example.ui.viewmodel.SensorViewModelFactory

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
                // Initialize modern ViewModels using custom factory
                val context = LocalContext.current
                val viewModel: SensorViewModel by viewModels {
                    SensorViewModelFactory(context.applicationContext)
                }

                var currentScreen by remember { mutableStateOf(AppScreen.DASHBOARD) }

                // Keep app navigation synced if ViewModel's selection is cleared out of detail screen
                val selectedDevice by viewModel.selectedDevice.collectAsStateWithLifecycle()
                LaunchedEffect(selectedDevice) {
                    if (selectedDevice == null && currentScreen == AppScreen.DETAIL) {
                        currentScreen = AppScreen.DASHBOARD
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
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

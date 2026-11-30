package com.pdm0126.smartair

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pdm0126.smartair.data.mqtt.MqttConfig
import com.pdm0126.smartair.navigation.CarApp
import com.pdm0126.smartair.ui.theme.SmartAirTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        MqttConfig.init(applicationContext)
        setContent {
            SmartAirTheme {
                CarApp()
            }
        }
    }
}

package com.liumicam.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.liumicam.app.navigation.LumicamNavHost
import com.liumicam.core.ui.theme.LumicamTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LumicamTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    LumicamNavHost()
                }
            }
        }
    }
}

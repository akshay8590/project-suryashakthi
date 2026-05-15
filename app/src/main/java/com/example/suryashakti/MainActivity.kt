package com.example.suryashakti

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.suryashakti.ui.DashboardScreen
import com.example.suryashakti.ui.theme.SuryaShaktiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SuryaShaktiTheme {
                DashboardScreen()
            }
        }
    }
}


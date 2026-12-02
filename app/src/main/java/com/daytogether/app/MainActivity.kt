package com.daytogether.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.daytogether.app.ui.DayTogetherApp
import com.daytogether.app.ui.theme.DayTogetherTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DayTogetherTheme {
                DayTogetherApp()
            }
        }
    }
}

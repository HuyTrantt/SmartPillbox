package com.smartpillbox.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.smartpillbox.app.ui.AppBackground
import com.smartpillbox.app.ui.SmartPillboxTheme
import com.smartpillbox.app.ui.navigation.AppNavGraph
import com.smartpillbox.app.reminder.MedicationReminderScheduler

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val container = (application as PillboxApp).container

        setContent {
            SmartPillboxTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = AppBackground
                ) {
                    AppNavGraph(container)
                }
            }
        }
    }
}
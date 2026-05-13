package com.habitup

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.habitup.ui.HabitUpApp
import com.habitup.ui.theme.HabitUpTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HabitUpTheme {
                HabitUpApp()
            }
        }
    }
}
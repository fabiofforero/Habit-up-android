package com.habitup.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.habitup.data.DatabaseHelper
import com.habitup.ui.screens.CalendarScreen
import com.habitup.ui.screens.HabitsScreen
import com.habitup.ui.screens.HomeScreen
import com.habitup.ui.screens.ReminderScreen
import com.habitup.ui.screens.StatsScreen
import com.habitup.ui.screens.TodayScreen

@Composable
fun HabitUpApp() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val dbHelper = remember { DatabaseHelper(context) }

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            HomeScreen(
                onGoToHabits = { navController.navigate("habits") },
                onGoToToday = { navController.navigate("today") },
                onGoToStats = { navController.navigate("stats") },
                onGoToCalendar = { navController.navigate("calendar") },
                onGoToReminders = { navController.navigate("reminders") }
            )
        }

        composable("habits") {
            HabitsScreen(
                dbHelper = dbHelper,
                onBack = { navController.popBackStack() }
            )
        }

        composable("today") {
            TodayScreen(
                dbHelper = dbHelper,
                onBack = { navController.popBackStack() }
            )
        }

        composable("stats") {
            StatsScreen(
                dbHelper = dbHelper,
                onBack = { navController.popBackStack() }
            )
        }

        composable("calendar") {
            CalendarScreen(
                dbHelper = dbHelper,
                onBack = { navController.popBackStack() }
            )
        }

        composable("reminders") {
            ReminderScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}

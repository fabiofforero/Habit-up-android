package com.habitup.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitup.data.DatabaseHelper
import com.habitup.data.Habit
import java.time.LocalDate
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    dbHelper: DatabaseHelper,
    onBack: () -> Unit
) {
    val habits = remember { mutableStateListOf<Habit>() }
    val today = LocalDate.now().toString()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun refreshHabits() {
        habits.clear()
        habits.addAll(dbHelper.getAllHabits())
    }

    LaunchedEffect(Unit) {
        refreshHabits()
    }

    val sortedHabits = habits.sortedWith(
        compareBy<Habit> { it.completedToday }.thenBy { it.name.lowercase() }
    )

    val totalHabits = habits.size
    val completedHabits = habits.count { it.completedToday }
    val progress = if (totalHabits > 0) {
        completedHabits.toFloat() / totalHabits.toFloat()
    } else {
        0f
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hoy", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors()
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            TodaySummaryCard(
                today = today,
                completedHabits = completedHabits,
                totalHabits = totalHabits,
                progress = progress
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (sortedHabits.isEmpty()) {
                Text(
                    text = "No tienes hábitos creados todavía.",
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(sortedHabits, key = { it.id }) { habit ->
                        TodayHabitCard(
                            habit = habit,
                            onSetToday = { completed ->
                                dbHelper.setHabitCompletedForToday(habit.id, completed)
                                refreshHabits()
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        message = if (completed) {
                                            "\"${habit.name}\" marcado como cumplido"
                                        } else {
                                            "\"${habit.name}\" volvió a quedar pendiente"
                                        }
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodaySummaryCard(
    today: String,
    completedHabits: Int,
    totalHabits: Int,
    progress: Float
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Resumen del día",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Fecha: $today",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )

            Text(
                text = "$completedHabits de $totalHabits hábitos completados",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 10.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TodayHabitCard(
    habit: Habit,
    onSetToday: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (habit.completedToday) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = habit.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = if (habit.category.isBlank()) "Sin categoría" else "Categoría: ${habit.category}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (habit.completedToday) "Estado de hoy: Cumplido" else "Estado de hoy: Pendiente",
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "Racha actual: ${habit.currentStreak} días",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )

            Text(
                text = "Cumplimiento: ${habit.completionPercentage}%",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )

            if (habit.completedToday) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onSetToday(true) }) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Text("  Hecho hoy")
                    }
                    OutlinedButton(onClick = { onSetToday(false) }) {
                        Icon(Icons.Default.RadioButtonUnchecked, contentDescription = null)
                        Text("  Desmarcar")
                    }
                }
            } else {
                Button(onClick = { onSetToday(true) }) {
                    Text("Marcar hoy")
                }
            }
        }
    }
}

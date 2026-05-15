package com.habitup.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitup.data.DatabaseHelper
import com.habitup.data.GeneralStats
import com.habitup.data.Habit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    dbHelper: DatabaseHelper,
    onBack: () -> Unit
) {
    val habits = remember { mutableStateListOf<Habit>() }
    var stats by remember { mutableStateOf(GeneralStats()) }
    var selectedCategory by remember { mutableStateOf("Todas") }

    fun refreshData() {
        habits.clear()
        habits.addAll(
            dbHelper.getAllHabits().sortedWith(
                compareByDescending<Habit> { it.currentStreak }
                    .thenByDescending { it.completionPercentage }
                    .thenBy { it.name.lowercase() }
            )
        )
        stats = dbHelper.getGeneralStats()
    }

    LaunchedEffect(Unit) {
        refreshData()
    }

    val categories = listOf("Todas") + habits
        .map { it.category.trim() }
        .filter { it.isNotBlank() }
        .distinct()

    val filteredHabits = if (selectedCategory == "Todas") {
        habits
    } else {
        habits.filter { it.category == selectedCategory }
    }

    val topHabit = filteredHabits.maxWithOrNull(
        compareBy<Habit> { it.currentStreak }.thenBy { it.completionPercentage }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Progreso", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors()
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            StatsSummaryCard(stats = stats)

            Spacer(modifier = Modifier.height(12.dp))

            topHabit?.let {
                TopHabitCard(habit = it)
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { category ->
                    AssistChip(
                        onClick = { selectedCategory = category },
                        label = {
                            Text(if (category.isBlank()) "Sin categoría" else category)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Ranking de hábitos",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredHabits.isEmpty()) {
                Text(
                    text = "No hay hábitos en esta categoría.",
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredHabits, key = { it.id }) { habit ->
                        HabitStatsCard(habit = habit)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsSummaryCard(stats: GeneralStats) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Resumen general",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Vista general de tu constancia y progreso.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatsValue("Hábitos", stats.totalHabits.toString())
                StatsValue("Hoy", stats.completedToday.toString())
                StatsValue("Mejor racha", stats.bestStreak.toString())
                StatsValue("Promedio", "${stats.averageCompletion}%")
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatsValue("Semana", "${stats.weeklyCompletion}%")
                StatsValue("Mes", "${stats.monthlyCompletion}%")
            }
        }
    }
}

@Composable
private fun TopHabitCard(habit: Habit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null)
                Text(
                    text = "Hábito destacado",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = habit.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )

            Text(
                text = if (habit.category.isBlank()) "Sin categoría" else "Categoría: ${habit.category}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )

            Text(
                text = "Racha actual: ${habit.currentStreak} días",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 6.dp)
            )

            Text(
                text = "Cumplimiento: ${habit.completionPercentage}%",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun StatsValue(
    title: String,
    value: String
) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun HabitStatsCard(habit: Habit) {
    val progress = habit.completionPercentage.coerceIn(0, 100) / 100f

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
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

            Text(
                text = "Racha actual: ${habit.currentStreak} días",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 10.dp)
            )

            Text(
                text = "Cumplimiento: ${habit.completionPercentage}%",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Estado hoy: ${if (habit.completedToday) "Cumplido" else "Pendiente"}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}
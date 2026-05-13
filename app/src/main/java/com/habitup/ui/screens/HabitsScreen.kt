package com.habitup.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.habitup.data.Habit
import com.habitup.ui.components.HabitDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(
    dbHelper: DatabaseHelper,
    onBack: () -> Unit
) {
    val habits = remember { mutableStateListOf<Habit>() }
    var selectedCategory by remember { mutableStateOf("Todas") }
    var showAddDialog by remember { mutableStateOf(false) }
    var habitToEdit by remember { mutableStateOf<Habit?>(null) }
    var habitToDelete by remember { mutableStateOf<Habit?>(null) }

    fun refreshHabits() {
        habits.clear()
        habits.addAll(dbHelper.getAllHabits().sortedBy { it.name.lowercase() })
    }

    LaunchedEffect(Unit) {
        refreshHabits()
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis hábitos", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors()
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Agregar hábito")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            HabitsSummaryCard(
                totalHabits = habits.size,
                categoryCount = categories.filter { it != "Todas" }.size,
                selectedCategory = selectedCategory
            )

            Spacer(modifier = Modifier.height(12.dp))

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

            if (filteredHabits.isEmpty()) {
                Text(
                    text = "No hay hábitos para mostrar.",
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredHabits, key = { it.id }) { habit ->
                        HabitCrudCard(
                            habit = habit,
                            onEdit = { habitToEdit = habit },
                            onDelete = { habitToDelete = habit }
                        )
                    }
                }
            }
        }

        if (showAddDialog) {
            HabitDialog(
                title = "Nuevo hábito",
                initialName = "",
                initialCategory = "",
                onDismiss = { showAddDialog = false },
                onConfirm = { name, category ->
                    dbHelper.insertHabit(name, category)
                    refreshHabits()
                    showAddDialog = false
                }
            )
        }

        habitToEdit?.let { habit ->
            HabitDialog(
                title = "Editar hábito",
                initialName = habit.name,
                initialCategory = habit.category,
                onDismiss = { habitToEdit = null },
                onConfirm = { name, category ->
                    dbHelper.updateHabit(habit.id, name, category)
                    refreshHabits()
                    habitToEdit = null
                }
            )
        }

        habitToDelete?.let { habit ->
            DeleteHabitDialog(
                habitName = habit.name,
                onDismiss = { habitToDelete = null },
                onConfirmDelete = {
                    dbHelper.deleteHabit(habit.id)
                    if (selectedCategory != "Todas") {
                        val updated = dbHelper.getAllHabits()
                        val stillExists = updated.any { it.category == selectedCategory }
                        if (!stillExists) selectedCategory = "Todas"
                    }
                    refreshHabits()
                    habitToDelete = null
                }
            )
        }
    }
}

@Composable
private fun HabitsSummaryCard(
    totalHabits: Int,
    categoryCount: Int,
    selectedCategory: String
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Base de hábitos",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Aquí administras tus hábitos y categorías.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SummaryValue(title = "Hábitos", value = totalHabits.toString())
                SummaryValue(title = "Categorías", value = categoryCount.toString())
                SummaryValue(title = "Filtro", value = selectedCategory)
            }
        }
    }
}

@Composable
private fun SummaryValue(
    title: String,
    value: String
) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun HabitCrudCard(
    habit: Habit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = if (habit.category.isBlank()) {
                            "Sin categoría"
                        } else {
                            "Categoría: ${habit.category}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Text(
                        text = "Creado: ${habit.createdAt}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Text(
                        text = "Racha actual: ${habit.currentStreak} días",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar")
                    }

                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteHabitDialog(
    habitName: String,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Eliminar hábito") },
        text = {
            Text("¿Seguro que deseas eliminar \"$habitName\"? También se borrarán sus registros diarios.")
        },
        confirmButton = {
            TextButton(onClick = onConfirmDelete) {
                Text("Eliminar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
package com.habitup.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.habitup.data.DatabaseHelper
import com.habitup.data.Habit
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    dbHelper: DatabaseHelper,
    onBack: () -> Unit
) {
    val habits = remember { mutableStateListOf<Habit>() }
    val logs = remember { mutableStateMapOf<String, Boolean>() }
    var selectedHabitId by remember { mutableStateOf<Int?>(null) }
    var selectedMonth by remember { mutableStateOf(YearMonth.now()) }

    fun refreshHabits() {
        habits.clear()
        habits.addAll(dbHelper.getAllHabits().sortedBy { it.name.lowercase() })
        if (selectedHabitId == null && habits.isNotEmpty()) {
            selectedHabitId = habits.first().id
        }
    }

    fun refreshLogs() {
        logs.clear()
        selectedHabitId?.let { habitId ->
            logs.putAll(dbHelper.getMonthlyLogsForHabit(habitId, selectedMonth))
        }
    }

    LaunchedEffect(Unit) {
        refreshHabits()
    }

    LaunchedEffect(selectedHabitId, selectedMonth) {
        refreshLogs()
    }

    val selectedHabit = habits.firstOrNull { it.id == selectedHabitId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Calendario", fontWeight = FontWeight.Bold) },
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

            CalendarHeaderCard(
                selectedMonth = selectedMonth,
                selectedHabitName = selectedHabit?.name ?: "Sin hábito seleccionado",
                onPreviousMonth = { selectedMonth = selectedMonth.minusMonths(1) },
                onNextMonth = { selectedMonth = selectedMonth.plusMonths(1) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (habits.isEmpty()) {
                Text(
                    text = "Primero crea un hábito para ver su calendario de cumplimiento.",
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                Text(
                    text = "Selecciona un hábito",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    habits.forEach { habit ->
                        AssistChip(
                            onClick = { selectedHabitId = habit.id },
                            label = {
                                Text(
                                    text = if (habit.id == selectedHabitId) "✓ ${habit.name}" else habit.name
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                MonthCalendar(
                    selectedMonth = selectedMonth,
                    logs = logs
                )

                Spacer(modifier = Modifier.height(12.dp))

                CalendarLegend()
            }
        }
    }
}

@Composable
private fun CalendarHeaderCard(
    selectedMonth: YearMonth,
    selectedHabitName: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val formatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("es", "CO"))

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Mes anterior")
                }

                Text(
                    text = selectedMonth.format(formatter).replaceFirstChar { it.titlecase() },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                IconButton(onClick = onNextMonth) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Mes siguiente")
                }
            }

            Text(
                text = "Hábito: $selectedHabitName",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun MonthCalendar(
    selectedMonth: YearMonth,
    logs: Map<String, Boolean>
) {
    val weekdays = listOf("L", "M", "X", "J", "V", "S", "D")
    val firstDay = selectedMonth.atDay(1)
    val daysInMonth = selectedMonth.lengthOfMonth()
    val offset = firstDay.dayOfWeek.value - 1
    val totalCells = offset + daysInMonth
    val rows = ((totalCells + 6) / 7)
    val today = LocalDate.now()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdays.forEach { day ->
                    Text(
                        text = day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            repeat(rows) { rowIndex ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    repeat(7) { columnIndex ->
                        val cellIndex = rowIndex * 7 + columnIndex
                        val dayNumber = cellIndex - offset + 1

                        if (dayNumber in 1..daysInMonth) {
                            val date = selectedMonth.atDay(dayNumber)
                            val status = logs[date.toString()]
                            CalendarDayCell(
                                dayNumber = dayNumber,
                                status = status,
                                isToday = date == today
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.CalendarDayCell(
    dayNumber: Int,
    status: Boolean?,
    isToday: Boolean
) {
    val backgroundColor = when (status) {
        true -> MaterialTheme.colorScheme.tertiaryContainer
        false -> MaterialTheme.colorScheme.errorContainer
        null -> MaterialTheme.colorScheme.surface
    }

    val borderText = if (isToday) "Hoy" else ""

    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .padding(3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
            )
            if (borderText.isNotBlank()) {
                Text(
                    text = borderText,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun CalendarLegend() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Leyenda",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            LegendItem("Cumplido", MaterialTheme.colorScheme.tertiaryContainer)
            LegendItem("No cumplido", MaterialTheme.colorScheme.errorContainer)
            LegendItem("Sin registro", MaterialTheme.colorScheme.surfaceVariant)
        }
    }
}

@Composable
private fun LegendItem(text: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(end = 8.dp)
                .size(16.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(color)
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

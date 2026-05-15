package com.habitup.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onGoToHabits: () -> Unit,
    onGoToToday: () -> Unit,
    onGoToStats: () -> Unit,
    onGoToCalendar: () -> Unit,
    onGoToReminders: () -> Unit
) {
    var showHelpDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "HabitUp",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                actions = {
                    IconButton(onClick = { showHelpDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "Ayuda"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HeroSection()

            Spacer(modifier = Modifier.height(24.dp))

            MenuCard(
                title = "Hoy",
                subtitle = "Registra tu avance diario",
                buttonText = "Registrar hoy",
                onClick = onGoToToday,
                icon = {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Hoy",
                        modifier = Modifier.size(24.dp)
                    )
                },
                prominent = false
            )

            Spacer(modifier = Modifier.height(16.dp))

            MenuCard(
                title = "Mis hábitos",
                subtitle = "Organiza tus hábitos",
                buttonText = "Ver hábitos",
                onClick = onGoToHabits,
                icon = {
                    Icon(
                        imageVector = Icons.Default.ListAlt,
                        contentDescription = "Mis hábitos",
                        modifier = Modifier.size(24.dp)
                    )
                },
                prominent = false
            )

            Spacer(modifier = Modifier.height(16.dp))

            MenuCard(
                title = "Progreso",
                subtitle = "Consulta estadísticas y rachas",
                buttonText = "Ver progreso",
                onClick = onGoToStats,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Analytics,
                        contentDescription = "Progreso",
                        modifier = Modifier.size(24.dp)
                    )
                },
                prominent = false
            )

            Spacer(modifier = Modifier.height(16.dp))

            MenuCard(
                title = "Calendario",
                subtitle = "Revisa el historial mensual",
                buttonText = "Ver calendario",
                onClick = onGoToCalendar,
                icon = {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = "Calendario",
                        modifier = Modifier.size(24.dp)
                    )
                },
                prominent = false
            )

            Spacer(modifier = Modifier.height(16.dp))

            MenuCard(
                title = "Recordatorios",
                subtitle = "Configura una notificación diaria",
                buttonText = "Configurar",
                onClick = onGoToReminders,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Recordatorios",
                        modifier = Modifier.size(24.dp)
                    )
                },
                prominent = false
            )

            Spacer(modifier = Modifier.height(24.dp))
        }

        if (showHelpDialog) {
            HelpDialog(
                onDismiss = { showHelpDialog = false }
            )
        }
    }
}

@Composable
private fun HeroSection() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Bienvenido",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Gestiona tus hábitos y registra tu día",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun MenuCard(
    title: String,
    subtitle: String,
    buttonText: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    prominent: Boolean
) {
    val containerColor = if (prominent) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    val elevationValue = if (prominent) 4.dp else 2.dp

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = elevationValue)
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    icon()
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (prominent) {
                ElevatedButton(
                    onClick = onClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(buttonText)
                }
            } else {
                FilledTonalButton(
                    onClick = onClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(buttonText)
                }
            }
        }
    }
}

@Composable
private fun HelpDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("¿Cómo usar HabitUp?")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("1. En Mis hábitos puedes crear, editar y eliminar hábitos.")
                Text("2. En Hoy puedes registrar o desmarcar los hábitos de la fecha actual.")
                Text("3. En Progreso puedes consultar rachas, porcentaje de cumplimiento y resumen general.")
                Text("4. En Calendario puedes revisar el historial mensual por hábito.")
                Text("5. En Recordatorios puedes activar una notificación diaria sin internet.")
                Text("6. Toda la información queda guardada localmente en el dispositivo.")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Entendido")
            }
        }
    )
}

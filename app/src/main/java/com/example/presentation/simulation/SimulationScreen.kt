package com.example.presentation.simulation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.remote.SimulationPostDto
import com.example.data.remote.SimulationStatusDto
import com.example.data.repository.MiroFishRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimulationScreen(repository: MiroFishRepository) {
    val scope = rememberCoroutineScope()
    var topic by remember { mutableStateOf("Estrategia de expansión regional en mercado tecnológico") }
    var rounds by remember { mutableIntStateOf(5) }
    var status by remember { mutableStateOf<SimulationStatusDto?>(null) }
    var posts by remember { mutableStateOf<List<SimulationPostDto>>(emptyList()) }
    var isRunning by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Simulación Multiagente OASIS") }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Configuración de Simulación", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it },
                            label = { Text("Tema o Escenario") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = rounds.toString(),
                            onValueChange = { rounds = it.toIntOrNull() ?: 5 },
                            label = { Text("Rondas Máximas") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                isRunning = true
                                scope.launch {
                                    val res = repository.createAndStartSimulation(1L, "default_project_id", null, rounds)
                                    status = res.getOrNull()
                                    kotlinx.coroutines.delay(1500)
                                    val postRes = repository.getSimulationPosts("default_sim_id")
                                    posts = postRes.getOrNull() ?: emptyList()
                                    isRunning = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isRunning
                        ) {
                            if (isRunning) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Ejecutando Simulación...")
                            } else {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Iniciar Simulación Flask / OASIS")
                            }
                        }
                    }
                }
            }

            if (status != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Estado: ${status?.status?.uppercase()}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text("Ronda ${status?.current_round} / ${status?.total_rounds}", style = MaterialTheme.typography.bodyMedium)
                            }
                            LinearProgressIndicator(
                                progress = { status?.progress ?: 1.0f },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                Text("Feed de Publicaciones en Vivo", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            }

            if (posts.isEmpty()) {
                item {
                    Text("No hay publicaciones recientes. Inicia una simulación para ver el flujo multiagente en tiempo real.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(posts) { item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = item.agent_name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Badge { Text(item.sentiment ?: "Neutral") }
                            }
                            Text(text = item.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(text = "Hora: ${item.timestamp}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

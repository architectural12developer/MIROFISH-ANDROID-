package com.example.presentation.agents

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
import com.example.data.repository.MiroFishRepository
import kotlinx.coroutines.launch

data class AgentProfile(
    val id: String,
    val name: String,
    val role: String,
    val personality: String,
    val influenceScore: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentsScreen(repository: MiroFishRepository) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var interviewPrompt by remember { mutableStateOf("") }
    var interviewResponse by remember { mutableStateOf<String?>(null) }
    var isInterviewing by remember { mutableStateOf(false) }

    val agents = listOf(
        AgentProfile("1", "Analista AI", "Economista Senior", "Analítico, basado en datos cuantitativos", 92),
        AgentProfile("2", "Estratega AI", "Consultor Corporativo", "Visionario, orientado a crecimiento", 88),
        AgentProfile("3", "Crítico AI", "Auditor de Riesgos", "Escéptico, prudente y regulatorio", 85),
        AgentProfile("4", "Inversor Clave", "Venture Capitalist", "Oportunista, busca alto retorno", 95)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Perfiles de Agentes & Entrevistas") }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Perfiles y Stats") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Entrevistar Agente") }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(agents) { agent ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = agent.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    Badge { Text("Influencia: ${agent.influenceScore}%") }
                                }
                                Text(text = "Rol: ${agent.role}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(text = "Personalidad: ${agent.personality}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Entrevista directa con Analista AI", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text("Haz una pregunta directa al agente para evaluar su postura y decisiones simuladas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    OutlinedTextField(
                        value = interviewPrompt,
                        onValueChange = { interviewPrompt = it },
                        label = { Text("Pregunta al Agente") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )

                    Button(
                        onClick = {
                            if (interviewPrompt.isNotBlank()) {
                                isInterviewing = true
                                scope.launch {
                                    val resp = repository.chatWithReportAgent("default_sim", interviewPrompt)
                                    interviewResponse = resp.getOrNull()?.response
                                    isInterviewing = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isInterviewing
                    ) {
                        if (isInterviewing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.Default.Send, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enviar Pregunta al Agente")
                        }
                    }

                    if (interviewResponse != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Respuesta del Agente AI:", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(text = interviewResponse!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }
            }
        }
    }
}

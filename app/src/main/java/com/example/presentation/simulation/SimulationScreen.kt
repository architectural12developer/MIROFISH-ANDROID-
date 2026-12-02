package com.example.presentation.simulation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.ProjectEntity
import com.example.data.remote.SimulationPostDto
import com.example.data.remote.SimulationStatusDto
import com.example.data.repository.MiroFishRepository
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimulationScreen(repository: MiroFishRepository) {
    val scope = rememberCoroutineScope()
    val projects by repository.projectsFlow.collectAsState(initial = emptyList())
    var selectedProjectId by remember { mutableStateOf<Long?>(null) }
    var projectMenuExpanded by remember { mutableStateOf(false) }
    var rounds by remember { mutableIntStateOf(5) }
    var status by remember { mutableStateOf<SimulationStatusDto?>(null) }
    var posts by remember { mutableStateOf<List<SimulationPostDto>>(emptyList()) }
    var isRunning by remember { mutableStateOf(false) }
    var stateMessage by remember { mutableStateOf("Selecciona un proyecto para comenzar.") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var warningMessage by remember { mutableStateOf<String?>(null) }

    val selectedProject: ProjectEntity? =
        projects.firstOrNull { it.id == selectedProjectId } ?: projects.firstOrNull()
    val hasRemoteProject = !selectedProject?.remoteProjectId.isNullOrBlank()
    val canRun = !isRunning && selectedProject != null && hasRemoteProject

    LaunchedEffect(projects) {
        if (selectedProjectId == null && projects.isNotEmpty()) {
            selectedProjectId = projects.first().id
        } else if (selectedProjectId != null && projects.none { it.id == selectedProjectId }) {
            selectedProjectId = projects.firstOrNull()?.id
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Simulación Multiagente OASIS") })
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
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Configuración de Simulación",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (projects.isEmpty()) {
                            Text(
                                "No hay proyectos locales. Crea un proyecto e importa sus documentos antes de ejecutar una simulación.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            ExposedDropdownMenuBox(
                                expanded = projectMenuExpanded,
                                onExpandedChange = { projectMenuExpanded = !projectMenuExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedProject?.name.orEmpty(),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Proyecto") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = projectMenuExpanded)
                                    },
                                    modifier = Modifier
                                        .menuAnchor()
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = projectMenuExpanded,
                                    onDismissRequest = { projectMenuExpanded = false }
                                ) {
                                    projects.forEach { project ->
                                        DropdownMenuItem(
                                            text = { Text(project.name) },
                                            onClick = {
                                                selectedProjectId = project.id
                                                projectMenuExpanded = false
                                                status = null
                                                posts = emptyList()
                                                errorMessage = null
                                                warningMessage = null
                                            }
                                        )
                                    }
                                }
                            }

                            Text(
                                text = selectedProject?.description?.takeIf { it.isNotBlank() }
                                    ?: "Este proyecto no tiene descripción de escenario.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (!hasRemoteProject) {
                                Text(
                                    "Este proyecto todavía no ha sido creado en el servidor MiroFish. Importa sus documentos y genera el proyecto primero.",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        OutlinedTextField(
                            value = rounds.toString(),
                            onValueChange = { value ->
                                value.toIntOrNull()?.let { parsed ->
                                    rounds = parsed.coerceIn(1, 100)
                                }
                            },
                            label = { Text("Rondas máximas (1–100)") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isRunning,
                            singleLine = true
                        )

                        Text(
                            "El escenario enviado al motor corresponde a la descripción del proyecto. El contrato REST actual no define un campo independiente «tema» para crear simulaciones.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = {
                                val project = selectedProject
                                val remoteId = project?.remoteProjectId
                                if (project == null || remoteId.isNullOrBlank()) {
                                    errorMessage = "Este proyecto todavía no ha sido creado en el servidor MiroFish. Importa sus documentos y genera el proyecto primero."
                                    return@Button
                                }

                                isRunning = true
                                errorMessage = null
                                warningMessage = null
                                stateMessage = "Preparando simulación"
                                status = null
                                posts = emptyList()

                                scope.launch {
                                    try {
                                        val startStatus = repository.createAndStartSimulation(
                                            localId = project.id,
                                            remoteProjectId = remoteId,
                                            graphId = project.graphId,
                                            rounds = rounds
                                        ).getOrElse { throw it }

                                        status = startStatus
                                        stateMessage = "Simulación en ejecución"

                                        val simulationId = repository.getProject(project.id)
                                            ?.simulationId
                                            ?.takeIf { it.isNotBlank() }
                                            ?: throw IllegalStateException(
                                                "El servidor no devolvió un identificador de simulación válido."
                                            )

                                        var currentStatus = startStatus
                                        while (currentStatus.status.lowercase() !in setOf(
                                                "completed", "complete", "finished", "done",
                                                "failed", "error", "stopped", "cancelled"
                                            )
                                        ) {
                                            delay(2500)

                                            val statusResult = repository.getSimulationRunStatus(simulationId)
                                            currentStatus = statusResult.getOrElse { throw it }
                                            status = currentStatus

                                            val postsResult = repository.getSimulationPosts(simulationId)
                                            postsResult.onSuccess { posts = it }
                                                .onFailure {
                                                    warningMessage = "La simulación continúa, pero no se pudieron actualizar las publicaciones: ${it.localizedMessage ?: "error desconocido"}"
                                                }

                                            stateMessage = when (currentStatus.status.lowercase()) {
                                                "pending", "queued" -> "Simulación pendiente"
                                                "preparing" -> "Preparando agentes"
                                                "running", "in_progress" -> "Simulación en ejecución"
                                                else -> "Estado del servidor: ${currentStatus.status}"
                                            }
                                        }

                                        val finalPosts = repository.getSimulationPosts(simulationId)
                                        finalPosts.onSuccess { posts = it }
                                            .onFailure {
                                                warningMessage = "La simulación terminó, pero no se pudieron obtener las publicaciones: ${it.localizedMessage ?: "error desconocido"}"
                                            }

                                        stateMessage = if (currentStatus.status.lowercase() in setOf("failed", "error")) {
                                            errorMessage = "El backend informó que la simulación terminó con error."
                                            "Error del backend"
                                        } else {
                                            "Simulación finalizada"
                                        }
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (error: Exception) {
                                        errorMessage = error.localizedMessage
                                            ?: "Ocurrió un error desconocido al ejecutar la simulación."
                                        stateMessage = if (error is IOException) {
                                            "Error de conexión"
                                        } else {
                                            "Error del backend"
                                        }
                                    } finally {
                                        isRunning = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = canRun
                        ) {
                            if (isRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stateMessage)
                            } else {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Ejecutar simulación real")
                            }
                        }
                    }
                }
            }

            if (stateMessage.isNotBlank()) {
                item {
                    Text(
                        text = stateMessage,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            errorMessage?.let { message ->
                item {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            warningMessage?.let { message ->
                item {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            status?.let { current ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Estado: ${current.status.uppercase()}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "Ronda ${current.current_round} / ${current.total_rounds}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            LinearProgressIndicator(
                                progress = { current.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "Agentes activos: ${current.active_agents.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    "Publicaciones del servidor",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (posts.isEmpty()) {
                item {
                    Text(
                        if (isRunning) "Esperando publicaciones reales del backend..."
                        else "El servidor todavía no ha devuelto publicaciones.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(posts) { post ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    post.agent_name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Badge { Text(post.sentiment ?: "Sin sentimiento") }
                            }
                            Text(post.content, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Hora: ${post.timestamp}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

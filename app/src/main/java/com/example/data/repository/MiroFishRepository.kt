package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.ProjectEntity
import com.example.data.local.SimulationLogEntity
import com.example.data.remote.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

class MiroFishRepository(
    private val database: AppDatabase,
    private val preferencesManager: com.example.data.local.PreferencesManager
) {
    val projectsFlow: Flow<List<ProjectEntity>> = database.projectDao().getAllProjects()

    private suspend fun getApiService(): MiroFishApiService {
        val url = preferencesManager.serverUrlFlow.first()
        return RetrofitClient.createService(url)
    }

    suspend fun checkServerHealth(): Result<HealthResponse> {
        return try {
            val api = getApiService()
            val response = api.checkHealth()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Servidor respondió con código ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createLocalProject(name: String, description: String, documentName: String): Long {
        val entity = ProjectEntity(
            name = name,
            description = description,
            documentName = documentName,
            status = "Borrador"
        )
        return database.projectDao().insertProject(entity)
    }

    suspend fun updateProjectRemoteIds(
        localId: Long,
        remoteProjectId: String?,
        graphId: String?,
        simulationId: String?,
        reportId: String?,
        taskId: String?,
        status: String
    ) {
        val project = database.projectDao().getProjectById(localId)
        if (project != null) {
            val updated = project.copy(
                remoteProjectId = remoteProjectId ?: project.remoteProjectId,
                graphId = graphId ?: project.graphId,
                simulationId = simulationId ?: project.simulationId,
                reportId = reportId ?: project.reportId,
                taskId = taskId ?: project.taskId,
                status = status
            )
            database.projectDao().updateProject(updated)
        }
    }

    suspend fun getProject(id: Long): ProjectEntity? {
        return database.projectDao().getProjectById(id)
    }

    suspend fun deleteProject(project: ProjectEntity) {
        database.projectDao().deleteProject(project)
    }

    suspend fun generateOntologyAndProject(
        localId: Long,
        projectName: String,
        requirement: String,
        context: String,
        file: File?
    ): Result<Map<String, Any>> {
        return try {
            if (file == null || !file.isFile || file.length() == 0L) {
                return Result.failure(IllegalArgumentException("Selecciona un documento válido antes de iniciar la importación."))
            }
            val api = getApiService()
            val nameBody = projectName.toRequestBody("text/plain".toMediaTypeOrNull())
            val reqBody = requirement.toRequestBody("text/plain".toMediaTypeOrNull())
            val ctxBody = context.toRequestBody("text/plain".toMediaTypeOrNull())

            val mimeType = when (file.extension.lowercase()) {
                "pdf" -> "application/pdf"
                "txt" -> "text/plain"
                "md", "markdown" -> "text/markdown"
                else -> "application/octet-stream"
            }
            val requestFile = file.asRequestBody(mimeType.toMediaTypeOrNull())
            val filePart = MultipartBody.Part.createFormData("files", file.name, requestFile)

            val response = api.generateOntology(listOf(filePart), nameBody, reqBody, ctxBody)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                val remoteProjId = body["project_id"]?.toString()
                val taskId = body["task_id"]?.toString()
                updateProjectRemoteIds(localId, remoteProjId, null, null, null, taskId, "Analizando")
                Result.success(body)
            } else {
                Result.failure(Exception("Error en servidor Flask: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun buildGraph(localId: Long, remoteProjectId: String): Result<TaskStatusResponse> {
        return try {
            val api = getApiService()
            if (remoteProjectId.isBlank()) {
                return Result.failure(IllegalArgumentException("El proyecto todavía no tiene un identificador remoto de MiroFish."))
            }
            val response = api.buildGraph(mapOf("project_id" to remoteProjectId))
            if (response.isSuccessful && response.body() != null) {
                val task = response.body()!!
                updateProjectRemoteIds(localId, remoteProjectId, null, null, null, task.task_id, "Construyendo Grafo")
                Result.success(task)
            } else {
                Result.failure(Exception("Error al construir grafo: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getTaskStatus(taskId: String): Result<TaskStatusResponse> {
        return try {
            val api = getApiService()
            val response = api.getTaskStatus(taskId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Error consultando tarea: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getKnowledgeGraph(graphId: String): Result<GraphResponseDto> {
        return try {
            val api = getApiService()
            val response = api.getGraphData(graphId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Error obteniendo datos del grafo: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createAndStartSimulation(localId: Long, remoteProjectId: String, graphId: String?, rounds: Int): Result<SimulationStatusDto> {
        return try {
            val api = getApiService()
            if (remoteProjectId.isBlank()) {
                return Result.failure(IllegalArgumentException("El proyecto todavía no tiene un identificador remoto de MiroFish."))
            }
            val createRes = api.createSimulation(CreateSimulationRequest(remoteProjectId, graphId))
            if (!createRes.isSuccessful || createRes.body() == null) {
                return Result.failure(Exception("Error creando simulación: HTTP ${createRes.code()}"))
            }
            val simId = createRes.body()!!.simulation_id
            if (simId.isBlank()) {
                return Result.failure(Exception("El servidor no devolvió un simulation_id válido."))
            }
            updateProjectRemoteIds(localId, remoteProjectId, graphId, simId, null, null, "Preparando simulación")

            val prepareRes = api.prepareSimulation(PrepareSimulationRequest(simId))
            if (!prepareRes.isSuccessful || prepareRes.body() == null) {
                return Result.failure(Exception("No se pudo preparar la simulación: HTTP ${prepareRes.code()}"))
            }

            val startRes = api.startSimulation(StartSimulationRequest(simId, max_rounds = rounds))
            if (startRes.isSuccessful && startRes.body() != null) {
                updateProjectRemoteIds(localId, remoteProjectId, graphId, simId, null, null, "Simulación en ejecución")
                Result.success(startRes.body()!!)
            } else {
                Result.failure(Exception("Error iniciando simulación: HTTP ${startRes.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getSimulationRunStatus(simulationId: String): Result<SimulationStatusDto> {
        return try {
            if (simulationId.isBlank()) {
                return Result.failure(IllegalArgumentException("El identificador remoto de simulación está vacío."))
            }
            val response = getApiService().getRunStatus(simulationId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Error consultando estado de simulación: HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getSimulationPosts(simulationId: String): Result<List<SimulationPostDto>> {
        return try {
            if (simulationId.isBlank()) {
                return Result.failure(IllegalArgumentException("El identificador remoto de simulación está vacío."))
            }
            val response = getApiService().getSimulationPosts(simulationId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Error obteniendo publicaciones: HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateReport(localId: Long, simulationId: String): Result<TaskStatusResponse> {
        return try {
            val api = getApiService()
            val response = api.generateReport(GenerateReportRequest(simulationId))
            if (response.isSuccessful && response.body() != null) {
                val task = response.body()!!
                updateProjectRemoteIds(localId, null, null, simulationId, null, task.task_id, "Generando Informe")
                Result.success(task)
            } else {
                Result.failure(Exception("Error generando informe: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getReportDetail(reportId: String): Result<ReportDetailResponse> {
        return try {
            val api = getApiService()
            val response = api.getReport(reportId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Error obteniendo informe: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun chatWithReportAgent(
        simulationId: String,
        message: String,
        chatHistory: List<Map<String, String>> = emptyList()
    ): Result<ReportChatResponse> {
        return try {
            val api = getApiService()
            val response = api.chatWithReportAgent(ReportChatRequest(simulationId, message, chatHistory))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Error comunicando con ReportAgent: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

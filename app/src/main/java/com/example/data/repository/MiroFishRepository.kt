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
            val api = getApiService()
            val nameBody = projectName.toRequestBody("text/plain".toMediaTypeOrNull())
            val reqBody = requirement.toRequestBody("text/plain".toMediaTypeOrNull())
            val ctxBody = context.toRequestBody("text/plain".toMediaTypeOrNull())

            val filePart = if (file != null && file.exists()) {
                val reqFile = file.asRequestBody("application/octet-stream".toMediaTypeOrNull())
                MultipartBody.Part.createFormData("files", file.name, reqFile)
            } else {
                // Empty dummy part if no file
                val emptyBody = "".toRequestBody("text/plain".toMediaTypeOrNull())
                MultipartBody.Part.createFormData("files", "empty.txt", emptyBody)
            }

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
            val response = api.buildGraph(mapOf("project_id" to remoteProjectId, "force" to true))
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
            val createRes = api.createSimulation(CreateSimulationRequest(remoteProjectId, graphId, true, true))
            if (!createRes.isSuccessful || createRes.body() == null) {
                return Result.failure(Exception("Error creando simulación: ${createRes.code()}"))
            }
            val simId = createRes.body()!!.simulation_id
            updateProjectRemoteIds(localId, remoteProjectId, graphId, simId, null, null, "Simulando")

            api.prepareSimulation(PrepareSimulationRequest(simId))
            val startRes = api.startSimulation(StartSimulationRequest(simId, max_rounds = rounds))
            if (startRes.isSuccessful && startRes.body() != null) {
                Result.success(startRes.body()!!)
            } else {
                Result.failure(Exception("Error iniciando simulación: ${startRes.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getSimulationPosts(simulationId: String): Result<List<SimulationPostDto>> {
        return try {
            val api = getApiService()
            val response = api.getSimulationPosts(simulationId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Error obteniendo publicaciones: ${response.code()}"))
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

    suspend fun chatWithReportAgent(simulationId: String, message: String): Result<ReportChatResponse> {
        return try {
            val api = getApiService()
            val response = api.chatWithReportAgent(ReportChatRequest(simulationId, message))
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

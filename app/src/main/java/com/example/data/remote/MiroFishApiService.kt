package com.example.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

data class HealthResponse(
    val status: String,
    val version: String?,
    val message: String?
)

data class RemoteProjectDto(
    val project_id: String,
    val name: String,
    val description: String?,
    val created_at: String?
)

data class GraphNodeDto(
    val id: String,
    val label: String,
    val type: String,
    val properties: Map<String, String>?
)

data class GraphEdgeDto(
    val source: String,
    val target: String,
    val relationship: String
)

data class GraphResponseDto(
    val graph_id: String,
    val nodes: List<GraphNodeDto>,
    val edges: List<GraphEdgeDto>
)

data class TaskStatusResponse(
    val task_id: String,
    val status: String, // "pending", "running", "completed", "failed"
    val progress: Float?,
    val message: String?,
    val result: Map<String, Any>?
)

data class CreateSimulationRequest(
    val project_id: String,
    val graph_id: String?,
    val enable_twitter: Boolean = false,
    val enable_reddit: Boolean = false
)

data class SimulationDto(
    val simulation_id: String,
    val project_id: String,
    val status: String
)

data class PrepareSimulationRequest(
    val simulation_id: String
)

data class StartSimulationRequest(
    val simulation_id: String,
    val platform: String? = "twitter",
    val max_rounds: Int = 5,
    val enable_graph_memory_update: Boolean = true,
    val force: Boolean = false
)

data class SimulationStatusDto(
    val status: String,
    val current_round: Int,
    val total_rounds: Int,
    val progress: Float,
    val active_agents: List<String>
)

data class SimulationPostDto(
    val id: String,
    val agent_id: String,
    val agent_name: String,
    val content: String,
    val timestamp: String,
    val sentiment: String?
)

data class AgentStatsDto(
    val total_agents: Int,
    val active_agents: Int,
    val metrics: Map<String, Any>?
)

data class InterviewRequest(
    val simulation_id: String,
    val agent_id: String,
    val question: String
)

data class InterviewResponse(
    val agent_id: String,
    val agent_name: String,
    val response: String
)

data class GenerateReportRequest(
    val simulation_id: String
)

data class ReportDetailResponse(
    val report_id: String,
    val summary: String,
    val key_insights: List<String>,
    val sentiment_analysis: String
)

data class ReportChatRequest(
    val simulation_id: String,
    val message: String,
    val chat_history: List<Map<String, String>>? = emptyList()
)

data class ReportChatResponse(
    val response: String,
    val agent_name: String
)

interface MiroFishApiService {
    @GET("health")
    suspend fun checkHealth(): Response<HealthResponse>

    @GET("api/graph/project/list")
    suspend fun getProjectList(): Response<List<RemoteProjectDto>>

    @GET("api/graph/project/{project_id}")
    suspend fun getProjectDetail(@Path("project_id") projectId: String): Response<RemoteProjectDto>

    @Multipart
    @POST("api/graph/ontology/generate")
    suspend fun generateOntology(
        @Part files: List<MultipartBody.Part>,
        @Part("project_name") projectName: RequestBody,
        @Part("simulation_requirement") simulationRequirement: RequestBody,
        @Part("additional_context") additionalContext: RequestBody?
    ): Response<Map<String, Any>>

    @POST("api/graph/build")
    suspend fun buildGraph(
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<TaskStatusResponse>

    @GET("api/graph/task/{task_id}")
    suspend fun getTaskStatus(@Path("task_id") taskId: String): Response<TaskStatusResponse>

    @GET("api/graph/data/{graph_id}")
    suspend fun getGraphData(@Path("graph_id") graphId: String): Response<GraphResponseDto>

    @POST("api/simulation/create")
    suspend fun createSimulation(@Body request: CreateSimulationRequest): Response<SimulationDto>

    @POST("api/simulation/prepare")
    suspend fun prepareSimulation(@Body request: PrepareSimulationRequest): Response<SimulationStatusDto>

    @GET("api/simulation/{simulation_id}")
    suspend fun getSimulationDetail(@Path("simulation_id") simulationId: String): Response<SimulationDto>

    @POST("api/simulation/start")
    suspend fun startSimulation(@Body request: StartSimulationRequest): Response<SimulationStatusDto>

    @POST("api/simulation/stop")
    suspend fun stopSimulation(@Body body: Map<String, String>): Response<Map<String, Any>>

    @GET("api/simulation/{simulation_id}/run-status")
    suspend fun getRunStatus(@Path("simulation_id") simulationId: String): Response<SimulationStatusDto>

    @GET("api/simulation/{simulation_id}/posts")
    suspend fun getSimulationPosts(@Path("simulation_id") simulationId: String): Response<List<SimulationPostDto>>

    @GET("api/simulation/{simulation_id}/agent-stats")
    suspend fun getAgentStats(@Path("simulation_id") simulationId: String): Response<AgentStatsDto>

    @POST("api/simulation/interview")
    suspend fun interviewAgent(@Body request: InterviewRequest): Response<InterviewResponse>

    @POST("api/report/generate")
    suspend fun generateReport(@Body request: GenerateReportRequest): Response<TaskStatusResponse>

    @GET("api/report/{report_id}")
    suspend fun getReport(@Path("report_id") reportId: String): Response<ReportDetailResponse>

    @POST("api/report/chat")
    suspend fun chatWithReportAgent(@Body request: ReportChatRequest): Response<ReportChatResponse>
}

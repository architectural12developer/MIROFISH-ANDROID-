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

data class GraphNode(
    val id: String,
    val label: String,
    val type: String,
    val properties: Map<String, String>?
)

data class GraphEdge(
    val source: String,
    val target: String,
    val relationship: String
)

data class GraphResponse(
    val nodes: List<GraphNode>,
    val edges: List<GraphEdge>
)

data class SimulationStartRequest(
    val projectId: Long,
    val topic: String,
    val rounds: Int,
    val agentCount: Int
)

data class SimulationStatusResponse(
    val status: String, // "running", "completed", "idle", "error"
    val currentRound: Int,
    val totalRounds: Int,
    val progress: Float,
    val activeAgents: List<String>
)

data class SimulationInteraction(
    val id: String,
    val agentName: String,
    val content: String,
    val timestamp: String,
    val sentiment: String
)

data class ReportRequest(
    val projectId: Long,
    val query: String?
)

data class ReportResponse(
    val summary: String,
    val keyInsights: List<String>,
    val sentimentAnalysis: String
)

data class AgentChatRequest(
    val agentId: String,
    val prompt: String
)

data class AgentChatResponse(
    val response: String,
    val agentName: String
)

interface MiroFishApiService {
    @GET("health")
    suspend fun checkHealth(): Response<HealthResponse>

    @GET("api/graph")
    suspend fun getKnowledgeGraph(@Query("projectId") projectId: Long?): Response<GraphResponse>

    @POST("api/simulation/start")
    suspend fun startSimulation(@Body request: SimulationStartRequest): Response<SimulationStatusResponse>

    @GET("api/simulation/status")
    suspend fun getSimulationStatus(@Query("projectId") projectId: Long?): Response<SimulationStatusResponse>

    @GET("api/simulation/interactions")
    suspend fun getInteractions(@Query("projectId") projectId: Long?): Response<List<SimulationInteraction>>

    @GET("api/report")
    suspend fun getReport(@Query("projectId") projectId: Long?): Response<ReportResponse>

    @POST("api/report/chat")
    suspend fun chatWithReportAgent(@Body request: AgentChatRequest): Response<AgentChatResponse>

    @Multipart
    @POST("api/documents/upload")
    suspend fun uploadDocument(
        @Part file: MultipartBody.Part,
        @Part("description") description: RequestBody
    ): Response<Map<String, Any>>
}

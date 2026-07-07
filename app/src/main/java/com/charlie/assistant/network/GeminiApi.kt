package com.charlie.assistant.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Path

// ---- Modelos que reflejan el body/response de generativelanguage.googleapis.com ----

data class GeminiPart(val text: String? = null)
data class GeminiContent(val role: String, val parts: List<GeminiPart>)
data class GeminiSystemInstruction(val parts: List<GeminiPart>)
data class GeminiTool(val google_search: Map<String, String> = emptyMap())

data class GeminiRequest(
    val systemInstruction: GeminiSystemInstruction,
    val contents: List<GeminiContent>,
    val tools: List<GeminiTool> = listOf(GeminiTool())
)

data class GeminiCandidate(val content: GeminiContent?)
data class GeminiErrorBody(val message: String?)
data class GeminiResponse(
    val candidates: List<GeminiCandidate>? = null,
    val error: GeminiErrorBody? = null
)

interface GeminiApi {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String = "gemini-2.5-flash",
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): Response<GeminiResponse>
}

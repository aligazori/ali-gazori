package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

@JsonClass(generateAdapter = true) data class GeminiPart(val text: String)

@JsonClass(generateAdapter = true)
data class GeminiContent(val role: String? = null, val parts: List<GeminiPart>)

@JsonClass(generateAdapter = true)
data class GeminiSystemInstruction(val parts: List<GeminiPart>)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(val temperature: Double = 0.75, val maxOutputTokens: Int = 140)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
  @Json(name = "system_instruction") val systemInstruction: GeminiSystemInstruction? = null,
  val contents: List<GeminiContent>,
  val generationConfig: GeminiGenerationConfig? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(val content: GeminiContent? = null)

@JsonClass(generateAdapter = true)
data class GeminiApiError(val code: Int? = null, val message: String? = null)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
  val candidates: List<GeminiCandidate>? = null,
  val error: GeminiApiError? = null,
)

interface GeminiApiService {
  @POST("v1beta/models/gemini-2.5-flash:generateContent")
  suspend fun generateContent(
    @Header("x-goog-api-key") apiKey: String,
    @Body request: GeminiRequest,
  ): Response<GeminiResponse>
}

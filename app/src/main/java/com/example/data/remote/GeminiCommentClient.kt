package com.example.data.remote

import com.squareup.moshi.Moshi
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class GeminiCommentClient {
  private val moshi: Moshi = Moshi.Builder().build()

  private val okHttpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .addInterceptor(
        HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
      )
      .build()

  private val api: GeminiApiService =
    Retrofit.Builder()
      .baseUrl("https://generativelanguage.googleapis.com/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(GeminiApiService::class.java)

  suspend fun generateComment(
    apiKey: String,
    authorName: String,
    postCaption: String,
    customInstructions: String,
  ): Result<String> {
    val cleanKey = apiKey.trim()
    if (cleanKey.isEmpty()) {
      return Result.failure(IllegalStateException("Gemini API key is missing. Add it in Settings."))
    }

    val systemPrompt =
      buildString {
        appendLine("You are helping a professional write an authentic LinkedIn comment.")
        appendLine("Strict rules:")
        appendLine("- Write 1 to 2 concise, natural, human-like sentences.")
        appendLine("- Directly reference a concrete idea, question, or detail from the post.")
        appendLine(
          "- NEVER use clichés like 'Great post!', 'Thanks for sharing!', 'Love this!', or 'Very insightful!'."
        )
        appendLine("- NEVER include hashtags (#) or emojis unless the post itself uses a casual tone.")
        appendLine("- Match the exact language and professional register of the post.")
        appendLine("- Output ONLY the plain comment text, with no quotation marks or labels.")
        if (customInstructions.isNotBlank()) {
          appendLine()
          appendLine("User tone & persona instructions:")
          appendLine(customInstructions.trim())
        }
      }

    val userMessage =
      buildString {
        if (authorName.isNotBlank()) {
          appendLine("Post Author: $authorName")
        }
        appendLine("Post Caption:")
        appendLine(postCaption.trim().take(2000))
      }

    val request =
      GeminiRequest(
        systemInstruction = GeminiSystemInstruction(parts = listOf(GeminiPart(systemPrompt))),
        contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(userMessage)))),
        generationConfig = GeminiGenerationConfig(temperature = 0.75, maxOutputTokens = 140),
      )

    return runCatching {
      val response = api.generateContent(apiKey = cleanKey, request = request)
      if (!response.isSuccessful) {
        val errorMsg = response.errorBody()?.string()?.take(250) ?: "HTTP ${response.code()}"
        throw IllegalStateException("Gemini API error (${response.code()}): $errorMsg")
      }
      val body = response.body() ?: throw IllegalStateException("Empty Gemini API response")
      body.error?.message?.let { throw IllegalStateException("Gemini API error: $it") }

      val rawText =
        body.candidates
          ?.firstOrNull()
          ?.content
          ?.parts
          ?.mapNotNull { it.text }
          ?.joinToString(" ")
          ?.trim()
          .orEmpty()

      if (rawText.isBlank()) {
        throw IllegalStateException("Gemini returned an empty comment")
      }

      sanitizeComment(rawText)
    }
  }

  suspend fun testApiKey(apiKey: String): Result<String> {
    val cleanKey = apiKey.trim()
    if (cleanKey.isEmpty()) {
      return Result.failure(IllegalArgumentException("Enter an API key first"))
    }
    val request =
      GeminiRequest(
        contents =
          listOf(
            GeminiContent(
              role = "user",
              parts = listOf(GeminiPart("Reply with the single word: READY")),
            )
          ),
        generationConfig = GeminiGenerationConfig(temperature = 0.0, maxOutputTokens = 16),
      )
    return runCatching {
      val response = api.generateContent(apiKey = cleanKey, request = request)
      if (!response.isSuccessful) {
        throw IllegalStateException("HTTP ${response.code()}: Invalid key or quota issue")
      }
      val text =
        response.body()?.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
      if (text.isNullOrBlank()) {
        throw IllegalStateException("Unexpected empty response")
      }
      "Connection verified ($text)"
    }
  }

  private fun sanitizeComment(raw: String): String {
    var cleaned = raw.trim()
    if (
      (cleaned.startsWith("\"") && cleaned.endsWith("\"")) ||
        (cleaned.startsWith("'") && cleaned.endsWith("'"))
    ) {
      cleaned = cleaned.substring(1, cleaned.length - 1).trim()
    }
    // Strip any accidental trailing hashtags
    cleaned = cleaned.replace(Regex("\\s+#[A-Za-z0-9_]+"), "").trim()
    return cleaned
  }
}

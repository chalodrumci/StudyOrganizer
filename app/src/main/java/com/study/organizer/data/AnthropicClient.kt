package com.study.organizer.data

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

// ── Request / Response models ─────────────────────────────────────────────────

data class AnthropicRequest(
    val model: String = "claude-sonnet-4-6",
    @SerializedName("max_tokens") val maxTokens: Int = 1024,
    val messages: List<Message>
)

data class Message(val role: String, val content: String)

data class AnthropicResponse(
    val content: List<ContentBlock>
)

data class ContentBlock(val type: String, val text: String?)

// ── Client ────────────────────────────────────────────────────────────────────

object AnthropicClient {

    // ⚠️  Replace with your actual API key (or inject via BuildConfig / secrets)
    private const val API_KEY = "YOUR_API_KEY_HERE"
    private const val BASE_URL = "https://api.anthropic.com/v1/messages"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    suspend fun complete(userPrompt: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val body = gson.toJson(
                AnthropicRequest(messages = listOf(Message("user", userPrompt)))
            ).toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url(BASE_URL)
                .addHeader("x-api-key", API_KEY)
                .addHeader("anthropic-version", "2023-06-01")
                .post(body)
                .build()

            val response = client.newCall(request).execute()
            val json = response.body?.string() ?: error("Empty response")
            val parsed = gson.fromJson(json, AnthropicResponse::class.java)
            parsed.content.firstOrNull { it.type == "text" }?.text
                ?: error("No text in response")
        }
    }
}

// ── AI prompt builders ────────────────────────────────────────────────────────

enum class AiMode(val label: String) {
    SUMMARY("Resumen"),
    QUESTIONS("Preguntas de estudio"),
    CONCEPTS("Conceptos clave")
}

fun buildPrompt(mode: AiMode, noteText: String): String = when (mode) {
    AiMode.SUMMARY ->
        "Resume los siguientes apuntes de estudio de forma clara y concisa en español (máximo 150 palabras):\n\n$noteText"
    AiMode.QUESTIONS ->
        "Genera 5 preguntas de estudio con sus respuestas cortas basadas en estos apuntes, en español:\n\n$noteText"
    AiMode.CONCEPTS ->
        "Identifica y explica brevemente los 5 conceptos clave más importantes de estos apuntes, en español:\n\n$noteText"
}

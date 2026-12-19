package com.example.weatherai.ai.gemini

import com.example.weatherai.ai.AiModel
import com.example.weatherai.ai.ChatException
import com.example.weatherai.ai.ChatProvider
import com.example.weatherai.ai.ChatRequest
import com.example.weatherai.data.model.ChatRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Talks to the Gemini REST API directly, streaming replies as server-sent events. */
@Singleton
class GeminiChatProvider @Inject constructor(
    okHttpClient: OkHttpClient,
    private val json: Json,
) : ChatProvider {

    // Thinking models can pause for a while between streamed chunks.
    private val client = okHttpClient.newBuilder().readTimeout(90, TimeUnit.SECONDS).build()

    override fun streamReply(request: ChatRequest): Flow<String> =
        flow {
            if (request.apiKey.isBlank()) {
                throw ChatException(ChatException.Kind.MissingApiKey, "Add your Gemini API key in Settings.")
            }
            val body = GenerateContentRequest(
                systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = request.systemPrompt))),
                contents = request.messages.map { message ->
                    GeminiContent(
                        role = if (message.role == ChatRole.User) "user" else "model",
                        parts = listOf(GeminiPart(text = message.body)),
                    )
                },
            )
            val url = BASE_URL.toHttpUrl().newBuilder()
                .addPathSegments("models/${request.model}:streamGenerateContent")
                .addQueryParameter("alt", "sse")
                .build()
            val call = client.newCall(
                Request.Builder()
                    .url(url)
                    .header(API_KEY_HEADER, request.apiKey.trim())
                    .post(json.encodeToString(GenerateContentRequest.serializer(), body).toRequestBody(JSON))
                    .build(),
            )
            currentCoroutineContext().job.invokeOnCompletion { call.cancel() }

            val response = try {
                call.execute()
            } catch (e: IOException) {
                throw networkError(e)
            }
            response.use {
                if (!it.isSuccessful) throw GeminiErrors.fromResponse(it.code, it.body.string(), json)
                val source = it.body.source()
                try {
                    while (true) {
                        val line = source.readUtf8Line() ?: break
                        GeminiStream.parseLine(line, json)?.let { text -> emit(text) }
                    }
                } catch (e: IOException) {
                    throw networkError(e)
                }
            }
        }.flowOn(Dispatchers.IO)

    override suspend fun listModels(apiKey: String): List<AiModel> =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) {
                throw ChatException(ChatException.Kind.MissingApiKey, "Enter an API key first.")
            }
            val models = mutableListOf<GeminiModelInfo>()
            var pageToken: String? = null
            do {
                val url: HttpUrl = BASE_URL.toHttpUrl().newBuilder()
                    .addPathSegment("models")
                    .addQueryParameter("pageSize", "1000")
                    .apply { pageToken?.let { addQueryParameter("pageToken", it) } }
                    .build()
                val page = try {
                    client.newCall(Request.Builder().url(url).header(API_KEY_HEADER, apiKey.trim()).build())
                        .execute()
                        .use { response -> parseModelsPage(response) }
                } catch (e: IOException) {
                    throw networkError(e)
                }
                models += page.models
                pageToken = page.nextPageToken?.takeIf { it.isNotBlank() }
            } while (pageToken != null)
            GeminiStream.chatModels(models)
        }

    private fun parseModelsPage(response: Response): ListModelsResponse {
        val text = response.body.string()
        if (!response.isSuccessful) throw GeminiErrors.fromResponse(response.code, text, json)
        return json.decodeFromString(ListModelsResponse.serializer(), text)
    }

    private fun networkError(e: IOException) =
        ChatException(ChatException.Kind.Network, "Couldn't reach Gemini. Check your connection.", e)

    private companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/"
        const val API_KEY_HEADER = "x-goog-api-key"
        val JSON = "application/json".toMediaType()
    }
}

/** Pure parsing helpers, kept separate so they can be unit tested without a network. */
internal object GeminiStream {
    /** Returns the visible text in one SSE line, or null for blank lines, comments and empty chunks. */
    fun parseLine(line: String, json: Json): String? {
        if (!line.startsWith("data:")) return null
        val payload = line.removePrefix("data:").trim()
        if (payload.isEmpty()) return null
        val chunk = json.decodeFromString(GenerateContentResponse.serializer(), payload)
        chunk.promptFeedback?.blockReason?.let {
            throw ChatException(ChatException.Kind.Blocked, "Gemini declined to answer this ($it).")
        }
        val text = chunk.candidates.firstOrNull()?.content?.parts
            .orEmpty()
            .filter { it.thought != true }
            .mapNotNull { it.text }
            .joinToString("")
        return text.ifEmpty { null }
    }

    /** Keeps text-chat Gemini models, aliases first, then newest-looking names first. */
    fun chatModels(models: List<GeminiModelInfo>): List<AiModel> =
        models
            .filter { "generateContent" in it.supportedGenerationMethods }
            .map { it.copy(name = it.name.removePrefix("models/")) }
            .filter { it.name.startsWith("gemini") }
            .filterNot { m -> EXCLUDED.any { it in m.name } }
            .sortedWith(
                compareByDescending<GeminiModelInfo> { it.name.endsWith("-latest") }
                    .thenByDescending { it.name },
            )
            .map { AiModel(id = it.name, displayName = it.displayName?.takeIf(String::isNotBlank) ?: it.name) }
            .distinctBy { it.id }

    private val EXCLUDED = listOf("embedding", "tts", "image", "audio", "live", "robotics", "computer-use")
}

internal object GeminiErrors {
    fun fromResponse(code: Int, body: String, json: Json): ChatException {
        val error = runCatching { json.decodeFromString(GeminiErrorResponse.serializer(), body).error }.getOrNull()
        val detail = error?.message?.takeIf { it.isNotBlank() } ?: "HTTP $code"
        val keyProblem = error?.status == "PERMISSION_DENIED" ||
            error?.status == "UNAUTHENTICATED" ||
            detail.contains("API key", ignoreCase = true)
        return when {
            keyProblem -> ChatException(ChatException.Kind.InvalidApiKey, "Gemini rejected the API key: $detail")
            code == 404 -> ChatException(ChatException.Kind.ModelNotFound, "Model not available: $detail")
            code == 429 -> ChatException(ChatException.Kind.RateLimited, "Rate limit reached. Try again shortly.")
            else -> ChatException(ChatException.Kind.Server, "Gemini error: $detail")
        }
    }
}

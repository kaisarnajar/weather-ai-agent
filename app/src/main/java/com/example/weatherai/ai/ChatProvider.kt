package com.example.weatherai.ai

import com.example.weatherai.data.model.ChatMessage
import kotlinx.coroutines.flow.Flow

/**
 * A chat backend. Gemini is the only one today; a local model (for example an OpenAI-compatible
 * server on the device or LAN) can implement this later without changing the UI or ViewModels.
 */
interface ChatProvider {
    /** Streams the reply to the last user message in [request] as text chunks. Throws [ChatException]. */
    fun streamReply(request: ChatRequest): Flow<String>

    /** Models the given key can chat with, best first. Throws [ChatException]. */
    suspend fun listModels(apiKey: String): List<AiModel>
}

data class ChatRequest(
    val apiKey: String,
    val model: String,
    val systemPrompt: String,
    /** Full conversation, oldest first; the last message is the user's new question. */
    val messages: List<ChatMessage>,
)

data class AiModel(
    val id: String,
    val displayName: String,
)

class ChatException(
    val kind: Kind,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {
    enum class Kind {
        MissingApiKey,
        InvalidApiKey,
        ModelNotFound,
        RateLimited,
        Blocked,
        Network,
        Server,
    }
}

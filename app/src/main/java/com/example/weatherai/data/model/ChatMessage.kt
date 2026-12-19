package com.example.weatherai.data.model

import java.util.UUID

enum class ChatRole {
    User,
    Model,
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: ChatRole,
    val body: String,
    val isStreaming: Boolean = false,
    /** The reply failed; [body] holds the error to show instead. */
    val isError: Boolean = false,
)

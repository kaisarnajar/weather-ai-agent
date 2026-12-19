package com.example.weatherai.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weatherai.data.model.ChatMessage
import com.example.weatherai.data.model.ChatRole
import com.example.weatherai.data.model.Forecast
import com.example.weatherai.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _input = MutableStateFlow("")
    val input: StateFlow<String> = _input.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /** True when no API key is available, so the chat screen can point to Settings. */
    val needsApiKey: StateFlow<Boolean> =
        chatRepository.hasApiKey
            .map { !it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun onInputChange(value: String) {
        _input.value = value
    }

    fun send(forecast: Forecast?, bodyOverride: String? = null) {
        val text = (bodyOverride ?: _input.value).trim()
        if (text.isBlank() || _busy.value) return

        viewModelScope.launch {
            _busy.value = true
            _error.value = null

            val userMsg = ChatMessage(role = ChatRole.User, body = text)
            val historyForApi = successfulExchanges(_messages.value) + userMsg
            _messages.value = _messages.value + userMsg + ChatMessage(role = ChatRole.Model, body = "", isStreaming = true)
            if (bodyOverride == null) {
                _input.value = ""
            }

            val accumulator = StringBuilder()
            try {
                chatRepository.streamReply(historyForApi, forecast).collect { chunk ->
                    chunk.fold(
                        onSuccess = { piece ->
                            accumulator.append(piece)
                            updateLastModel(accumulator.toString(), streaming = true)
                        },
                        onFailure = { e ->
                            // Shown in the reply bubble (with Retry), so no snackbar as well.
                            val message = e.message ?: "Chat failed"
                            updateLastModel(
                                accumulator.toString().ifBlank { message },
                                streaming = false,
                                failed = true,
                            )
                        },
                    )
                }
                if (_messages.value.lastOrNull()?.isError != true) {
                    updateLastModel(accumulator.toString(), streaming = false)
                }
            } finally {
                _busy.value = false
            }
        }
    }

    /** Removes the last failed exchange and sends that question again. */
    fun retry(forecast: Forecast?) {
        if (_busy.value) return
        val list = _messages.value
        val failedIndex = list.indexOfLast { it.isError }
        if (failedIndex < 1) return
        val question = list[failedIndex - 1].takeIf { it.role == ChatRole.User } ?: return
        _messages.value = list.filterIndexed { i, _ -> i != failedIndex && i != failedIndex - 1 }
        send(forecast, question.body)
    }

    fun consumeError() {
        _error.value = null
    }

    fun clearChat() {
        _messages.value = emptyList()
    }

    private fun updateLastModel(body: String, streaming: Boolean, failed: Boolean = false) {
        val list = _messages.value.toMutableList()
        val idx = list.indexOfLast { it.role == ChatRole.Model }
        if (idx >= 0) {
            val old = list[idx]
            list[idx] = old.copy(body = body, isStreaming = streaming, isError = failed)
            _messages.value = list
        }
    }
}

/** The conversation without failed replies or the questions they belonged to, so errors are never sent to the model. */
internal fun successfulExchanges(messages: List<ChatMessage>): List<ChatMessage> {
    val result = mutableListOf<ChatMessage>()
    for (message in messages) {
        if (message.isError || message.isStreaming) {
            if (result.lastOrNull()?.role == ChatRole.User) result.removeAt(result.lastIndex)
        } else {
            result += message
        }
    }
    return result
}

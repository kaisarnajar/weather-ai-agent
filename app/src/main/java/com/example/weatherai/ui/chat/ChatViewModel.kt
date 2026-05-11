package com.example.weatherai.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weatherai.data.model.ChatMessage
import com.example.weatherai.data.model.ChatRole
import com.example.weatherai.data.model.Forecast
import com.example.weatherai.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
            val historyForApi = _messages.value + userMsg
            _messages.value = historyForApi + ChatMessage(role = ChatRole.Model, body = "", isStreaming = true)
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
                            _error.value = e.message ?: "Chat failed"
                            updateLastModel(
                                accumulator.toString().ifBlank { "Sorry, something went wrong." },
                                streaming = false,
                            )
                        },
                    )
                }
                updateLastModel(accumulator.toString(), streaming = false)
            } finally {
                _busy.value = false
            }
        }
    }

    fun consumeError() {
        _error.value = null
    }

    fun clearChat() {
        _messages.value = emptyList()
    }

    private fun updateLastModel(body: String, streaming: Boolean) {
        val list = _messages.value.toMutableList()
        val idx = list.indexOfLast { it.role == ChatRole.Model }
        if (idx >= 0) {
            val old = list[idx]
            list[idx] = old.copy(body = body, isStreaming = streaming)
            _messages.value = list
        }
    }
}

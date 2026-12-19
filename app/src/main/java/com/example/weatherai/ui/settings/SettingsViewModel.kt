package com.example.weatherai.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weatherai.ai.AiModel
import com.example.weatherai.ai.ChatProvider
import com.example.weatherai.data.prefs.AiSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface KeyStatus {
    data object Idle : KeyStatus

    data object Checking : KeyStatus

    data class Valid(val modelCount: Int) : KeyStatus

    data class Invalid(val message: String) : KeyStatus
}

data class SettingsUiState(
    val keyInput: String = "",
    val hasSavedKey: Boolean = false,
    val savedKeyHint: String = "",
    val keyVisible: Boolean = false,
    val keyStatus: KeyStatus = KeyStatus.Idle,
    val model: String = AiSettingsRepository.DEFAULT_MODEL,
    val availableModels: List<AiModel> = emptyList(),
    val message: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val aiSettings: AiSettingsRepository,
    private val chatProvider: ChatProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            aiSettings.settings.collect { saved ->
                _state.update {
                    it.copy(
                        hasSavedKey = saved.apiKey != null,
                        savedKeyHint = saved.apiKey?.let(::maskKey).orEmpty(),
                        model = saved.model,
                    )
                }
            }
        }
    }

    fun onKeyInputChange(value: String) {
        _state.update { it.copy(keyInput = value.trim(), keyStatus = KeyStatus.Idle) }
    }

    fun toggleKeyVisible() {
        _state.update { it.copy(keyVisible = !it.keyVisible) }
    }

    /** Saves the key (encrypted), then checks it so the user sees straight away whether it works. */
    fun saveKey() {
        val key = _state.value.keyInput
        if (key.isBlank()) return
        viewModelScope.launch {
            aiSettings.saveApiKey(key)
            _state.update { it.copy(keyInput = "", keyVisible = false, message = "API key saved") }
            verify(key) {}
        }
    }

    /** Tests the typed key, or the saved one when nothing is typed. */
    fun testKey() {
        viewModelScope.launch {
            val key = _state.value.keyInput.ifBlank { aiSettings.current().apiKey.orEmpty() }
            verify(key) { ok -> if (ok) _state.update { it.copy(message = "API key works") } }
        }
    }

    fun clearKey() {
        viewModelScope.launch {
            aiSettings.clearApiKey()
            _state.update {
                it.copy(keyInput = "", keyStatus = KeyStatus.Idle, availableModels = emptyList(), message = "API key removed")
            }
        }
    }

    fun selectModel(id: String) {
        viewModelScope.launch {
            aiSettings.saveModel(id)
            _state.update { it.copy(message = "Chat will use $id") }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    private fun verify(key: String, onResult: suspend (Boolean) -> Unit) {
        if (key.isBlank()) {
            _state.update { it.copy(keyStatus = KeyStatus.Invalid("Enter an API key first.")) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(keyStatus = KeyStatus.Checking) }
            runCatching { chatProvider.listModels(key) }
                .onSuccess { models ->
                    _state.update { it.copy(keyStatus = KeyStatus.Valid(models.size), availableModels = models) }
                    onResult(true)
                }.onFailure { e ->
                    _state.update { it.copy(keyStatus = KeyStatus.Invalid(e.message ?: "Couldn't check the key.")) }
                    onResult(false)
                }
        }
    }

    private fun maskKey(key: String): String = if (key.length <= 8) "••••" else "${key.take(4)}••••${key.takeLast(4)}"
}

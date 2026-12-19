package com.example.weatherai.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.weatherai.data.security.SecretCipher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.aiSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "ai_settings")

/** What the user saved on the Settings screen. [apiKey] is null when none is saved. */
data class AiSettings(
    val apiKey: String?,
    val model: String,
)

@Singleton
class AiSettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cipher: SecretCipher,
) {
    private val ds get() = context.aiSettingsDataStore

    private object Keys {
        val ENCRYPTED_API_KEY = stringPreferencesKey("gemini_api_key_encrypted")
        val MODEL = stringPreferencesKey("gemini_model")
    }

    val settings: Flow<AiSettings> =
        ds.data
            .map { prefs ->
                AiSettings(
                    apiKey = prefs[Keys.ENCRYPTED_API_KEY]?.let(cipher::decrypt)?.takeIf { it.isNotBlank() },
                    model = prefs[Keys.MODEL]?.takeIf { it.isNotBlank() } ?: DEFAULT_MODEL,
                )
            }.distinctUntilChanged()

    suspend fun current(): AiSettings = settings.first()

    suspend fun saveApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        ds.edit { prefs ->
            if (trimmed.isEmpty()) {
                prefs.remove(Keys.ENCRYPTED_API_KEY)
            } else {
                prefs[Keys.ENCRYPTED_API_KEY] = cipher.encrypt(trimmed)
            }
        }
    }

    suspend fun clearApiKey() {
        ds.edit { it.remove(Keys.ENCRYPTED_API_KEY) }
    }

    suspend fun saveModel(model: String) {
        ds.edit { it[Keys.MODEL] = model.trim().ifEmpty { DEFAULT_MODEL } }
    }

    companion object {
        /** Google's alias for the current Flash model, so the app keeps working when models are retired. */
        const val DEFAULT_MODEL = "gemini-flash-latest"
    }
}

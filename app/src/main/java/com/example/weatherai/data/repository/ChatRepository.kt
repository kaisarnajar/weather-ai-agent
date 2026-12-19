package com.example.weatherai.data.repository

import com.example.weatherai.BuildConfig
import com.example.weatherai.ai.ChatProvider
import com.example.weatherai.ai.ChatRequest
import com.example.weatherai.data.model.ChatMessage
import com.example.weatherai.data.model.ChatRole
import com.example.weatherai.data.model.Forecast
import com.example.weatherai.data.prefs.AiSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val json: Json,
    private val chatProvider: ChatProvider,
    private val aiSettings: AiSettingsRepository,
) {
    /** True when a key is saved in Settings or provided through local.properties. */
    val hasApiKey: Flow<Boolean> = aiSettings.settings.map { resolveApiKey(it.apiKey).isNotEmpty() }

    fun streamReply(
        historyIncludingLatestUser: List<ChatMessage>,
        forecast: Forecast?,
    ): Flow<Result<String>> {
        val lastUser = historyIncludingLatestUser.lastOrNull()
        if (lastUser?.role != ChatRole.User) {
            return flow { emit(Result.failure(IllegalStateException("Last message must be from the user"))) }
        }
        return flow {
            val settings = aiSettings.current()
            val request = ChatRequest(
                apiKey = resolveApiKey(settings.apiKey),
                model = settings.model,
                systemPrompt = buildSystemPrompt(forecast),
                messages = historyIncludingLatestUser,
            )
            emitAll(chatProvider.streamReply(request).map { Result.success(it) })
        }.catch { emit(Result.failure(it)) }
    }

    /** The key saved in the app wins; the build-time key from local.properties is a fallback for development. */
    private fun resolveApiKey(saved: String?): String = saved?.trim().orEmpty().ifEmpty { BuildConfig.GEMINI_API_KEY.trim() }

    private fun buildSystemPrompt(forecast: Forecast?): String {
        if (forecast == null) {
            return "You are a helpful weather assistant. No live forecast data is loaded; ask the user to pick a location in the app."
        }
        val snapshot = ForecastSnapshot.from(forecast)
        val encoded = json.encodeToString(ForecastSnapshot.serializer(), snapshot)
        return buildString {
            append("You are Weather AI. Answer using the JSON forecast snapshot below when relevant. ")
            append("Be concise and practical (clothing, umbrella, outdoor plans). ")
            append("If asked beyond the data window, say you only have this snapshot.\n\n")
            append("FORECAST_JSON:\n")
            append(encoded)
        }
    }
}

@kotlinx.serialization.Serializable
private data class ForecastSnapshot(
    val place: String,
    val timezone: String?,
    val hourlyNext24: List<HourSnap>,
    val dailyUpTo16: List<DaySnap>,
) {
    companion object {
        fun from(f: Forecast): ForecastSnapshot {
            val hourly = f.hourly.take(24).map { h ->
                HourSnap(
                    time = h.timeIso,
                    tempC = h.temperatureC,
                    precipPct = h.precipitationProbabilityPercent,
                    windKmh = h.windSpeedKmh,
                    code = h.weatherCode,
                )
            }

            val daily = f.daily.map {
                DaySnap(
                    date = it.dateIso,
                    maxC = it.tempMaxC,
                    minC = it.tempMinC,
                    precipMm = it.precipitationMm,
                    windMaxKmh = it.windMaxKmh,
                    sunrise = it.sunrise,
                    sunset = it.sunset,
                    code = it.weatherCode,
                )
            }

            return ForecastSnapshot(
                place = f.place.name,
                timezone = f.timezone,
                hourlyNext24 = hourly,
                dailyUpTo16 = daily,
            )
        }
    }

    @kotlinx.serialization.Serializable
    data class HourSnap(
        val time: String,
        val tempC: Double?,
        val precipPct: Int?,
        val windKmh: Double?,
        val code: Int,
    )

    @kotlinx.serialization.Serializable
    data class DaySnap(
        val date: String,
        val maxC: Double?,
        val minC: Double?,
        val precipMm: Double?,
        val windMaxKmh: Double?,
        val sunrise: String?,
        val sunset: String?,
        val code: Int,
    )
}

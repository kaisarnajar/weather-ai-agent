package com.example.weatherai.data.repository

import com.example.weatherai.BuildConfig
import com.example.weatherai.data.model.ChatMessage
import com.example.weatherai.data.model.ChatRole
import com.example.weatherai.data.model.Forecast
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.Content
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val json: Json,
) {
    fun streamReply(
        historyIncludingLatestUser: List<ChatMessage>,
        forecast: Forecast?,
    ): Flow<Result<String>> = callbackFlow {
        val apiKey = BuildConfig.GEMINI_API_KEY.trim()
        if (apiKey.isEmpty()) {
            trySend(Result.failure(IllegalStateException("Add GEMINI_API_KEY to local.properties")))
            close()
            return@callbackFlow
        }

        val systemPrompt = buildSystemPrompt(forecast)
        val model = GenerativeModel(
            modelName = "gemini-1.5-flash",
            apiKey = apiKey,
            systemInstruction = content { text(systemPrompt) },
        )

        if (historyIncludingLatestUser.isEmpty()) {
            trySend(Result.failure(IllegalStateException("No message")))
            close()
            return@callbackFlow
        }

        val prior = historyIncludingLatestUser.dropLast(1).map { it.toGeminiContent() }
        val lastUser = historyIncludingLatestUser.last()
        if (lastUser.role != ChatRole.User) {
            trySend(Result.failure(IllegalStateException("Last message must be user")))
            close()
            return@callbackFlow
        }

        val chat = model.startChat(history = prior)
        val job = launch {
            try {
                chat.sendMessageStream(lastUser.body).collect { chunk ->
                    chunk.text?.let { trySend(Result.success(it)) }
                }
                close()
            } catch (e: Exception) {
                trySend(Result.failure(e))
                close()
            }
        }
        awaitClose { job.cancel() }
    }

    private fun buildSystemPrompt(forecast: Forecast?): String {
        if (forecast == null) {
            return "You are a helpful weather assistant. No live forecast data is loaded; ask the user to pick a location in the app."
        }
        val snapshot = ForecastSnapshot.from(forecast)
        val encoded = json.encodeToString(snapshot)
        return buildString {
            append("You are Weather AI. Answer using the JSON forecast snapshot below when relevant. ")
            append("Be concise and practical (clothing, umbrella, outdoor plans). ")
            append("If asked beyond the data window, say you only have this snapshot.\n\n")
            append("FORECAST_JSON:\n")
            append(encoded)
        }
    }
}

private fun ChatMessage.toGeminiContent(): Content {
    val messageText = body
    return when (role) {
        ChatRole.User -> content(role = "user") { text(messageText) }
        ChatRole.Model -> content(role = "model") { text(messageText) }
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

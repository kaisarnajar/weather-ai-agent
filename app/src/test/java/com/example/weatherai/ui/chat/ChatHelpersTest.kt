package com.example.weatherai.ui.chat

import androidx.compose.ui.text.font.FontWeight
import com.example.weatherai.data.model.ChatMessage
import com.example.weatherai.data.model.ChatRole
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatHelpersTest {
    private fun user(text: String) = ChatMessage(role = ChatRole.User, body = text)

    private fun model(text: String, isError: Boolean = false, isStreaming: Boolean = false) =
        ChatMessage(role = ChatRole.Model, body = text, isError = isError, isStreaming = isStreaming)

    @Test
    fun successfulExchanges_dropsFailedRepliesAndTheirQuestions() {
        val messages = listOf(
            user("Rain today?"),
            model("Yes, take an umbrella."),
            user("And tomorrow?"),
            model("Gemini rejected the API key", isError = true),
            user("Hello?"),
            model("", isStreaming = true),
        )

        val kept = successfulExchanges(messages)

        assertEquals(listOf("Rain today?", "Yes, take an umbrella."), kept.map { it.body })
    }

    @Test
    fun successfulExchanges_keepsATrailingQuestion() {
        val kept = successfulExchanges(listOf(user("Hi")))
        assertEquals(listOf("Hi"), kept.map { it.body })
    }

    @Test
    fun simpleMarkdown_rendersBoldAndBullets() {
        val text = simpleMarkdown("Take a **coat** today.\n* Rain at 3 PM\n- Wind 20 km/h")

        assertEquals("Take a coat today.\n•  Rain at 3 PM\n•  Wind 20 km/h", text.text)
        val bold = text.spanStyles.single()
        assertEquals(FontWeight.SemiBold, bold.item.fontWeight)
        assertEquals("coat", text.text.substring(bold.start, bold.end))
    }

    @Test
    fun simpleMarkdown_leavesUnclosedMarkersAlone() {
        val text = simpleMarkdown("2 ** 3 is eight")
        assertEquals("2 ** 3 is eight", text.text)
        assertEquals(0, text.spanStyles.size)
    }
}

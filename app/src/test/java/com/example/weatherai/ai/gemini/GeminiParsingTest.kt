package com.example.weatherai.ai.gemini

import com.example.weatherai.ai.ChatException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class GeminiParsingTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parseLine_returnsTextOfFirstCandidate() {
        val line = """data: {"candidates":[{"content":{"role":"model","parts":[{"text":"Hello "},{"text":"there"}]}}]}"""
        assertEquals("Hello there", GeminiStream.parseLine(line, json))
    }

    @Test
    fun parseLine_skipsThoughtParts() {
        val line = """data: {"candidates":[{"content":{"parts":[{"text":"thinking…","thought":true},{"text":"Answer"}]}}]}"""
        assertEquals("Answer", GeminiStream.parseLine(line, json))
    }

    @Test
    fun parseLine_ignoresNonDataAndEmptyLines() {
        assertNull(GeminiStream.parseLine("", json))
        assertNull(GeminiStream.parseLine(": keep-alive", json))
        assertNull(GeminiStream.parseLine("data:", json))
        assertNull(GeminiStream.parseLine("""data: {"candidates":[{"finishReason":"STOP"}]}""", json))
    }

    @Test
    fun parseLine_throwsBlockedWhenPromptIsBlocked() {
        val line = """data: {"promptFeedback":{"blockReason":"SAFETY"}}"""
        try {
            GeminiStream.parseLine(line, json)
            fail("Expected ChatException")
        } catch (e: ChatException) {
            assertEquals(ChatException.Kind.Blocked, e.kind)
        }
    }

    @Test
    fun chatModels_keepsTextGeminiModelsWithAliasesFirst() {
        val models = listOf(
            GeminiModelInfo("models/gemini-2.5-flash", "Gemini 2.5 Flash", listOf("generateContent", "countTokens")),
            GeminiModelInfo("models/gemini-flash-latest", "Gemini Flash Latest", listOf("generateContent")),
            GeminiModelInfo("models/gemini-embedding-001", "Embedding", listOf("embedContent")),
            GeminiModelInfo("models/gemini-2.5-flash-preview-tts", "TTS", listOf("generateContent")),
            GeminiModelInfo("models/gemma-3-27b-it", "Gemma", listOf("generateContent")),
            GeminiModelInfo("models/gemini-3-pro", "", listOf("generateContent")),
        )

        val result = GeminiStream.chatModels(models)

        assertEquals(listOf("gemini-flash-latest", "gemini-3-pro", "gemini-2.5-flash"), result.map { it.id })
        assertEquals("gemini-3-pro", result[1].displayName)
    }

    @Test
    fun errors_mapInvalidKey() {
        val body = """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key.","status":"INVALID_ARGUMENT"}}"""
        val e = GeminiErrors.fromResponse(400, body, json)
        assertEquals(ChatException.Kind.InvalidApiKey, e.kind)
    }

    @Test
    fun errors_mapPermissionDeniedToInvalidKey() {
        val body = """{"error":{"code":403,"message":"Forbidden","status":"PERMISSION_DENIED"}}"""
        assertEquals(ChatException.Kind.InvalidApiKey, GeminiErrors.fromResponse(403, body, json).kind)
    }

    @Test
    fun errors_mapStatusCodes() {
        val notFound = """{"error":{"code":404,"message":"models/foo is not found","status":"NOT_FOUND"}}"""
        assertEquals(ChatException.Kind.ModelNotFound, GeminiErrors.fromResponse(404, notFound, json).kind)
        assertEquals(ChatException.Kind.RateLimited, GeminiErrors.fromResponse(429, "{}", json).kind)

        val server = GeminiErrors.fromResponse(500, "<html>oops</html>", json)
        assertEquals(ChatException.Kind.Server, server.kind)
        assertEquals("Gemini error: HTTP 500", server.message)
    }
}

package com.jarvisframe.core.brain

import com.jarvisframe.core.brain.model.ChatRequest
import com.jarvisframe.core.brain.model.ChatResponse
import com.jarvisframe.core.brain.model.WorkflowMode
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JarvisBrainTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // ── Serialization ────────────────────────────────────────

    @Test
    fun `ChatRequest serializes with snake_case field names`() {
        val req = ChatRequest(
            message = "hello",
            sessionId = "abc-123",
            projectId = "proj-1",
            workflowMode = "dev",
        )
        val serialized = json.encodeToString(req)
        assertTrue("Expected session_id", serialized.contains("\"session_id\""))
        assertTrue("Expected project_id", serialized.contains("\"project_id\""))
        assertTrue("Expected workflow_mode", serialized.contains("\"workflow_mode\""))
    }

    @Test
    fun `ChatResponse deserializes from real-world sample`() {
        val sample = """
        {
            "message": "I found 3 relevant results for your query about BLE protocols.\n\n## Key Findings\n- Nordic SoftDevice is recommended\n- MTU negotiation is critical\n- Use write-without-response for throughput",
            "spoken_text": "I found 3 relevant results about BLE protocols. Nordic SoftDevice is recommended.",
            "session_id": "sess-abc-123-def-456",
            "workflow_mode": "dev",
            "tool_calls": [
                {"tool_name": "web_search", "status": "success", "duration_ms": 2340},
                {"tool_name": "memory_lookup", "status": "success", "duration_ms": 150}
            ]
        }
        """.trimIndent()

        val resp = json.decodeFromString<ChatResponse>(sample)
        assertEquals("sess-abc-123-def-456", resp.sessionId)
        assertEquals("dev", resp.workflowMode)
        assertNotNull(resp.spokenText)
        assertEquals(2, resp.toolCalls.size)
        assertEquals("web_search", resp.toolCalls[0].toolName)
        assertEquals(2340, resp.toolCalls[0].durationMs)
        assertEquals("memory_lookup", resp.toolCalls[1].toolName)
    }

    @Test
    fun `ChatResponse deserializes with empty tool_calls`() {
        val sample = """
        {
            "message": "Hello!",
            "session_id": "sess-1",
            "workflow_mode": "auto"
        }
        """.trimIndent()

        val resp = json.decodeFromString<ChatResponse>(sample)
        assertEquals("Hello!", resp.message)
        assertTrue(resp.toolCalls.isEmpty())
        assertEquals(null, resp.spokenText)
    }

    @Test
    fun `WorkflowMode serializes to lowercase`() {
        val encoded = json.encodeToString(WorkflowMode.Museum)
        assertEquals("\"museum\"", encoded)
    }

    @Test
    fun `WorkflowMode deserializes from lowercase`() {
        val decoded = json.decodeFromString<WorkflowMode>("\"gig\"")
        assertEquals(WorkflowMode.Gig, decoded)
    }

    // ── Error mapping ────────────────────────────────────────

    private fun testConfig() = object : JarvisBrainConfig {
        override val baseUrl: Flow<String> = flowOf("https://test.example.com")
        override val apiKey: Flow<String> = flowOf("test-key")
        override val currentSessionId: Flow<String?> = flowOf(null)
        override val currentWorkflowMode: Flow<WorkflowMode> = flowOf(WorkflowMode.Auto)
        override val lastSessionActivityMillis: Flow<Long> = flowOf(0L)
        override suspend fun setBaseUrl(url: String) {}
        override suspend fun setApiKey(key: String) {}
        override suspend fun setCurrentSessionId(id: String?) {}
        override suspend fun setCurrentWorkflowMode(mode: WorkflowMode) {}
        override suspend fun setLastSessionActivityMillis(millis: Long) {}
    }

    private fun brainWithMock(status: HttpStatusCode, body: String = ""): RailwayJarvisBrain {
        val engine = MockEngine {
            respond(
                content = body,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) {
                json(json)
            }
        }
        return RailwayJarvisBrain(client, testConfig())
    }

    @Test
    fun `401 maps to BrainError Unauthorized`() = runTest {
        val brain = brainWithMock(HttpStatusCode.Unauthorized)
        try {
            brain.chat("hi", null)
            assertTrue("Expected exception", false)
        } catch (e: BrainError.Unauthorized) {
            // expected
        }
    }

    @Test
    fun `429 maps to BrainError RateLimited`() = runTest {
        val brain = brainWithMock(HttpStatusCode.TooManyRequests)
        try {
            brain.chat("hi", null)
            assertTrue("Expected exception", false)
        } catch (e: BrainError.RateLimited) {
            // expected
        }
    }

    @Test
    fun `500 maps to BrainError ServerError`() = runTest {
        val brain = brainWithMock(HttpStatusCode.InternalServerError)
        try {
            brain.chat("hi", null)
            assertTrue("Expected exception", false)
        } catch (e: BrainError.ServerError) {
            assertEquals(500, e.code)
        }
    }

    @Test
    fun `successful chat round-trip`() = runTest {
        val responseBody = """
        {
            "message": "Pong!",
            "spoken_text": "Pong",
            "session_id": "sess-42",
            "workflow_mode": "auto",
            "tool_calls": []
        }
        """.trimIndent()

        val brain = brainWithMock(HttpStatusCode.OK, responseBody)
        val resp = brain.chat("Ping", "sess-42")
        assertEquals("Pong!", resp.message)
        assertEquals("Pong", resp.spokenText)
        assertEquals("sess-42", resp.sessionId)
    }

    @Test
    fun `malformed JSON maps to BrainError DecodeError`() = runTest {
        val brain = brainWithMock(HttpStatusCode.OK, "not json at all")
        try {
            brain.chat("hi", null)
            assertTrue("Expected exception", false)
        } catch (e: BrainError.DecodeError) {
            // expected
        }
    }
}

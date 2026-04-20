package com.jarvisframe.core.brain

import com.jarvisframe.core.brain.model.ChatRequest
import com.jarvisframe.core.brain.model.ChatResponse
import com.jarvisframe.core.brain.model.MemoriesResponse
import com.jarvisframe.core.brain.model.ProfileMemory
import com.jarvisframe.core.brain.model.SpeakRequest
import com.jarvisframe.core.brain.model.WorkflowMode
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.serialization.JsonConvertException
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.readBytes
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RailwayJarvisBrain @Inject constructor(
    private val client: HttpClient,
    private val config: JarvisBrainConfig,
) : JarvisBrain {

    private suspend fun baseUrl(): String = config.baseUrl.first().trimEnd('/')
    private suspend fun apiKey(): String = config.apiKey.first()

    override suspend fun chat(
        message: String,
        sessionId: String?,
        projectId: String?,
        mode: WorkflowMode,
    ): ChatResponse = safeCall {
        val response = client.post("${baseUrl()}/chat") {
            contentType(ContentType.Application.Json)
            header("x-api-key", apiKey())
            setBody(ChatRequest(
                message = message,
                sessionId = sessionId,
                projectId = projectId,
                workflowMode = mode.name.lowercase(),
            ))
        }
        mapErrors(response)
        response.body()
    }

    override suspend fun speak(text: String): ByteArray = safeCall {
        val response = client.post("${baseUrl()}/voice/speak") {
            contentType(ContentType.Application.Json)
            header("x-api-key", apiKey())
            setBody(SpeakRequest(text = text))
        }
        mapErrors(response)
        response.readBytes()
    }

    override suspend fun listProfileMemories(): List<ProfileMemory> = safeCall {
        val response = client.get("${baseUrl()}/memories/profile") {
            header("x-api-key", apiKey())
        }
        mapErrors(response)
        response.body<MemoriesResponse>().memories
    }

    override suspend fun deleteProfileMemory(id: String): Unit = safeCall {
        val response = client.delete("${baseUrl()}/memories/profile/$id") {
            header("x-api-key", apiKey())
        }
        mapErrors(response)
    }

    private fun mapErrors(response: io.ktor.client.statement.HttpResponse) {
        when (response.status.value) {
            in 200..299 -> return
            401, 403 -> throw BrainError.Unauthorized()
            429 -> throw BrainError.RateLimited()
            in 500..599 -> throw BrainError.ServerError(
                response.status.value,
                "HTTP ${response.status.value}",
            )
        }
    }

    private suspend inline fun <T> safeCall(crossinline block: suspend () -> T): T =
        withContext(Dispatchers.IO) {
            try {
                block()
            } catch (e: BrainError) {
                throw e
            } catch (e: IOException) {
                throw BrainError.NetworkUnavailable(e)
            } catch (e: SerializationException) {
                throw BrainError.DecodeError(e)
            } catch (e: JsonConvertException) {
                throw BrainError.DecodeError(e)
            }
        }
}

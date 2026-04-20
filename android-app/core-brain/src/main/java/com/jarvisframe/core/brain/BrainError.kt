package com.jarvisframe.core.brain

sealed class BrainError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class NetworkUnavailable(cause: Throwable? = null) :
        BrainError("Network unavailable", cause)

    class Unauthorized :
        BrainError("Invalid or missing API key")

    class RateLimited :
        BrainError("Rate limited by server")

    class ServerError(val code: Int, val body: String) :
        BrainError("Server error $code: $body")

    class DecodeError(cause: Throwable) :
        BrainError("Failed to decode response: ${cause.message}", cause)
}

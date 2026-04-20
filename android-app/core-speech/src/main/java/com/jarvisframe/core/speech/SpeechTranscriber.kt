package com.jarvisframe.core.speech

import kotlinx.coroutines.flow.Flow

/**
 * Streaming speech-to-text contract.
 *
 * PHASE 1 STATUS: interface only. Phase 2 lands an implementation wrapping
 * Android's [android.speech.SpeechRecognizer] with on-device recognition
 * preferred via `RecognizerIntent.EXTRA_PREFER_OFFLINE`. If on-device is not
 * available on the user's device, we fall back to cloud recognition *only if*
 * the user has opted in in settings — otherwise we hard-fail with a clear
 * message. Privacy-by-default.
 *
 * Emits partial and final results as [SpeechEvent]s. The caller stops the
 * stream by cancelling the collecting coroutine.
 */
interface SpeechTranscriber {
    fun transcribe(): Flow<SpeechEvent>
}

sealed interface SpeechEvent {
    data object Starting : SpeechEvent
    data object Listening : SpeechEvent

    /** Volume 0.0–1.0 for the recording indicator animation. */
    data class Level(val amplitude: Float) : SpeechEvent

    /** Best-guess interim transcript, may change before [Final]. */
    data class Partial(val text: String) : SpeechEvent

    data class Final(val text: String, val confidence: Float) : SpeechEvent

    data class Failure(val reason: String) : SpeechEvent
}

package com.jarvisframe.feature.jarvis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jarvisframe.core.ble.BleClient
import com.jarvisframe.core.ble.BleConnectionState
import com.jarvisframe.core.ble.protocol.HudStyle
import com.jarvisframe.core.ble.protocol.JarvisBleMessage
import com.jarvisframe.core.brain.BrainError
import com.jarvisframe.core.brain.JarvisBrain
import com.jarvisframe.core.brain.JarvisBrainConfig
import com.jarvisframe.core.brain.SessionPolicy
import com.jarvisframe.core.brain.audio.BrainAudioPlayer
import com.jarvisframe.core.brain.model.ChatResponse
import com.jarvisframe.core.brain.model.ToolCall
import com.jarvisframe.core.brain.model.WorkflowMode
import com.jarvisframe.core.data.model.MemoryEvent
import com.jarvisframe.core.data.model.SourceDevice
import com.jarvisframe.core.data.repository.MemoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class DashboardState(
    val connection: BleConnectionState = BleConnectionState.Idle,
    val battery: Int? = null,
    val charging: Boolean = false,
    val firmware: String? = null,
    val recent: List<MemoryEvent> = emptyList(),
    val isRecording: Boolean = false,
    // Brain state
    val askText: String = "",
    val isSending: Boolean = false,
    val lastResponse: String? = null,
    val lastToolCalls: List<ToolCall> = emptyList(),
    val brainError: String? = null,
    val workflowMode: WorkflowMode = WorkflowMode.Auto,
)

@HiltViewModel
class JarvisDashboardViewModel @Inject constructor(
    private val ble: BleClient,
    private val memory: MemoryRepository,
    private val brain: JarvisBrain,
    private val config: JarvisBrainConfig,
    private val sessionPolicy: SessionPolicy,
    private val audioPlayer: BrainAudioPlayer,
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    init {
        ble.connectionState.onEach { c -> update { it.copy(connection = c) } }.launchIn(viewModelScope)
        ble.incoming.onEach(::onIncoming).launchIn(viewModelScope)
        memory.observeTimeline().onEach { list -> update { it.copy(recent = list.take(5)) } }.launchIn(viewModelScope)
        config.currentWorkflowMode.onEach { mode -> update { it.copy(workflowMode = mode) } }.launchIn(viewModelScope)

        viewModelScope.launch { ble.connect() }
    }

    fun onAskTextChanged(text: String) {
        update { it.copy(askText = text) }
    }

    fun onSendChat() {
        val text = _state.value.askText.trim()
        if (text.isEmpty() || _state.value.isSending) return

        viewModelScope.launch {
            update { it.copy(isSending = true, brainError = null, lastResponse = null, lastToolCalls = emptyList()) }
            try {
                val sessionId = sessionPolicy.getOrCreateSessionId()
                val mode = _state.value.workflowMode
                val response: ChatResponse = brain.chat(text, sessionId, mode = mode)

                // Persist session
                config.setCurrentSessionId(response.sessionId)
                sessionPolicy.touchActivity()

                update { it.copy(
                    isSending = false,
                    lastResponse = response.message,
                    lastToolCalls = response.toolCalls,
                    askText = "",
                ) }

                // Persist as MemoryEvent
                persistChatMemory(text, response)

                // TTS
                val ttsText = response.spokenText ?: response.message
                try {
                    val audio = brain.speak(ttsText)
                    audioPlayer.play(audio)
                } catch (_: Exception) {
                    // TTS failure is non-fatal
                }
            } catch (e: BrainError) {
                update { it.copy(isSending = false, brainError = e.message) }
            } catch (e: Exception) {
                update { it.copy(isSending = false, brainError = e.message ?: "Unknown error") }
            }
        }
    }

    fun onCycleWorkflowMode() {
        val next = _state.value.workflowMode.next()
        viewModelScope.launch { config.setCurrentWorkflowMode(next) }
    }

    fun onPingClicked() {
        viewModelScope.launch { ble.send(JarvisBleMessage.Ping) }
    }

    fun onSendTestCard() {
        viewModelScope.launch {
            ble.send(JarvisBleMessage.HudCard(
                style = HudStyle.Jarvis,
                durationMs = 3_000,
                text = "Hello from JARVIS.",
            ))
        }
    }

    fun onRequestBattery() {
        viewModelScope.launch { ble.send(JarvisBleMessage.RequestBattery) }
    }

    fun onRequestVersion() {
        viewModelScope.launch { ble.send(JarvisBleMessage.RequestVersion) }
    }

    private suspend fun persistChatMemory(userMessage: String, response: ChatResponse) {
        val event = MemoryEvent(
            id = UUID.randomUUID().toString(),
            timestampUtc = System.currentTimeMillis(),
            transcript = userMessage,
            summary = response.message,
            source = SourceDevice.Phone,
            sessionId = response.sessionId,
            labels = listOf("jarvis"),
        )
        memory.create(event)
    }

    private fun onIncoming(msg: JarvisBleMessage) {
        when (msg) {
            is JarvisBleMessage.Battery   -> update { it.copy(battery = msg.percent, charging = msg.charging) }
            is JarvisBleMessage.Heartbeat -> update { it.copy(battery = msg.percent, charging = msg.charging) }
            is JarvisBleMessage.Version   -> {
                val fw = "${msg.major}.${msg.minor}.${msg.patch}" +
                    if (msg.buildId.isNotEmpty()) " (${msg.buildId})" else ""
                update { it.copy(firmware = fw) }
            }
            is JarvisBleMessage.Button -> {
                update { it.copy(isRecording = !it.isRecording) }
            }
            else -> Unit
        }
    }

    private inline fun update(transform: (DashboardState) -> DashboardState) {
        _state.value = transform(_state.value)
    }
}

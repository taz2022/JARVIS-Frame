package com.jarvisframe.feature.jarvis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jarvisframe.core.ble.BleClient
import com.jarvisframe.core.ble.BleConnectionState
import com.jarvisframe.core.ble.protocol.HudStyle
import com.jarvisframe.core.ble.protocol.JarvisBleMessage
import com.jarvisframe.core.data.model.MemoryEvent
import com.jarvisframe.core.data.repository.MemoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * One MutableStateFlow of [DashboardState] is the single source of truth.
 * Each observed upstream (BLE connection, incoming messages, memory timeline)
 * patches the state via [update]. Keeps the code boringly traceable: if a field
 * isn't updating, there's exactly one place to look.
 */
data class DashboardState(
    val connection: BleConnectionState = BleConnectionState.Idle,
    val battery: Int? = null,
    val charging: Boolean = false,
    val firmware: String? = null,
    val recent: List<MemoryEvent> = emptyList(),
    val isRecording: Boolean = false,
)

@HiltViewModel
class JarvisDashboardViewModel @Inject constructor(
    private val ble: BleClient,
    private val memory: MemoryRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    init {
        ble.connectionState.onEach { c -> update { it.copy(connection = c) } }.launchIn(viewModelScope)
        ble.incoming.onEach(::onIncoming).launchIn(viewModelScope)
        memory.observeTimeline().onEach { list -> update { it.copy(recent = list.take(5)) } }.launchIn(viewModelScope)

        viewModelScope.launch { ble.connect() }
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
                // Phase 2: this kicks off a voice capture. For now we just toggle
                // the recording indicator to prove end-to-end plumbing works.
                update { it.copy(isRecording = !it.isRecording) }
            }
            else -> Unit
        }
    }

    private inline fun update(transform: (DashboardState) -> DashboardState) {
        _state.value = transform(_state.value)
    }
}

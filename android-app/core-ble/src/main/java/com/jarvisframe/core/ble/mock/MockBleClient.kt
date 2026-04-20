package com.jarvisframe.core.ble.mock

import com.jarvisframe.core.ble.BleClient
import com.jarvisframe.core.ble.BleConnectionState
import com.jarvisframe.core.ble.protocol.ButtonEvent
import com.jarvisframe.core.ble.protocol.DisplayState
import com.jarvisframe.core.ble.protocol.JarvisBleMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * In-process fake peripheral. Implements the same [BleClient] contract as the real
 * GATT client, so the rest of the app cannot tell the difference.
 *
 * Simulates:
 *  - A small connect delay, then a stable [BleConnectionState.Connected] state.
 *  - PONG responses to PING with realistic latency.
 *  - BATTERY and VERSION replies to their respective requests.
 *  - A slow battery drain so dashboard numbers actually change.
 *  - Periodic HEARTBEAT frames (every 10 s, matching spec).
 *  - Developer-triggered button presses via [simulatePress].
 *
 * Deliberately does NOT simulate: RSSI, disconnect-on-low-battery, flaky links.
 * Those are Phase 3 concerns; keep the mock's behavior boring and predictable
 * so bugs in the real implementation can't hide in the mock's noise.
 */
class MockBleClient : BleClient {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow<BleConnectionState>(BleConnectionState.Idle)
    override val connectionState: StateFlow<BleConnectionState> = _state.asStateFlow()

    private val _incoming = MutableSharedFlow<JarvisBleMessage>(
        replay = 0,
        extraBufferCapacity = 16,
    )
    override val incoming: SharedFlow<JarvisBleMessage> = _incoming.asSharedFlow()

    // Simulated peripheral state
    private var batteryPercent: Int = 83
    private var charging: Boolean = false
    private val uptimeStartMs: Long = System.currentTimeMillis()

    private var heartbeatJob: Job? = null
    private var drainJob: Job? = null

    override suspend fun connect() {
        if (_state.value is BleConnectionState.Connected) return
        _state.value = BleConnectionState.Scanning
        delay(400)
        _state.value = BleConnectionState.Connecting
        delay(600)
        _state.value = BleConnectionState.Connected(
            deviceAddress = "MO:CK:00:00:00:01",
            deviceName    = "JARVIS Mule (mock)",
        )
        startBackgroundTraffic()
    }

    override suspend fun disconnect() {
        heartbeatJob?.cancel(); heartbeatJob = null
        drainJob?.cancel();     drainJob = null
        _state.value = BleConnectionState.Disconnected("user request")
    }

    override suspend fun send(message: JarvisBleMessage): Boolean {
        if (_state.value !is BleConnectionState.Connected) return false
        // Every outbound message could plausibly produce an inbound reply —
        // handle the ones the spec says the peripheral must respond to.
        scope.launch { handleOutbound(message) }
        return true
    }

    // ----------------------------------------------------------------------

    /** Developer hook: simulate a push-to-talk button press. */
    fun simulatePress(buttonId: Int = 0, event: ButtonEvent = ButtonEvent.Down) {
        scope.launch { _incoming.emit(JarvisBleMessage.Button(buttonId, event)) }
    }

    /** Developer hook: force a specific battery reading. */
    fun setBattery(percent: Int, charging: Boolean = false) {
        this.batteryPercent = percent.coerceIn(0, 100)
        this.charging = charging
    }

    /** Cancel coroutines — call from Hilt @PreDestroy equivalent if you wire one. */
    fun shutdown() { scope.cancel() }

    // ----------------------------------------------------------------------

    private suspend fun handleOutbound(msg: JarvisBleMessage) {
        when (msg) {
            is JarvisBleMessage.Ping -> {
                delay(30)   // ~30ms BLE RTT is realistic
                _incoming.emit(JarvisBleMessage.Pong(uptimeMs = System.currentTimeMillis() - uptimeStartMs))
            }
            is JarvisBleMessage.RequestBattery -> {
                delay(20)
                _incoming.emit(JarvisBleMessage.Battery(batteryPercent, charging))
            }
            is JarvisBleMessage.RequestVersion -> {
                delay(20)
                _incoming.emit(JarvisBleMessage.Version(0, 1, 0, "mock"))
            }
            is JarvisBleMessage.HudCard -> {
                // Fake the display turning on briefly, then off when duration elapses.
                _incoming.emit(JarvisBleMessage.DisplayStateChanged(DisplayState.On))
                scope.launch {
                    delay(msg.durationMs.coerceAtLeast(500).toLong())
                    _incoming.emit(JarvisBleMessage.DisplayStateChanged(DisplayState.Off))
                }
            }
            is JarvisBleMessage.HudClear -> {
                _incoming.emit(JarvisBleMessage.DisplayStateChanged(DisplayState.Off))
            }
            is JarvisBleMessage.SetRecording,
            is JarvisBleMessage.ErrorAck,
            -> Unit  // nothing to report back
            else -> Unit  // inbound-only types from the phone's perspective
        }
    }

    private fun startBackgroundTraffic() {
        heartbeatJob = scope.launch {
            while (_state.value is BleConnectionState.Connected) {
                delay(10_000)
                _incoming.emit(JarvisBleMessage.Heartbeat(batteryPercent, charging))
            }
        }
        drainJob = scope.launch {
            while (_state.value is BleConnectionState.Connected) {
                delay(60_000)
                if (!charging && batteryPercent > 0) batteryPercent--
            }
        }
    }
}

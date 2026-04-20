package com.jarvisframe.core.ble

import com.jarvisframe.core.ble.protocol.JarvisBleMessage
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Transport-agnostic BLE link.
 *
 * The real implementation (Phase 3) wraps Android's [android.bluetooth.BluetoothGatt].
 * [com.jarvisframe.core.ble.mock.MockBleClient] implements the same contract in-process
 * so the whole app can be developed and demoed without hardware.
 *
 * The rule for every method here: **never block, never throw.** Errors flow through
 * [connectionState] as [BleConnectionState.Error]. Sending a message when the link is
 * down is a silent no-op — the caller observes link state separately and decides whether
 * to queue / retry / drop.
 */
interface BleClient {

    /** Current connection state, hot. UI observes this directly. */
    val connectionState: StateFlow<BleConnectionState>

    /** Every decoded [JarvisBleMessage] from the peripheral.
     *  SharedFlow (not StateFlow) because messages are events, not state — we don't
     *  want new subscribers to replay the last BUTTON press. */
    val incoming: SharedFlow<JarvisBleMessage>

    /** Begin scanning and (auto-)connecting. Safe to call repeatedly. */
    suspend fun connect()

    /** Tear down the link and cancel any backoff. */
    suspend fun disconnect()

    /** Send a message. If the link is down, this is a no-op and returns false. */
    suspend fun send(message: JarvisBleMessage): Boolean

    /** For telemetry screens / debugging. */
    fun lastKnownRssi(): Int? = null
}

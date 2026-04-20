package com.jarvisframe.core.ble

/**
 * Lifecycle state of the BLE link as visible to the rest of the app.
 *
 * This is deliberately coarse. The UI doesn't care whether we're mid-ATT-MTU-negotiation
 * or mid-service-discovery — it cares whether it can show "connected" or not.
 */
sealed interface BleConnectionState {
    data object Idle            : BleConnectionState
    data object Scanning        : BleConnectionState
    data object Connecting      : BleConnectionState
    data class  Connected(val deviceAddress: String, val deviceName: String) : BleConnectionState
    data class  Disconnected(val reason: String? = null)   : BleConnectionState
    data class  Error(val message: String, val cause: Throwable? = null) : BleConnectionState
}

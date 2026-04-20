package com.jarvisframe.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.jarvisframe.core.ble.BleClient
import com.jarvisframe.core.ble.BleConnectionState
import com.jarvisframe.core.ble.mock.MockBleClient
import com.jarvisframe.core.ble.protocol.ButtonEvent
import com.jarvisframe.core.ble.protocol.JarvisBleMessage
import com.jarvisframe.core.ui.components.JarvisCard
import com.jarvisframe.core.ui.components.JarvisStatusDot
import com.jarvisframe.core.ui.theme.JarvisMono
import com.jarvisframe.core.ui.theme.JarvisSuccess
import com.jarvisframe.core.ui.theme.JarvisTextFaint
import com.jarvisframe.core.ui.theme.JarvisTextMuted
import com.jarvisframe.core.ui.theme.JarvisWarning
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeviceScreenState(
    val connection: BleConnectionState = BleConnectionState.Idle,
    val battery: Int? = null,
    val charging: Boolean = false,
    val firmware: String? = null,
    val lastEventText: String = "—",
)

@HiltViewModel
class DeviceStatusViewModel @Inject constructor(
    private val ble: BleClient,
) : ViewModel() {

    private val _state = MutableStateFlow(DeviceScreenState())
    val state: StateFlow<DeviceScreenState> = _state.asStateFlow()

    /** Whether the mock dev controls should be shown. */
    val isMock: Boolean = ble is MockBleClient

    init {
        ble.connectionState.onEach { c -> update { it.copy(connection = c) } }.launchIn(viewModelScope)
        ble.incoming.onEach { msg ->
            when (msg) {
                is JarvisBleMessage.Battery   -> update { it.copy(battery = msg.percent, charging = msg.charging, lastEventText = "BATTERY ${msg.percent}%") }
                is JarvisBleMessage.Heartbeat -> update { it.copy(battery = msg.percent, charging = msg.charging, lastEventText = "HEARTBEAT ${msg.percent}%") }
                is JarvisBleMessage.Version   -> update { it.copy(firmware = "${msg.major}.${msg.minor}.${msg.patch}", lastEventText = "VERSION ${msg.major}.${msg.minor}.${msg.patch}") }
                is JarvisBleMessage.Button    -> update { it.copy(lastEventText = "BUTTON id=${msg.buttonId} evt=${msg.event}") }
                is JarvisBleMessage.Pong      -> update { it.copy(lastEventText = "PONG uptime=${msg.uptimeMs}ms") }
                is JarvisBleMessage.Error     -> update { it.copy(lastEventText = "ERROR ${msg.code} ${msg.message.orEmpty()}") }
                else -> Unit
            }
        }.launchIn(viewModelScope)
    }

    fun connect()     { viewModelScope.launch { ble.connect() } }
    fun disconnect()  { viewModelScope.launch { ble.disconnect() } }
    fun ping()        { viewModelScope.launch { ble.send(JarvisBleMessage.Ping) } }
    fun reqBattery()  { viewModelScope.launch { ble.send(JarvisBleMessage.RequestBattery) } }
    fun reqVersion()  { viewModelScope.launch { ble.send(JarvisBleMessage.RequestVersion) } }

    fun simulatePress() {
        (ble as? MockBleClient)?.simulatePress(buttonId = 0, event = ButtonEvent.Down)
    }

    private inline fun update(t: (DeviceScreenState) -> DeviceScreenState) { _state.value = t(_state.value) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceStatusScreen(
    onBack: () -> Unit,
    vm: DeviceStatusViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Glasses") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            JarvisCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        JarvisStatusDot(
                            color = when (s.connection) {
                                is BleConnectionState.Connected -> JarvisSuccess
                                is BleConnectionState.Scanning, BleConnectionState.Connecting -> JarvisWarning
                                else -> JarvisTextFaint
                            },
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            when (val c = s.connection) {
                                is BleConnectionState.Connected  -> c.deviceName
                                is BleConnectionState.Connecting -> "Connecting…"
                                is BleConnectionState.Scanning   -> "Scanning…"
                                is BleConnectionState.Disconnected -> "Disconnected"
                                is BleConnectionState.Error      -> "Error"
                                BleConnectionState.Idle          -> "Idle"
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Column {
                            Text("Battery", style = MaterialTheme.typography.labelMedium, color = JarvisTextMuted)
                            Text(s.battery?.let { "$it%${if (s.charging) " ⚡" else ""}" } ?: "—", style = JarvisMono)
                        }
                        Column {
                            Text("Firmware", style = MaterialTheme.typography.labelMedium, color = JarvisTextMuted)
                            Text(s.firmware ?: "—", style = JarvisMono)
                        }
                    }
                    Text("Last event: ${s.lastEventText}", style = JarvisMono, color = JarvisTextMuted)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = vm::connect)    { Text("Connect") }
                Button(onClick = vm::disconnect) { Text("Disconnect") }
                Button(onClick = vm::ping)       { Text("Ping") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = vm::reqBattery) { Text("Battery?") }
                Button(onClick = vm::reqVersion) { Text("Version?") }
            }

            if (vm.isMock) {
                Spacer(Modifier.height(8.dp))
                Text("Mock mode", style = MaterialTheme.typography.labelMedium, color = JarvisTextMuted)
                Text(
                    "A fake peripheral is simulating the glasses. Use the button below to fire a button-press event as if you'd tapped the glasses.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisTextMuted,
                )
                Button(onClick = vm::simulatePress) { Text("Simulate glasses button press") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            JarvisCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Privacy", style = MaterialTheme.typography.titleMedium)
                    Text("Local-first. No cloud upload. Attachments are encrypted at rest.",
                         style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted)
                }
            }
            JarvisCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Permissions", style = MaterialTheme.typography.titleMedium)
                    Text("Phase 2: request mic, camera, and location at first use. Deep-link to system settings on permanent denial.",
                         style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted)
                }
            }
            JarvisCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Build", style = MaterialTheme.typography.titleMedium)
                    Text("JARVIS Frame 0.1.0 — Phase 1 skeleton", style = JarvisMono, color = JarvisTextMuted)
                }
            }
        }
    }
}

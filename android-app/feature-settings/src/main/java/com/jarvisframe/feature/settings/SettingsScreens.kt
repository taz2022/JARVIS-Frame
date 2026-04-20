package com.jarvisframe.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
import com.jarvisframe.core.brain.BrainError
import com.jarvisframe.core.brain.JarvisBrain
import com.jarvisframe.core.brain.JarvisBrainConfig
import com.jarvisframe.core.brain.SessionPolicy
import com.jarvisframe.core.brain.model.ProfileMemory
import com.jarvisframe.core.brain.model.WorkflowMode
import com.jarvisframe.core.ui.components.JarvisCard
import com.jarvisframe.core.ui.components.JarvisStatusDot
import com.jarvisframe.core.ui.theme.JarvisError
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
import kotlinx.coroutines.flow.combine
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

// ── Brain Settings ViewModel ──────────────────────────────────────

data class BrainSettingsState(
    val baseUrl: String = "",
    val apiKey: String = "",
    val sessionId: String? = null,
    val workflowMode: WorkflowMode = WorkflowMode.Auto,
    val testResult: String? = null,
    val isTesting: Boolean = false,
)

@HiltViewModel
class BrainSettingsViewModel @Inject constructor(
    private val config: JarvisBrainConfig,
    private val brain: JarvisBrain,
    private val sessionPolicy: SessionPolicy,
) : ViewModel() {

    private val _state = MutableStateFlow(BrainSettingsState())
    val state: StateFlow<BrainSettingsState> = _state.asStateFlow()

    init {
        combine(
            config.baseUrl,
            config.apiKey,
            config.currentSessionId,
            config.currentWorkflowMode,
        ) { url, key, sid, mode ->
            _state.value = _state.value.copy(
                baseUrl = url,
                apiKey = key,
                sessionId = sid,
                workflowMode = mode,
            )
        }.launchIn(viewModelScope)
    }

    fun setBaseUrl(url: String) { viewModelScope.launch { config.setBaseUrl(url) } }
    fun setApiKey(key: String) { viewModelScope.launch { config.setApiKey(key) } }

    fun setWorkflowMode(mode: WorkflowMode) {
        viewModelScope.launch { config.setCurrentWorkflowMode(mode) }
    }

    fun testConnection() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isTesting = true, testResult = null)
            try {
                val sid = sessionPolicy.getOrCreateSessionId()
                val resp = brain.chat("Confirm connection", sid)
                _state.value = _state.value.copy(
                    isTesting = false,
                    testResult = "Connected — session ${resp.sessionId.take(8)}...",
                    sessionId = resp.sessionId,
                )
                config.setCurrentSessionId(resp.sessionId)
                sessionPolicy.touchActivity()
            } catch (e: BrainError) {
                _state.value = _state.value.copy(isTesting = false, testResult = "Failed: ${e.message}")
            } catch (e: Exception) {
                _state.value = _state.value.copy(isTesting = false, testResult = "Failed: ${e.message}")
            }
        }
    }

    fun newSession() {
        viewModelScope.launch {
            val id = sessionPolicy.forceNewSession()
            _state.value = _state.value.copy(sessionId = id)
        }
    }
}

// ── Profile Memories ViewModel ────────────────────────────────────

data class ProfileState(
    val memories: List<ProfileMemory> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val brain: JarvisBrain,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileState())
    val state: StateFlow<ProfileState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val memories = brain.listProfileMemories()
                _state.value = ProfileState(memories = memories)
            } catch (e: Exception) {
                _state.value = _state.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            try {
                brain.deleteProfileMemory(id)
                _state.value = _state.value.copy(
                    memories = _state.value.memories.filter { it.id != id }
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "Delete failed: ${e.message}")
            }
        }
    }
}

// ── Settings Screen (expanded with Brain config) ──────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenProfile: (() -> Unit)? = null,
    brainVm: BrainSettingsViewModel = hiltViewModel(),
) {
    val bs by brainVm.state.collectAsStateWithLifecycle()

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
        LazyColumn(
            Modifier.fillMaxSize().padding(inner).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Brain connection
            item {
                JarvisCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Brain Connection", style = MaterialTheme.typography.titleMedium)

                        OutlinedTextField(
                            value = bs.baseUrl,
                            onValueChange = brainVm::setBaseUrl,
                            label = { Text("Base URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        var keyVisible by rememberSaveable { mutableStateOf(false) }
                        OutlinedTextField(
                            value = bs.apiKey,
                            onValueChange = brainVm::setApiKey,
                            label = { Text("API Key") },
                            singleLine = true,
                            visualTransformation = if (keyVisible) VisualTransformation.None
                                else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { keyVisible = !keyVisible }) {
                                    Icon(
                                        if (keyVisible) Icons.Default.VisibilityOff
                                        else Icons.Default.Visibility,
                                        contentDescription = "Toggle visibility",
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = brainVm::testConnection,
                                enabled = !bs.isTesting,
                            ) {
                                if (bs.isTesting) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text("Test connection")
                            }
                        }

                        bs.testResult?.let { result ->
                            Text(
                                result,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (result.startsWith("Connected")) JarvisSuccess else JarvisError,
                            )
                        }
                    }
                }
            }

            // Session
            item {
                JarvisCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Session", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "ID: ${bs.sessionId?.take(12) ?: "none"}...",
                            style = JarvisMono,
                            color = JarvisTextMuted,
                        )
                        Button(onClick = brainVm::newSession) { Text("Start new session") }
                    }
                }
            }

            // Workflow mode
            item {
                JarvisCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Workflow Mode", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WorkflowMode.entries.forEach { mode ->
                                OutlinedButton(
                                    onClick = { brainVm.setWorkflowMode(mode) },
                                    colors = if (mode == bs.workflowMode) ButtonDefaults.outlinedButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    ) else ButtonDefaults.outlinedButtonColors(),
                                ) {
                                    Text(mode.name.lowercase())
                                }
                            }
                        }
                    }
                }
            }

            // Profile memories link
            if (onOpenProfile != null) {
                item {
                    JarvisCard(onClick = onOpenProfile) {
                        Text("Profile Memories", style = MaterialTheme.typography.titleMedium)
                        Text("View and manage what Jarvis remembers about you",
                            style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted)
                    }
                }
            }

            // Privacy
            item {
                JarvisCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Privacy", style = MaterialTheme.typography.titleMedium)
                        Text("Local-first. No cloud upload. Attachments are encrypted at rest.",
                             style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted)
                    }
                }
            }

            // Build
            item {
                JarvisCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Build", style = MaterialTheme.typography.titleMedium)
                        Text("JARVIS Frame 0.2.0 — Brain integration", style = JarvisMono, color = JarvisTextMuted)
                    }
                }
            }
        }
    }
}

// ── Profile Memories Screen ───────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileMemoriesScreen(
    onBack: () -> Unit,
    vm: ProfileViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile Memories") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { inner ->
        when {
            s.isLoading -> {
                Column(
                    Modifier.fillMaxSize().padding(inner),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                }
            }
            s.error != null -> {
                Column(
                    Modifier.fillMaxSize().padding(inner).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Error: ${s.error}", color = JarvisError)
                    Button(onClick = vm::load) { Text("Retry") }
                }
            }
            else -> {
                val grouped = s.memories.groupBy { it.category }
                LazyColumn(
                    Modifier.fillMaxSize().padding(inner).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    grouped.forEach { (category, memories) ->
                        item {
                            Text(
                                category.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        items(memories, key = { it.id }) { memory ->
                            JarvisCard {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(memory.key, style = MaterialTheme.typography.bodyMedium)
                                        Text(memory.value, style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted)
                                    }
                                    IconButton(onClick = { vm.delete(memory.id) }) {
                                        Icon(Icons.Default.Delete, "Delete", tint = JarvisError)
                                    }
                                }
                            }
                        }
                    }
                    if (s.memories.isEmpty()) {
                        item {
                            Text("No profile memories yet.", color = JarvisTextMuted)
                        }
                    }
                }
            }
        }
    }
}

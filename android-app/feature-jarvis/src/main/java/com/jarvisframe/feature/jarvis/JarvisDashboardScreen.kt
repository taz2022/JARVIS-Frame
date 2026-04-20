package com.jarvisframe.feature.jarvis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarvisframe.core.ble.BleConnectionState
import com.jarvisframe.core.data.model.MemoryEvent
import com.jarvisframe.core.ui.components.JarvisCard
import com.jarvisframe.core.ui.components.JarvisStatusDot
import com.jarvisframe.core.ui.components.RecordingIndicator
import com.jarvisframe.core.ui.theme.JarvisCyan
import com.jarvisframe.core.ui.theme.JarvisMono
import com.jarvisframe.core.ui.theme.JarvisSuccess
import com.jarvisframe.core.ui.theme.JarvisTextFaint
import com.jarvisframe.core.ui.theme.JarvisTextMuted
import com.jarvisframe.core.ui.theme.JarvisWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JarvisDashboardScreen(
    onOpenTimeline: () -> Unit,
    onOpenAddMemory: () -> Unit,
    onOpenDevice: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    vm: JarvisDashboardViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("JARVIS", fontWeight = FontWeight.Medium) },
                actions = {
                    IconButton(onClick = onOpenSearch)   { Icon(Icons.Default.Search,   null) }
                    IconButton(onClick = onOpenSettings) { Icon(Icons.Default.Settings, null) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (s.isRecording) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    RecordingIndicator()
                }
            }

            DeviceStatusCard(s, onOpenDevice = onOpenDevice)
            QuickActionsRow(
                onAdd      = onOpenAddMemory,
                onTimeline = onOpenTimeline,
                onPing     = vm::onPingClicked,
                onTestCard = vm::onSendTestCard,
            )
            RecentMemoriesList(s.recent)
        }
    }
}

@Composable
private fun DeviceStatusCard(s: DashboardState, onOpenDevice: () -> Unit) {
    JarvisCard(onClick = onOpenDevice) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                JarvisStatusDot(
                    color = when (s.connection) {
                        is BleConnectionState.Connected -> JarvisSuccess
                        is BleConnectionState.Connecting, BleConnectionState.Scanning -> JarvisWarning
                        else -> JarvisTextFaint
                    },
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = when (val c = s.connection) {
                        is BleConnectionState.Connected    -> c.deviceName
                        is BleConnectionState.Connecting   -> "Connecting…"
                        is BleConnectionState.Scanning     -> "Scanning…"
                        is BleConnectionState.Disconnected -> "Disconnected"
                        is BleConnectionState.Error        -> "Link error"
                        BleConnectionState.Idle            -> "Idle"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KeyValue("Battery",  s.battery?.let { "$it%${if (s.charging) " ⚡" else ""}" } ?: "—")
                KeyValue("Firmware", s.firmware ?: "—")
            }
        }
    }
}

@Composable
private fun KeyValue(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = JarvisTextMuted)
        Text(value, style = JarvisMono, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun QuickActionsRow(
    onAdd: () -> Unit,
    onTimeline: () -> Unit,
    onPing: () -> Unit,
    onTestCard: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(onClick = onAdd) {
            Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp)); Text("Capture")
        }
        FilledTonalButton(onClick = onTimeline) {
            Icon(Icons.Default.Memory, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp)); Text("Timeline")
        }
        FilledTonalButton(onClick = onPing)     { Text("Ping") }
        FilledTonalButton(onClick = onTestCard) { Text("HUD")  }
    }
}

@Composable
private fun RecentMemoriesList(events: List<MemoryEvent>) {
    Text(
        "Recent",
        style = MaterialTheme.typography.titleMedium,
        color = JarvisCyan,
        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
    )
    if (events.isEmpty()) {
        Text("Nothing captured yet.", color = JarvisTextMuted)
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(events, key = { it.id }) { MemoryRow(it) }
        }
    }
}

@Composable
private fun MemoryRow(m: MemoryEvent) {
    val timeFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    JarvisCard {
        Column {
            Text(
                text = m.summary ?: m.transcript ?: "Untitled memory",
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = buildString {
                    append(timeFmt.format(Date(m.timestampUtc)))
                    m.locationLabel?.let { append(" · "); append(it) }
                    if (m.labels.isNotEmpty()) { append(" · "); append(m.labels.joinToString(", ")) }
                },
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextMuted,
            )
        }
    }
}

package com.jarvisframe.feature.memory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.jarvisframe.core.data.model.MemoryEvent
import com.jarvisframe.core.data.model.SourceDevice
import com.jarvisframe.core.data.repository.MemoryRepository
import com.jarvisframe.core.ui.components.JarvisCard
import com.jarvisframe.core.ui.theme.JarvisTextMuted
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

// --------------------------------------------------------------- ViewModels

@HiltViewModel
class AddMemoryViewModel @Inject constructor(
    private val memory: MemoryRepository,
) : ViewModel() {

    fun save(text: String, onDone: () -> Unit) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) { onDone(); return }
        viewModelScope.launch {
            memory.create(
                MemoryEvent(
                    id = UUID.randomUUID().toString(),
                    timestampUtc = System.currentTimeMillis(),
                    transcript = trimmed,
                    source = SourceDevice.Manual,
                ),
            )
            onDone()
        }
    }
}

@HiltViewModel
class MemoryDetailViewModel @Inject constructor(
    private val memory: MemoryRepository,
) : ViewModel() {

    private val _id = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val event: StateFlow<MemoryEvent?> = _id
        .flatMapLatest { id -> if (id == null) flowOf(null) else memory.observeById(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun load(id: String) { _id.value = id }

    fun delete(onDone: () -> Unit) {
        val id = _id.value ?: return
        viewModelScope.launch {
            memory.softDelete(id); onDone()
        }
    }
}

// --------------------------------------------------------------- Screens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMemoryScreen(
    onClose: () -> Unit,
    vm: AddMemoryViewModel = hiltViewModel(),
) {
    var text by remember { mutableStateOf("") }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Capture") },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Default.Close, null) } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { inner ->
        Column(
            modifier = Modifier.fillMaxSize().padding(inner).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Voice capture arrives in Phase 2 — for now, type what you'd say.",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextMuted,
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Remember that…") },
                modifier = Modifier.fillMaxWidth().height(180.dp),
            )
            Button(
                onClick = { vm.save(text, onClose) },
                enabled = text.isNotBlank(),
            ) { Text("Save memory") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryDetailScreen(
    memoryId: String,
    onBack: () -> Unit,
    vm: MemoryDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(memoryId) { vm.load(memoryId) }
    val event by vm.event.collectAsStateWithLifecycle()
    val timeFmt = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Memory") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { inner ->
        val m = event
        Column(
            modifier = Modifier.fillMaxSize().padding(inner).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (m == null) {
                Text("Loading…", color = JarvisTextMuted)
            } else {
                JarvisCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(timeFmt.format(Date(m.timestampUtc)), color = JarvisTextMuted,
                             style = MaterialTheme.typography.bodySmall)
                        m.summary?.let {
                            Text(it, style = MaterialTheme.typography.titleMedium)
                        }
                        m.transcript?.let {
                            Text(it, style = MaterialTheme.typography.bodyLarge)
                        }
                        if (m.labels.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Labels: ${m.labels.joinToString(", ")}",
                                 style = MaterialTheme.typography.bodySmall,
                                 color = JarvisTextMuted)
                        }
                        m.locationLabel?.let {
                            Text("At $it", style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted)
                        }
                    }
                }
                Button(onClick = { vm.delete(onBack) }) { Text("Delete") }
            }
        }
    }
}

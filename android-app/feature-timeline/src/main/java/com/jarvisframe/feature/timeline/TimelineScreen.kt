package com.jarvisframe.feature.timeline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarvisframe.core.data.model.MemoryEvent
import com.jarvisframe.core.ui.components.JarvisCard
import com.jarvisframe.core.ui.theme.JarvisTextMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    onMemoryClick: (String) -> Unit,
    onBack: () -> Unit,
    vm: TimelineViewModel = hiltViewModel(),
) {
    val events by vm.events.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Timeline") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { inner ->
        if (events.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(inner).padding(24.dp)) {
                Text("Nothing yet. Tap Capture on the dashboard or press the glasses button.",
                     color = JarvisTextMuted)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(inner).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { Spacer(Modifier.height(4.dp)) }
                items(events, key = { it.id }) { event ->
                    MemoryRow(event, onClick = { onMemoryClick(event.id) })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onMemoryClick: (String) -> Unit,
    onBack: () -> Unit,
    vm: SearchViewModel = hiltViewModel(),
) {
    val q by vm.query.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Search") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = q,
                onValueChange = vm::onQueryChanged,
                placeholder = { Text("What were you saying about…") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
            if (q.isBlank()) {
                Text("Start typing to search your transcripts, summaries, and labels.",
                     color = JarvisTextMuted)
            } else if (results.isEmpty()) {
                Text("No matches.", color = JarvisTextMuted)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(results, key = { it.id }) { m ->
                        MemoryRow(m, onClick = { onMemoryClick(m.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryRow(m: MemoryEvent, onClick: () -> Unit) {
    val timeFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    JarvisCard(onClick = onClick) {
        Column {
            Text(
                text = m.summary ?: m.transcript ?: "Untitled memory",
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 3,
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

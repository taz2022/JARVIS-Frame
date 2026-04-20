package com.jarvisframe.feature.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jarvisframe.core.ui.components.JarvisCard
import com.jarvisframe.core.ui.theme.JarvisTextMuted

/**
 * Session view — shown when the user opens a session from a memory or the
 * dashboard's "active session" slot.
 *
 * PHASE 1 STATUS: placeholder. Wiring is in place (route receives sessionId);
 * Phase 2 will show the grouped memories under the session plus start/end
 * controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionScreen(sessionId: String, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Session") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).padding(16.dp),
               verticalArrangement = Arrangement.spacedBy(12.dp)) {
            JarvisCard {
                Column {
                    Text("Session $sessionId", style = MaterialTheme.typography.titleMedium)
                    Text("Session grouping lands in Phase 2.",
                         style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted)
                }
            }
        }
    }
}

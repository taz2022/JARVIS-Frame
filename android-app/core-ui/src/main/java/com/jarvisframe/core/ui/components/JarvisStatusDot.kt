package com.jarvisframe.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Tiny colored circle. Use for connection, recording, battery-ok badges, etc.
 * Stays 8.dp on purpose — it's a signal, not a decoration.
 */
@Composable
fun JarvisStatusDot(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier.size(8.dp).background(color, CircleShape),
    )
}

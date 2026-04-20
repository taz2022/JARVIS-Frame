package com.jarvisframe.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jarvisframe.core.ui.theme.JarvisDivider
import com.jarvisframe.core.ui.theme.JarvisSurface

/**
 * The Jarvis card. One radius, one elevation (zero — we use a hairline border
 * instead), consistent padding. Reach for this before building a bespoke
 * Surface/Column stack on every screen.
 */
@Composable
fun JarvisCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val base = Modifier
        .then(modifier)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Card(
        modifier = base,
        shape    = RoundedCornerShape(14.dp),
        colors   = CardDefaults.cardColors(
            containerColor = JarvisSurface,
            contentColor   = MaterialTheme.colorScheme.onSurface,
        ),
        border   = BorderStroke(1.dp, JarvisDivider),
    ) {
        androidx.compose.foundation.layout.Box(Modifier.padding(16.dp)) { content() }
    }
}

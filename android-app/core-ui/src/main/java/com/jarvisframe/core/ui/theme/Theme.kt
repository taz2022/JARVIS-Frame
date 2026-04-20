package com.jarvisframe.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

/**
 * Jarvis is dark-only by design. A light variant would need its own palette work
 * and would dilute the product identity; we're not going to slap a naive inversion
 * on it and ship.
 */
private val JarvisColors = darkColorScheme(
    primary            = JarvisCyan,
    onPrimary          = JarvisBlack,
    primaryContainer   = JarvisCyanDim,
    onPrimaryContainer = JarvisText,

    secondary          = JarvisCyanDim,
    onSecondary        = JarvisText,

    background         = JarvisBlack,
    onBackground       = JarvisText,
    surface            = JarvisSurface,
    onSurface          = JarvisText,
    surfaceVariant     = JarvisSurfaceHigh,
    onSurfaceVariant   = JarvisTextMuted,

    error              = JarvisError,
    onError            = JarvisText,

    outline            = JarvisDivider,
    outlineVariant     = JarvisDivider,
)

@Composable
fun JarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JarvisColors,
        typography  = JarvisTypography,
        content     = content,
    )
}

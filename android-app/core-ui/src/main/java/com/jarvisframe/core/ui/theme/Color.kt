package com.jarvisframe.core.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palette rules:
 *  - Background is near-black, not pure #000000 — pure black on OLED crushes fine
 *    type antialiasing and looks "off" next to any non-black UI chrome.
 *  - Surfaces step up in 4–6% lightness increments so depth is legible without
 *    bevels or shadows.
 *  - A single accent color (cyan). If we ever need a second accent, we should
 *    ask whether the UI is actually getting busy rather than reach for one.
 */

// Backgrounds
val JarvisBlack       = Color(0xFF0B0C0E)
val JarvisSurface     = Color(0xFF131518)
val JarvisSurfaceHigh = Color(0xFF1B1E22)
val JarvisDivider     = Color(0xFF24282D)

// Type
val JarvisText        = Color(0xFFE6E9EC)
val JarvisTextMuted   = Color(0xFF9AA1A8)
val JarvisTextFaint   = Color(0xFF5C646B)

// Accent
val JarvisCyan        = Color(0xFF5EE3FF)
val JarvisCyanDim     = Color(0xFF2E8CA8)

// Semantic
val JarvisRecording   = Color(0xFFFF4E64)
val JarvisSuccess     = Color(0xFF55D18A)
val JarvisWarning     = Color(0xFFF0B657)
val JarvisError       = Color(0xFFE8546B)

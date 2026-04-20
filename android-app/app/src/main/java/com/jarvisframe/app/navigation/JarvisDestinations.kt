package com.jarvisframe.app.navigation

/**
 * Single source of truth for route strings. Keep args inline in the route.
 *
 * Add new destinations here and they'll be unreachable until also registered in
 * [JarvisNavHost] — which is deliberate. Navigation should never be a grab-bag of
 * stringly-typed magic.
 */
object JarvisRoutes {
    const val Dashboard      = "dashboard"
    const val Timeline       = "timeline"
    const val AddMemory      = "memory/add"
    const val MemoryDetail   = "memory/{memoryId}"
    const val Search         = "search"
    const val DeviceStatus   = "device"
    const val Session        = "session/{sessionId}"
    const val Settings       = "settings"
    const val ProfileMemories = "settings/profile"

    fun memoryDetail(memoryId: String) = "memory/$memoryId"
    fun session(sessionId: String)     = "session/$sessionId"
}

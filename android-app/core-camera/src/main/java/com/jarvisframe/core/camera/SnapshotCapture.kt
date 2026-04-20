package com.jarvisframe.core.camera

/**
 * Contract for capturing a still image to attach to a MemoryEvent.
 *
 * PHASE 1 STATUS: interface only. Phase 2 will land a CameraX-backed implementation
 * (lifecycle-aware ProcessCameraProvider, ImageCapture use case, encrypted write
 * into the app-private attachments dir).
 *
 * Kept in its own module so the camera permission surface (and the transitive
 * CameraX dependency) doesn't leak into every feature that only wants to render
 * a thumbnail.
 */
interface SnapshotCapture {
    /**
     * Capture one frame. Returns the encrypted file path relative to the app's
     * attachments dir, or null if capture failed (camera unavailable, permission
     * denied, I/O error). Implementations MUST show the app's visible capture
     * indicator while running — never capture silently.
     */
    suspend fun captureStill(): String?
}

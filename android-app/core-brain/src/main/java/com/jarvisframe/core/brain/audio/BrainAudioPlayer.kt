package com.jarvisframe.core.brain.audio

import android.content.Context
import android.media.MediaPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Plays audio bytes returned by the /voice/speak endpoint.
 * Writes to a temp file because MediaPlayer needs a file descriptor or URL.
 */
@Singleton
class BrainAudioPlayer @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private var currentPlayer: MediaPlayer? = null

    suspend fun play(audioBytes: ByteArray) {
        stop()
        withContext(Dispatchers.IO) {
            val file = File(context.cacheDir, "jarvis_tts.mp3")
            file.writeBytes(audioBytes)

            suspendCancellableCoroutine { cont ->
                val player = MediaPlayer().apply {
                    setDataSource(file.absolutePath)
                    setOnCompletionListener {
                        it.release()
                        currentPlayer = null
                        file.delete()
                        if (cont.isActive) cont.resume(Unit)
                    }
                    setOnErrorListener { mp, _, _ ->
                        mp.release()
                        currentPlayer = null
                        file.delete()
                        if (cont.isActive) cont.resume(Unit)
                        true
                    }
                    prepare()
                    start()
                }
                currentPlayer = player
                cont.invokeOnCancellation {
                    player.release()
                    currentPlayer = null
                    file.delete()
                }
            }
        }
    }

    fun stop() {
        currentPlayer?.let {
            it.release()
            currentPlayer = null
        }
    }
}

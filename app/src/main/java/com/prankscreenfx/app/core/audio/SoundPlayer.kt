package com.prankscreenfx.app.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import java.io.File

/**
 * Plays session-only downloaded sound bytes and deletes temporary descriptors immediately on stop/release.
 */
class SoundPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var tempFile: File? = null

    fun playBytes(bytes: ByteArray, loop: Boolean = false) {
        stop()
        runCatching {
            val file = File.createTempFile("fx_session_", ".audio", context.cacheDir)
            file.writeBytes(bytes)
            tempFile = file

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(file.absolutePath)
                isLooping = loop
                setOnCompletionListener {
                    if (!loop) stop()
                }
                prepare()
                start()
            }
        }
    }

    fun stop() {
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.reset()
                it.release()
            }
        }
        mediaPlayer = null
        tempFile?.delete()
        tempFile = null
    }
}

package com.example.musiccamera.ui.pages

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log

class MusicPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun play(uri: Uri) {
        try {
            stop()

            // Store original volume
            val originalVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

            // Set volume to maximum for better recording quality
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVolume, 0)

            mediaPlayer = MediaPlayer().apply {
                // Set audio attributes for music playback
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )

                setDataSource(context, uri)
                isLooping = false

                // Set volume to maximum (1.0f for both left and right channels)
                setVolume(1.0f, 1.0f)

                setOnPreparedListener { mp ->
                    Log.d("MusicPlayer", "Music prepared, starting playback")
                    mp.start()
                }

                setOnErrorListener { _, what, extra ->
                    Log.e("MusicPlayer", "MediaPlayer error what=$what extra=$extra")
                    true
                }

                setOnCompletionListener {
                    Log.d("MusicPlayer", "Music playback completed")
                }

                // Prepare asynchronously
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e("MusicPlayer", "play error", e)
        }
    }

    fun stop() {
        try {
            mediaPlayer?.stop()
        } catch (e: Exception) {
            Log.e("MusicPlayer", "Error stopping player", e)
        }
        try {
            mediaPlayer?.release()
        } catch (e: Exception) {
            Log.e("MusicPlayer", "Error releasing player", e)
        }
        mediaPlayer = null
    }

    fun release() {
        stop()
    }

    fun isPlaying(): Boolean {
        return try {
            mediaPlayer?.isPlaying ?: false
        } catch (e: Exception) {
            false
        }
    }

    fun pause() {
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        } catch (e: Exception) {
            Log.e("MusicPlayer", "Error pausing player", e)
        }
    }

    fun resume() {
        try {
            mediaPlayer?.start()
        } catch (e: Exception) {
            Log.e("MusicPlayer", "Error resuming player", e)
        }
    }
}
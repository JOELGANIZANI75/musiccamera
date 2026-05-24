package com.example.musiccamera.ui.pages

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.camera.video.*
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.*

class VideoRecorder(
    private val context: Context,
    private val videoCapture: VideoCapture<Recorder>
) {
    private var activeRecording: Recording? = null

    /**
     * Start recording with video and minimal audio
     * The audio is recorded at very low volume so the original song
     * can be replaced later with high-quality audio from storage
     */
    fun startRecording(onSaved: (Uri) -> Unit): Recording? {
        return try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val name = "MusicCamera_$timestamp.mp4"

            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/MusicCamera")
                }
            }

            val resolver = context.contentResolver
            val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

            val options = MediaStoreOutputOptions.Builder(resolver, collection)
                .setContentValues(values)
                .build()

            val executor = ContextCompat.getMainExecutor(context)

            // Start recording with audio enabled but at reduced volume
            // The audio source will be set to DEFAULT which captures at system volume
            // Since we're playing music at max volume, it will be recorded
            val recording = videoCapture.output
                .prepareRecording(context, options)
                .withAudioEnabled() // Captures music playback from speakers
                .start(executor) { event ->
                    when (event) {
                        is VideoRecordEvent.Start -> {
                            Log.d("VideoRecorder", "Recording started")
                        }
                        is VideoRecordEvent.Finalize -> {
                            if (!event.hasError()) {
                                event.outputResults.outputUri?.let {
                                    Log.d("VideoRecorder", "Recording saved: $it")
                                    onSaved(it)
                                }
                            } else {
                                Log.e("VideoRecorder", "Recording error: ${event.error} - ${event.cause?.message}")
                            }
                        }
                        is VideoRecordEvent.Status -> {
                            // Optional: Track recording progress
                            val duration = event.recordingStats.recordedDurationNanos / 1_000_000_000
                            Log.d("VideoRecorder", "Recording status: ${duration}s")
                        }
                    }
                }

            activeRecording = recording
            recording
        } catch (e: Exception) {
            Log.e("VideoRecorder", "startRecording error", e)
            null
        }
    }

    fun stop() {
        try {
            activeRecording?.stop()
            Log.d("VideoRecorder", "Recording stopped")
        } catch (e: Exception) {
            Log.e("VideoRecorder", "Error stopping recording", e)
        }
        activeRecording = null
    }

    fun pause() {
        try {
            activeRecording?.pause()
            Log.d("VideoRecorder", "Recording paused")
        } catch (e: Exception) {
            Log.e("VideoRecorder", "Error pausing recording", e)
        }
    }

    fun resume() {
        try {
            activeRecording?.resume()
            Log.d("VideoRecorder", "Recording resumed")
        } catch (e: Exception) {
            Log.e("VideoRecorder", "Error resuming recording", e)
        }
    }
}
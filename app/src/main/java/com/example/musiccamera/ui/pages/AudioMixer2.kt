// AudioMixer2.kt
package com.example.musiccamera.ui.pages

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

class AudioMixer2 {
    companion object {
        private const val TAG = "AudioMixer2"

        suspend fun mixAudioWithVideo(
            context: Context,
            videoUri: Uri,
            songUri: Uri?,
            outputUri: Uri,
            settings: AudioMixSettings,
            onProgress: (Int) -> Unit = {}
        ): Boolean = withContext(Dispatchers.IO) {
            var videoExtractor: MediaExtractor? = null
            var songExtractor: MediaExtractor? = null
            var muxer: MediaMuxer? = null

            try {
                onProgress(10)

                videoExtractor = MediaExtractor()
                context.contentResolver.openFileDescriptor(videoUri, "r")?.use { pfd ->
                    videoExtractor.setDataSource(pfd.fileDescriptor)
                }

                // Find video and audio tracks in video
                var videoTrackIndex = -1
                var originalAudioTrackIndex = -1

                for (i in 0 until videoExtractor.trackCount) {
                    val format = videoExtractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                    when {
                        mime.startsWith("video/") && videoTrackIndex == -1 -> {
                            videoTrackIndex = i
                        }
                        mime.startsWith("audio/") && originalAudioTrackIndex == -1 -> {
                            originalAudioTrackIndex = i
                        }
                    }
                }

                onProgress(30)

                // Setup song extractor if needed
                if (settings.useOriginalSong && songUri != null) {
                    songExtractor = MediaExtractor()
                    context.contentResolver.openFileDescriptor(songUri, "r")?.use { pfd ->
                        songExtractor.setDataSource(pfd.fileDescriptor)
                    }

                    // Find audio track in song
                    var songTrackIndex = -1
                    for (i in 0 until songExtractor.trackCount) {
                        val format = songExtractor.getTrackFormat(i)
                        val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                        if (mime.startsWith("audio/")) {
                            songTrackIndex = i
                            break
                        }
                    }

                    if (songTrackIndex == -1) {
                        onComplete(false, "No audio track found in song")
                        return@withContext false
                    }

                    songExtractor.selectTrack(songTrackIndex)
                }

                onProgress(50)

                // Create muxer
                muxer = MediaMuxer(outputUri.toString(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

                // Add video track
                val videoFormat = videoExtractor.getTrackFormat(videoTrackIndex)
                val muxerVideoTrack = muxer.addTrack(videoFormat)

                // Add audio track (we'll create a new audio track)
                val audioFormat = MediaFormat.createAudioFormat(
                    MediaFormat.MIMETYPE_AUDIO_AAC,
                    44100, // Sample rate
                    2 // Channel count
                )
                audioFormat.setInteger(MediaFormat.KEY_BIT_RATE, 128000)
                val muxerAudioTrack = muxer.addTrack(audioFormat)

                muxer.start()
                onProgress(60)

                // Copy video frames (unchanged)
                videoExtractor.selectTrack(videoTrackIndex)
                val buffer = ByteBuffer.allocate(1024 * 1024)
                val bufferInfo = MediaCodec.BufferInfo()

                while (true) {
                    val sampleSize = videoExtractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break

                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = videoExtractor.sampleTime
                    bufferInfo.flags = videoExtractor.sampleFlags

                    muxer.writeSampleData(muxerVideoTrack, buffer, bufferInfo)
                    videoExtractor.advance()
                }

                onProgress(80)

                // TODO: Mix audio tracks with volume control
                // This would require decoding both audio streams, mixing samples
                // with volume scaling, and re-encoding

                muxer.stop()
                onProgress(100)
                return@withContext true

            } catch (e: Exception) {
                Log.e(TAG, "Error mixing audio", e)
                return@withContext false
            } finally {
                videoExtractor?.release()
                songExtractor?.release()
                muxer?.release()
            }
        }

        private fun onComplete(success: Boolean, message: String?) {
            Log.d(TAG, "Audio mixing complete: $success - $message")
        }
    }
}
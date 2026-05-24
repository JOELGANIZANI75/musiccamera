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

class AudioMixer {
    companion object {
        private const val TAG = "AudioMixer"
        private const val SAMPLE_RATE = 48000
        private const val CHANNEL_COUNT = 2
        private const val BIT_RATE = 320000 // High quality audio

        /**
         * Replace recorded audio with original high-quality song
         * Trims the original song to match the exact video duration
         *
         * @param context Application context
         * @param videoUri URI of the recorded video
         * @param originalSongUri URI of the original song file used during recording
         * @param outputUri URI where the final video should be saved
         * @param onProgress Callback with progress percentage (0-100)
         * @param onComplete Callback with success status and optional error message
         */
        suspend fun replaceAudioWithOriginalSong(
            context: Context,
            videoUri: Uri,
            originalSongUri: Uri,
            outputUri: Uri,
            onProgress: (Int) -> Unit = {},
            onComplete: (Boolean, String?) -> Unit
        ) = withContext(Dispatchers.IO) {
            try {
                Log.d(TAG, "Starting audio replacement with original song")

                // Step 1: Get video duration (5%)
                onProgress(5)
                val videoDuration = getVideoDuration(context, videoUri)
                if (videoDuration <= 0) {
                    onComplete(false, "Could not determine video duration")
                    return@withContext
                }
                Log.d(TAG, "Video duration: ${videoDuration}ms")

                // Step 2: Get original song duration (10%)
                onProgress(10)
                val songDuration = getAudioDuration(context, originalSongUri)
                if (songDuration <= 0) {
                    onComplete(false, "Could not determine song duration")
                    return@withContext
                }
                Log.d(TAG, "Original song duration: ${songDuration}ms")

                // Create temp files
                val cacheDir = context.cacheDir
                val tempTrimmedAudio = File(cacheDir, "temp_trimmed_song_${System.currentTimeMillis()}.aac")
                val tempOutput = File(cacheDir, "temp_output_${System.currentTimeMillis()}.mp4")

                // Step 3: Trim original song to match video duration (40%)
                onProgress(40)
                val trimDuration = minOf(videoDuration, songDuration)
                Log.d(TAG, "Trimming song from 0ms to ${trimDuration}ms")

                if (!trimAudioFile(context, originalSongUri, tempTrimmedAudio, 0, trimDuration)) {
                    onComplete(false, "Failed to trim original song")
                    tempTrimmedAudio.delete()
                    return@withContext
                }

                // Step 4: Combine trimmed audio with video (70%)
                onProgress(70)
                if (!combineAudioWithVideo(context, videoUri, tempTrimmedAudio, tempOutput, trimDuration)) {
                    onComplete(false, "Failed to combine audio with video")
                    tempTrimmedAudio.delete()
                    tempOutput.delete()
                    return@withContext
                }

                // Step 5: Copy to final output (90%)
                onProgress(90)
                context.contentResolver.openOutputStream(outputUri)?.use { output ->
                    tempOutput.inputStream().use { input ->
                        input.copyTo(output)
                    }
                }

                // Cleanup
                tempTrimmedAudio.delete()
                tempOutput.delete()

                onProgress(100)
                onComplete(true, null)
                Log.d(TAG, "Audio replacement completed successfully")

            } catch (e: Exception) {
                Log.e(TAG, "Error in audio replacement", e)
                onComplete(false, e.message)
            }
        }

        /**
         * Get the duration of a video file in milliseconds
         */
        private fun getVideoDuration(context: Context, videoUri: Uri): Long {
            var extractor: MediaExtractor? = null
            try {
                extractor = MediaExtractor()
                context.contentResolver.openFileDescriptor(videoUri, "r")?.use { pfd ->
                    extractor.setDataSource(pfd.fileDescriptor)
                }

                // Find video track and get duration
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith("video/")) {
                        return format.getLong(MediaFormat.KEY_DURATION) / 1000 // Convert to ms
                    }
                }
                return 0
            } catch (e: Exception) {
                Log.e(TAG, "Error getting video duration", e)
                return 0
            } finally {
                extractor?.release()
            }
        }

        /**
         * Get the duration of an audio file in milliseconds
         */
        private fun getAudioDuration(context: Context, audioUri: Uri): Long {
            var extractor: MediaExtractor? = null
            try {
                extractor = MediaExtractor()
                context.contentResolver.openFileDescriptor(audioUri, "r")?.use { pfd ->
                    extractor.setDataSource(pfd.fileDescriptor)
                }

                // Find audio track and get duration
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith("audio/")) {
                        return format.getLong(MediaFormat.KEY_DURATION) / 1000 // Convert to ms
                    }
                }
                return 0
            } catch (e: Exception) {
                Log.e(TAG, "Error getting audio duration", e)
                return 0
            } finally {
                extractor?.release()
            }
        }

        /**
         * Trim audio file to specified duration
         *
         * @param startMs Start time in milliseconds (usually 0)
         * @param endMs End time in milliseconds (trim point)
         */
        private fun trimAudioFile(
            context: Context,
            audioUri: Uri,
            outputFile: File,
            startMs: Long,
            endMs: Long
        ): Boolean {
            var extractor: MediaExtractor? = null
            var muxer: MediaMuxer? = null

            try {
                extractor = MediaExtractor()
                context.contentResolver.openFileDescriptor(audioUri, "r")?.use { pfd ->
                    extractor.setDataSource(pfd.fileDescriptor)
                }

                // Find audio track
                var audioTrackIndex = -1
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        break
                    }
                }

                if (audioTrackIndex < 0) {
                    Log.w(TAG, "No audio track found in song file")
                    return false
                }

                extractor.selectTrack(audioTrackIndex)
                val format = extractor.getTrackFormat(audioTrackIndex)

                // Seek to start time
                extractor.seekTo(startMs * 1000, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

                muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                val trackIndex = muxer.addTrack(format)
                muxer.start()

                val buffer = ByteBuffer.allocate(1024 * 1024)
                val bufferInfo = MediaCodec.BufferInfo()
                val endTimeUs = endMs * 1000 // Convert to microseconds

                while (true) {
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break

                    val sampleTime = extractor.sampleTime

                    // Stop if we've reached the end time
                    if (sampleTime > endTimeUs) {
                        Log.d(TAG, "Reached trim end point at ${sampleTime}us")
                        break
                    }

                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = sampleTime
                    // Use BUFFER_FLAG_KEY_FRAME instead of deprecated BUFFER_FLAG_SYNC_FRAME
                    bufferInfo.flags = MediaCodec.BUFFER_FLAG_KEY_FRAME

                    muxer.writeSampleData(trackIndex, buffer, bufferInfo)
                    extractor.advance()
                }

                muxer.stop()
                Log.d(TAG, "Audio trimmed successfully from ${startMs}ms to ${endMs}ms")
                return true

            } catch (e: Exception) {
                Log.e(TAG, "Error trimming audio", e)
                return false
            } finally {
                extractor?.release()
                muxer?.release()
            }
        }

        /**
         * Combine trimmed audio with video
         * This removes the recorded audio and replaces it with the trimmed original song
         */
        private fun combineAudioWithVideo(
            context: Context,
            videoUri: Uri,
            audioFile: File,
            outputFile: File,
            maxDurationMs: Long
        ): Boolean {
            var videoExtractor: MediaExtractor? = null
            var audioExtractor: MediaExtractor? = null
            var muxer: MediaMuxer? = null

            try {
                // Setup video extractor
                videoExtractor = MediaExtractor()
                context.contentResolver.openFileDescriptor(videoUri, "r")?.use { pfd ->
                    videoExtractor.setDataSource(pfd.fileDescriptor)
                }

                // Setup audio extractor
                audioExtractor = MediaExtractor()
                audioExtractor.setDataSource(audioFile.absolutePath)

                // Find video and audio tracks
                var videoTrackIndex = -1
                var audioTrackIndex = -1

                for (i in 0 until videoExtractor.trackCount) {
                    val format = videoExtractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith("video/")) {
                        videoTrackIndex = i
                        break
                    }
                }

                for (i in 0 until audioExtractor.trackCount) {
                    val format = audioExtractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        break
                    }
                }

                if (videoTrackIndex < 0 || audioTrackIndex < 0) {
                    Log.e(TAG, "Could not find video or audio track")
                    return false
                }

                videoExtractor.selectTrack(videoTrackIndex)
                audioExtractor.selectTrack(audioTrackIndex)

                val videoFormat = videoExtractor.getTrackFormat(videoTrackIndex)
                val audioFormat = audioExtractor.getTrackFormat(audioTrackIndex)

                // Create muxer
                muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                val videoTrack = muxer.addTrack(videoFormat)
                val audioTrack = muxer.addTrack(audioFormat)
                muxer.start()

                val buffer = ByteBuffer.allocate(1024 * 1024)
                val bufferInfo = MediaCodec.BufferInfo()
                val maxDurationUs = maxDurationMs * 1000 // Convert to microseconds

                // Copy video track (only up to maxDuration)
                Log.d(TAG, "Copying video track...")
                while (true) {
                    val sampleSize = videoExtractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break

                    val sampleTime = videoExtractor.sampleTime
                    if (sampleTime > maxDurationUs) {
                        Log.d(TAG, "Reached video end at ${sampleTime}us")
                        break
                    }

                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = sampleTime
                    // Use BUFFER_FLAG_KEY_FRAME instead of deprecated BUFFER_FLAG_SYNC_FRAME
                    bufferInfo.flags = MediaCodec.BUFFER_FLAG_KEY_FRAME

                    muxer.writeSampleData(videoTrack, buffer, bufferInfo)
                    videoExtractor.advance()
                }

                // Copy audio track (only up to maxDuration)
                Log.d(TAG, "Copying audio track...")
                while (true) {
                    val sampleSize = audioExtractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break

                    val sampleTime = audioExtractor.sampleTime
                    if (sampleTime > maxDurationUs) {
                        Log.d(TAG, "Reached audio end at ${sampleTime}us")
                        break
                    }

                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = sampleTime
                    // Use BUFFER_FLAG_KEY_FRAME instead of deprecated BUFFER_FLAG_SYNC_FRAME
                    bufferInfo.flags = MediaCodec.BUFFER_FLAG_KEY_FRAME

                    muxer.writeSampleData(audioTrack, buffer, bufferInfo)
                    audioExtractor.advance()
                }

                muxer.stop()
                Log.d(TAG, "Successfully combined video with original audio")
                return true

            } catch (e: Exception) {
                Log.e(TAG, "Error combining audio with video", e)
                return false
            } finally {
                videoExtractor?.release()
                audioExtractor?.release()
                muxer?.release()
            }
        }
    }
}
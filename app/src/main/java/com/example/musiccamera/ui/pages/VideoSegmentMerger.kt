// VideoSegmentMerger.kt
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
import java.nio.ByteBuffer

class VideoSegmentMerger {
    companion object {
        private const val TAG = "VideoSegmentMerger"

        suspend fun mergeSegments(
            context: Context,
            segments: List<Uri>,
            outputUri: Uri,
            onProgress: (Int) -> Unit = {}
        ): Boolean = withContext(Dispatchers.IO) {
            if (segments.isEmpty()) return@withContext false

            var muxer: MediaMuxer? = null
            var videoTrackIndex = -1
            var audioTrackIndex = -1
            var isFirstSegment = true

            // Track running duration for timestamp adjustment
            var runningDurationUs = 0L

            try {
                onProgress(10)

                var totalProgress = 10
                val progressPerSegment = if (segments.isNotEmpty()) 80 / segments.size else 0

                for ((index, segmentUri) in segments.withIndex()) {
                    var extractor: MediaExtractor? = null
                    try {
                        extractor = MediaExtractor()
                        context.contentResolver.openFileDescriptor(segmentUri, "r")?.use { pfd ->
                            extractor.setDataSource(pfd.fileDescriptor)
                        }

                        // Find video and audio tracks
                        var videoExtractorTrack = -1
                        var audioExtractorTrack = -1
                        var segmentDurationUs = 0L

                        for (i in 0 until extractor.trackCount) {
                            val format = extractor.getTrackFormat(i)
                            val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                            when {
                                mime.startsWith("video/") && videoExtractorTrack == -1 -> {
                                    videoExtractorTrack = i
                                    segmentDurationUs = format.getLong(MediaFormat.KEY_DURATION)
                                }
                                mime.startsWith("audio/") && audioExtractorTrack == -1 -> {
                                    audioExtractorTrack = i
                                    if (segmentDurationUs == 0L) {
                                        segmentDurationUs = format.getLong(MediaFormat.KEY_DURATION)
                                    }
                                }
                            }
                        }

                        if (isFirstSegment) {
                            // Create muxer for first segment
                            muxer = MediaMuxer(outputUri.toString(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

                            if (videoExtractorTrack != -1) {
                                val videoFormat = extractor.getTrackFormat(videoExtractorTrack)
                                videoTrackIndex = muxer.addTrack(videoFormat)
                            }

                            if (audioExtractorTrack != -1) {
                                val audioFormat = extractor.getTrackFormat(audioExtractorTrack)
                                audioTrackIndex = muxer.addTrack(audioFormat)
                            }

                            muxer.start()
                            isFirstSegment = false
                        }

                        // Copy frames from this segment
                        val buffer = ByteBuffer.allocate(1024 * 1024)
                        val bufferInfo = MediaCodec.BufferInfo()

                        // Copy video frames
                        if (videoExtractorTrack != -1) {
                            extractor.selectTrack(videoExtractorTrack)
                            while (true) {
                                val sampleSize = extractor.readSampleData(buffer, 0)
                                if (sampleSize < 0) break

                                bufferInfo.offset = 0
                                bufferInfo.size = sampleSize
                                bufferInfo.presentationTimeUs = extractor.sampleTime + runningDurationUs
                                bufferInfo.flags = extractor.sampleFlags

                                muxer?.writeSampleData(videoTrackIndex, buffer, bufferInfo)
                                extractor.advance()
                            }
                            extractor.unselectTrack(videoExtractorTrack)
                        }

                        // Copy audio frames
                        if (audioExtractorTrack != -1) {
                            extractor.selectTrack(audioExtractorTrack)
                            while (true) {
                                val sampleSize = extractor.readSampleData(buffer, 0)
                                if (sampleSize < 0) break

                                bufferInfo.offset = 0
                                bufferInfo.size = sampleSize
                                bufferInfo.presentationTimeUs = extractor.sampleTime + runningDurationUs
                                bufferInfo.flags = extractor.sampleFlags

                                muxer?.writeSampleData(audioTrackIndex, buffer, bufferInfo)
                                extractor.advance()
                            }
                        }

                        // Update running duration for next segment
                        runningDurationUs += segmentDurationUs

                        totalProgress += progressPerSegment
                        onProgress(totalProgress.coerceAtMost(90))

                    } catch (e: Exception) {
                        Log.e(TAG, "Error processing segment ${index + 1}", e)
                        return@withContext false
                    } finally {
                        extractor?.release()
                    }
                }

                muxer?.stop()
                onProgress(100)
                return@withContext true

            } catch (e: Exception) {
                Log.e(TAG, "Error merging segments", e)
                return@withContext false
            } finally {
                muxer?.release()
            }
        }
    }
}
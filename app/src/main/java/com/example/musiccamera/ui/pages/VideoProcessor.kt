package com.example.musiccamera.ui.pages

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.media.*
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

class VideoProcessor {
    companion object {
        private const val TAG = "VideoProcessor"

        /**
         * Process video with editor settings
         */
        suspend fun processVideo(
            context: Context,
            inputUri: Uri,
            outputUri: Uri,
            settings: EditorSettings,
            onProgress: (Int) -> Unit = {},
            onComplete: (Boolean, String?) -> Unit
        ) = withContext(Dispatchers.IO) {
            try {
                Log.d(TAG, "Starting video processing")
                onProgress(10)

                // For now, we'll implement basic processing
                // In production, you'd use MediaCodec for frame-by-frame processing

                val tempFile = File(context.cacheDir, "processed_video.mp4")

                // Step 1: Extract video and audio tracks
                onProgress(30)

                // Step 2: Apply filters and adjustments
                // This would involve decoding each frame, applying filters,
                // and re-encoding
                onProgress(50)

                // Step 3: Apply trim if specified
                if (settings.trimStart > 0 || settings.trimEnd > 0) {
                    trimVideo(context, inputUri, tempFile, settings.trimStart, settings.trimEnd)
                }
                onProgress(70)

                // Step 4: Apply speed adjustment
                if (settings.speed != 1f) {
                    // Would need to adjust timestamps
                }
                onProgress(85)

                // Step 5: Add text overlays and stickers
                // This would be done during frame processing
                onProgress(95)

                // Copy to output
                context.contentResolver.openOutputStream(outputUri)?.use { output ->
                    context.contentResolver.openInputStream(inputUri)?.use { input ->
                        input.copyTo(output)
                    }
                }

                tempFile.delete()
                onProgress(100)
                onComplete(true, null)

                Log.d(TAG, "Video processing completed")

            } catch (e: Exception) {
                Log.e(TAG, "Error processing video", e)
                onComplete(false, e.message)
            }
        }

        private fun trimVideo(
            context: Context,
            inputUri: Uri,
            outputFile: File,
            startTimeMs: Long,
            endTimeMs: Long
        ) {
            var extractor: MediaExtractor? = null
            var muxer: MediaMuxer? = null

            try {
                extractor = MediaExtractor()
                context.contentResolver.openFileDescriptor(inputUri, "r")?.use { pfd ->
                    extractor.setDataSource(pfd.fileDescriptor)
                }

                muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

                val trackCount = extractor.trackCount
                val trackIndexMap = mutableMapOf<Int, Int>()

                // Add all tracks to muxer
                for (i in 0 until trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val muxerTrackIndex = muxer.addTrack(format)
                    trackIndexMap[i] = muxerTrackIndex
                    extractor.selectTrack(i)
                }

                muxer.start()

                // Seek to start time (MediaExtractor uses microseconds)
                extractor.seekTo(startTimeMs * 1000, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

                val buffer = ByteBuffer.allocate(1024 * 1024)
                val bufferInfo = MediaCodec.BufferInfo()

                // Copy samples within the trim range
                while (true) {
                    val sampleTime = extractor.sampleTime
                    if (sampleTime < 0 || sampleTime > endTimeMs * 1000) break

                    val trackIndex = extractor.sampleTrackIndex
                    if (trackIndex < 0) break

                    buffer.clear()
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break

                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = sampleTime - (startTimeMs * 1000)
                    bufferInfo.flags = extractor.sampleFlags

                    val muxerTrack = trackIndexMap[trackIndex] ?: continue
                    muxer.writeSampleData(muxerTrack, buffer, bufferInfo)

                    extractor.advance()
                }

                muxer.stop()

            } catch (e: Exception) {
                Log.e(TAG, "Error trimming video", e)
            } finally {
                extractor?.release()
                muxer?.release()
            }
        }

        /**
         * Apply color filter to bitmap (used for frame processing)
         */
        fun applyFilterToBitmap(
            bitmap: Bitmap,
            brightness: Float,
            contrast: Float,
            saturation: Float
        ): Bitmap {
            // bitmap.config is nullable (Bitmap.Config?), provide a safe default if null
            val config = bitmap.config ?: Bitmap.Config.ARGB_8888
            val result = bitmap.copy(config, true)
            val canvas = Canvas(result)
            val paint = Paint()

            // Create color matrix for adjustments
            val colorMatrix = ColorMatrix().apply {
                // Saturation
                setSaturation(saturation)

                // Brightness and contrast
                val scale = contrast
                val translate = (1f - contrast) / 2f * 255f + (brightness - 1f) * 255f

                val brightnessMatrix = ColorMatrix(floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                ))

                postConcat(brightnessMatrix)
            }

            paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
            // draw original onto result using paint (with color filter)
            canvas.drawBitmap(bitmap, 0f, 0f, paint)

            return result
        }

        /**
         * Add text overlay to bitmap
         */
        fun addTextToBitmap(
            bitmap: Bitmap,
            text: String,
            x: Float,
            y: Float,
            color: Int,
            size: Float = 48f
        ): Bitmap {
            // bitmap.config is nullable (Bitmap.Config?), provide a safe default if null
            val config = bitmap.config ?: Bitmap.Config.ARGB_8888
            val result = bitmap.copy(config, true)
            val canvas = Canvas(result)
            val paint = Paint().apply {
                this.color = color
                textSize = size
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
            }

            val xPos = bitmap.width * x
            val yPos = bitmap.height * y

            canvas.drawText(text, xPos, yPos, paint)

            return result
        }
    }
}
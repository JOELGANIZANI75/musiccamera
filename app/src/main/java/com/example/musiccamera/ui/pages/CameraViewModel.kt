package com.example.musiccamera.ui.pages

import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.video.Quality
import androidx.camera.video.Recording
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// CameraUiState data class
data class CameraUiState(
    val lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    val flashEnabled: Boolean = false,
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val recordingTime: Int = 0,
    val selectedSong: Song? = null,
    val recordedSongUri: Uri? = null,
    val isMusicPlaying: Boolean = false,
    val showSongPicker: Boolean = false,
    val showSettings: Boolean = false,
    val showBeautyPanel: Boolean = false,
    val beautyLevel: Int = 0,
    val videoQuality: String = "FHD 1080P",
    val videoQualityEnum: Quality = Quality.FHD,
    val shutterSound: Boolean = true,
    val recordedVideoUri: Uri? = null,
    val recordedSegments: List<Uri> = emptyList(),
    val tempVideoUri: Uri? = null,
    val availableSongs: List<Song> = emptyList(),
    val showInfoDialog: Boolean = false,
    val showQualitySelector: Boolean = false,
    val showGallery: Boolean = false,
    val showEditor: Boolean = false,
    val showVideoPicker: Boolean = false,
    val videoToEdit: Uri? = null,
    val latestMediaUri: Uri? = null,
    val cameraSwitchTrigger: Long = 0,
    val canSwitchCamera: Boolean = false,
    val isProcessingAudio: Boolean = false,
    val processingProgress: Int = 0,
    val showAudioOptions: Boolean = false,
    val audioSettings: AudioMixSettings = AudioMixSettings()
)

// Audio mixing settings
data class AudioMixSettings(
    val originalSongVolume: Float = 0.7f,
    val recordedAudioVolume: Float = 0.5f,
    val useOriginalSong: Boolean = false,
    val enhanceVideo: Boolean = false
)

class CameraViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var videoRecorder: VideoRecorder? = null
    private var musicPlayer: MusicPlayer? = null
    private var timerJob: Job? = null
    private var activeRecording: Recording? = null
    private var audioManager: AudioManager? = null
    private var originalVolume: Int = 0

    fun onCameraReady(recorder: VideoRecorder) {
        videoRecorder = recorder
    }

    fun flipCamera() {
        if (!_uiState.value.isRecording || _uiState.value.isPaused) {
            _uiState.value = _uiState.value.copy(
                lensFacing = if (_uiState.value.lensFacing == CameraSelector.LENS_FACING_BACK)
                    CameraSelector.LENS_FACING_FRONT
                else
                    CameraSelector.LENS_FACING_BACK,
                cameraSwitchTrigger = System.currentTimeMillis()
            )
        }
    }

    fun toggleFlash() {
        _uiState.value = _uiState.value.copy(flashEnabled = !_uiState.value.flashEnabled)
    }

    fun toggleBeautyPanel() {
        _uiState.value = _uiState.value.copy(showBeautyPanel = !_uiState.value.showBeautyPanel)
    }

    fun setBeautyLevel(level: Int) {
        _uiState.value = _uiState.value.copy(beautyLevel = level)
    }

    fun toggleSongPicker() {
        _uiState.value = _uiState.value.copy(showSongPicker = !_uiState.value.showSongPicker)
    }

    fun toggleSettings() {
        _uiState.value = _uiState.value.copy(showSettings = !_uiState.value.showSettings)
    }

    fun toggleQualitySelector() {
        _uiState.value = _uiState.value.copy(showQualitySelector = !_uiState.value.showQualitySelector)
    }

    fun toggleGallery() {
        _uiState.value = _uiState.value.copy(showGallery = !_uiState.value.showGallery)
    }

    fun toggleEditor() {
        _uiState.value = _uiState.value.copy(showEditor = !_uiState.value.showEditor)
    }

    fun toggleVideoPicker() {
        _uiState.value = _uiState.value.copy(showVideoPicker = !_uiState.value.showVideoPicker)
    }

    fun toggleAudioOptions() {
        _uiState.value = _uiState.value.copy(showAudioOptions = !_uiState.value.showAudioOptions)
    }

    fun selectVideoForEditing(uri: Uri) {
        _uiState.value = _uiState.value.copy(
            videoToEdit = uri,
            showVideoPicker = false,
            showEditor = true
        )
    }

    fun setVideoQuality(quality: String) {
        val qualityEnum = when (quality) {
            "FHD 1080P" -> Quality.FHD
            "HD 720P" -> Quality.HD
            "SD 480P" -> Quality.SD
            else -> Quality.FHD
        }
        _uiState.value = _uiState.value.copy(
            videoQuality = quality,
            videoQualityEnum = qualityEnum,
            showQualitySelector = false,
            cameraSwitchTrigger = System.currentTimeMillis()
        )
    }

    fun selectSong(song: Song?) {
        _uiState.value = _uiState.value.copy(selectedSong = song)
    }

    fun toggleShutterSound() {
        _uiState.value = _uiState.value.copy(shutterSound = !_uiState.value.shutterSound)
    }

    fun restoreDefaults() {
        _uiState.value = _uiState.value.copy(
            videoQuality = "FHD 1080P",
            videoQualityEnum = Quality.FHD,
            shutterSound = true,
            beautyLevel = 0,
            cameraSwitchTrigger = System.currentTimeMillis()
        )
    }

    fun loadSongsFromDevice(context: Context) {
        viewModelScope.launch {
            try {
                val songs = StorageUtils.loadAudioFiles(context)
                _uiState.value = _uiState.value.copy(availableSongs = songs)
                Log.d("CameraViewModel", "Loaded ${songs.size} songs")
            } catch (e: Exception) {
                Log.e("CameraViewModel", "loadSongs error", e)
            }
        }
    }

    fun loadLatestMedia(context: Context) {
        viewModelScope.launch {
            try {
                val uri = StorageUtils.getLatestMedia(context)
                _uiState.value = _uiState.value.copy(latestMediaUri = uri)
            } catch (e: Exception) {
                Log.e("CameraViewModel", "loadLatestMedia error", e)
            }
        }
    }

    fun startRecording(context: Context) {
        viewModelScope.launch {
            try {
                audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                originalVolume = audioManager!!.getStreamVolume(AudioManager.STREAM_MUSIC)

                val song = _uiState.value.selectedSong
                if (song?.uri != null) {
                    _uiState.value = _uiState.value.copy(recordedSongUri = song.uri)

                    val maxVolume = audioManager!!.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                    audioManager!!.setStreamVolume(AudioManager.STREAM_MUSIC, maxVolume, 0)

                    musicPlayer = MusicPlayer(context)
                    delay(100)
                    musicPlayer?.play(song.uri!!)
                    delay(200)

                    _uiState.value = _uiState.value.copy(isMusicPlaying = true)
                    Log.d("CameraViewModel", "Music started playing: ${song.title} from ${song.uri}")
                }

                val recording = videoRecorder?.startRecording { uri ->
                    _uiState.value = _uiState.value.copy(tempVideoUri = uri)
                    Log.d("CameraViewModel", "Recording in progress, temp URI: $uri")
                }

                activeRecording = recording
                _uiState.value = _uiState.value.copy(
                    isRecording = true,
                    isPaused = false,
                    recordingTime = 0,
                    canSwitchCamera = false,
                    recordedSegments = emptyList()
                )
                startTimer()

                Log.d("CameraViewModel", "Recording started")
            } catch (e: Exception) {
                Log.e("CameraViewModel", "Error startRecording", e)
                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, originalVolume, 0)
            }
        }
    }

    fun pauseRecordingSegment() {
        viewModelScope.launch {
            try {
                Log.d("CameraViewModel", "Pausing recording segment...")

                musicPlayer?.pause()

                // Stop current segment but don't finalize video
                val currentSegmentUri = _uiState.value.tempVideoUri
                if (currentSegmentUri != null) {
                    val currentSegments = _uiState.value.recordedSegments.toMutableList()
                    currentSegments.add(currentSegmentUri)
                    _uiState.value = _uiState.value.copy(
                        recordedSegments = currentSegments,
                        tempVideoUri = null
                    )
                }

                videoRecorder?.stop()

                _uiState.value = _uiState.value.copy(
                    isPaused = true,
                    isMusicPlaying = false,
                    canSwitchCamera = true,
                    isRecording = false
                )
                timerJob?.cancel()

                Log.d("CameraViewModel", "Segment paused - can switch camera")
            } catch (e: Exception) {
                Log.e("CameraViewModel", "Error pausing segment", e)
            }
        }
    }

    fun resumeRecordingSegment() {
        viewModelScope.launch {
            try {
                Log.d("CameraViewModel", "Resuming recording with new segment...")

                musicPlayer?.resume()

                // Start new segment
                startNewSegment()

                _uiState.value = _uiState.value.copy(
                    isPaused = false,
                    isMusicPlaying = true,
                    canSwitchCamera = false,
                    isRecording = true
                )
                startTimer()

                Log.d("CameraViewModel", "New recording segment started")
            } catch (e: Exception) {
                Log.e("CameraViewModel", "Error resuming segment", e)
            }
        }
    }

    private fun startNewSegment() {
        videoRecorder?.startRecording { uri ->
            _uiState.value = _uiState.value.copy(tempVideoUri = uri)
            Log.d("CameraViewModel", "New segment started, temp URI: $uri")
        }
    }

    fun stopRecording() {
        viewModelScope.launch {
            try {
                Log.d("CameraViewModel", "Stopping recording...")

                musicPlayer?.stop()
                _uiState.value = _uiState.value.copy(isMusicPlaying = false)

                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, originalVolume, 0)

                // Add the final segment if exists
                val currentSegmentUri = _uiState.value.tempVideoUri
                if (currentSegmentUri != null) {
                    val currentSegments = _uiState.value.recordedSegments.toMutableList()
                    currentSegments.add(currentSegmentUri)
                    _uiState.value = _uiState.value.copy(
                        recordedSegments = currentSegments,
                        tempVideoUri = null
                    )
                }

                try {
                    videoRecorder?.stop()
                } catch (e: Exception) {
                    Log.e("CameraViewModel", "Error stopping active recording", e)
                }
                activeRecording = null

                _uiState.value = _uiState.value.copy(
                    isRecording = false,
                    isPaused = false,
                    canSwitchCamera = false
                )
                timerJob?.cancel()

                Log.d("CameraViewModel", "Recording stopped - ready to save or retake")
            } catch (e: Exception) {
                Log.e("CameraViewModel", "Error stopRecording", e)
            }
        }
    }

    private fun startTimer() {
        timerJob = viewModelScope.launch {
            while (_uiState.value.isRecording && !_uiState.value.isPaused) {
                delay(1000)
                _uiState.value = _uiState.value.copy(recordingTime = _uiState.value.recordingTime + 1)
            }
        }
    }

    fun retakeVideo() {
        _uiState.value = _uiState.value.copy(
            recordedVideoUri = null,
            tempVideoUri = null,
            recordedSongUri = null,
            recordedSegments = emptyList(),
            recordingTime = 0,
            isProcessingAudio = false,
            processingProgress = 0
        )
    }

    fun showAudioOptions() {
        _uiState.value = _uiState.value.copy(showAudioOptions = true)
    }

    fun saveVideoWithOptions(context: Context, audioSettings: AudioMixSettings) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                showAudioOptions = false,
                isProcessingAudio = true,
                processingProgress = 0
            )

            try {
                val segments = _uiState.value.recordedSegments
                val tempVideoUri = _uiState.value.tempVideoUri

                // First, merge all segments if there are multiple
                val mergedVideoUri = if (segments.isNotEmpty()) {
                    val mergedUri = StorageUtils.createVideoOutputUri(context, "merged_video_temp.mp4")
                    if (mergedUri != null) {
                        val success = VideoSegmentMerger.mergeSegments(
                            context, segments, mergedUri
                        ) { progress ->
                            _uiState.value = _uiState.value.copy(processingProgress = progress / 2)
                        }
                        if (success) mergedUri else tempVideoUri
                    } else {
                        tempVideoUri
                    }
                } else {
                    tempVideoUri
                }

                if (mergedVideoUri == null) {
                    Log.e("CameraViewModel", "Failed to merge video segments")
                    _uiState.value = _uiState.value.copy(isProcessingAudio = false)
                    return@launch
                }

                // Then mix audio based on user settings
                val finalVideoUri = if (audioSettings.useOriginalSong && _uiState.value.recordedSongUri != null) {
                    val finalUri = StorageUtils.createVideoOutputUri(
                        context,
                        "MusicCamera_Final_${System.currentTimeMillis()}.mp4"
                    )

                    if (finalUri != null) {
                        AudioMixer2.mixAudioWithVideo(
                            context = context,
                            videoUri = mergedVideoUri,
                            songUri = _uiState.value.recordedSongUri,
                            outputUri = finalUri,
                            settings = audioSettings
                        ) { progress ->
                            _uiState.value = _uiState.value.copy(
                                processingProgress = 50 + (progress / 2)
                            )
                        }
                        finalUri
                    } else {
                        mergedVideoUri
                    }
                } else {
                    mergedVideoUri
                }

                // Final save
                _uiState.value = _uiState.value.copy(
                    recordedVideoUri = finalVideoUri,
                    isProcessingAudio = false,
                    processingProgress = 100
                )

                loadLatestMedia(context)
                retakeVideo()

            } catch (e: Exception) {
                Log.e("CameraViewModel", "Error saving video", e)
                _uiState.value = _uiState.value.copy(isProcessingAudio = false)
            }
        }
    }

    // Legacy save method - kept for compatibility
    fun saveVideo(context: Context) {
        viewModelScope.launch {
            val videoUri = _uiState.value.recordedVideoUri
            val songUri = _uiState.value.recordedSongUri

            if (videoUri != null) {
                if (songUri != null) {
                    Log.d("CameraViewModel", "Processing video with original song audio replacement...")
                    _uiState.value = _uiState.value.copy(
                        isProcessingAudio = true,
                        processingProgress = 0
                    )

                    try {
                        val timestamp = System.currentTimeMillis()
                        val outputUri = StorageUtils.createVideoOutputUri(context, "MusicCamera_Final_$timestamp.mp4")

                        if (outputUri != null) {
                            AudioMixer.replaceAudioWithOriginalSong(
                                context = context,
                                videoUri = videoUri,
                                originalSongUri = songUri,
                                outputUri = outputUri,
                                onProgress = { progress ->
                                    _uiState.value = _uiState.value.copy(processingProgress = progress)
                                },
                                onComplete = { success, error ->
                                    _uiState.value = _uiState.value.copy(
                                        isProcessingAudio = false,
                                        processingProgress = 0
                                    )

                                    if (success) {
                                        Log.d("CameraViewModel", "Video saved with original audio at $outputUri")
                                        loadLatestMedia(context)
                                        retakeVideo()
                                    } else {
                                        Log.e("CameraViewModel", "Failed to process audio: $error")
                                        loadLatestMedia(context)
                                        retakeVideo()
                                    }
                                }
                            )
                        } else {
                            Log.e("CameraViewModel", "Could not create output URI")
                            _uiState.value = _uiState.value.copy(isProcessingAudio = false)
                        }
                    } catch (e: Exception) {
                        Log.e("CameraViewModel", "Error processing audio", e)
                        _uiState.value = _uiState.value.copy(isProcessingAudio = false)
                    }
                } else {
                    Log.d("CameraViewModel", "Video saved at $videoUri (no music)")
                    loadLatestMedia(context)
                    retakeVideo()
                }
            } else {
                Log.w("CameraViewModel", "No recorded video to save")
            }
        }
    }

    fun toggleInfoDialog() {
        _uiState.value = _uiState.value.copy(showInfoDialog = !_uiState.value.showInfoDialog)
    }

    fun onAppPaused() {
        Log.d("CameraViewModel", "App paused - stopping playback")

        if (_uiState.value.isRecording && !_uiState.value.isPaused) {
            pauseRecordingSegment()
        }

        musicPlayer?.pause()
    }

    fun onAppResumed() {
        Log.d("CameraViewModel", "App resumed")
    }

    override fun onCleared() {
        super.onCleared()
        Log.d("CameraViewModel", "ViewModel cleared - cleaning up")

        musicPlayer?.release()
        try {
            videoRecorder?.stop()
        } catch (e: Exception) {
            Log.e("CameraViewModel", "Error in onCleared", e)
        }
        timerJob?.cancel()
        audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, originalVolume, 0)
    }
}
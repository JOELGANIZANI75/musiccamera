package com.example.musiccamera.ui.pages

import android.net.Uri
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class EditorTool(val displayName: String) {
    FILTERS("Filters"),
    ADJUST("Adjust"),
    TRIM("Trim"),
    SPEED("Speed"),
    TEXT("Text"),
    STICKERS("Stickers"),
    TRANSITIONS("Transitions"),
    AUDIO("Audio"),
    CROP("Crop & Rotate"),
    EFFECTS("Effects"),
    COLOR("Color Grade")
}

enum class TransitionType {
    NONE, FADE_IN, FADE_OUT, FADE_IN_OUT
}

enum class EffectType {
    NONE, ZOOM_IN, ZOOM_OUT, PAN_LEFT, PAN_RIGHT
}

data class TextOverlay(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val color: String,
    val x: Float,
    val y: Float,
    val fontSize: Float = 20f,
    val animation: TextAnimation = TextAnimation.NONE
)

enum class TextAnimation {
    NONE, FADE_IN, SLIDE_IN, BOUNCE
}

data class Sticker(
    val id: String = java.util.UUID.randomUUID().toString(),
    val emoji: String,
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val rotation: Float = 0f
)

data class AudioSettings(
    val volume: Float = 1f,
    val fadeInDuration: Long = 0,
    val fadeOutDuration: Long = 0,
    val isMuted: Boolean = false
)

data class CropSettings(
    val cropX: Float = 0f,
    val cropY: Float = 0f,
    val cropWidth: Float = 1f,
    val cropHeight: Float = 1f,
    val rotation: Float = 0f
)

data class ColorGrading(
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val vignette: Float = 0f
)

data class EditorSettings(
    val filter: VideoFilter? = null,
    val brightness: Float = 1f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val trimStart: Long = 0,
    val trimEnd: Long = 0,
    val speed: Float = 1f,
    val textOverlays: List<TextOverlay> = emptyList(),
    val stickers: List<Sticker> = emptyList(),
    val transition: TransitionType = TransitionType.NONE,
    val effect: EffectType = EffectType.NONE,
    val audioSettings: AudioSettings = AudioSettings(),
    val cropSettings: CropSettings = CropSettings(),
    val colorGrading: ColorGrading = ColorGrading()
)

data class VideoEditorUiState(
    val currentTool: EditorTool = EditorTool.FILTERS,
    val selectedFilter: VideoFilter? = null,
    val brightness: Float = 1f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val videoDuration: Long = 0,
    val trimStart: Long = 0,
    val trimEnd: Long = 0,
    val playbackSpeed: Float = 1f,
    val textOverlays: List<TextOverlay> = emptyList(),
    val stickers: List<Sticker> = emptyList(),
    val transition: TransitionType = TransitionType.NONE,
    val effect: EffectType = EffectType.NONE,
    val audioSettings: AudioSettings = AudioSettings(),
    val cropSettings: CropSettings = CropSettings(),
    val colorGrading: ColorGrading = ColorGrading(),
    val isPlaying: Boolean = false,
    val editorSettings: EditorSettings = EditorSettings()
)

class VideoEditorViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(VideoEditorUiState())
    val uiState: StateFlow<VideoEditorUiState> = _uiState.asStateFlow()

    fun loadVideo(uri: Uri) {
        _uiState.value = _uiState.value.copy(
            videoDuration = 30000, // Get actual duration in real implementation
            trimEnd = 30000
        )
        updateEditorSettings()
    }

    fun selectTool(tool: EditorTool) {
        _uiState.value = _uiState.value.copy(currentTool = tool)
    }

    fun selectFilter(filter: VideoFilter) {
        _uiState.value = _uiState.value.copy(
            selectedFilter = filter,
            brightness = filter.brightness,
            contrast = filter.contrast,
            saturation = filter.saturation
        )
        updateEditorSettings()
    }

    fun setBrightness(value: Float) {
        _uiState.value = _uiState.value.copy(brightness = value)
        updateEditorSettings()
    }

    fun setContrast(value: Float) {
        _uiState.value = _uiState.value.copy(contrast = value)
        updateEditorSettings()
    }

    fun setSaturation(value: Float) {
        _uiState.value = _uiState.value.copy(saturation = value)
        updateEditorSettings()
    }

    fun setTrimStart(value: Long) {
        _uiState.value = _uiState.value.copy(trimStart = value)
        updateEditorSettings()
    }

    fun setTrimEnd(value: Long) {
        _uiState.value = _uiState.value.copy(trimEnd = value)
        updateEditorSettings()
    }

    fun setPlaybackSpeed(speed: Float) {
        _uiState.value = _uiState.value.copy(playbackSpeed = speed)
        updateEditorSettings()
    }

    fun addTextOverlay(text: TextOverlay) {
        val currentTexts = _uiState.value.textOverlays.toMutableList()
        currentTexts.add(text)
        _uiState.value = _uiState.value.copy(textOverlays = currentTexts)
        updateEditorSettings()
    }

    fun removeTextOverlay(text: TextOverlay) {
        val currentTexts = _uiState.value.textOverlays.toMutableList()
        currentTexts.removeIf { it.id == text.id }
        _uiState.value = _uiState.value.copy(textOverlays = currentTexts)
        updateEditorSettings()
    }

    fun addSticker(sticker: Sticker) {
        val currentStickers = _uiState.value.stickers.toMutableList()
        currentStickers.add(sticker)
        _uiState.value = _uiState.value.copy(stickers = currentStickers)
        updateEditorSettings()
    }

    fun removeSticker(sticker: Sticker) {
        val currentStickers = _uiState.value.stickers.toMutableList()
        currentStickers.removeIf { it.id == sticker.id }
        _uiState.value = _uiState.value.copy(stickers = currentStickers)
        updateEditorSettings()
    }

    fun setTransition(transition: TransitionType) {
        _uiState.value = _uiState.value.copy(transition = transition)
        updateEditorSettings()
    }

    fun setEffect(effect: EffectType) {
        _uiState.value = _uiState.value.copy(effect = effect)
        updateEditorSettings()
    }

    fun setAudioVolume(volume: Float) {
        val currentAudio = _uiState.value.audioSettings
        _uiState.value = _uiState.value.copy(
            audioSettings = currentAudio.copy(volume = volume)
        )
        updateEditorSettings()
    }

    fun setAudioFadeIn(duration: Long) {
        val currentAudio = _uiState.value.audioSettings
        _uiState.value = _uiState.value.copy(
            audioSettings = currentAudio.copy(fadeInDuration = duration)
        )
        updateEditorSettings()
    }

    fun setAudioFadeOut(duration: Long) {
        val currentAudio = _uiState.value.audioSettings
        _uiState.value = _uiState.value.copy(
            audioSettings = currentAudio.copy(fadeOutDuration = duration)
        )
        updateEditorSettings()
    }

    fun toggleAudioMute() {
        val currentAudio = _uiState.value.audioSettings
        _uiState.value = _uiState.value.copy(
            audioSettings = currentAudio.copy(isMuted = !currentAudio.isMuted)
        )
        updateEditorSettings()
    }

    fun setCropRotation(rotation: Float) {
        val currentCrop = _uiState.value.cropSettings
        _uiState.value = _uiState.value.copy(
            cropSettings = currentCrop.copy(rotation = rotation)
        )
        updateEditorSettings()
    }

    fun setTemperature(value: Float) {
        val currentGrading = _uiState.value.colorGrading
        _uiState.value = _uiState.value.copy(
            colorGrading = currentGrading.copy(temperature = value)
        )
        updateEditorSettings()
    }

    fun setTint(value: Float) {
        val currentGrading = _uiState.value.colorGrading
        _uiState.value = _uiState.value.copy(
            colorGrading = currentGrading.copy(tint = value)
        )
        updateEditorSettings()
    }

    fun setHighlights(value: Float) {
        val currentGrading = _uiState.value.colorGrading
        _uiState.value = _uiState.value.copy(
            colorGrading = currentGrading.copy(highlights = value)
        )
        updateEditorSettings()
    }

    fun setShadows(value: Float) {
        val currentGrading = _uiState.value.colorGrading
        _uiState.value = _uiState.value.copy(
            colorGrading = currentGrading.copy(shadows = value)
        )
        updateEditorSettings()
    }

    fun setVignette(value: Float) {
        val currentGrading = _uiState.value.colorGrading
        _uiState.value = _uiState.value.copy(
            colorGrading = currentGrading.copy(vignette = value)
        )
        updateEditorSettings()
    }

    fun togglePlayback() {
        _uiState.value = _uiState.value.copy(isPlaying = !_uiState.value.isPlaying)
    }

    fun pausePlayback() {
        _uiState.value = _uiState.value.copy(isPlaying = false)
    }

    private fun updateEditorSettings() {
        _uiState.value = _uiState.value.copy(
            editorSettings = EditorSettings(
                filter = _uiState.value.selectedFilter,
                brightness = _uiState.value.brightness,
                contrast = _uiState.value.contrast,
                saturation = _uiState.value.saturation,
                trimStart = _uiState.value.trimStart,
                trimEnd = _uiState.value.trimEnd,
                speed = _uiState.value.playbackSpeed,
                textOverlays = _uiState.value.textOverlays,
                stickers = _uiState.value.stickers,
                transition = _uiState.value.transition,
                effect = _uiState.value.effect,
                audioSettings = _uiState.value.audioSettings,
                cropSettings = _uiState.value.cropSettings,
                colorGrading = _uiState.value.colorGrading
            )
        )
    }

    override fun onCleared() {
        super.onCleared()
        // Pause playback when ViewModel is cleared
        pausePlayback()
    }
}
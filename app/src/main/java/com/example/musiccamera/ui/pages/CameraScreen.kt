package com.example.musiccamera.ui.pages

import android.Manifest
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraScreen(viewModel: CameraViewModel = viewModel()) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    // Check if first time
    var showTutorial by remember { mutableStateOf(PreferencesManager.isFirstTime(context)) }

    val storagePerm = if (Build.VERSION.SDK_INT >= 33)
        Manifest.permission.READ_MEDIA_VIDEO
    else
        Manifest.permission.READ_EXTERNAL_STORAGE

    val permissionsList = mutableListOf(
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.MODIFY_AUDIO_SETTINGS,
        storagePerm
    )

    val permissionsState = rememberMultiplePermissionsState(
        permissions = permissionsList
    )

    LaunchedEffect(permissionsState.allPermissionsGranted) {
        if (permissionsState.allPermissionsGranted) {
            viewModel.loadSongsFromDevice(context)
            viewModel.loadLatestMedia(context)
        }
    }

    if (showTutorial) {
        TutorialDialog(
            onDismiss = {
                showTutorial = false
                PreferencesManager.setNotFirstTime(context)
            }
        )
    }

    val videoToEdit = uiState.videoToEdit ?: uiState.recordedVideoUri
    if (uiState.showEditor && videoToEdit != null) {
        VideoEditorScreen(
            videoUri = videoToEdit,
            onBack = {
                viewModel.toggleEditor()
                viewModel.selectVideoForEditing(android.net.Uri.EMPTY)
            },
            onSave = { uri, settings ->
                viewModel.toggleEditor()
                if (uiState.recordedVideoUri != null) {
                    viewModel.saveVideo(context)
                }
                viewModel.selectVideoForEditing(android.net.Uri.EMPTY)
            }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (permissionsState.allPermissionsGranted) {

            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                lensFacing = uiState.lensFacing,
                flashEnabled = uiState.flashEnabled,
                videoQuality = uiState.videoQualityEnum,
                cameraSwitchTrigger = uiState.cameraSwitchTrigger,
                onCameraReady = { recorder -> viewModel.onCameraReady(recorder) }
            )

            TopControlBar(
                flashEnabled = uiState.flashEnabled,
                onFlashToggle = { viewModel.toggleFlash() },
                onBeautyClick = { viewModel.toggleBeautyPanel() },
                onSettingsClick = { viewModel.toggleSettings() },
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
            )

            if (uiState.showBeautyPanel) {
                BeautyLevelPanel(
                    level = uiState.beautyLevel,
                    onLevelChange = { viewModel.setBeautyLevel(it) },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 80.dp, start = 16.dp, end = 16.dp)
                )
            }

            SideControls(
                hasSelectedSong = uiState.selectedSong != null,
                isMusicPlaying = uiState.isMusicPlaying,
                onMusicClick = { viewModel.toggleSongPicker() },
                onEditClick = { viewModel.toggleVideoPicker() },
                onInfoClick = { viewModel.toggleInfoDialog() },
                isRecording = uiState.isRecording,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp)
            )

            if (uiState.isRecording) {
                RecordingIndicator(
                    time = uiState.recordingTime,
                    isPaused = uiState.isPaused,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                )

                uiState.selectedSong?.let { song ->
                    NowPlayingCard(
                        song = song,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 180.dp)
                    )
                }
            }

            // In CameraScreen.kt, update BottomControls call:

            BottomControls(
                isRecording = uiState.isRecording,
                isPaused = uiState.isPaused,
                hasRecordedVideo = uiState.recordedVideoUri != null,
                latestMediaUri = uiState.latestMediaUri,
                canSwitchCamera = uiState.canSwitchCamera,
                onGalleryClick = { viewModel.toggleGallery() },
                onStartRecording = { viewModel.startRecording(context) },
                onPauseRecording = { viewModel.pauseRecordingSegment() }, // Changed
                onResumeRecording = { viewModel.resumeRecordingSegment() }, // Changed
                onStopRecording = { viewModel.stopRecording() },
                onFlipCamera = { viewModel.flipCamera() },
                onRetake = { viewModel.retakeVideo() },
                onEdit = { viewModel.toggleEditor() },
                onSave = { viewModel.showAudioOptions() }, // Changed - show options first
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            )

// Add AudioOptionsDialog
            if (uiState.showAudioOptions) {
                AudioOptionsDialog(
                    settings = uiState.audioSettings,
                    onSettingsChange = { settings ->
                        // Update settings in ViewModel
                    },
                    onConfirm = {
                        viewModel.saveVideoWithOptions(context, uiState.audioSettings)
                    },
                    onDismiss = {
                        viewModel.toggleAudioOptions()
                    }
                )
            }

            if (uiState.showSongPicker) {
                SongPickerModal(
                    songs = uiState.availableSongs,
                    selectedSong = uiState.selectedSong,
                    onSongSelected = { chosen ->
                        viewModel.selectSong(chosen)
                        viewModel.toggleSongPicker()
                    },
                    onDismiss = { viewModel.toggleSongPicker() },
                    onNoMusic = {
                        viewModel.selectSong(null)
                        viewModel.toggleSongPicker()
                    }
                )
            }

            if (uiState.showVideoPicker) {
                VideoPickerModal(
                    context = context,
                    onVideoSelected = { uri ->
                        viewModel.selectVideoForEditing(uri)
                    },
                    onDismiss = { viewModel.toggleVideoPicker() }
                )
            }

            if (uiState.showSettings) {
                SettingsModal(
                    videoQuality = uiState.videoQuality,
                    shutterSound = uiState.shutterSound,
                    onShutterSoundToggle = { viewModel.toggleShutterSound() },
                    onDismiss = { viewModel.toggleSettings() },
                    onRestoreDefaults = { viewModel.restoreDefaults() },
                    onQualityClick = { viewModel.toggleQualitySelector() }
                )
            }

            if (uiState.showQualitySelector) {
                VideoQualitySelector(
                    currentQuality = uiState.videoQuality,
                    onQualitySelected = { q -> viewModel.setVideoQuality(q) },
                    onDismiss = { viewModel.toggleQualitySelector() }
                )
            }

            if (uiState.showGallery) {
                GalleryView(
                    context = context,
                    onDismiss = { viewModel.toggleGallery() }
                )
            }

            if (uiState.showInfoDialog) {
                InfoDialog(
                    onDismiss = { viewModel.toggleInfoDialog() },
                    onShowTutorial = { showTutorial = true }
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Camera, Audio, and Storage permissions are required")
                Spacer(Modifier.height(8.dp))
                Button(onClick = { permissionsState.launchMultiplePermissionRequest() }) {
                    Text("Grant Permissions")
                }
            }
        }

        // AUDIO PROCESSING OVERLAY
        if (uiState.isProcessingAudio) {
            AudioProcessingDialog(
                progress = uiState.processingProgress
            )
        }
    }
}
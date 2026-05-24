package com.example.musiccamera.ui.pages

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage

data class VideoFilter(
    val name: String,
    val brightness: Float = 1f,
    val contrast: Float = 1f,
    val saturation: Float = 1f
)

@Composable
fun VideoEditorScreen(
    videoUri: Uri,
    onBack: () -> Unit,
    onSave: (Uri, EditorSettings) -> Unit,
    viewModel: VideoEditorViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(videoUri) {
        viewModel.loadVideo(videoUri)
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            EditorTopBar(
                onBack = onBack,
                onSave = {
                    onSave(videoUri, uiState.editorSettings)
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Video Preview - FIXED: Added proper video player
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.Black)
            ) {
                VideoPreview(
                    videoUri = videoUri,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Editor Tools Section
            when (uiState.currentTool) {
                EditorTool.FILTERS -> FiltersSection(
                    selectedFilter = uiState.selectedFilter,
                    onFilterSelected = { viewModel.selectFilter(it) },
                    modifier = Modifier.fillMaxWidth()
                )
                EditorTool.ADJUST -> AdjustSection(
                    brightness = uiState.brightness,
                    contrast = uiState.contrast,
                    saturation = uiState.saturation,
                    onBrightnessChange = { viewModel.setBrightness(it) },
                    onContrastChange = { viewModel.setContrast(it) },
                    onSaturationChange = { viewModel.setSaturation(it) },
                    modifier = Modifier.fillMaxWidth()
                )
                EditorTool.TRIM -> TrimSection(
                    duration = uiState.videoDuration,
                    startTime = uiState.trimStart,
                    endTime = uiState.trimEnd,
                    onStartChange = { viewModel.setTrimStart(it) },
                    onEndChange = { viewModel.setTrimEnd(it) },
                    modifier = Modifier.fillMaxWidth()
                )
                EditorTool.SPEED -> SpeedSection(
                    speed = uiState.playbackSpeed,
                    onSpeedChange = { viewModel.setPlaybackSpeed(it) },
                    modifier = Modifier.fillMaxWidth()
                )
                EditorTool.TEXT -> TextSection(
                    texts = uiState.textOverlays,
                    onAddText = { viewModel.addTextOverlay(it) },
                    onRemoveText = { viewModel.removeTextOverlay(it) },
                    modifier = Modifier.fillMaxWidth()
                )
                EditorTool.STICKERS -> StickersSection(
                    stickers = uiState.stickers,
                    onAddSticker = { viewModel.addSticker(it) },
                    onRemoveSticker = { viewModel.removeSticker(it) },
                    modifier = Modifier.fillMaxWidth()
                )
                EditorTool.TRANSITIONS, EditorTool.AUDIO, EditorTool.CROP,
                EditorTool.EFFECTS, EditorTool.COLOR -> {
                    // Placeholder sections - to be implemented
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E1E1E))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${uiState.currentTool.displayName} - Coming Soon",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 16.sp
                        )
                    }
                }
            }

            // Bottom Tool Selector
            EditorToolbar(
                currentTool = uiState.currentTool,
                onToolSelected = { viewModel.selectTool(it) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun EditorTopBar(
    onBack: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.8f))
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White
            )
        }

        Text(
            text = "Edit Video",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Button(
            onClick = onSave,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF4CAF50)
            )
        ) {
            Icon(Icons.Default.Check, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Save")
        }
    }
}

// FIXED: Simplified video preview that actually shows the video
@Composable
fun VideoPreview(
    videoUri: Uri,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }

    DisposableEffect(videoUri) {
        val player = ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUri))
            prepare()
            playWhenReady = true
            repeatMode = Player.REPEAT_MODE_ONE
        }
        exoPlayer = player

        onDispose {
            player.release()
        }
    }

    exoPlayer?.let { player ->
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = true
                    controllerShowTimeoutMs = 3000
                }
            },
            modifier = modifier
        )
    }
}

@Composable
fun FiltersSection(
    selectedFilter: VideoFilter?,
    onFilterSelected: (VideoFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val filters = remember {
        listOf(
            VideoFilter("None"),
            VideoFilter("B&W", saturation = 0f),
            VideoFilter("Vintage", brightness = 1.1f, contrast = 1.2f, saturation = 0.8f),
            VideoFilter("Cool", saturation = 1.3f),
            VideoFilter("Warm", brightness = 1.15f, saturation = 1.2f),
            VideoFilter("Vivid", contrast = 1.3f, saturation = 1.4f),
            VideoFilter("Fade", brightness = 1.2f, contrast = 0.8f),
            VideoFilter("Bright", brightness = 1.3f),
            VideoFilter("Dark", brightness = 0.7f)
        )
    }

    Column(
        modifier = modifier
            .background(Color(0xFF1E1E1E))
            .padding(16.dp)
    ) {
        Text(
            text = "Filters",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filters) { filter ->
                FilterItem(
                    filter = filter,
                    isSelected = selectedFilter?.name == filter.name,
                    onClick = { onFilterSelected(filter) }
                )
            }
        }
    }
}

@Composable
fun FilterItem(
    filter: VideoFilter,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(70.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(
                    width = if (isSelected) 3.dp else 1.dp,
                    color = if (isSelected) Color(0xFF2196F3) else Color.Gray,
                    shape = RoundedCornerShape(12.dp)
                )
                .background(Color.Gray)
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = filter.name,
            color = if (isSelected) Color(0xFF2196F3) else Color.White,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun AdjustSection(
    brightness: Float,
    contrast: Float,
    saturation: Float,
    onBrightnessChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onSaturationChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color(0xFF1E1E1E))
            .padding(16.dp)
    ) {
        Text(
            text = "Adjustments",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        AdjustSlider(
            label = "Brightness",
            value = brightness,
            onValueChange = onBrightnessChange,
            range = 0.5f..1.5f,
            icon = Icons.Default.WbSunny
        )

        Spacer(Modifier.height(12.dp))

        AdjustSlider(
            label = "Contrast",
            value = contrast,
            onValueChange = onContrastChange,
            range = 0.5f..1.5f,
            icon = Icons.Default.Contrast
        )

        Spacer(Modifier.height(12.dp))

        AdjustSlider(
            label = "Saturation",
            value = saturation,
            onValueChange = onSaturationChange,
            range = 0f..2f,
            icon = Icons.Default.Palette
        )
    }
}

@Composable
fun AdjustSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 14.sp
                )
            }
            Text(
                text = String.format("%.1f", value),
                color = Color.White,
                fontSize = 14.sp
            )
        }

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF2196F3),
                activeTrackColor = Color(0xFF2196F3)
            )
        )
    }
}

@Composable
fun TrimSection(
    duration: Long,
    startTime: Long,
    endTime: Long,
    onStartChange: (Long) -> Unit,
    onEndChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color(0xFF1E1E1E))
            .padding(16.dp)
    ) {
        Text(
            text = "Trim Video",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Text(
            text = "Start: ${formatTime(startTime)} - End: ${formatTime(endTime)}",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 14.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Text("Start Time", color = Color.White, fontSize = 12.sp)
        Slider(
            value = startTime.toFloat(),
            onValueChange = { onStartChange(it.toLong()) },
            valueRange = 0f..duration.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF4CAF50),
                activeTrackColor = Color(0xFF4CAF50)
            )
        )

        Spacer(Modifier.height(12.dp))

        Text("End Time", color = Color.White, fontSize = 12.sp)
        Slider(
            value = endTime.toFloat(),
            onValueChange = { onEndChange(it.toLong()) },
            valueRange = startTime.toFloat()..duration.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFFF44336),
                activeTrackColor = Color(0xFFF44336)
            )
        )
    }
}

@Composable
fun SpeedSection(
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val speeds = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

    Column(
        modifier = modifier
            .background(Color(0xFF1E1E1E))
            .padding(16.dp)
    ) {
        Text(
            text = "Playback Speed",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(speeds) { speedValue ->
                SpeedOption(
                    speed = speedValue,
                    isSelected = speed == speedValue,
                    onClick = { onSpeedChange(speedValue) }
                )
            }
        }
    }
}

@Composable
fun SpeedOption(
    speed: Float,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(CircleShape)
            .background(
                if (isSelected) Color(0xFF2196F3) else Color(0xFF424242)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "${speed}x",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun TextSection(
    texts: List<TextOverlay>,
    onAddText: (TextOverlay) -> Unit,
    onRemoveText: (TextOverlay) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .background(Color(0xFF1E1E1E))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Text Overlays",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Button(
                onClick = { showDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2196F3)
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("Add Text")
            }
        }

        Spacer(Modifier.height(12.dp))

        if (texts.isEmpty()) {
            Text(
                text = "No text overlays added",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 14.sp
            )
        } else {
            texts.forEach { text ->
                TextOverlayItem(
                    text = text,
                    onRemove = { onRemoveText(text) }
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showDialog) {
        AddTextDialog(
            onDismiss = { showDialog = false },
            onAdd = { text ->
                onAddText(text)
                showDialog = false
            }
        )
    }
}

@Composable
fun TextOverlayItem(
    text: TextOverlay,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF424242)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = text.text,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Color: ${text.color}",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            }

            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remove",
                    tint = Color.Red
                )
            }
        }
    }
}

@Composable
fun StickersSection(
    stickers: List<Sticker>,
    onAddSticker: (Sticker) -> Unit,
    onRemoveSticker: (Sticker) -> Unit,
    modifier: Modifier = Modifier
) {
    val availableStickers = remember {
        listOf("❤️", "⭐", "✨", "🔥", "💯", "👍", "😊", "🎉", "🎵", "📷")
    }

    Column(
        modifier = modifier
            .background(Color(0xFF1E1E1E))
            .padding(16.dp)
    ) {
        Text(
            text = "Stickers",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(availableStickers) { emoji ->
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF424242))
                        .clickable {
                            onAddSticker(Sticker(emoji = emoji, x = 0.5f, y = 0.5f))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = emoji,
                        fontSize = 32.sp
                    )
                }
            }
        }
    }
}

@Composable
fun EditorToolbar(
    currentTool: EditorTool,
    onToolSelected: (EditorTool) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(Color(0xFF1E1E1E))
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        EditorTool.values().forEach { tool ->
            EditorToolItem(
                tool = tool,
                isSelected = currentTool == tool,
                onClick = { onToolSelected(tool) }
            )
        }
    }
}

@Composable
fun EditorToolItem(
    tool: EditorTool,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Icon(
            imageVector = when (tool) {
                EditorTool.FILTERS -> Icons.Default.FilterVintage
                EditorTool.ADJUST -> Icons.Default.Tune
                EditorTool.TRIM -> Icons.Default.ContentCut
                EditorTool.SPEED -> Icons.Default.Speed
                EditorTool.TEXT -> Icons.Default.TextFields
                EditorTool.STICKERS -> Icons.Default.EmojiEmotions
                EditorTool.TRANSITIONS -> Icons.Default.Animation
                EditorTool.AUDIO -> Icons.AutoMirrored.Filled.VolumeUp
                EditorTool.CROP -> Icons.Default.Crop
                EditorTool.EFFECTS -> Icons.Default.AutoFixHigh
                EditorTool.COLOR -> Icons.Default.Palette
            },
            contentDescription = tool.name,
            tint = if (isSelected) Color(0xFF2196F3) else Color.White,
            modifier = Modifier.size(28.dp)
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = tool.displayName,
            color = if (isSelected) Color(0xFF2196F3) else Color.White,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun AddTextDialog(
    onDismiss: () -> Unit,
    onAdd: (TextOverlay) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf("White") }
    val colors = listOf("White", "Black", "Red", "Blue", "Green", "Yellow")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Text") },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Enter text") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(16.dp))

                Text("Color:", fontWeight = FontWeight.Bold)

                Spacer(Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(colors) { color ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    when (color) {
                                        "White" -> Color.White
                                        "Black" -> Color.Black
                                        "Red" -> Color.Red
                                        "Blue" -> Color.Blue
                                        "Green" -> Color.Green
                                        "Yellow" -> Color.Yellow
                                        else -> Color.White
                                    }
                                )
                                .border(
                                    2.dp,
                                    if (selectedColor == color) Color(0xFF2196F3) else Color.Gray,
                                    CircleShape
                                )
                                .clickable { selectedColor = color }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (text.isNotBlank()) {
                        onAdd(TextOverlay(text = text, color = selectedColor, x = 0.5f, y = 0.5f))
                    }
                }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun formatTime(millis: Long): String {
    val seconds = millis / 1000
    val minutes = seconds / 60
    val secs = seconds % 60
    return String.format("%d:%02d", minutes, secs)
}
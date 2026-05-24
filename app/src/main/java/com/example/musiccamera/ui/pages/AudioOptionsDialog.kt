// AudioOptionsDialog.kt
package com.example.musiccamera.ui.pages

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun AudioOptionsDialog(
    settings: AudioMixSettings,
    onSettingsChange: (AudioMixSettings) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    var localSettings by remember { mutableStateOf(settings) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF1E1E1E)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Audio Options",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Use original song toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Add Background Music",
                        color = Color.White,
                        fontSize = 16.sp
                    )
                    Switch(
                        checked = localSettings.useOriginalSong,
                        onCheckedChange = {
                            localSettings = localSettings.copy(useOriginalSong = it)
                        }
                    )
                }

                Spacer(Modifier.height(16.dp))

                if (localSettings.useOriginalSong) {
                    // Original Song Volume Slider
                    Text(
                        text = "Music Volume",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Slider(
                        value = localSettings.originalSongVolume,
                        onValueChange = {
                            localSettings = localSettings.copy(originalSongVolume = it)
                        },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFFF4081),
                            activeTrackColor = Color(0xFFFF4081)
                        )
                    )
                    Text(
                        text = "${(localSettings.originalSongVolume * 100).toInt()}%",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(12.dp))

                    // Recorded Audio Volume Slider
                    Text(
                        text = "Recorded Audio Volume",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Slider(
                        value = localSettings.recordedAudioVolume,
                        onValueChange = {
                            localSettings = localSettings.copy(recordedAudioVolume = it)
                        },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF2196F3),
                            activeTrackColor = Color(0xFF2196F3)
                        )
                    )
                    Text(
                        text = "${(localSettings.recordedAudioVolume * 100).toInt()}%",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(16.dp))

                // AI Enhancement Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Enhance Quality",
                            color = Color.White,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "May increase processing time",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = localSettings.enhanceVideo,
                        onCheckedChange = {
                            localSettings = localSettings.copy(enhanceVideo = it)
                        }
                    )
                }

                Spacer(Modifier.height(24.dp))

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            onSettingsChange(localSettings)
                            onConfirm()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4CAF50)
                        )
                    ) {
                        Text("Save Video")
                    }
                }
            }
        }
    }
}
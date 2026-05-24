package com.example.musiccamera.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun TutorialDialog(onDismiss: () -> Unit) {
    var currentPage by remember { mutableStateOf(0) }

    val pages = listOf(
        TutorialPage(
            icon = Icons.Default.Videocam,
            title = "Welcome to Music Camera",
            description = "Record videos with background music from your device. The music plays during recording and is seamlessly added to your video.",
            color = Color(0xFF2196F3)
        ),
        TutorialPage(
            icon = Icons.Default.MusicNote,
            title = "Step 1: Select Music",
            description = "• Tap the Music icon (🎵) on the right side\n" +
                    "• Browse and select a song from your library\n" +
                    "• Or choose 'No Music' for normal recording\n" +
                    "• The selected song will play during recording",
            color = Color(0xFFFF4081)
        ),
        TutorialPage(
            icon = Icons.Default.FiberManualRecord,
            title = "Step 2: Start Recording",
            description = "• Tap the large RED circle button to start recording\n" +
                    "• Your selected music will begin playing\n" +
                    "• The recording timer shows at the top left\n" +
                    "• The 'Now Playing' card shows your music",
            color = Color(0xFFF44336)
        ),
        TutorialPage(
            icon = Icons.Default.Pause,
            title = "Step 3: Pause/Resume (Optional)",
            description = "• While recording, tap PAUSE to pause\n" +
                    "• You can switch cameras while paused\n" +
                    "• Tap PLAY to resume recording\n" +
                    "• Both video and music pause together",
            color = Color(0xFFFFA726)
        ),
        TutorialPage(
            icon = Icons.Default.Stop,
            title = "Step 4: Stop & Preview",
            description = "• Tap the STOP button (red square) when done\n" +
                    "• Your video preview will appear\n" +
                    "• Review your recorded video\n" +
                    "• Choose to Save, Edit, or Retake",
            color = Color(0xFFE91E63)
        ),
        TutorialPage(
            icon = Icons.Default.Edit,
            title = "Step 5: Edit Video (Optional)",
            description = "• Tap EDIT to enhance your video\n" +
                    "• Apply filters, adjust brightness/contrast\n" +
                    "• Trim video, change speed, add text\n" +
                    "• Add stickers and effects\n" +
                    "• Tap Save when finished",
            color = Color(0xFF9C27B0)
        ),
        TutorialPage(
            icon = Icons.Default.Check,
            title = "Step 6: Save Your Video",
            description = "• Tap SAVE to keep your video\n" +
                    "• Video is saved to your gallery\n" +
                    "• Access it from the gallery icon\n" +
                    "• Or find it in your Photos app",
            color = Color(0xFF4CAF50)
        ),
        TutorialPage(
            icon = Icons.Default.VideoLibrary,
            title = "Bonus: Edit Existing Videos",
            description = "• Tap the Video Library icon (right side)\n" +
                    "• Select any video from your phone\n" +
                    "• Apply filters and effects\n" +
                    "• Edit videos not recorded in the app",
            color = Color(0xFF00BCD4)
        ),
        TutorialPage(
            icon = Icons.Default.Settings,
            title = "Additional Features",
            description = "• Flash: Toggle flash on/off (top left)\n" +
                    "• Camera Switch: Flip front/back camera\n" +
                    "• Gallery: View all your videos\n" +
                    "• Settings: Adjust video quality\n" +
                    "• Info: View app information",
            color = Color(0xFF607D8B)
        ),
        TutorialPage(
            icon = Icons.Default.ThumbUp,
            title = "You're Ready!",
            description = "You're all set to create amazing videos with music!\n\n" +
                    "Remember:\n" +
                    "• Select music before recording\n" +
                    "• Pause anytime to switch cameras\n" +
                    "• Edit to make it perfect\n" +
                    "• Have fun creating!",
            color = Color(0xFF4CAF50)
        )
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF212121)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                // Page indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(pages.size) { index ->
                        Box(
                            modifier = Modifier
                                .padding(4.dp)
                                .size(if (index == currentPage) 12.dp else 8.dp)
                                .background(
                                    if (index == currentPage) pages[currentPage].color
                                    else Color.Gray,
                                    CircleShape
                                )
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .background(
                                pages[currentPage].color.copy(alpha = 0.2f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = pages[currentPage].icon,
                            contentDescription = null,
                            tint = pages[currentPage].color,
                            modifier = Modifier.size(60.dp)
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    Text(
                        text = pages[currentPage].title,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = pages[currentPage].description,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                Spacer(Modifier.height(24.dp))

                // Navigation buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentPage > 0) {
                        TextButton(
                            onClick = { currentPage-- }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                tint = Color.White
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Previous", color = Color.White)
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    TextButton(
                        onClick = onDismiss
                    ) {
                        Text("Skip Tutorial", color = Color.White.copy(alpha = 0.7f))
                    }

                    if (currentPage < pages.size - 1) {
                        Button(
                            onClick = { currentPage++ },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = pages[currentPage].color
                            )
                        ) {
                            Text("Next")
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null
                            )
                        }
                    } else {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4CAF50)
                            )
                        ) {
                            Text("Get Started!")
                        }
                    }
                }
            }
        }
    }
}

data class TutorialPage(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val color: Color
)
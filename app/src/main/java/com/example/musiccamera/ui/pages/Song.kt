package com.example.musiccamera.ui.pages



import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val duration: String,
    val uri: Uri?
)
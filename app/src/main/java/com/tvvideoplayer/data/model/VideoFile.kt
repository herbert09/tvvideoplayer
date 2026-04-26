package com.tvvideoplayer.data.model

import android.net.Uri

data class VideoFile(
    val id: Long,
    val uri: Uri,
    val name: String,
    val displayName: String,
    val folderPath: String,
    val folderName: String,
    val duration: Long = 0,
    val size: Long = 0,
    val mimeType: String = "video/mp4",
    val dateAdded: Long = 0,
    val dateModified: Long = 0
)

package com.tvvideoplayer.data.model

data class Playlist(
    val folderName: String,
    val folderPath: String,
    val videos: List<VideoFile>,
    val currentIndex: Int = 0
) {
    val currentVideo: VideoFile?
        get() = videos.getOrNull(currentIndex)

    val hasNext: Boolean
        get() = currentIndex + 1 < videos.size

    val hasPrevious: Boolean
        get() = currentIndex > 0

    val totalCount: Int
        get() = videos.size

    fun next(): Playlist {
        if (!hasNext) return this
        return copy(currentIndex = currentIndex + 1)
    }

    fun previous(): Playlist {
        if (!hasPrevious) return this
        return copy(currentIndex = currentIndex - 1)
    }

    fun jumpTo(index: Int): Playlist {
        if (index !in videos.indices) return this
        return copy(currentIndex = index)
    }
}

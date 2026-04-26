package com.tvvideoplayer.data.scanner

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.MediaStore
import android.provider.DocumentsContract
import com.tvvideoplayer.data.model.VideoFile
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val contentResolver: ContentResolver = context.contentResolver

    private val supportedMimeTypes = setOf(
        "video/mp4",
        "video/x-matroska",
        "video/avi",
        "video/quicktime",
        "video/x-ms-wmv",
        "video/x-msvideo",
        "video/webm",
        "video/3gpp",
        "video/mpeg",
        "video/x-flv",
        "video/mp2t"
    )

    // 扩展名匹配（用于 mimeType 为空时的后备）
    private val supportedExtensions = setOf(
        "mp4", "mkv", "avi", "mov", "wmv", "flv",
        "webm", "3gp", "mpeg", "mpg", "ts", "mts", "m2ts"
    )

    /**
     * 获取所有可移除存储卷（USB 设备）的挂载路径
     */
    fun getUsbStorageVolumes(): List<String> {
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
        val volumes = storageManager.storageVolumes

        return volumes
            .filter { volume -> volume.isRemovable }
            .mapNotNull { volume ->
                // Android 11+ 推荐用 MediaStore 而非直接文件路径
                // 但这里获取路径用于 UI 展示
                volume.directory?.absolutePath
            }
    }

    /**
     * 获取 USB 设备显示名称
     */
    fun getUsbVolumeLabel(path: String): String {
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
        return storageManager.storageVolumes
            .firstOrNull { it.directory?.absolutePath == path }
            ?.let { volume -> volume.getDescription(context) }
            ?.takeIf { it.isNotEmpty() }
            ?: File(path).name
    }

    /**
     * 扫描所有 USB 设备中的视频文件
     * 使用 MediaStore 查询 + 按路径过滤
     */
    fun scanAllUsbVideos(): List<VideoFile> {
        val usbPaths = getUsbStorageVolumes()
        if (usbPaths.isEmpty()) return emptyList()

        val allVideos = scanAllVideos()
        return allVideos.filter { video ->
            usbPaths.any { path -> video.folderPath.startsWith(path) }
        }
    }

    /**
     * 扫描指定 USB 设备路径下的视频
     */
    fun scanVideosInPath(volumePath: String): List<VideoFile> {
        val allVideos = scanAllVideos()
        return allVideos.filter { video ->
            video.folderPath.startsWith(volumePath)
        }
    }

    /**
     * 扫描全部视频文件
     */
    private fun scanAllVideos(): List<VideoFile> {
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DATE_MODIFIED
        )

        val selection = "${MediaStore.Video.Media.MIME_TYPE} != ? AND " +
                "${MediaStore.Video.Media.SIZE} > ?"
        val selectionArgs = arrayOf("", "0")

        val collectionUri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val videos = mutableListOf<VideoFile>()

        contentResolver.query(
            collectionUri,
            projection,
            selection,
            selectionArgs,
            "${MediaStore.Video.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
            val displayNameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val mimeTypeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val dateModifiedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val path = cursor.getString(dataCol) ?: continue
                val mimeType = cursor.getString(mimeTypeCol) ?: ""

                // 过滤不支持的格式
                if (!isSupported(path, mimeType)) continue

                val displayName = cursor.getString(displayNameCol) ?: ""
                val title = cursor.getString(titleCol) ?: displayName
                val duration = cursor.getLong(durationCol)
                val size = cursor.getLong(sizeCol)
                val dateAdded = cursor.getLong(dateAddedCol)
                val dateModified = cursor.getLong(dateModifiedCol)

                val file = File(path)
                val folderPath = file.parent ?: ""
                val folderName = File(folderPath).name

                val videoFile = VideoFile(
                    id = id,
                    uri = Uri.fromFile(file),
                    name = title,
                    displayName = displayName,
                    folderPath = folderPath,
                    folderName = folderName,
                    duration = duration,
                    size = size,
                    mimeType = mimeType.ifEmpty { "video/mp4" },
                    dateAdded = dateAdded,
                    dateModified = dateModified
                )
                videos.add(videoFile)
            }
        }

        return videos
    }

    /**
     * 按文件夹分组
     */
    fun groupByFolder(videos: List<VideoFile>): Map<String, List<VideoFile>> {
        return videos.groupBy { it.folderPath }
            .mapKeys { (_, videoList) -> videoList.first().folderName }
    }

    /**
     * 获取指定文件夹内所有视频（按文件名排序以形成正确的剧集顺序）
     */
    fun getVideosByFolder(videos: List<VideoFile>, folderPath: String): List<VideoFile> {
        return videos.filter { it.folderPath == folderPath }
            .sortedWith { a, b -> naturalOrderComparator.compare(a.displayName, b.displayName) }
    }

    private fun isSupported(path: String, mimeType: String): Boolean {
        if (mimeType.isNotEmpty()) {
            return supportedMimeTypes.contains(mimeType.lowercase())
        }
        val ext = path.substringAfterLast('.', "").lowercase()
        return supportedExtensions.contains(ext)
    }

    /**
     * 自然排序比较器（"第1集" < "第2集" < "第10集"）
     */
    private val naturalOrderComparator = Comparator<String> { a, b ->
        val regex = Regex("""(\d+)""")
        val partsA = regex.split(a)
        val partsB = regex.split(b)
        val numsA = regex.findAll(a).map { it.value.toIntOrNull() ?: 0 }.toList()
        val numsB = regex.findAll(b).map { it.value.toIntOrNull() ?: 0 }.toList()

        var result = 0
        for (i in 0 until maxOf(partsA.size, partsB.size)) {
            val textA = partsA.getOrElse(i) { "" }
            val textB = partsB.getOrElse(i) { "" }
            result = textA.compareTo(textB, ignoreCase = true)
            if (result != 0) return@Comparator result

            val numA = numsA.getOrElse(i) { 0 }
            val numB = numsB.getOrElse(i) { 0 }
            if (numA != numB) return@Comparator numA.compareTo(numB)
        }
        result
    }
}

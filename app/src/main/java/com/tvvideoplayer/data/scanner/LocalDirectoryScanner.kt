package com.tvvideoplayer.data.scanner

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import com.tvvideoplayer.data.model.VideoFile
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalDirectoryScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val contentResolver: ContentResolver = context.contentResolver

    private val videoExtensions = setOf(
        "mp4", "mkv", "avi", "mov", "wmv", "flv",
        "webm", "3gp", "mpeg", "mpg", "ts", "mts", "m2ts"
    )

    private val audioExtensions = setOf(
        "mp3", "aac", "flac", "wav", "ogg", "wma", "m4a", "opus", "aiff", "alac", "amr", "midi", "mid"
    )

    private val projection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED
    )

    /**
     * 递归扫描指定目录及其所有子目录中的视频文件
     * @param treeUri SAF tree URI
     * @return Map<文件夹标识, List<VideoFile>> key 为目录的 document URI（唯一）
     */
    fun scanDirectory(treeUri: Uri): Map<String, List<VideoFile>> {
        val result = mutableMapOf<String, List<VideoFile>>()
        try {
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            scanRecursive(treeUri, treeDocId, result)
            Log.d(TAG, "scanDirectory: found ${result.values.sumOf { it.size }} videos in ${result.size} folders")
        } catch (e: Exception) {
            Log.e(TAG, "scanDirectory failed for $treeUri", e)
        }
        return result
    }

    private fun scanRecursive(
        treeUri: Uri,
        parentDocId: String,
        result: MutableMap<String, List<VideoFile>>
    ) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val subDirs = mutableListOf<String>() // docIds of subdirectories
        val videos = mutableListOf<VideoFile>()

        queryDocuments(childrenUri) { cursor ->
            val docId = cursor.getString(INDEX_DOC_ID) ?: return@queryDocuments
            val displayName = cursor.getString(INDEX_NAME) ?: ""
            val mimeType = cursor.getString(INDEX_MIME) ?: ""
            val size = cursor.getLong(INDEX_SIZE)
            val lastModified = cursor.getLong(INDEX_LAST_MODIFIED)

            if (isDirectory(mimeType)) {
                subDirs.add(docId)
            } else if (isVideoFile(displayName, mimeType)) {
                val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                val folderName = extractDisplayName(parentDocId)
                val folderUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
                videos.add(createVideoFile(
                    uri = fileUri,
                    displayName = displayName,
                    folderName = folderName,
                    folderPath = folderUri.toString(),
                    mimeType = mimeType.ifEmpty { inferMimeType(displayName) },
                    size = size,
                    lastModified = lastModified
                ))
            }
        }

        // 当前目录有视频文件则加入结果
        if (videos.isNotEmpty()) {
            val folderUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            result[folderUri.toString()] = videos.sortedWith(naturalOrderComparator)
        }

        // 递归扫描子目录
        for (subDocId in subDirs) {
            scanRecursive(treeUri, subDocId, result)
        }
    }

    private fun queryDocuments(uri: Uri, block: (Cursor) -> Unit) {
        contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                block(cursor)
            }
        } ?: Log.w(TAG, "queryDocuments returned null cursor for $uri")
    }

    private fun extractDisplayName(docId: String): String {
        // docId 格式: "primary:DCIM/Camera/2024" → "Camera/2024"
        val path = docId.substringAfter(':')
        return path.substringAfterLast('/').ifEmpty { path.ifEmpty { "视频" } }
    }

    private fun isDirectory(mimeType: String): Boolean {
        return DocumentsContract.Document.MIME_TYPE_DIR == mimeType
    }

    private fun createVideoFile(
        uri: Uri,
        displayName: String,
        folderName: String,
        folderPath: String,
        mimeType: String,
        size: Long,
        lastModified: Long
    ): VideoFile {
        val name = displayName.substringBeforeLast('.', displayName)
        return VideoFile(
            id = uri.toString().hashCode().toLong(),
            uri = uri,
            name = name,
            displayName = name,
            folderPath = folderPath,
            folderName = folderName,
            duration = 0L,
            size = size,
            mimeType = mimeType,
            dateAdded = lastModified,
            dateModified = lastModified
        )
    }

    private fun isVideoFile(name: String, mimeType: String): Boolean {
        // 明确排除音频
        if (mimeType.startsWith("audio/")) return false
        if (mimeType.isNotEmpty() && mimeType.startsWith("video/")) return true
        // MIME 为空时按扩展名判断
        val ext = name.substringAfterLast('.', "").lowercase()
        if (audioExtensions.contains(ext)) return false
        return videoExtensions.contains(ext)
    }

    private fun inferMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "mp4" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "avi" -> "video/avi"
            "mov" -> "video/quicktime"
            "wmv" -> "video/x-ms-wmv"
            "webm" -> "video/webm"
            "3gp" -> "video/3gpp"
            "mpeg", "mpg" -> "video/mpeg"
            "ts" -> "video/mp2t"
            else -> "video/mp4"
        }
    }

    private val naturalOrderComparator = Comparator<VideoFile> { a, b ->
        val regex = Regex("""(\d+)""")
        val nameA = a.displayName
        val nameB = b.displayName
        val partsA = regex.split(nameA)
        val partsB = regex.split(nameB)
        val numsA = regex.findAll(nameA).map { it.value.toIntOrNull() ?: 0 }.toList()
        val numsB = regex.findAll(nameB).map { it.value.toIntOrNull() ?: 0 }.toList()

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

    companion object {
        private const val TAG = "LocalDirScanner"
        private const val INDEX_DOC_ID = 0
        private const val INDEX_NAME = 1
        private const val INDEX_MIME = 2
        private const val INDEX_SIZE = 3
        private const val INDEX_LAST_MODIFIED = 4
    }
}

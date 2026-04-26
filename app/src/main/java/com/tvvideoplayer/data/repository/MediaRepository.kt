package com.tvvideoplayer.data.repository

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import com.tvvideoplayer.data.model.VideoFile
import com.tvvideoplayer.data.scanner.LocalDirectoryScanner
import com.tvvideoplayer.data.scanner.MediaScanner
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaRepository @Inject constructor(
    private val mediaScanner: MediaScanner,
    private val localDirectoryScanner: LocalDirectoryScanner,
    @ApplicationContext private val context: Context
) {
    private val contentResolver: ContentResolver = context.contentResolver
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _usbVolumes = MutableStateFlow<List<UsbVolume>>(emptyList())
    val usbVolumes: StateFlow<List<UsbVolume>> = _usbVolumes.asStateFlow()

    private val _allVideos = MutableStateFlow<List<VideoFile>>(emptyList())
    val allVideos: StateFlow<List<VideoFile>> = _allVideos.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    // USB 扫描的文件夹映射
    private val _usbFolderMap = MutableStateFlow<Map<String, List<VideoFile>>>(emptyMap())

    // 本地目录扫描的文件夹映射
    private val _localFolderMap = MutableStateFlow<Map<String, List<VideoFile>>>(emptyMap())

    // 合并后的文件夹映射
    private val _folderMap = MutableStateFlow<Map<String, List<VideoFile>>>(emptyMap())
    val folderMap: StateFlow<Map<String, List<VideoFile>>> = _folderMap.asStateFlow()

    // 已添加的本地目录 URI 列表
    private val _localDirectoryUris = MutableStateFlow<List<String>>(emptyList())
    val localDirectoryUris: StateFlow<List<String>> = _localDirectoryUris.asStateFlow()

    data class UsbVolume(
        val path: String,
        val label: String
    )

    init {
        loadPersistedDirectories()
    }

    /**
     * 从 SharedPreferences 加载已保存的目录 URI
     */
    private fun loadPersistedDirectories() {
        val uris = prefs.getStringSet(KEY_LOCAL_DIRECTORY_URIS, emptySet())?.toList() ?: emptyList()
        _localDirectoryUris.value = uris
    }

    /**
     * 添加本地目录（每次调用都会重新扫描）
     */
    suspend fun addLocalDirectory(uri: Uri) {
        withContext(Dispatchers.IO) {
            val uriString = uri.toString()
            val isNew = !_localDirectoryUris.value.contains(uriString)

            if (isNew) {
                // 获取持久化读取权限
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (e: SecurityException) {
                    // 权限获取失败，继续（某些 provider 可能不支持）
                }

                // 保存到 SharedPreferences
                val newUris = _localDirectoryUris.value + uriString
                _localDirectoryUris.value = newUris
                prefs.edit().putStringSet(KEY_LOCAL_DIRECTORY_URIS, newUris.toSet()).apply()
            }

            // 始终重新扫描（即使目录已存在）
            scanSingleDirectory(uri)
        }
    }

    /**
     * 扫描单个目录，先移除旧结果再合并新结果
     */
    private suspend fun scanSingleDirectory(uri: Uri) {
        val uriString = uri.toString()

        // 移除该 URI 的旧扫描结果
        _localFolderMap.value = _localFolderMap.value.filterKeys { key ->
            !key.startsWith(uriString)
        }
        _allVideos.value = _allVideos.value.filter { video ->
            !video.folderPath.startsWith(uriString)
        }

        // 执行新扫描
        val localFolders = localDirectoryScanner.scanDirectory(uri)
        val localVideos = mutableListOf<VideoFile>()

        val mergedLocalFolders = _localFolderMap.value.toMutableMap()
        mergedLocalFolders.putAll(localFolders)
        _localFolderMap.value = mergedLocalFolders

        localFolders.values.forEach { videos ->
            localVideos.addAll(videos)
        }

        _allVideos.value = _allVideos.value + localVideos
        recomputeFolderMap()
    }

    /**
     * 移除本地目录
     */
    suspend fun removeLocalDirectory(uriString: String) {
        withContext(Dispatchers.IO) {
            val uri = Uri.parse(uriString)

            // 释放权限
            try {
                contentResolver.releasePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: SecurityException) {
                // 忽略
            }

            // 从 SharedPreferences 移除
            val newUris = _localDirectoryUris.value - uriString
            _localDirectoryUris.value = newUris
            prefs.edit().putStringSet(KEY_LOCAL_DIRECTORY_URIS, newUris.toSet()).apply()

            // 重新扫描剩余的目录
            rescanLocalDirectories()
        }
    }

    /**
     * 重新扫描所有本地目录
     */
    private suspend fun rescanLocalDirectories() {
        withContext(Dispatchers.IO) {
            _localFolderMap.value = emptyMap()
            _allVideos.value = _allVideos.value.filter { video ->
                // 保留非本地目录的视频（USB 扫描的）
                !_localDirectoryUris.value.any { uriString ->
                    video.folderPath.startsWith(uriString)
                }
            }

            val allLocalVideos = mutableListOf<VideoFile>()
            val allLocalFolders = mutableMapOf<String, List<VideoFile>>()

            for (uriString in _localDirectoryUris.value) {
                val uri = Uri.parse(uriString)
                val localFolders = localDirectoryScanner.scanDirectory(uri)
                allLocalFolders.putAll(localFolders)
                localFolders.values.forEach { videos ->
                    allLocalVideos.addAll(videos)
                }
            }

            _localFolderMap.value = allLocalFolders
            _allVideos.value = _allVideos.value + allLocalVideos
            recomputeFolderMap()
        }
    }

    /**
     * 重新扫描本地目录（公共方法，供 ViewModel 调用）
     */
    suspend fun refreshLocalDirectories() {
        rescanLocalDirectories()
    }

    /**
     * 合并 USB 和本地文件夹映射
     */
    private fun recomputeFolderMap() {
        _folderMap.value = _usbFolderMap.value + _localFolderMap.value
    }

    /**
     * 全量扫描 USB 设备
     */
    suspend fun refreshScan(): List<VideoFile> = withContext(Dispatchers.IO) {
        _isScanning.value = true

        // 更新 USB 卷列表
        val paths = mediaScanner.getUsbStorageVolumes()
        _usbVolumes.value = paths.map { path ->
            UsbVolume(
                path = path,
                label = mediaScanner.getUsbVolumeLabel(path)
            )
        }

        // 扫描所有 USB 视频
        val usbVideos = mediaScanner.scanAllUsbVideos()
        val grouped = mediaScanner.groupByFolder(usbVideos)
        _usbFolderMap.value = grouped

        // 合并到总视频列表（保留本地视频）
        val localVideos = _allVideos.value.filter { video ->
            _localDirectoryUris.value.any { uriString ->
                video.folderPath.startsWith(uriString)
            }
        }
        _allVideos.value = usbVideos + localVideos

        // 合并文件夹映射
        recomputeFolderMap()

        _isScanning.value = false
        usbVideos + localVideos
    }

    /**
     * 获取指定文件夹的视频列表（排序后）
     */
    fun getVideosInFolder(folderPath: String): List<VideoFile> {
        // 先从 USB 扫描结果查找
        val usbVideos = mediaScanner.getVideosByFolder(_allVideos.value, folderPath)
        if (usbVideos.isNotEmpty()) {
            return usbVideos.sortedWith { a, b ->
                naturalOrderComparator.compare(a.displayName, b.displayName)
            }
        }

        // 从本地扫描结果查找
        val localVideos = _localFolderMap.value[folderPath]
        if (localVideos != null) {
            return localVideos.sortedWith { a, b ->
                naturalOrderComparator.compare(a.displayName, b.displayName)
            }
        }

        return emptyList()
    }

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

    companion object {
        private const val PREFS_NAME = "tv_video_player_prefs"
        private const val KEY_LOCAL_DIRECTORY_URIS = "local_directory_uris"
    }
}

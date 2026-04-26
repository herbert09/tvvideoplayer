package com.tvvideoplayer.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvvideoplayer.data.model.VideoFile
import com.tvvideoplayer.data.repository.MediaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FolderInfo(
    val name: String,
    val path: String,
    val videoCount: Int
)

@HiltViewModel
class MediaViewModel @Inject constructor(
    private val repository: MediaRepository
) : ViewModel() {

    val isScanning: StateFlow<Boolean> = repository.isScanning

    private val _isLocalScanning = MutableStateFlow(false)
    val isLocalScanning: StateFlow<Boolean> = _isLocalScanning.asStateFlow()

    /**
     * 文件夹列表：Map<folderName, List<VideoFile>>
     */
    val folderMap: StateFlow<Map<String, List<VideoFile>>> = repository.folderMap

    /**
     * 处理过的文件夹信息列表（用于 UI 展示）
     */
    val folderList: StateFlow<List<FolderInfo>> = repository.folderMap
        .map { folderMap ->
            folderMap.map { (folderPath, videos) ->
                val folderName = videos.firstOrNull()?.folderName ?: folderPath
                FolderInfo(
                    name = folderName,
                    path = folderPath,
                    videoCount = videos.size
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * 所有视频列表
     */
    val allVideos: StateFlow<List<VideoFile>> = repository.allVideos

    /**
     * 已添加的本地目录 URI 列表
     */
    val localDirectoryUris: StateFlow<List<String>> = repository.localDirectoryUris

    init {
        refresh()
        // 自动重新扫描已持久化的本地目录
        viewModelScope.launch {
            repository.refreshLocalDirectories()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            repository.refreshScan()
        }
    }

    /**
     * 添加本地目录
     */
    fun addLocalDirectory(uri: Uri) {
        viewModelScope.launch {
            _isLocalScanning.value = true
            try {
                repository.addLocalDirectory(uri)
            } catch (e: Exception) {
                Log.e("MediaViewModel", "添加本地目录失败", e)
            } finally {
                _isLocalScanning.value = false
            }
        }
    }

    /**
     * 移除本地目录
     */
    fun removeLocalDirectory(uriString: String) {
        viewModelScope.launch {
            repository.removeLocalDirectory(uriString)
        }
    }

    /**
     * 获取指定文件夹内的视频列表
     */
    fun getVideosInFolder(folderPath: String): List<VideoFile> {
        return repository.getVideosInFolder(folderPath)
    }
}

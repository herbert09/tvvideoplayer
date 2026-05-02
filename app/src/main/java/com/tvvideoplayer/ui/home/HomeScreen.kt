package com.tvvideoplayer.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvvideoplayer.ui.components.FolderCard
import com.tvvideoplayer.viewmodel.FolderInfo
import com.tvvideoplayer.viewmodel.MediaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MediaViewModel,
    onFolderClick: (folderPath: String, folderName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val folders by viewModel.folderList.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val isLocalScanning by viewModel.isLocalScanning.collectAsState()
    val localUris by viewModel.localDirectoryUris.collectAsState()

    var folderToDelete by remember { mutableStateOf<FolderInfo?>(null) }

    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600
    val padding = if (isWideScreen) 32.dp else 16.dp
    val titleSize = if (isWideScreen) 28.sp else 22.sp
    val gridMinSize = if (isWideScreen) 220.dp else 120.dp

    val directoryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let { viewModel.addLocalDirectory(it) }
    }

    // 删除确认对话框
    folderToDelete?.let { folder ->
        val rootUri = localUris.firstOrNull { folder.path.startsWith(it) }
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            title = { Text("删除目录", color = Color.White) },
            text = { Text("确认删除本地目录及其所有子文件夹？", color = Color(0xFFCCCCCC)) },
            containerColor = Color(0xFF2D2D2D),
            confirmButton = {
                TextButton(
                    onClick = {
                        rootUri?.let { viewModel.removeLocalDirectory(it) }
                        folderToDelete = null
                    }
                ) {
                    Text("删除", color = Color(0xFFEF5350))
                }
            },
            dismissButton = {
                TextButton(onClick = { folderToDelete = null }) {
                    Text("取消", color = Color(0xFFAAAAAA))
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(padding)
    ) {
        // 标题行
        Text(
            text = "我的视频",
            color = Color.White,
            fontSize = titleSize
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (isScanning) {
            Text(
                text = "正在扫描 USB 设备...",
                color = Color(0xFFAAAAAA),
                fontSize = 18.sp
            )
        } else if (isLocalScanning) {
            Text(
                text = "正在扫描本地目录...",
                color = Color(0xFFAAAAAA),
                fontSize = 18.sp
            )
        } else if (folders.isEmpty()) {
            Column {
                Text(
                    text = "未找到视频文件，请插入 USB 设备或添加本地目录",
                    color = Color(0xFF888888),
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                // 空状态时显示添加目录按钮
                Button(
                    onClick = { directoryPickerLauncher.launch(null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isWideScreen) 64.dp else 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1A73E8),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "+ 添加本地目录",
                        fontSize = if (isWideScreen) 18.sp else 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "提示：点击上方按钮可以扫描设备内部存储中的视频文件夹",
                    color = Color(0xFF666666),
                    fontSize = if (isWideScreen) 14.sp else 12.sp
                )
            }
        } else {
            // LazyVerticalGrid 包含文件夹 + 添加目录按钮
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = gridMinSize),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isWideScreen) 16.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (isWideScreen) 16.dp else 8.dp)
            ) {
                // 第一个 item 是添加目录卡片
                item {
                    Card(
                        onClick = { directoryPickerLauncher.launch(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isWideScreen) 100.dp else 80.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF2D2D2D)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "+ 添加本地目录",
                                color = Color.White,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "扫描本地存储中的视频",
                                color = Color(0xFF888888),
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // 文件夹列表
                items(folders) { folder ->
                    val isLocal = localUris.any { folder.path.startsWith(it) }
                    FolderCard(
                        folderName = folder.name,
                        videoCount = folder.videoCount,
                        onClick = { onFolderClick(folder.path, folder.name) },
                        onLongClick = if (isLocal) {
                            { folderToDelete = folder }
                        } else null
                    )
                }
            }
        }
    }
}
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvvideoplayer.ui.components.FolderCard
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

    val directoryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let { viewModel.addLocalDirectory(it) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp)
    ) {
        // 标题行
        Text(
            text = "我的视频",
            color = Color.White,
            fontSize = 28.sp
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
                        .height(64.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1A73E8),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "+ 添加本地目录",
                        fontSize = 18.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "提示：点击上方按钮可以扫描设备内部存储中的视频文件夹",
                    color = Color(0xFF666666),
                    fontSize = 14.sp
                )
            }
        } else {
            // LazyVerticalGrid 包含文件夹 + 添加目录按钮
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 220.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 第一个 item 是添加目录卡片
                item {
                    Card(
                        onClick = { directoryPickerLauncher.launch(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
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
                    FolderCard(
                        folderName = folder.name,
                        videoCount = folder.videoCount,
                        onClick = { onFolderClick(folder.path, folder.name) }
                    )
                }
            }
        }
    }
}
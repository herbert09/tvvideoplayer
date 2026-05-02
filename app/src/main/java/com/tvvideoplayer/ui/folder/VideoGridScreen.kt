package com.tvvideoplayer.ui.folder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalConfiguration
import com.tvvideoplayer.data.model.VideoFile
import com.tvvideoplayer.ui.components.VideoCard
import com.tvvideoplayer.viewmodel.MediaViewModel

@Composable
fun VideoGridScreen(
    viewModel: MediaViewModel,
    folderPath: String,
    folderName: String,
    onVideoClick: (List<VideoFile>, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val videos = viewModel.getVideosInFolder(folderPath)
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600
    val padding = if (isWideScreen) 32.dp else 16.dp
    val titleSize = if (isWideScreen) 28.sp else 22.sp
    val gridMinSize = if (isWideScreen) 260.dp else 140.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(padding)
    ) {
        Text(
            text = folderName,
            color = Color.White,
            fontSize = titleSize
        )

        if (videos.isEmpty()) {
            Text(
                text = "该文件夹没有视频文件",
                color = Color(0xFF888888),
                fontSize = if (isWideScreen) 18.sp else 14.sp,
                modifier = Modifier.padding(top = 24.dp)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = gridMinSize),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 16.dp),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isWideScreen) 16.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (isWideScreen) 16.dp else 8.dp)
            ) {
                items(videos) { video ->
                    val index = videos.indexOf(video)
                    VideoCard(
                        video = video,
                        isFocused = false,
                        onClick = { onVideoClick(videos, index) }
                    )
                }
            }
        }
    }
}

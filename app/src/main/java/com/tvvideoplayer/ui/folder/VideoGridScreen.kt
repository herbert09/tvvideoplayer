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
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.tvvideoplayer.data.model.VideoFile
import com.tvvideoplayer.ui.components.VideoCard
import com.tvvideoplayer.viewmodel.MediaViewModel

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun VideoGridScreen(
    viewModel: MediaViewModel,
    folderPath: String,
    folderName: String,
    onVideoClick: (List<VideoFile>, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val videos = viewModel.getVideosInFolder(folderPath)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp)
    ) {
        Text(
            text = folderName,
            color = Color.White,
            fontSize = 28.sp
        )

        if (videos.isEmpty()) {
            Text(
                text = "该文件夹没有视频文件",
                color = Color(0xFF888888),
                fontSize = 18.sp,
                modifier = Modifier.padding(top = 24.dp)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 260.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 16.dp),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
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

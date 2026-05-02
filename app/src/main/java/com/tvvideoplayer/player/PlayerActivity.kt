package com.tvvideoplayer.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import com.tvvideoplayer.data.model.VideoFile
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit

class PlayerActivity : ComponentActivity() {

    companion object {
        private const val EXTRA_VIDEO_URIS = "video_uris"
        private const val EXTRA_VIDEO_NAMES = "video_names"
        private const val EXTRA_CURRENT_INDEX = "current_index"

        fun createIntent(
            context: Context,
            videos: List<VideoFile>,
            startIndex: Int
        ): Intent {
            val uris = videos.map { it.uri.toString() }.toTypedArray()
            val names = videos.map { it.displayName }.toTypedArray()
            return Intent(context, PlayerActivity::class.java).apply {
                putExtra(EXTRA_VIDEO_URIS, uris)
                putExtra(EXTRA_VIDEO_NAMES, names)
                putExtra(EXTRA_CURRENT_INDEX, startIndex)
            }
        }
    }

    private var keyEventListener: ((KeyEvent) -> Boolean)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        val videoUris = intent.getStringArrayExtra(EXTRA_VIDEO_URIS) ?: emptyArray()
        val videoNames = intent.getStringArrayExtra(EXTRA_VIDEO_NAMES) ?: emptyArray()
        val startIndex = intent.getIntExtra(EXTRA_CURRENT_INDEX, 0)

        setContent {
            PlayerScreen(
                videoUris = videoUris.map { Uri.parse(it) },
                videoNames = videoNames.toList(),
                startIndex = startIndex,
                onFinish = { finish() },
                onKeyEventListenerSetter = { listener -> keyEventListener = listener }
            )
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return keyEventListener?.invoke(KeyEvent(keyCode, 0)) == true
                || super.onKeyDown(keyCode, event)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    videoUris: List<Uri>,
    videoNames: List<String>,
    startIndex: Int,
    onFinish: () -> Unit,
    onKeyEventListenerSetter: ((KeyEvent) -> Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    var currentIndex by remember { mutableIntStateOf(startIndex) }
    var isPlaying by remember { mutableStateOf(true) }
    var showControls by remember { mutableStateOf(true) }
    var showEpisodeList by remember { mutableStateOf(false) }
    var playbackPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }

    // 控制栏自动隐藏
    LaunchedEffect(showControls, showEpisodeList) {
        if (showControls && !showEpisodeList) {
            delay(5000)
            showControls = false
        }
    }

    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    // 监听播放器事件
    LaunchedEffect(player) {
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    val nextIndex = currentIndex + 1
                    if (nextIndex < videoUris.size) {
                        currentIndex = nextIndex
                        player.seekTo(nextIndex, 0)
                        player.play()
                    }
                }
                isPlaying = player.playWhenReady && player.playbackState == Player.STATE_READY
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        })
    }

    // 加载当前视频
    LaunchedEffect(currentIndex) {
        if (currentIndex < videoUris.size) {
            val mediaItems = videoUris.map { uri -> MediaItem.fromUri(uri) }
            player.setMediaItems(mediaItems, currentIndex, 0)
            player.prepare()
            player.play()
            showControls = true
        }
    }

    // 定期更新进度
    LaunchedEffect(isPlaying) {
        while (isPlaying && currentIndex < videoUris.size) {
            playbackPosition = player.currentPosition
            duration = player.duration
            delay(500)
        }
    }

    DisposableEffect(Unit) {
        onDispose { player.release() }
    }

    // 注册按键监听
    DisposableEffect(Unit) {
        val listener = fun(keyEvent: KeyEvent): Boolean {
            return when (keyEvent.keyCode) {
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_MENU -> {
                    if (showEpisodeList) {
                        showEpisodeList = false
                    } else {
                        showControls = !showControls
                    }
                    true
                }
                KeyEvent.KEYCODE_DPAD_UP -> {
                    if (showControls && !showEpisodeList) {
                        showEpisodeList = true
                        true
                    } else {
                        showControls = true
                        false
                    }
                }
                KeyEvent.KEYCODE_BACK -> {
                    if (showEpisodeList) {
                        showEpisodeList = false
                        true
                    } else if (showControls) {
                        showControls = false
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }
        onKeyEventListenerSetter(listener)
        onDispose { onKeyEventListenerSetter { false } }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // 视频渲染（点击切换控制栏）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable {
                    if (showEpisodeList) {
                        showEpisodeList = false
                    } else {
                        showControls = !showControls
                    }
                }
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val exoPlayer = player
                    PlayerView(ctx).apply {
                        this.player = exoPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        keepScreenOn = true
                    }
                }
            )
        }

        // 控制覆盖层
        AnimatedVisibility(
            visible = showControls && !showEpisodeList,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            PlayerControlsOverlay(
                currentIndex = currentIndex,
                totalCount = videoUris.size,
                currentName = videoNames.getOrElse(currentIndex) { "" },
                playbackPosition = playbackPosition,
                duration = duration,
                isPlaying = isPlaying,
                hasNext = currentIndex + 1 < videoUris.size,
                hasPrevious = currentIndex > 0,
                onTogglePlay = {
                    if (isPlaying) player.pause() else player.play()
                },
                onNext = {
                    if (currentIndex + 1 < videoUris.size) currentIndex++
                },
                onPrevious = {
                    if (currentIndex > 0) currentIndex--
                },
                onSeekForward = {
                    val newPos = (player.currentPosition + 15000).coerceAtMost(player.duration)
                    player.seekTo(newPos)
                },
                onSeekBackward = {
                    val newPos = (player.currentPosition - 10000).coerceAtLeast(0)
                    player.seekTo(newPos)
                },
                onToggleEpisodeList = { showEpisodeList = !showEpisodeList },
                onFinish = onFinish
            )
        }

        // 选集面板
        AnimatedVisibility(
            visible = showEpisodeList,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            EpisodeListPanel(
                videoNames = videoNames,
                currentIndex = currentIndex,
                onSelectEpisode = { index ->
                    currentIndex = index
                    showEpisodeList = false
                    showControls = false
                },
                onDismiss = { showEpisodeList = false }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerControlsOverlay(
    currentIndex: Int,
    totalCount: Int,
    currentName: String,
    playbackPosition: Long,
    duration: Long,
    isPlaying: Boolean,
    hasNext: Boolean,
    hasPrevious: Boolean,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekForward: () -> Unit,
    onSeekBackward: () -> Unit,
    onToggleEpisodeList: () -> Unit,
    onFinish: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600
    val horizontalPadding = if (isWideScreen) 32.dp else 16.dp
    val buttonSpacing = if (isWideScreen) 16.dp else 8.dp
    val primarySpacing = if (isWideScreen) 24.dp else 12.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = if (isWideScreen) 24.dp else 12.dp)
        ) {
            Text(
                text = currentName,
                color = Color.White,
                fontSize = if (isWideScreen) 16.sp else 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatTime(playbackPosition),
                    color = Color.White,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(Color.Gray.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
                ) {
                    val progress = if (duration > 0) playbackPosition.toFloat() / duration else 0f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(4.dp)
                            .background(Color(0xFF1A73E8), RoundedCornerShape(2.dp))
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatTime(duration),
                    color = Color.White,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvButton(text = "选集", onClick = onToggleEpisodeList, compact = !isWideScreen)
                Spacer(modifier = Modifier.width(buttonSpacing))
                TvButton(
                    text = if (hasPrevious) "<< 上一集" else "",
                    enabled = hasPrevious,
                    onClick = onPrevious,
                    compact = !isWideScreen
                )
                Spacer(modifier = Modifier.width(buttonSpacing))
                TvButton(text = "<< 10s", onClick = onSeekBackward, compact = !isWideScreen)
                Spacer(modifier = Modifier.width(primarySpacing))
                TvButton(
                    text = if (isPlaying) "暂停" else "播放",
                    isPrimary = true,
                    onClick = onTogglePlay,
                    compact = !isWideScreen
                )
                Spacer(modifier = Modifier.width(primarySpacing))
                TvButton(text = "10s >>", onClick = onSeekForward, compact = !isWideScreen)
                Spacer(modifier = Modifier.width(buttonSpacing))
                TvButton(
                    text = if (hasNext) "下一集 >>" else "",
                    enabled = hasNext,
                    onClick = onNext,
                    compact = !isWideScreen
                )
                Spacer(modifier = Modifier.width(buttonSpacing))
                TvButton(text = "退出", onClick = onFinish, compact = !isWideScreen)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${currentIndex + 1} / $totalCount",
                color = Color(0xFFAAAAAA),
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TvButton(
    text: String,
    enabled: Boolean = true,
    isPrimary: Boolean = false,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    if (text.isEmpty()) return

    val bgColor = if (isPrimary) Color(0xFF1A73E8) else Color(0xCCFFFFFF)
    val textColor = if (isPrimary) Color.White else Color.Black

    Button(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        modifier = Modifier.height(if (compact) 36.dp else 44.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bgColor,
            disabledContainerColor = Color(0x33FFFFFF),
            contentColor = textColor,
            disabledContentColor = Color(0x66FFFFFF)
        ),
        shape = RoundedCornerShape(if (compact) 18.dp else 22.dp)
    ) {
        Text(
            text = text,
            fontSize = if (isPrimary) (if (compact) 16.sp else 18.sp) else (if (compact) 12.sp else 14.sp),
            fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodeListPanel(
    videoNames: List<String>,
    currentIndex: Int,
    onSelectEpisode: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = currentIndex)

    LaunchedEffect(currentIndex) {
        listState.animateScrollToItem(currentIndex)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(if (isWideScreen) 0.6f else 0.85f)
                .background(Color(0xFF1A1A1A), RoundedCornerShape(12.dp))
                .padding(16.dp)
        ) {
            Text(
                text = "选集",
                color = Color.White,
                fontSize = if (isWideScreen) 22.sp else 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isWideScreen) 400.dp else 320.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(videoNames) { index, name ->
                    val isCurrent = index == currentIndex
                    val bgColor = if (isCurrent) Color(0xFF1A73E8) else Color(0xFF2D2D2D)

                    Button(
                        onClick = { onSelectEpisode(index) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isWideScreen) 48.dp else 40.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = bgColor,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = name,
                            fontSize = if (isWideScreen) 14.sp else 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

private fun formatTime(millis: Long): String {
    if (millis <= 0) return "00:00"
    val hours = TimeUnit.MILLISECONDS.toHours(millis)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60
    val seconds = TimeUnit.MILLISECONDS.toSeconds(millis) % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

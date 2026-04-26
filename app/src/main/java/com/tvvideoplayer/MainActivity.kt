package com.tvvideoplayer

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tvvideoplayer.player.PlayerActivity
import com.tvvideoplayer.ui.folder.VideoGridScreen
import com.tvvideoplayer.ui.home.HomeScreen
import com.tvvideoplayer.ui.theme.TvVideoPlayerTheme
import com.tvvideoplayer.viewmodel.MediaViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.net.URLDecoder
import java.net.URLEncoder

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TvVideoPlayerTheme {
                TvVideoPlayerNav()
            }
        }
    }
}

@Composable
fun TvVideoPlayerNav() {
    val navController = rememberNavController()
    val viewModel: MediaViewModel = hiltViewModel()
    val context = LocalContext.current

    NavHost(
        navController = navController,
        startDestination = "home",
        modifier = Modifier.fillMaxSize()
    ) {
        composable("home") {
            HomeScreen(
                viewModel = viewModel,
                onFolderClick = { folderPath, folderName ->
                    val encoded = URLEncoder.encode(folderPath, "UTF-8")
                    navController.navigate("videoGrid/$encoded/$folderName")
                }
            )
        }

        composable(
            route = "videoGrid/{folderPath}/{folderName}",
            arguments = listOf(
                navArgument("folderPath") { type = NavType.StringType },
                navArgument("folderName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val folderPath = URLDecoder.decode(
                backStackEntry.arguments?.getString("folderPath") ?: "",
                "UTF-8"
            )
            val folderName = backStackEntry.arguments?.getString("folderName") ?: ""

            VideoGridScreen(
                viewModel = viewModel,
                folderPath = folderPath,
                folderName = folderName,
                onVideoClick = { videos, index ->
                    val intent = PlayerActivity.createIntent(
                        context,
                        videos,
                        index
                    )
                    context.startActivity(intent)
                }
            )
        }
    }
}

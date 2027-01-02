package com.winter.hagu

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.room.Room
import com.winter.hagu.room.AppDataBase
import com.winter.hagu.room.MusicListRepository
import com.winter.hagu.ui.HomeScreen
import com.winter.hagu.ui.PlayScreen
import com.winter.hagu.ui.PlaylistDetailScreen
import com.winter.hagu.ui.PlaylistManageScreen
import com.winter.hagu.ui.RequestPermission
import com.winter.hagu.ui.SearchScreen
import com.winter.hagu.ui.SettingScreen
import com.winter.hagu.ui.theme.AppTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch


class MainActivity : ComponentActivity() {

    private val db by lazy {
        Room.databaseBuilder(applicationContext, AppDataBase::class.java, "music.db").build()
    }
    private val songDao by lazy { db.songDao() }
    private val playlistDao by lazy { db.playlistDao() }
    private val playlistSongDao by lazy { db.playlistSongDao() }

    private val repo by lazy {
        MusicListRepository(db, songDao, playlistDao, playlistSongDao)
    }
    val musicListViewModel: MusicListViewModel by viewModels {
        MusicListViewModelFactory(application, repo)
    }
    val musicPlayerViewModel: MusicPlayerViewModel by viewModels()

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    @OptIn(UnstableApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            AppTheme {
                LaunchedEffect(Unit) {
                    musicPlayerViewModel.buildController()
                }
                val navController = rememberNavController()
                RequestPermission {
                    musicListViewModel.initLoad()
                }
                NavHost(
                    navController = navController,
                    startDestination = "home",
                    enterTransition = {
                        fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { it / 4 }
                    },
                    exitTransition = {
                        fadeOut(tween(160)) +
                            slideOutHorizontally(tween(320, easing = FastOutSlowInEasing)) { -it / 8 }
                    },
                    popEnterTransition = {
                        fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { -it / 4 }
                    },
                    popExitTransition = {
                        fadeOut(tween(160)) +
                            slideOutHorizontally(tween(320, easing = FastOutSlowInEasing)) { it / 8 }
                    }
                ) {
                    composable(
                        route = "home",
                        exitTransition = {
                            if (targetState.destination.route == "play_screen") {
                                ExitTransition.None
                            } else {
                                fadeOut(tween(160)) +
                                    slideOutHorizontally(
                                        tween(320, easing = FastOutSlowInEasing)
                                    ) { -it / 8 }
                            }
                        },
                        popEnterTransition = {
                            if (initialState.destination.route == "play_screen") {
                                EnterTransition.None
                            } else {
                                fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(
                                        tween(320, easing = FastOutSlowInEasing)
                                    ) { -it / 4 }
                            }
                        }
                    ) {
                        HomeScreen(
                            musicListViewModel = musicListViewModel,
                            musicPlayerViewModel = musicPlayerViewModel,
                            onNavToPlaylist = {
                                navController.navigate("playlist_manage_screen") {
                                    launchSingleTop = true
                                }
                            },
                            onNavToPlayScreen = {
                                navController.navigate("play_screen") {
                                    launchSingleTop = true
                                }
                            },
                            onNavToSearch = {
                                navController.navigate("search_screen") {
                                    launchSingleTop = true
                                }
                            },
                            onNavToSettings = {
                                navController.navigate("settings_screen") {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }
                    composable(
                        route = "play_screen",
                        enterTransition = {
                            slideInVertically(
                                tween(320, easing = FastOutSlowInEasing)
                            ) { it } + fadeIn(tween(220))
                        },
                        exitTransition = {
                            slideOutVertically(
                                tween(320, easing = FastOutSlowInEasing)
                            ) { it } + fadeOut(tween(160))
                        },
                        popExitTransition = {
                            slideOutVertically(
                                tween(320, easing = FastOutSlowInEasing)
                            ) { it } + fadeOut(tween(220))
                        }
                    ) {
                        PlayScreen { navController.popBackStack() }
                    }
                    composable("playlist_manage_screen") {
                        PlaylistManageScreen(
                            musicListViewModel = musicListViewModel,
                            onBack = { navController.popBackStack() },
                            onOpenPlaylist = { playlistId ->
                                navController.navigate("playlist_detail_screen/$playlistId") {
                                    launchSingleTop = true
                                }
                            },
                            onPlay = { playlist ->
                                lifecycleScope.launch {
                                    val songs = musicListViewModel.getPlaylistSongs(playlist.playlistId).first()
                                    if (songs.isNotEmpty()) {
                                        musicPlayerViewModel.playSong(songs, 0)
                                    }
                                }
                            },
                            onRemove = { playlistId ->
                                musicListViewModel.removePlaylist(playlistId)
                            }
                        )
                    }
                    composable(
                        route = "playlist_detail_screen/{playlistId}",
                        arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
                    ) { entry ->
                        val playlistId = entry.arguments?.getLong("playlistId")
                            ?: return@composable
                        PlaylistDetailScreen(
                            playlistId = playlistId,
                            musicListViewModel = musicListViewModel,
                            musicPlayerViewModel = musicPlayerViewModel,
                            onNavToPlayScreen = {
                                navController.navigate("play_screen") {
                                    launchSingleTop = true
                                }
                            },
                            onNavBack = { navController.popBackStack() }
                        )
                    }
                    composable("search_screen") {
                        SearchScreen(
                            musicPlayerViewModel = musicPlayerViewModel,
                            musicListViewModel = musicListViewModel,
                            onSearch = { keyword ->
                                musicListViewModel.searchSongs(keyword)
                            },
                            onNavToPlayScreen = {
                                navController.navigate("play_screen") {
                                    launchSingleTop = true
                                }
                            },
                            onNavBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                    composable("settings_screen") {
                        SettingScreen(
                            musicListViewModel = musicListViewModel,
                            onNavBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}

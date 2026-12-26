package com.winter.hagu.ui

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetState
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.Log
import androidx.media3.common.util.UnstableApi
import com.winter.hagu.IndexHolder
import com.winter.hagu.MusicListViewModel
import com.winter.hagu.MusicPlayerViewModel
import com.winter.hagu.R
import com.winter.hagu.room.Song
import com.winter.hagu.ui.theme.Dimens
import kotlinx.coroutines.launch

@androidx.annotation.OptIn(UnstableApi::class)
@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    musicListViewModel: MusicListViewModel,
    musicPlayerViewModel: MusicPlayerViewModel,
    onNavToPlayScreen: () -> Unit,
    onNavBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playlists by musicListViewModel.playlists.collectAsStateWithLifecycle()
    val playlist = playlists.firstOrNull { it.playlistId == playlistId }

    val playlistSongsFlow = remember(playlistId) {
        musicListViewModel.getPlaylistSongs(playlistId)
    }
    val songs by playlistSongsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val allSongs by musicListViewModel.songLists.collectAsStateWithLifecycle()
    val isPlaying by musicPlayerViewModel.isPlaying.collectAsStateWithLifecycle()
    val controller by musicPlayerViewModel.controller.collectAsStateWithLifecycle()
    val currentIndex by IndexHolder.currentIndex.collectAsStateWithLifecycle()
    val currentMediaId by IndexHolder.currentMediaId.collectAsStateWithLifecycle()
    val currentSong = allSongs.firstOrNull{ it.songId.toString() == currentMediaId } ?: allSongs.getOrNull(currentIndex)

    val availableSongs = remember(allSongs, songs) {
        val inPlaylist = songs.map { it.songId }.toSet()
        allSongs.filter { it.songId !in inPlaylist }
    }

    var showAddSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    val configPrefs by musicListViewModel.configSort.collectAsStateWithLifecycle()
    var showSearch by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val snackBarHostState = remember { SnackbarHostState() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(playlist?.name ?: stringResource(R.string.playlists)) },
                navigationIcon = {
                    IconButton(onClick = onNavBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_left),
                            contentDescription = stringResource(R.string.back_button)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showAddSheet = true },
                        enabled = availableSongs.isNotEmpty()
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = stringResource(R.string.add_songs)
                        )
                    }
                }
            )
        },
        bottomBar = {
            MiniPlayerBar(
                song = currentSong,
                isPlaying = (isPlaying == true),
                onTogglePlay = {
                    when {
                        isPlaying == true -> musicPlayerViewModel.pause()
                        controller?.mediaItemCount == 0 && songs.isNotEmpty() ->
                            musicPlayerViewModel.playSong(songs, currentIndex.coerceIn(0, songs.lastIndex))
                        else -> musicPlayerViewModel.play()
                    }
                },
                onClick = onNavToPlayScreen
            )
        }
    ) { innerPadding ->
        if (songs.isEmpty()) {
            EmptyState(
                text = stringResource(R.string.empty_playlist_songs),
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = Dimens.leftRightPadding,
                    end = Dimens.leftRightPadding,
                    top = 8.dp,
                    bottom = 8.dp
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.listGap)
            ) {
                itemsIndexed(songs) { index, song ->
                    SongRow(
                        song = song,
                        onClick = {
                            musicPlayerViewModel.playSong(songs, index)
                        },
                        onRemove = {
                            musicListViewModel.removeFromPlaylist(playlistId, song.songId)
                        }
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = sheetState,
            modifier = Modifier.fillMaxSize()
        ) {
            Scaffold(
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackBarHostState
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            actionColor = MaterialTheme.colorScheme.inversePrimary,
                            modifier = Modifier.padding(horizontal = Dimens.upDownPadding)
                        )
                    }
                },
            ) { innerPadding ->
                Column(Modifier.fillMaxWidth().padding(innerPadding)) {
                    Row {
                        Text(
                            text = stringResource(R.string.add_songs_to, playlist?.name ?: ""),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier
                                .padding(horizontal = Dimens.leftRightPadding)
                                .align(Alignment.CenterVertically)
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = { showSearch = true },
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_search),
                                contentDescription = stringResource(R.string.search)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (!showSearch) {
                                    showSortSheet = true
                                } else {
                                    scope.launch {
                                        snackBarHostState.showSnackbar(
                                            message = context.getString(R.string.function_not_added)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_sort),
                                contentDescription = stringResource(R.string.sort)
                            )
                        }
                    }
                    Spacer(Modifier.height(Dimens.smallUpDownPadding))
                    Box(Modifier.fillMaxHeight(0.6f).weight(1f)) {
                        if (availableSongs.isEmpty()) {
                            EmptyState(
                                text = stringResource(R.string.all_songs_added)
                            )
                        } else if (showSearch) {
                            showSortSheet = false
                            SearchSong(
                                musicListViewModel = musicListViewModel,
                                playlistSongs = songs,
                                onSearch = { musicListViewModel.searchSongs(it) },
                                onAddToList = {
                                    musicListViewModel.addSongToPlaylist(
                                        playlistId,
                                        it
                                    )
                                },
                                onBack = { showSearch = false }
                            )
                        } else {
                            if (showSortSheet) {
                                showSearch = false
                                SortSheet(
                                    currentOrder = configPrefs.first,
                                    currentSort = configPrefs.second,
                                    onDismiss = { showSortSheet = false },
                                    onOrderChange = { musicListViewModel.setSongOrder(it) },
                                    onSortChange = { musicListViewModel.setSongSort(it) }
                                )
                            }
                            SongItems(
                                songs = availableSongs,
                                onSongClick = { song ->
                                    musicListViewModel.addSongToPlaylist(playlistId, song)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchSong(musicListViewModel: MusicListViewModel,
               playlistSongs: List<Song>,
               onSearch: (String) -> Unit,
               onAddToList: (Song) -> Unit,
               onBack: () -> Unit) {

    var keyword by rememberSaveable { mutableStateOf("") }

    val searchList by musicListViewModel.searchList.collectAsStateWithLifecycle()
    val availableSongs = remember(searchList, playlistSongs) {
        val inPlaylist = playlistSongs.map { it.songId }.toSet()
        searchList.filter { it.songId !in inPlaylist }
    }
    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(Dimens.leftRightPadding),
                verticalAlignment = Alignment.CenterVertically

            ) {
                IconButton(
                    onClick = onBack
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_left),
                        contentDescription = stringResource(R.string.back_button)
                    )
                }
                Box {
                    TextField(
                        value = keyword,
                        onValueChange = { newKeyword ->
                            keyword = newKeyword
                            onSearch(keyword)
                        },
                        label = { Text(stringResource(R.string.search)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    ) { innerPadding ->
        if (searchList.isEmpty()) {
            EmptyState(
                text = stringResource(R.string.empty_search_songs),
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = Dimens.leftRightPadding,
                    end = Dimens.leftRightPadding,
                    top = 8.dp,
                    bottom = 8.dp
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.listGap)
            ) {
                items(availableSongs) { song ->
                    SongRow(
                        song = song,
                        onClick = {
                            onAddToList(song)
                        }
                    )
                }
            }
        }
    }
}

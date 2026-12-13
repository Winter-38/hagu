package com.winter.hagu.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.winter.hagu.IndexHolder
import com.winter.hagu.MusicListViewModel
import com.winter.hagu.MusicPlayerViewModel
import com.winter.hagu.R
import com.winter.hagu.ui.theme.Dimens

@Composable
fun SearchScreen(musicListViewModel: MusicListViewModel,
                 musicPlayerViewModel: MusicPlayerViewModel,
                 onSearch: (String) -> Unit,
                 onNavToPlayScreen: () -> Unit,
                 onNavBack: () -> Unit) {

    var keyword by rememberSaveable { mutableStateOf("") }

    val songs by musicListViewModel.songLists.collectAsStateWithLifecycle()
    val searchList by musicListViewModel.searchList.collectAsStateWithLifecycle()
    val isPlaying by musicPlayerViewModel.isPlaying.collectAsStateWithLifecycle()
    val controller by musicPlayerViewModel.controller.collectAsStateWithLifecycle()
    val currentIndex by IndexHolder.currentIndex.collectAsStateWithLifecycle()
    val currentMediaId by IndexHolder.currentMediaId.collectAsStateWithLifecycle()
    val currentSong = songs.firstOrNull{ it.songId.toString() == currentMediaId} ?: songs.getOrNull(currentIndex)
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
                    onClick = { onNavBack() }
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
        },
        bottomBar = {
            MiniPlayerBar(
                song = currentSong,
                isPlaying = (isPlaying == true),
                onTogglePlay = {
                    when {
                        isPlaying == true -> musicPlayerViewModel.pause()
                        controller?.mediaItemCount == 0 && songs.isNotEmpty() ->
                            musicPlayerViewModel.playSong(searchList, currentIndex.coerceIn(0, searchList.lastIndex))
                        else -> musicPlayerViewModel.play()
                    }
                },
                onClick = onNavToPlayScreen
            )
        },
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
                itemsIndexed(searchList, key = { _, s -> s.songId }) { index, song ->
                    SongRow(
                        song = song,
                        onClick = { musicPlayerViewModel.playSong(searchList, index) }
                    )
                }
            }
        }
    }
}
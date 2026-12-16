package com.winter.hagu

import android.app.Application
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.application
import kotlinx.coroutines.flow.StateFlow
import androidx.lifecycle.viewModelScope
import com.winter.hagu.room.MusicListRepository
import com.winter.hagu.room.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.collections.emptyList
import kotlin.time.Duration.Companion.milliseconds

class MusicListViewModel(
    app: Application,
    private val repo: MusicListRepository
): AndroidViewModel(app) {
    private var _loaded = false
    private val dataStore = app.dataStore
    private val sortPrefs = dataStore.data.map {
        (it[ConfigHolder.SONG_ORDER] ?: "TITLE") to (it[ConfigHolder.SONG_SORT] ?: "ASC")
    }


    val configSort: StateFlow<Pair<String, String>> =
        sortPrefs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "TITLE" to "ASC"
        )

    val songLists: StateFlow<List<Song>> =
        combine(repo.getAllSongs(), sortPrefs) { songs, (order, sort) ->
            songs.sortedWith(comparatorFor(order, sort))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val playlists = repo
        .getAllPlaylists()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _searchKeyword = MutableStateFlow("")
    private val _searchMode = MutableStateFlow(0)
    val searchMode = _searchMode.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class,
        kotlinx.coroutines.FlowPreview::class)
    val searchList: StateFlow<List<Song>> = combine(_searchKeyword, _searchMode) { k, m -> k to m }
        .distinctUntilChanged()
        .debounce { 120.milliseconds }
        .flatMapLatest { (k, m) -> repo.searchSongs(k, m) }
        .combine(sortPrefs) { songs, (order, sort) ->
            songs.sortedWith(comparatorFor(order, sort))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    fun searchSongs(keyword: String) {
        _searchKeyword.value = keyword
    }

    fun setSearchMode(value: Int) {
        viewModelScope.launch {
            dataStore.edit { it[ConfigHolder.SEARCH_MODE] = value }
            _searchMode.value = value
        }
    }
    fun initLoad() { //init function
        viewModelScope.launch {
            val config = dataStore.data.first()
            _loaded = config[ConfigHolder.MEDIA_LOADED] ?: false
            _searchMode.value = config[ConfigHolder.SEARCH_MODE] ?: 0

            if (!_loaded) {
                val searcher = Searcher()
                val songs = searcher.queryMusicList(application)
                repo.insertSongs(songs)
                dataStore.edit { it[ConfigHolder.MEDIA_LOADED] = true }
            }
        }
    }

    fun setSongOrder(order: String) {
        viewModelScope.launch {
            dataStore.edit { it[ConfigHolder.SONG_ORDER] = order }
        }
    }

    fun setSongSort(sort: String) {
        viewModelScope.launch {
            dataStore.edit { it[ConfigHolder.SONG_SORT] = sort }
        }
    }



    fun rescan() {
        viewModelScope.launch {
            val searcher = Searcher()
            val songs = searcher.queryMusicList(application)
            repo.syncSongs(songs)
            dataStore.edit { it[ConfigHolder.MEDIA_LOADED] = true }
        }
    }

    fun forceRescanSongs() {
        val searcher = Searcher()
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val files = searcher.forceRescanFile()
                val songs = searcher.convertFilesToSongs(getApplication(), files)
                repo.insertSongs(songs)
            }
        }
    }
    fun createPlaylist(name: String, coverUri: Uri?, onCreated: (Long) -> Unit = {} ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val playlistId = repo.createPlaylist(name = trimmed, coverUri = coverUri)
            onCreated(playlistId)
        }
    }

    fun addSongsToPlaylist(playlistId: Long, songs: List<Song>) {
        viewModelScope.launch {
            repo.addSongsToPlaylist(playlistId, songs)
        }
    }

    fun addSongToPlaylist(playlistId: Long, song: Song) {
        viewModelScope.launch {
            repo.addSongToPlaylist(playlistId, song)
        }
    }

    fun removeFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            repo.removeSongFromPlaylist(playlistId, songId)
        }
    }
    fun removePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repo.removePlaylist(playlistId)
        }
    }

    fun getPlaylistSongs(playlistId: Long) = repo.getSongsInPlaylist(playlistId)

    private fun comparatorFor(order: String, sort: String): Comparator<Song>{
        val field: Comparator<Song> = when (order) {
            "ARTIST" -> textKey { it.artist }
            "SIZE" -> valueKey { it.size }
            "DATE_ADDED" -> valueKey { it.dateAdded }
            "DATE_MODIFIED" -> valueKey { it.dateModified }
            else -> textKey { it.title }
        }
        val directed = if (sort == "DESC") field.reversed() else field
        return directed.thenBy { it.songId }
    }

    private fun textKey(selector: (Song) -> String?): Comparator<Song> =
        Comparator { a, b->
            val ka = selector(a)
            val kb = selector(b)
            when {
                ka == null && kb == null -> 0
                ka == null -> 1
                kb == null -> -1
                else -> ka.compareTo(kb, ignoreCase = true)
            }
        }

    private fun <K: Comparable<K>> valueKey(selector: (Song) -> K?): Comparator<Song> =
        Comparator { a, b ->
            val ka = selector(a)
            val kb = selector(b)
            when {
                ka == null && kb == null -> 0
                ka == null -> 1
                kb == null -> -1
                else -> ka.compareTo(kb)
            }
        }
}


class MusicListViewModelFactory(
    private val app: Application,
    private val repo: MusicListRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MusicListViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MusicListViewModel(app, repo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

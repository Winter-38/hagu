package com.winter.hagu

import android.content.Context
import androidx.compose.ui.res.stringResource
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "config")

object ConfigHolder {
    val REPEAT_MODE = intPreferencesKey("repeat_mode")
    val SHUFFLE = booleanPreferencesKey("shuffle_enabled")
    val MEDIA_LOADED = booleanPreferencesKey("media_loaded")
    val SONG_ORDER = stringPreferencesKey("song_order")
    val SONG_SORT = stringPreferencesKey("song_sort") //ASC or DESC
    val SEARCH_MODE = intPreferencesKey("search_mode")
    val QUEUE = stringPreferencesKey("queue") // JSON
    val QUEUE_INDEX = intPreferencesKey("queue_index")
    val QUEUE_POSITION = longPreferencesKey("queue_position")
    val SCAN_DIR = stringPreferencesKey("scan_dir")
}
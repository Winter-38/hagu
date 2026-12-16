package com.winter.hagu.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.winter.hagu.MusicListViewModel
import com.winter.hagu.R
import com.winter.hagu.ui.theme.Dimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingScreen(musicListViewModel: MusicListViewModel, onNavBack: () -> Unit) {
    val context = LocalContext.current
    val searchMode by musicListViewModel.searchMode.collectAsStateWithLifecycle()
    val searchText = when (searchMode) {
        1 -> stringResource(R.string.artist)
        2 -> stringResource(R.string.album)
        else -> stringResource(R.string.title)
    }
    var showExpend by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onNavBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_left),
                            contentDescription = stringResource(R.string.back_button)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(
                    horizontal = Dimens.leftRightPadding,
                    vertical = Dimens.upDownPadding
                )
        ) {
            Text(stringResource(R.string.search_mode))
            Box {
                Button(
                    onClick = { showExpend = !showExpend }
                ) {
                    Text(searchText)
                }
                DropdownMenu(
                    expanded = showExpend,
                    onDismissRequest = { showExpend = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.title)) },
                        onClick = { musicListViewModel.setSearchMode(0) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.artist)) },
                        onClick = { musicListViewModel.setSearchMode(1) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.album)) },
                        onClick = { musicListViewModel.setSearchMode(2) }
                    )
                }
            }
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        if (!Environment.isExternalStorageManager()) {
                            val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                            intent.data = Uri.parse("package:${context.packageName}")
                            context.startActivity(intent)
                        }
                    } else {

                    }
                }
            ) {
                Text("Debug: Allow manage external storage")
            }
        }
    }
}

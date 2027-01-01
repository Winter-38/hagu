package com.winter.hagu.ui

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.view.Display
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.winter.hagu.MusicListViewModel
import com.winter.hagu.R
import com.winter.hagu.ui.theme.Dimens
import androidx.core.net.toUri
import androidx.core.os.registerForAllProfilingResults
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.launch
import org.w3c.dom.Document

@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
@SuppressLint("LocalContextGetResourceValueCall")
@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingScreen(musicListViewModel: MusicListViewModel, onNavBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val searchMode by musicListViewModel.searchMode.collectAsStateWithLifecycle()
    val searchText = when (searchMode) {
        1 -> stringResource(R.string.artist)
        2 -> stringResource(R.string.album)
        else -> stringResource(R.string.title)
    }
    var scanDir by rememberSaveable { mutableStateOf(musicListViewModel.scanDir.value) }
    val scanEvents = musicListViewModel.scanEvents
    var showExpend by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    val snackBarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        snackBarHostState.currentSnackbarData?.dismiss()
        scanEvents.collect { info ->
            snackBarHostState.showSnackbar(info)
        }
    }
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
        },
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
                    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Environment.isExternalStorageManager()
                    } else {
                        true
                    }
                    if (permission) {
                        musicListViewModel.forceRescanSongs(context)
                        scope.launch {
                            snackBarHostState.showSnackbar(
                                message = context.getString(R.string.start_scan),
                                duration = SnackbarDuration.Short
                            )
                        }
                    } else {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        try {
                            context.startActivity(intent)
                        } catch (e: ActivityNotFoundException) {
                            context.startActivity(
                                Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                            )
                        }
                    }
                }
            ) {
                Text("Debug: use force scan")
            }
            Box {
                Button(
                    onClick = {
                        showDialog = true
                    }
                ) {
                    Text("choose dir")
                }
                if (showDialog) {
                    BasicAlertDialog(
                        onDismissRequest = { showDialog = false }
                    ) {
                        Column {
                            TextField(
                                value = scanDir,
                                onValueChange = {
                                    scanDir = it
                                }
                            )
                            Button(
                                onClick = {
                                    showDialog = false
                                    musicListViewModel.setScanDir(scanDir)
                                }
                            ) {
                                Text("confirm")
                            }
                        }
                    }
                }
            }
        }
    }
}

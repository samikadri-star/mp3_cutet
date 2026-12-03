package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.audio.RingtoneSystemSetter
import com.example.ui.components.ExitConfirmationDialog
import com.example.ui.components.WriteSettingsPermissionDialog
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SaveQualityScreen
import com.example.ui.screens.SavedRingtonesScreen
import com.example.ui.theme.SkyPrimaryDark

object AppRoutes {
    const val HOME = "home"
    const val EDITOR = "editor"
    const val SAVE_QUALITY = "save_quality"
    const val SAVED_RINGTONES = "saved_ringtones"
}

@Composable
fun RingtoneCutterApp(
    onExitApp: () -> Unit,
    viewModel: RingtoneViewModel = viewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val recentFiles by viewModel.recentAudioFiles.collectAsStateWithLifecycle()
    val savedRingtones by viewModel.savedRingtones.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.openAudioUri(uri) {
                navController.navigate(AppRoutes.EDITOR) {
                    launchSingleTop = true
                }
            }
        }
    }

    val writeSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.retryPendingSystemAssignment()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = AppRoutes.HOME,
                enterTransition = { slideInHorizontally(initialOffsetX = { -it / 3 }) },
                exitTransition = { slideOutHorizontally(targetOffsetX = { it / 3 }) },
                popEnterTransition = { slideInHorizontally(initialOffsetX = { it / 3 }) },
                popExitTransition = { slideOutHorizontally(targetOffsetX = { -it / 3 }) }
            ) {
                composable(AppRoutes.HOME) {
                    BackHandler {
                        viewModel.requestExitDialog()
                    }
                    HomeScreen(
                        recentAudioFiles = recentFiles,
                        savedRingtonesCount = savedRingtones.size,
                        isLoadingTrack = uiState.isLoadingTrack,
                        onBrowseFilesClick = {
                            audioPickerLauncher.launch(arrayOf("audio/mpeg", "audio/*"))
                        },
                        onSelectRecentFile = { uri, displayName ->
                            viewModel.openAudioUri(uri, overrideName = displayName) {
                                navController.navigate(AppRoutes.EDITOR) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onCreateDemoToneClick = {
                            viewModel.createAndOpenDemoTone {
                                navController.navigate(AppRoutes.EDITOR) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onOpenSavedRingtonesClick = {
                            navController.navigate(AppRoutes.SAVED_RINGTONES) {
                                launchSingleTop = true
                            }
                        },
                        onExitClick = { viewModel.requestExitDialog() }
                    )
                }

                composable(AppRoutes.EDITOR) {
                    val track = uiState.activeTrack
                    if (track != null) {
                        EditorScreen(
                            track = track,
                            startSeconds = uiState.startSeconds,
                            endSeconds = uiState.endSeconds,
                            playbackState = playbackState,
                            onRangeChange = { s, e -> viewModel.updateTrimRange(s, e) },
                            onAdjustStart = { d -> viewModel.adjustStartBy(d) },
                            onAdjustEnd = { d -> viewModel.adjustEndBy(d) },
                            onSeekSecond = { sec -> viewModel.seekEditorToSecond(sec) },
                            onTogglePlay = { viewModel.toggleEditorPlayback() },
                            onSaveClick = {
                                viewModel.stopPlayback()
                                navController.navigate(AppRoutes.SAVE_QUALITY) {
                                    launchSingleTop = true
                                }
                            },
                            onBackClick = {
                                viewModel.stopPlayback()
                                navController.popBackStack()
                            },
                            onExitClick = { viewModel.requestExitDialog() }
                        )
                    } else {
                        LaunchedEffect(Unit) {
                            navController.popBackStack()
                        }
                    }
                }

                composable(AppRoutes.SAVE_QUALITY) {
                    val track = uiState.activeTrack
                    if (track != null) {
                        SaveQualityScreen(
                            track = track,
                            startSeconds = uiState.startSeconds,
                            endSeconds = uiState.endSeconds,
                            selectedQuality = uiState.selectedQuality,
                            isSaving = uiState.isSaving,
                            onSelectQuality = { q -> viewModel.selectQuality(q) },
                            onConfirmSaveClick = {
                                viewModel.saveTrimmedAudio {
                                    navController.navigate(AppRoutes.SAVED_RINGTONES) {
                                        popUpTo(AppRoutes.HOME) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onBackClick = { navController.popBackStack() },
                            onExitClick = { viewModel.requestExitDialog() }
                        )
                    } else {
                        LaunchedEffect(Unit) {
                            navController.popBackStack()
                        }
                    }
                }

                composable(AppRoutes.SAVED_RINGTONES) {
                    SavedRingtonesScreen(
                        savedRingtones = savedRingtones,
                        latestSavedId = uiState.latestSavedId,
                        playbackState = playbackState,
                        onTogglePlaySaved = { item -> viewModel.toggleSavedRingtonePlayback(item) },
                        onAssignTone = { item, target -> viewModel.assignAsSystemTone(item, target) },
                        onDeleteSaved = { item -> viewModel.deleteSavedRingtone(item) },
                        onNewCutClick = {
                            viewModel.stopPlayback()
                            navController.popBackStack(AppRoutes.HOME, inclusive = false)
                        },
                        onBackClick = {
                            viewModel.stopPlayback()
                            navController.popBackStack()
                        },
                        onExitClick = { viewModel.requestExitDialog() }
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 76.dp, start = 16.dp, end = 16.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SkyPrimaryDark,
                    contentColor = Color.White
                )
            }

            if (uiState.showExitDialog) {
                ExitConfirmationDialog(
                    onStayClick = { viewModel.dismissExitDialog() },
                    onConfirmExitClick = {
                        viewModel.dismissExitDialog()
                        viewModel.stopPlayback()
                        onExitApp()
                    }
                )
            }

            if (uiState.showWriteSettingsDialog) {
                WriteSettingsPermissionDialog(
                    onOpenSettingsClick = {
                        writeSettingsLauncher.launch(
                            RingtoneSystemSetter.createWriteSettingsIntent(context)
                        )
                    },
                    onDismiss = { viewModel.dismissWriteSettingsDialog() }
                )
            }
        }
    }
}

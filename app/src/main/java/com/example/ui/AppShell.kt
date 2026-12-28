package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Piano
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MusicSection
import com.example.ui.screens.AudioEngineScreen
import com.example.ui.screens.FirstLaunchSamplesSheet
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.TurkishScreen
import com.example.ui.screens.WeakReviewScreen
import com.example.ui.screens.WesternScreen
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiEvent

private data class NavItemSpec(
    val destination: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavItemSpec(AppDestination.HOME, "Ana", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavItemSpec(AppDestination.WESTERN, "Batı", Icons.Rounded.Piano, Icons.Outlined.Piano, "nav_western"),
    NavItemSpec(AppDestination.TURKISH, "Türk", Icons.Rounded.MusicNote, Icons.Outlined.MusicNote, "nav_turkish"),
    NavItemSpec(AppDestination.TOOLS, "Araçlar", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_tools"),
    NavItemSpec(AppDestination.STUDIO, "Motor", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, "nav_studio")
)

@Composable
fun AppShell(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = if (event.isWarning) SnackbarDuration.Short else SnackbarDuration.Short
                    )
                }
            }
        }
    }

    // Back handler returns secondary tabs to Home gracefully or dismisses first-launch setup
    BackHandler(enabled = uiState.showFirstLaunchSampleSetup) {
        viewModel.dismissFirstLaunchSetup()
    }
    BackHandler(
        enabled = !uiState.showFirstLaunchSampleSetup &&
            uiState.destination != AppDestination.HOME &&
            !uiState.openWeakReviewMode &&
            !uiState.openGamesMode
    ) {
        viewModel.navigateTo(AppDestination.HOME)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && !uiState.showFirstLaunchSampleSetup) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = uiState.destination == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                modifier = Modifier.testTag(item.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !uiState.showFirstLaunchSampleSetup) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        Spacer(Modifier.weight(1f))
                        navItems.forEach { item ->
                            val selected = uiState.destination == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                modifier = Modifier.testTag(item.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) }
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (uiState.isLoading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (uiState.showFirstLaunchSampleSetup) {
                        FirstLaunchSamplesSheet(
                            uiState = uiState,
                            onDownloadPack = viewModel::downloadSamplePack,
                            onDownloadAllWestern = viewModel::downloadAllWesternPacks,
                            onCancelDownload = viewModel::cancelPackDownload,
                            onDeletePack = viewModel::deleteDownloadedPack,
                            onImportLocalUris = viewModel::importLocalSampleUris,
                            onDownloadCustomUrl = viewModel::downloadPackFromCustomUrl,
                            onDismiss = viewModel::dismissFirstLaunchSetup
                        )
                    } else if (uiState.openWeakReviewMode) {
                        WeakReviewScreen(
                            questions = uiState.weakQuestions,
                            onBack = { viewModel.setWeakReviewOpen(false) },
                            onResolveQuestion = viewModel::resolveWeakQuestion
                        )
                    } else if (uiState.openGamesMode) {
                        GamesScreen(
                            uiState = uiState,
                            onBack = { viewModel.setGamesOpen(false) },
                            onPlayEarQuestion = viewModel::playEarQuestion,
                            onEarQuestionAnswered = viewModel::onEarQuestionAnswered,
                            onCompleteDaily = viewModel::onCompleteDailyChallenge,
                            onEchoWin = viewModel::onEchoWin,
                            onSingWin = viewModel::onSingWin,
                            onShiftOctave = viewModel::shiftWesternOctave,
                            onWesternNoteDown = viewModel::onWesternNoteDown,
                            onWesternNoteUp = viewModel::onWesternNoteUp,
                            onTurkishPerdeDown = viewModel::onTurkishPerdeDown,
                            onTurkishPerdeUp = viewModel::onTurkishPerdeUp,
                            onPlayWesternSteps = viewModel::playWesternSteps,
                            onPlayTurkishCommas = viewModel::playTurkishCommas,
                            onStartMicTuner = viewModel::startMicTuner,
                            onStopMicTuner = viewModel::stopMicTuner,
                            onSetTunerTurkishMode = viewModel::setTunerTurkishMode,
                            onPlaySingTarget = viewModel::playSingTarget
                        )
                    } else {
                        when (uiState.destination) {
                            AppDestination.HOME -> HomeScreen(
                                uiState = uiState,
                                onNavigate = viewModel::navigateTo,
                                onOpenWeakReview = { viewModel.setWeakReviewOpen(true) },
                                onOpenGames = { viewModel.setGamesOpen(true) }
                            )
                            AppDestination.WESTERN -> WesternScreen(
                                uiState = uiState,
                                onSelectInstrument = viewModel::selectWesternInstrument,
                                onShiftOctave = viewModel::shiftWesternOctave,
                                onNoteDown = viewModel::onWesternNoteDown,
                                onNoteUp = viewModel::onWesternNoteUp,
                                onOpenLesson = viewModel::openWesternLesson,
                                onPlaySteps = viewModel::playWesternSteps,
                                onStopAll = viewModel::stopAllNotes,
                                onCompleteLesson = viewModel::completeWesternLesson,
                                onAwardQuizXp = viewModel::awardQuizXp,
                                onOpenStudioGuide = { viewModel.navigateTo(AppDestination.STUDIO) },
                                onRecordWrong = { qId, topic, qText, opts, correctIdx, explanation ->
                                    viewModel.recordWrongQuestion(
                                        questionId = qId,
                                        section = MusicSection.WESTERN.id,
                                        topicLabel = topic,
                                        questionText = qText,
                                        options = opts,
                                        correctIndex = correctIdx,
                                        explanationText = explanation
                                    )
                                }
                            )
                            AppDestination.TURKISH -> TurkishScreen(
                                uiState = uiState,
                                onSelectInstrument = viewModel::selectTurkishInstrument,
                                onSelectKomaViewMode = viewModel::setKomaViewMode,
                                onSelectDortlu = viewModel::selectDortlu,
                                onToggleBesli = viewModel::toggleBesliExtension,
                                onPerdeDown = viewModel::onTurkishPerdeDown,
                                onPerdeUp = viewModel::onTurkishPerdeUp,
                                onOpenLesson = viewModel::openTurkishLesson,
                                onPreviewComma = viewModel::previewTurkishComma,
                                onPlayCommas = viewModel::playTurkishCommas,
                                onPlayComparisonTone = viewModel::playComparisonTone,
                                onStopAll = viewModel::stopAllNotes,
                                onCompleteLesson = viewModel::completeTurkishLesson,
                                onAwardQuizXp = viewModel::awardQuizXp,
                                onRecordWrong = { qId, topic, qText, opts, correctIdx, explanation ->
                                    viewModel.recordWrongQuestion(
                                        questionId = qId,
                                        section = MusicSection.TURKISH.id,
                                        topicLabel = topic,
                                        questionText = qText,
                                        options = opts,
                                        correctIndex = correctIdx,
                                        explanationText = explanation
                                    )
                                },
                                onOpenWeakReview = { viewModel.setWeakReviewOpen(true) },
                                onOpenStudioGuide = { viewModel.navigateTo(AppDestination.STUDIO) }
                            )
                            AppDestination.TOOLS -> ToolsScreen(
                                uiState = uiState,
                                onToggleTunerTurkishMode = viewModel::setTunerTurkishMode,
                                onTunerToleranceChange = viewModel::setTunerToleranceCents,
                                onStartMicTuner = viewModel::startMicTuner,
                                onStopMicTuner = viewModel::stopMicTuner,
                                onSelectUsulPattern = viewModel::selectUsulPattern,
                                onUsulBpmChange = viewModel::setUsulBpm,
                                onSetUsulPlaying = viewModel::setUsulPlaying,
                                onSetUsulHaptic = viewModel::setUsulHapticEnabled,
                                onSelectDroneInstrument = viewModel::selectDroneInstrument,
                                onToggleDroneTurkishMode = viewModel::setDroneTurkishMode,
                                onSelectDronePitch = viewModel::selectDronePitch,
                                onToggleDroneFifth = viewModel::toggleDroneFifth,
                                onToggleDroneActive = viewModel::toggleDroneActive,
                                onShiftOctave = viewModel::shiftWesternOctave,
                                onWesternNoteDown = viewModel::onWesternNoteDown,
                                onWesternNoteUp = viewModel::onWesternNoteUp,
                                onTurkishPerdeDown = viewModel::onTurkishPerdeDown,
                                onTurkishPerdeUp = viewModel::onTurkishPerdeUp,
                                onStartRecording = viewModel::startMelodyRecording,
                                onStopRecording = viewModel::stopMelodyRecording,
                                onClearDraft = viewModel::clearMelodyDraft,
                                onPlayDraft = viewModel::playMelodyDraft,
                                onSaveDraft = viewModel::saveMelodyDraft,
                                onPlaySaved = viewModel::playSavedMelody,
                                onStopMelodyPlayback = viewModel::stopAllNotes,
                                onDeleteSaved = viewModel::deleteSavedMelody,
                                onOpenStudioGuide = { viewModel.navigateTo(AppDestination.STUDIO) }
                            )
                            AppDestination.STUDIO -> AudioEngineScreen(
                                uiState = uiState,
                                onSetReferenceA4Hz = viewModel::setReferenceA4Hz,
                                onSetAhenkId = viewModel::setAhenkId,
                                onSetMasterVolume = viewModel::setMasterVolume,
                                onSetAttackScale = viewModel::setAttackScale,
                                onSetReleaseScale = viewModel::setReleaseScale,
                                onRescanSamples = viewModel::loadAssetsAndScanSamples,
                                onTestInstrument = viewModel::testInstrument,
                                onStopAll = viewModel::stopAllNotes,
                                onDownloadPack = viewModel::downloadSamplePack,
                                onDownloadAllWestern = viewModel::downloadAllWesternPacks,
                                onCancelPackDownload = viewModel::cancelPackDownload,
                                onDeletePack = viewModel::deleteDownloadedPack,
                                onImportLocalUris = viewModel::importLocalSampleUris,
                                onDownloadCustomUrl = viewModel::downloadPackFromCustomUrl
                            )
                        }
                    }
                }
            }
        }
    }
}

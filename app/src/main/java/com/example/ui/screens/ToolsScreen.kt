package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.SavedMelodyEntity
import com.example.data.model.PerdeDefinition
import com.example.ui.components.DronePitchOption
import com.example.ui.components.DroneToolSection
import com.example.ui.components.MelodyRecorderSection
import com.example.ui.components.SectionHeading
import com.example.ui.components.TunerToolSection
import com.example.ui.components.UsulMetronomeSection
import com.example.ui.viewmodel.MainUiState

@Composable
fun ToolsScreen(
    uiState: MainUiState,
    onToggleTunerTurkishMode: (Boolean) -> Unit,
    onTunerToleranceChange: (Float) -> Unit,
    onStartMicTuner: () -> Unit,
    onStopMicTuner: () -> Unit,
    onSelectUsulPattern: (String) -> Unit,
    onUsulBpmChange: (Int) -> Unit,
    onSetUsulPlaying: (Boolean) -> Unit,
    onSetUsulHaptic: (Boolean) -> Unit,
    onSelectDroneInstrument: (String) -> Unit,
    onToggleDroneTurkishMode: (Boolean) -> Unit,
    onSelectDronePitch: (DronePitchOption) -> Unit,
    onToggleDroneFifth: (Boolean) -> Unit,
    onToggleDroneActive: (DronePitchOption) -> Unit,
    onShiftOctave: (Int) -> Unit,
    onWesternNoteDown: (Int) -> Unit,
    onWesternNoteUp: (Int) -> Unit,
    onTurkishPerdeDown: (Int, PerdeDefinition) -> Unit,
    onTurkishPerdeUp: (Int) -> Unit,
    onStartRecording: (Boolean) -> Unit,
    onStopRecording: () -> Unit,
    onClearDraft: () -> Unit,
    onPlayDraft: (Float) -> Unit,
    onSaveDraft: (String, Boolean) -> Unit,
    onPlaySaved: (SavedMelodyEntity, Float) -> Unit,
    onStopMelodyPlayback: () -> Unit,
    onDeleteSaved: (Long) -> Unit,
    onOpenStudioGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Akort, 1=Usul, 2=Dron, 3=Kayıt
    val recorderActiveNotes = if (uiState.activeTurkishNotes.isNotEmpty()) {
        uiState.activeTurkishNotes.values.toList()
    } else {
        uiState.activeWesternNotes.values.toList()
    }
    val recorderLastNote = uiState.lastTurkishNote ?: uiState.lastWesternNote

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeading(
                title = "Araçlar",
                subtitle = "Akort (YIN), metronom & usul, karar sesi dronu ve ezgi kayıt"
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.testTag("tools_tab_tuner"),
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 4),
                    icon = { Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) }
                ) {
                    Text("Akort", maxLines = 1)
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.testTag("tools_tab_usul"),
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 4),
                    icon = { Icon(Icons.Rounded.AvTimer, contentDescription = null, modifier = Modifier.size(16.dp)) }
                ) {
                    Text("Usul", maxLines = 1)
                }
                SegmentedButton(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.testTag("tools_tab_drone"),
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 4),
                    icon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp)) }
                ) {
                    Text("Dron", maxLines = 1)
                }
                SegmentedButton(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    modifier = Modifier.testTag("tools_tab_record"),
                    shape = SegmentedButtonDefaults.itemShape(index = 3, count = 4),
                    icon = { Icon(Icons.Rounded.FiberManualRecord, contentDescription = null, modifier = Modifier.size(16.dp)) }
                ) {
                    Text("Kayıt", maxLines = 1)
                }
            }
        }

        when (selectedTab) {
            0 -> item {
                TunerToolSection(
                    isListening = uiState.isMicListening,
                    isTurkishMode = uiState.tunerTurkishMode,
                    toleranceCents = uiState.tunerToleranceCents,
                    reading = uiState.tunerReading,
                    micError = uiState.micError,
                    referenceA4Hz = uiState.settings.referenceA4Hz,
                    ahenk = uiState.currentAhenk,
                    onToggleTurkishMode = onToggleTunerTurkishMode,
                    onToleranceChange = onTunerToleranceChange,
                    onStartMic = onStartMicTuner,
                    onStopMic = onStopMicTuner
                )
            }

            1 -> item {
                UsulMetronomeSection(
                    isPlaying = uiState.isUsulPlaying,
                    activeBeatIndex = uiState.usulActiveBeatIndex,
                    selectedPatternId = uiState.usulPatternId,
                    bpm = uiState.usulBpm,
                    loadedPercussionCount = uiState.loadedPercussionCount,
                    onSelectPattern = onSelectUsulPattern,
                    onBpmChange = onUsulBpmChange,
                    onStartStop = onSetUsulPlaying,
                    onHapticEnabledChange = onSetUsulHaptic,
                    hapticEnabled = uiState.usulHapticEnabled
                )
            }

            2 -> item {
                DroneToolSection(
                    isDroneActive = uiState.isDroneActive,
                    isTurkishMode = uiState.droneTurkishMode,
                    selectedPitchId = uiState.dronePitchId,
                    addFifth = uiState.droneAddFifth,
                    referenceA4Hz = uiState.settings.referenceA4Hz,
                    ahenk = uiState.currentAhenk,
                    availableInstruments = if (uiState.droneTurkishMode) uiState.turkishInstruments else uiState.westernInstruments,
                    selectedInstrumentId = uiState.droneInstrumentId,
                    onSelectInstrument = onSelectDroneInstrument,
                    onToggleTurkishMode = onToggleDroneTurkishMode,
                    onSelectPitch = onSelectDronePitch,
                    onToggleFifth = onToggleDroneFifth,
                    onToggleDroneActive = onToggleDroneActive,
                    onOpenStudioGuide = onOpenStudioGuide
                )
            }

            3 -> item {
                MelodyRecorderSection(
                    isRecording = uiState.isRecordingMelody,
                    isPlayingBack = uiState.isPlayingSequence,
                    draftEvents = uiState.recorderDraftEvents,
                    savedMelodies = uiState.savedMelodies,
                    activeNotes = recorderActiveNotes,
                    lastNote = recorderLastNote,
                    turkishTheory = uiState.turkishTheory,
                    referenceA4Hz = uiState.settings.referenceA4Hz,
                    ahenk = uiState.currentAhenk,
                    westernOctaveStart = uiState.westernOctaveStart,
                    activeWesternMidis = uiState.activeWesternNotes.keys,
                    activeTurkishCommas = uiState.activeTurkishNotes.keys,
                    onShiftOctave = onShiftOctave,
                    onWesternNoteDown = onWesternNoteDown,
                    onWesternNoteUp = onWesternNoteUp,
                    onTurkishPerdeDown = onTurkishPerdeDown,
                    onTurkishPerdeUp = onTurkishPerdeUp,
                    onStartRecording = onStartRecording,
                    onStopRecording = onStopRecording,
                    onClearDraft = onClearDraft,
                    onPlayDraft = onPlayDraft,
                    onSaveDraft = onSaveDraft,
                    onPlaySaved = onPlaySaved,
                    onStopPlayback = onStopMelodyPlayback,
                    onDeleteSaved = onDeleteSaved
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

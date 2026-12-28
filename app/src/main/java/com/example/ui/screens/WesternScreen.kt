package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.InstrumentVisualizerType
import com.example.data.model.WesternCurriculum
import com.example.data.model.WesternLesson
import com.example.ui.components.ActiveNoteReadoutBar
import com.example.ui.components.CircleOfFifthsSection
import com.example.ui.components.InstrumentSelectorStrip
import com.example.ui.components.InstrumentVisualizerCard
import com.example.ui.components.MissingSampleBanner
import com.example.ui.components.PianoKeyboardCard
import com.example.ui.components.SectionHeading
import com.example.ui.components.StaffNotationCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.MainUiState

@Composable
fun WesternScreen(
    uiState: MainUiState,
    onSelectInstrument: (String) -> Unit,
    onShiftOctave: (Int) -> Unit,
    onNoteDown: (Int) -> Unit,
    onNoteUp: (Int) -> Unit,
    onOpenLesson: (String?) -> Unit,
    onPlaySteps: (List<List<Int>>, Long) -> Unit,
    onStopAll: () -> Unit,
    onCompleteLesson: (String, Int, Int) -> Unit,
    onAwardQuizXp: (Int) -> Unit,
    onOpenStudioGuide: () -> Unit,
    onRecordWrong: (questionId: String, topic: String, qText: String, options: List<String>, correctIdx: Int, explanation: String) -> Unit = { _, _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val openedLesson = WesternCurriculum.lessons.find { it.id == uiState.openWesternLessonId }
    if (openedLesson != null) {
        WesternLessonPlayer(
            lesson = openedLesson,
            uiState = uiState,
            onBack = { onOpenLesson(null) },
            onPlaySteps = onPlaySteps,
            onNoteDown = onNoteDown,
            onNoteUp = onNoteUp,
            onShiftOctave = onShiftOctave,
            onOpenStudioGuide = onOpenStudioGuide,
            onCompleteLesson = { score ->
                onCompleteLesson(openedLesson.id, score, openedLesson.xpReward)
            },
            onRecordWrong = onRecordWrong,
            modifier = modifier
        )
        return
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Keşif, 1 = Ders Yolu, 2 = Çember
    val currentStatus = uiState.currentWesternStatus
    val activeList = uiState.activeWesternNotes.values.toList()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeading(
                title = "Batı Müziği",
                subtitle = "Serbest klavye, 6 etkileşimli ünite ve Beşliler Çemberi"
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.testTag("western_tab_explore"),
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    icon = { Icon(Icons.Rounded.Piano, contentDescription = null, modifier = Modifier.size(17.dp)) }
                ) {
                    Text("Keşif", maxLines = 1)
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.testTag("western_tab_lessons"),
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    icon = { Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(17.dp)) }
                ) {
                    Text("Ders Yolu", maxLines = 1)
                }
                SegmentedButton(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.testTag("western_tab_cof"),
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    icon = { Icon(Icons.Rounded.DonutLarge, contentDescription = null, modifier = Modifier.size(17.dp)) }
                ) {
                    Text("Çember", maxLines = 1)
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    InstrumentSelectorStrip(
                        instruments = uiState.westernInstruments,
                        selectedId = uiState.settings.selectedWesternInstrument,
                        accentColor = MaterialTheme.colorScheme.primary,
                        accentContainer = MaterialTheme.colorScheme.primaryContainer,
                        onSelect = onSelectInstrument
                    )
                }

                item {
                    MissingSampleBanner(
                        status = currentStatus,
                        onOpenGuide = onOpenStudioGuide
                    )
                }

                item {
                    ActiveNoteReadoutBar(
                        activeNotes = activeList,
                        lastNote = uiState.lastWesternNote,
                        accentColor = MaterialTheme.colorScheme.primary,
                        accentContainer = MaterialTheme.colorScheme.primaryContainer,
                        extraBadge = "Polifoni: ${uiState.activeVoiceCount}/16"
                    )
                }

                item {
                    StaffNotationCard(
                        activeNotes = activeList,
                        lastNote = uiState.lastWesternNote,
                        accentColor = MaterialTheme.colorScheme.primary,
                        title = "Porte Görünümü"
                    )
                }

                item {
                    InstrumentVisualizerCard(
                        instrumentNameTr = currentStatus?.manifest?.nameTr ?: "Akustik Piyano",
                        visualizerType = currentStatus?.manifest?.visualizer ?: InstrumentVisualizerType.PIANO,
                        activeNotes = activeList,
                        lastNote = uiState.lastWesternNote,
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                }

                item {
                    PianoKeyboardCard(
                        octaveStart = uiState.westernOctaveStart,
                        activeMidis = uiState.activeWesternNotes.keys,
                        referenceA4Hz = uiState.settings.referenceA4Hz,
                        onShiftOctave = onShiftOctave,
                        onNoteDown = onNoteDown,
                        onNoteUp = onNoteUp
                    )
                }
            }

            1 -> {
                val lessons = WesternCurriculum.lessons
                val completedCount = lessons.count { uiState.lessonProgressMap[it.id]?.completed == true }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "İlerleme: $completedCount / ${lessons.size} Ders",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Anlatım → Dinle → Uygula → Test",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { completedCount.toFloat() / lessons.size.coerceAtLeast(1) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surface
                            )
                        }
                    }
                }

                items(lessons, key = { it.id }) { lesson ->
                    val prog = uiState.lessonProgressMap[lesson.id]
                    WesternLessonPathCard(
                        lesson = lesson,
                        completed = prog?.completed == true,
                        bestScore = prog?.bestScore,
                        onClick = { onOpenLesson(lesson.id) }
                    )
                }
            }

            2 -> {
                item {
                    InstrumentSelectorStrip(
                        instruments = uiState.westernInstruments,
                        selectedId = uiState.settings.selectedWesternInstrument,
                        accentColor = MaterialTheme.colorScheme.primary,
                        accentContainer = MaterialTheme.colorScheme.primaryContainer,
                        onSelect = onSelectInstrument
                    )
                }
                item {
                    MissingSampleBanner(status = currentStatus, onOpenGuide = onOpenStudioGuide)
                }
                item {
                    CircleOfFifthsSection(
                        activeNotes = activeList,
                        lastNote = uiState.lastWesternNote,
                        isPlaying = uiState.isPlayingSequence,
                        onPlaySteps = onPlaySteps,
                        onStop = onStopAll,
                        onAwardQuizXp = onAwardQuizXp
                    )
                }
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun WesternLessonPathCard(
    lesson: WesternLesson,
    completed: Boolean,
    bestScore: Int?,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (completed) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("western_lesson_card_${lesson.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (completed) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (completed) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Tamamlandı",
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                } else {
                    Text(
                        text = "${lesson.unitOrder}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = lesson.unitTitleTr,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (completed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = lesson.titleTr,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = buildString {
                        append(lesson.durationLabelTr)
                        append(" · +${lesson.xpReward} XP")
                        if (bestScore != null) append(" · En iyi: %$bestScore")
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = if (completed) Icons.Rounded.PlayArrow else Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Dersi aç",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

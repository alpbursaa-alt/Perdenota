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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SwapHoriz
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
import com.example.data.model.KomaViewMode
import com.example.data.model.PerdeDefinition
import com.example.data.model.TurkishLesson
import com.example.ui.components.ActiveNoteReadoutBar
import com.example.ui.components.GeckiWorkshopSection
import com.example.ui.components.InstrumentSelectorStrip
import com.example.ui.components.InstrumentVisualizerCard
import com.example.ui.components.KomaPerdeKeyboardCard
import com.example.ui.components.MissingSampleBanner
import com.example.ui.components.SectionHeading
import com.example.ui.components.StaffNotationCard
import com.example.ui.components.TuningComparisonCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.MainUiState

@Composable
fun TurkishScreen(
    uiState: MainUiState,
    onSelectInstrument: (String) -> Unit,
    onSelectKomaViewMode: (KomaViewMode) -> Unit,
    onSelectDortlu: (String?) -> Unit,
    onToggleBesli: () -> Unit,
    onPerdeDown: (Int, PerdeDefinition) -> Unit,
    onPerdeUp: (Int) -> Unit,
    onOpenLesson: (String?) -> Unit,
    onPreviewComma: (Int, Long) -> Unit,
    onPlayCommas: (List<Int>, Long) -> Unit,
    onPlayComparisonTone: (useTurkishInstrument: Boolean, targetHz: Double, label: String) -> Unit,
    onStopAll: () -> Unit,
    onCompleteLesson: (String, Int, Int) -> Unit,
    onAwardQuizXp: (Int) -> Unit,
    onRecordWrong: (questionId: String, topic: String, qText: String, options: List<String>, correctIdx: Int, explanation: String) -> Unit,
    onOpenWeakReview: () -> Unit,
    onOpenStudioGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val openedLesson = uiState.turkishLessons.find { it.id == uiState.openTurkishLessonId }
    if (openedLesson != null) {
        TurkishLessonPlayer(
            lesson = openedLesson,
            uiState = uiState,
            onBack = { onOpenLesson(null) },
            onPreviewComma = onPreviewComma,
            onPlayCommas = onPlayCommas,
            onPerdeDown = onPerdeDown,
            onPerdeUp = onPerdeUp,
            onSelectKomaViewMode = onSelectKomaViewMode,
            onOpenStudioGuide = onOpenStudioGuide,
            onCompleteLesson = { score ->
                onCompleteLesson(openedLesson.id, score, openedLesson.xpReward)
            },
            onRecordWrong = onRecordWrong,
            modifier = modifier
        )
        return
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Keşif, 1 = Ders Yolu, 2 = Geçki
    val currentStatus = uiState.currentTurkishStatus
    val activeList = uiState.activeTurkishNotes.values.toList()
    val theory = uiState.turkishTheory
    val turkishWeakCount = uiState.weakQuestions.count { it.section == "turkish" }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeading(
                title = "Türk Müziği",
                subtitle = "Arel-Ezgi-Uzdilek · 53 koma perde, makam seyri ve geçki atölyesi"
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.testTag("turkish_tab_explore"),
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    icon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(17.dp)) }
                ) {
                    Text("Keşif", maxLines = 1)
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.testTag("turkish_tab_lessons"),
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    icon = { Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(17.dp)) }
                ) {
                    Text("Ders Yolu", maxLines = 1)
                }
                SegmentedButton(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.testTag("turkish_tab_gecki"),
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    icon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(17.dp)) }
                ) {
                    Text("Geçki", maxLines = 1)
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    InstrumentSelectorStrip(
                        instruments = uiState.turkishInstruments,
                        selectedId = uiState.settings.selectedTurkishInstrument,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        accentContainer = MaterialTheme.colorScheme.secondaryContainer,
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
                        lastNote = uiState.lastTurkishNote,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        accentContainer = MaterialTheme.colorScheme.secondaryContainer,
                        extraBadge = uiState.currentAhenk.nameTr
                    )
                }

                item {
                    StaffNotationCard(
                        activeNotes = activeList,
                        lastNote = uiState.lastTurkishNote,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        title = "Porte ve Arıza İşaretleri"
                    )
                }

                item {
                    InstrumentVisualizerCard(
                        instrumentNameTr = currentStatus?.manifest?.nameTr ?: "Tanbur",
                        visualizerType = currentStatus?.manifest?.visualizer ?: InstrumentVisualizerType.FRETTED_TANBUR,
                        activeNotes = activeList,
                        lastNote = uiState.lastTurkishNote,
                        accentColor = MaterialTheme.colorScheme.secondary
                    )
                }

                item {
                    TuningComparisonCard(
                        selectedComma = uiState.lastTurkishNote?.commaIndexInOctave ?: 17, // Default Segâh
                        theory = theory,
                        referenceA4Hz = uiState.settings.referenceA4Hz,
                        ahenk = uiState.currentAhenk,
                        onPlayWestern = { hz, label -> onPlayComparisonTone(false, hz, label) },
                        onPlayTurkish = { hz, label -> onPlayComparisonTone(true, hz, label) }
                    )
                }

                item {
                    KomaPerdeKeyboardCard(
                        perdeler = theory?.perdelerFromRast.orEmpty(),
                        dortluler = theory?.dortluler.orEmpty(),
                        viewMode = uiState.settings.komaViewMode,
                        selectedDortlu = uiState.selectedDortlu,
                        showBesliExtension = uiState.showBesliExtension,
                        activeCommas = uiState.activeTurkishNotes.keys,
                        referenceA4Hz = uiState.settings.referenceA4Hz,
                        ahenk = uiState.currentAhenk,
                        onSelectViewMode = onSelectKomaViewMode,
                        onSelectDortlu = onSelectDortlu,
                        onToggleBesli = onToggleBesli,
                        onPerdeDown = onPerdeDown,
                        onPerdeUp = onPerdeUp
                    )
                }
            }

            1 -> {
                val lessons = uiState.turkishLessons
                val completedCount = lessons.count { uiState.lessonProgressMap[it.id]?.completed == true }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "İlerleme: $completedCount / ${lessons.size} Ders",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Anlatım → Seyir → Uygula → Test",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { completedCount.toFloat() / lessons.size.coerceAtLeast(1) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.surface
                            )
                        }
                    }
                }

                if (uiState.weakQuestions.isNotEmpty()) {
                    item {
                        Surface(
                            onClick = onOpenWeakReview,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("turkish_weak_review_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Psychology,
                                    contentDescription = "Zayıf konu tekrarı",
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Zayıf Konu Tekrar Havuzu",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Toplam ${uiState.weakQuestions.size} soru bekliyor ($turkishWeakCount Türk müziği).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Tekrara başla",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                items(lessons, key = { it.id }) { lesson ->
                    val prog = uiState.lessonProgressMap[lesson.id]
                    TurkishLessonPathCard(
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
                        instruments = uiState.turkishInstruments,
                        selectedId = uiState.settings.selectedTurkishInstrument,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        accentContainer = MaterialTheme.colorScheme.secondaryContainer,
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
                    GeckiWorkshopSection(
                        theory = theory,
                        activeNotes = activeList,
                        lastNote = uiState.lastTurkishNote,
                        instrumentNameTr = currentStatus?.manifest?.nameTr ?: "Tanbur",
                        visualizerType = currentStatus?.manifest?.visualizer ?: InstrumentVisualizerType.FRETTED_TANBUR,
                        isPlaying = uiState.isPlayingSequence,
                        onPlayCommas = onPlayCommas,
                        onStop = onStopAll,
                        onCorrectXp = onAwardQuizXp,
                        onRecordWrong = onRecordWrong
                    )
                }
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun TurkishLessonPathCard(
    lesson: TurkishLesson,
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
            .testTag("turkish_lesson_card_${lesson.id}")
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
                        if (completed) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer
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
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = lesson.unitTitleTr,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (completed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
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

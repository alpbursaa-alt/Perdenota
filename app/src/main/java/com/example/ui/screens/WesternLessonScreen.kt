package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.InstrumentVisualizerType
import com.example.data.model.WesternLesson
import com.example.ui.components.InstrumentVisualizerCard
import com.example.ui.components.MissingSampleBanner
import com.example.ui.components.PianoKeyboardCard
import com.example.ui.components.StaffNotationCard
import com.example.ui.theme.BrassGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.MainUiState

/**
 * Interactive 4-stage lesson player:
 * 0: Kısa Anlatım -> 1: Dinle ve Gör -> 2: Uygula -> 3: Mini Test
 */
@Composable
fun WesternLessonPlayer(
    lesson: WesternLesson,
    uiState: MainUiState,
    onBack: () -> Unit,
    onPlaySteps: (List<List<Int>>, Long) -> Unit,
    onNoteDown: (Int) -> Unit,
    onNoteUp: (Int) -> Unit,
    onShiftOctave: (Int) -> Unit,
    onOpenStudioGuide: () -> Unit,
    onCompleteLesson: (scorePercent: Int) -> Unit,
    onRecordWrong: (questionId: String, topic: String, qText: String, options: List<String>, correctIdx: Int, explanation: String) -> Unit = { _, _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var step by rememberSaveable(lesson.id) { mutableIntStateOf(0) }
    var matchedMidis by remember(lesson.id) { mutableStateOf(setOf<Int>()) }
    var showHint by rememberSaveable(lesson.id) { mutableStateOf(false) }

    val selectedAnswers = remember(lesson.id) { mutableStateMapOf<Int, Int>() }
    var quizSubmitted by rememberSaveable(lesson.id) { mutableStateOf(false) }

    val currentStatus = uiState.currentWesternStatus
    val activeList = uiState.activeWesternNotes.values.toList()
    val practiceComplete = lesson.practice.targetMidis.all { it in matchedMidis }

    val stepLabels = listOf("1. Anlatım", "2. Dinle & Gör", "3. Uygula", "4. Mini Test")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with back button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("lesson_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Ders yoluna dön")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ünite ${lesson.unitOrder} · ${lesson.unitTitleTr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = lesson.titleTr,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = BrassGold.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = "+${lesson.xpReward} XP",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 4-step progress chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                stepLabels.forEachIndexed { idx, label ->
                    val selected = step == idx
                    FilterChip(
                        selected = selected,
                        onClick = { step = idx },
                        modifier = Modifier.testTag("lesson_step_$idx"),
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }

        when (step) {
            0 -> { // Kısa Anlatım
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Kısa Anlatım", style = MaterialTheme.typography.titleMedium)
                            lesson.summaryParagraphs.forEach { para ->
                                Text(
                                    text = para,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Öne Çıkan Noktalar",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            lesson.keyPointsTr.forEach { kp ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 7.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    Text(
                                        text = kp,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> { // Dinle ve Gör
                item {
                    MissingSampleBanner(status = currentStatus, onOpenGuide = onOpenStudioGuide)
                }
                item {
                    StaffNotationCard(
                        activeNotes = activeList,
                        lastNote = uiState.lastWesternNote,
                        accentColor = MaterialTheme.colorScheme.primary,
                        title = "Eş Zamanlı Porte"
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
                lesson.examples.forEach { ex ->
                    item(key = ex.id) {
                        Surface(
                            onClick = { onPlaySteps(ex.stepsMidi, ex.stepDelayMs) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lesson_example_${ex.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = "Dinle",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ex.titleTr, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        ex.subtitleTr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> { // Uygula
                item {
                    MissingSampleBanner(status = currentStatus, onOpenGuide = onOpenStudioGuide)
                }
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = if (practiceComplete) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (practiceComplete) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (practiceComplete) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = if (practiceComplete) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (practiceComplete) "Harika! Hedef notalar bulundu." else "Uygulama Görevi",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Text(
                                text = lesson.practice.promptTr,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Bulunan: ${matchedMidis.size} / ${lesson.practice.targetMidis.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onPlaySteps(lesson.practice.targetMidis.sorted().map { listOf(it) }, 460L) }
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Hedefi Dinle")
                                }
                                OutlinedButton(onClick = { showHint = !showHint }) {
                                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("İpucu")
                                }
                                if (matchedMidis.isNotEmpty()) {
                                    OutlinedButton(onClick = { matchedMidis = emptySet() }) {
                                        Text("Sıfırla")
                                    }
                                }
                            }
                            AnimatedVisibility(visible = showHint) {
                                Text(
                                    text = lesson.practice.hintTr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                item {
                    StaffNotationCard(
                        activeNotes = activeList,
                        lastNote = uiState.lastWesternNote,
                        accentColor = MaterialTheme.colorScheme.primary,
                        title = "Çalınan Notalar"
                    )
                }
                item {
                    PianoKeyboardCard(
                        octaveStart = uiState.westernOctaveStart,
                        activeMidis = uiState.activeWesternNotes.keys,
                        referenceA4Hz = uiState.settings.referenceA4Hz,
                        onShiftOctave = onShiftOctave,
                        onNoteDown = { midi ->
                            onNoteDown(midi)
                            if (midi in lesson.practice.targetMidis) {
                                matchedMidis = matchedMidis + midi
                            }
                        },
                        onNoteUp = onNoteUp
                    )
                }
            }

            3 -> { // Mini Test
                lesson.quiz.forEachIndexed { qIdx, q ->
                    item(key = q.id) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                        text = "Soru ${qIdx + 1}/${lesson.quiz.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (q.audioStepsMidi != null) {
                                        OutlinedButton(
                                            onClick = { onPlaySteps(q.audioStepsMidi, 440L) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text("Dinle")
                                        }
                                    }
                                }
                                Text(q.questionTr, style = MaterialTheme.typography.titleSmall)

                                q.options.forEachIndexed { oIdx, opt ->
                                    val picked = selectedAnswers[qIdx] == oIdx
                                    val isCorrect = oIdx == q.correctIndex
                                    val bg = when {
                                        quizSubmitted && isCorrect -> MaterialTheme.colorScheme.tertiaryContainer
                                        quizSubmitted && picked && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                                        picked -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    }
                                    val border = when {
                                        quizSubmitted && isCorrect -> MaterialTheme.colorScheme.tertiary
                                        quizSubmitted && picked && !isCorrect -> MaterialTheme.colorScheme.error
                                        picked -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }

                                    Surface(
                                        onClick = {
                                            if (!quizSubmitted) selectedAnswers[qIdx] = oIdx
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = bg,
                                        border = BorderStroke(1.dp, border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("lesson_q_${qIdx}_opt_$oIdx")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                            if (quizSubmitted && isCorrect) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Doğru", tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                                            } else if (quizSubmitted && picked) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Yanlış", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = quizSubmitted) {
                                    Text(
                                        text = q.explanationTr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    if (!quizSubmitted) {
                        Button(
                            onClick = {
                                quizSubmitted = true
                                lesson.quiz.forEachIndexed { qIdx, q ->
                                    if (selectedAnswers[qIdx] != q.correctIndex) {
                                        onRecordWrong(
                                            q.id,
                                            lesson.titleTr,
                                            q.questionTr,
                                            q.options,
                                            q.correctIndex,
                                            q.explanationTr
                                        )
                                    }
                                }
                                val correct = lesson.quiz.indices.count { selectedAnswers[it] == lesson.quiz[it].correctIndex }
                                val percent = (correct * 100) / lesson.quiz.size.coerceAtLeast(1)
                                onCompleteLesson(percent)
                            },
                            enabled = selectedAnswers.size == lesson.quiz.size,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lesson_submit_quiz_button")
                        ) {
                            Text("Testi Değerlendir ve Dersi Tamamla")
                        }
                    } else {
                        val correct = lesson.quiz.indices.count { selectedAnswers[it] == lesson.quiz[it].correctIndex }
                        val percent = (correct * 100) / lesson.quiz.size.coerceAtLeast(1)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = BrassGold, modifier = Modifier.size(32.dp))
                                Text(
                                    text = "Skor: %$percent ($correct/${lesson.quiz.size})",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "İlerlemeniz cihazdaki Room veritabanına kaydedildi.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(onClick = onBack, modifier = Modifier.testTag("lesson_finish_back_button")) {
                                    Text("Ders Yoluna Dön")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Prev / Next navigation bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step-- },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Önceki")
                    }
                }
                if (step < 3) {
                    Button(
                        onClick = { step++ },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lesson_next_step_button")
                    ) {
                        Text("Devam Et")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.KomaViewMode
import com.example.data.model.MusicMath
import com.example.data.model.MusicSection
import com.example.data.model.PerdeDefinition
import com.example.data.model.TurkishLesson
import com.example.ui.components.InstrumentVisualizerCard
import com.example.ui.components.KomaPerdeKeyboardCard
import com.example.ui.components.MissingSampleBanner
import com.example.ui.components.StaffNotationCard
import com.example.ui.theme.BrassGold
import com.example.ui.theme.ConservatoryEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.MainUiState
import kotlinx.coroutines.delay

/**
 * 4-step Turkish Music lesson player:
 * 0: Anlatım -> 1: Seyir Animasyonu (step + auto playback) -> 2: Uygula -> 3: Mini Test
 */
@Composable
fun TurkishLessonPlayer(
    lesson: TurkishLesson,
    uiState: MainUiState,
    onBack: () -> Unit,
    onPreviewComma: (Int, Long) -> Unit,
    onPlayCommas: (List<Int>, Long) -> Unit,
    onPerdeDown: (Int, PerdeDefinition) -> Unit,
    onPerdeUp: (Int) -> Unit,
    onSelectKomaViewMode: (KomaViewMode) -> Unit,
    onOpenStudioGuide: () -> Unit,
    onCompleteLesson: (scorePercent: Int) -> Unit,
    onRecordWrong: (questionId: String, topic: String, qText: String, options: List<String>, correctIdx: Int, explanation: String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val theory = uiState.turkishTheory ?: return
    var step by rememberSaveable(lesson.id) { mutableIntStateOf(0) }

    // Seyir Animation State
    var seyirIdx by rememberSaveable(lesson.id) { mutableIntStateOf(0) }
    var autoPlayingSeyir by rememberSaveable(lesson.id) { mutableStateOf(false) }
    var slowSpeed by rememberSaveable(lesson.id) { mutableStateOf(false) }
    val stepDelayMs = if (slowSpeed) 950L else 560L

    // Practice state
    var matchedCommas by remember(lesson.id) { mutableStateOf(setOf<Int>()) }
    var showHint by rememberSaveable(lesson.id) { mutableStateOf(false) }

    // Quiz state
    val selectedAnswers = remember(lesson.id) { mutableStateMapOf<Int, Int>() }
    var quizSubmitted by rememberSaveable(lesson.id) { mutableStateOf(false) }

    val currentStatus = uiState.currentTurkishStatus
    val seyirSteps = lesson.seyirSteps
    val safeSeyirIdx = seyirIdx.coerceIn(0, (seyirSteps.size - 1).coerceAtLeast(0))
    val currentSeyirStep = seyirSteps.getOrNull(safeSeyirIdx)

    // Auto-advance seyir timer synced with real audio preview
    LaunchedEffect(autoPlayingSeyir, safeSeyirIdx, step, slowSpeed) {
        if (step == 1 && autoPlayingSeyir && currentSeyirStep != null) {
            onPreviewComma(currentSeyirStep.comma, stepDelayMs - 60L)
            delay(stepDelayMs)
            if (safeSeyirIdx < seyirSteps.lastIndex) {
                seyirIdx = safeSeyirIdx + 1
            } else {
                autoPlayingSeyir = false
            }
        }
    }

    // Build displayed note for Staff + Visualizer in Step 1 (Seyir) even when not actively pressed
    val seyirActiveList = if (step == 1 && currentSeyirStep != null) {
        val perde = theory.findPerde(currentSeyirStep.comma)
        listOf(
            MusicMath.turkishPerdeToDisplay(
                commaFromRast = currentSeyirStep.comma,
                perde = perde,
                referenceA4Hz = uiState.settings.referenceA4Hz,
                ahenk = uiState.currentAhenk
            )
        )
    } else {
        uiState.activeTurkishNotes.values.toList()
    }

    val practiceComplete = lesson.practice.targetCommas.all { it in matchedCommas }
    val stepLabels = listOf("1. Anlatım", "2. Seyir", "3. Uygula", "4. Mini Test")
    val secondary = MaterialTheme.colorScheme.secondary

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("tr_lesson_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Ders yoluna dön")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ünite ${lesson.unitOrder} · ${lesson.unitTitleTr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = secondary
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
                        color = secondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Step selector pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                stepLabels.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = step == idx,
                        onClick = {
                            autoPlayingSeyir = false
                            step = idx
                        },
                        modifier = Modifier.testTag("tr_lesson_step_$idx"),
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = secondary
                        )
                    )
                }
            }
        }

        when (step) {
            0 -> { // Anlatım
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Kısa Anlatım", style = MaterialTheme.typography.titleMedium)
                            lesson.summaryParagraphs.forEach { p ->
                                Text(p, style = MaterialTheme.typography.bodyLarge)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Temel Kurallar", style = MaterialTheme.typography.titleSmall, color = secondary)
                            lesson.keyPointsTr.forEach { kp ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 7.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(secondary)
                                    )
                                    Text(kp, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            1 -> { // Step-controlled Seyir Animation
                item {
                    MissingSampleBanner(status = currentStatus, onOpenGuide = onOpenStudioGuide)
                }
                item {
                    StaffNotationCard(
                        activeNotes = seyirActiveList,
                        lastNote = seyirActiveList.firstOrNull(),
                        accentColor = secondary,
                        title = "Seyir · Canlı Porte"
                    )
                }
                item {
                    InstrumentVisualizerCard(
                        instrumentNameTr = currentStatus?.manifest?.nameTr ?: "Tanbur",
                        visualizerType = currentStatus?.manifest?.visualizer ?: InstrumentVisualizerType.FRETTED_TANBUR,
                        activeNotes = seyirActiveList,
                        lastNote = seyirActiveList.firstOrNull(),
                        accentColor = secondary
                    )
                }

                // Current Step Explanation & Controls
                if (currentSeyirStep != null) {
                    item {
                        val roleColor = roleBadgeColor(currentSeyirStep.role, secondary)
                        val perde = theory.findPerde(currentSeyirStep.comma)

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("seyir_step_control_card"),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, roleColor.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(shape = RoundedCornerShape(8.dp), color = roleColor.copy(alpha = 0.16f)) {
                                            Text(
                                                text = currentSeyirStep.roleLabelTr,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = roleColor,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Text(
                                            text = "${perde.nameTr} (K${perde.comma})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "${safeSeyirIdx + 1}/${seyirSteps.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Text(currentSeyirStep.noteTr, style = MaterialTheme.typography.bodyMedium)

                                // Playback & Step Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            autoPlayingSeyir = false
                                            val prev = (safeSeyirIdx - 1).coerceAtLeast(0)
                                            seyirIdx = prev
                                            onPreviewComma(seyirSteps[prev].comma, 520L)
                                        },
                                        enabled = safeSeyirIdx > 0,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("seyir_prev_step")
                                    ) {
                                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Önceki adım", modifier = Modifier.size(20.dp))
                                    }

                                    Button(
                                        onClick = {
                                            if (!autoPlayingSeyir && safeSeyirIdx >= seyirSteps.lastIndex) {
                                                seyirIdx = 0
                                            }
                                            autoPlayingSeyir = !autoPlayingSeyir
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = secondary),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("seyir_play_pause")
                                    ) {
                                        Icon(
                                            imageVector = if (autoPlayingSeyir) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (autoPlayingSeyir) "Durdur" else "Otomatik Oynat")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            autoPlayingSeyir = false
                                            val next = (safeSeyirIdx + 1).coerceAtMost(seyirSteps.lastIndex)
                                            seyirIdx = next
                                            onPreviewComma(seyirSteps[next].comma, 520L)
                                        },
                                        enabled = safeSeyirIdx < seyirSteps.lastIndex,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("seyir_next_step")
                                    ) {
                                        Icon(Icons.Rounded.SkipNext, contentDescription = "Sonraki adım", modifier = Modifier.size(20.dp))
                                    }
                                }

                                // Speed toggle
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !slowSpeed,
                                        onClick = { slowSpeed = false },
                                        label = { Text("Normal Hız") }
                                    )
                                    FilterChip(
                                        selected = slowSpeed,
                                        onClick = { slowSpeed = true },
                                        label = { Text("Yavaş Hız") }
                                    )
                                }
                            }
                        }
                    }

                    // Tappable Seyir Step Timeline
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            seyirSteps.forEachIndexed { idx, s ->
                                val perde = theory.findPerde(s.comma)
                                val rc = roleBadgeColor(s.role, secondary)
                                val selected = idx == safeSeyirIdx
                                Surface(
                                    onClick = {
                                        autoPlayingSeyir = false
                                        seyirIdx = idx
                                        onPreviewComma(s.comma, 520L)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) rc else rc.copy(alpha = 0.14f),
                                    border = BorderStroke(if (selected) 2.dp else 1.dp, rc.copy(alpha = 0.55f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = perde.nameTr,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = s.roleLabelTr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) Color.White.copy(alpha = 0.9f) else rc
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> { // Uygula
                item { MissingSampleBanner(status = currentStatus, onOpenGuide = onOpenStudioGuide) }
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = if (practiceComplete) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.58f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (practiceComplete) MaterialTheme.colorScheme.tertiary else secondary.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (practiceComplete) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = if (practiceComplete) MaterialTheme.colorScheme.tertiary else secondary
                                )
                                Text(
                                    text = if (practiceComplete) "Tebrikler! Tüm hedef perdeler bulundu." else "Uygulama Görevi",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Text(lesson.practice.promptTr, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Bulunan: ${matchedCommas.size} / ${lesson.practice.targetCommas.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onPlayCommas(lesson.practice.targetCommas.sorted(), 520L) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Hedefi Dinle")
                                }
                                OutlinedButton(onClick = { showHint = !showHint }) {
                                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("İpucu")
                                }
                                if (matchedCommas.isNotEmpty()) {
                                    OutlinedButton(onClick = { matchedCommas = emptySet() }) { Text("Sıfırla") }
                                }
                            }
                            AnimatedVisibility(visible = showHint) {
                                Text(lesson.practice.hintTr, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                item {
                    StaffNotationCard(
                        activeNotes = uiState.activeTurkishNotes.values.toList(),
                        lastNote = uiState.lastTurkishNote,
                        accentColor = secondary,
                        title = "Çalınan Perdeler"
                    )
                }
                item {
                    // Include extended perdeler (like Irak -5 for Rast yeden!) so every practice target is playable
                    val keyboardPerdeler = remember(theory) {
                        (theory.extendedPerdeler.filter { it.comma == -5 } + theory.perdelerFromRast)
                            .distinctBy { it.comma }
                            .sortedBy { it.comma }
                    }
                    KomaPerdeKeyboardCard(
                        perdeler = keyboardPerdeler,
                        dortluler = theory.dortluler,
                        viewMode = uiState.settings.komaViewMode,
                        selectedDortlu = null,
                        showBesliExtension = false,
                        activeCommas = uiState.activeTurkishNotes.keys,
                        referenceA4Hz = uiState.settings.referenceA4Hz,
                        ahenk = uiState.currentAhenk,
                        onSelectViewMode = onSelectKomaViewMode,
                        onSelectDortlu = {},
                        onToggleBesli = {},
                        onPerdeDown = { comma, perde ->
                            onPerdeDown(comma, perde)
                            if (comma in lesson.practice.targetCommas) {
                                matchedCommas = matchedCommas + comma
                            }
                        },
                        onPerdeUp = onPerdeUp
                    )
                }
            }

            3 -> { // Mini Test (logs wrong answers to Room weak_questions!)
                lesson.quiz.forEachIndexed { qIdx, q ->
                    item(key = q.id) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Soru ${qIdx + 1}/${lesson.quiz.size}", style = MaterialTheme.typography.labelMedium, color = secondary)
                                    if (q.audioCommas != null) {
                                        OutlinedButton(
                                            onClick = { onPlayCommas(q.audioCommas, 380L) },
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
                                        picked -> MaterialTheme.colorScheme.secondaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    }
                                    val border = when {
                                        quizSubmitted && isCorrect -> MaterialTheme.colorScheme.tertiary
                                        quizSubmitted && picked && !isCorrect -> MaterialTheme.colorScheme.error
                                        picked -> secondary
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }

                                    Surface(
                                        onClick = { if (!quizSubmitted) selectedAnswers[qIdx] = oIdx },
                                        shape = RoundedCornerShape(12.dp),
                                        color = bg,
                                        border = BorderStroke(1.dp, border),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tr_lesson_q_${qIdx}_opt_$oIdx")
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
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
                                    Text(q.explanationTr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                var correct = 0
                                lesson.quiz.forEachIndexed { i, q ->
                                    if (selectedAnswers[i] == q.correctIndex) {
                                        correct++
                                    } else {
                                        onRecordWrong(q.id, lesson.unitTitleTr, q.questionTr, q.options, q.correctIndex, q.explanationTr)
                                    }
                                }
                                val percent = (correct * 100) / lesson.quiz.size.coerceAtLeast(1)
                                onCompleteLesson(percent)
                            },
                            enabled = selectedAnswers.size == lesson.quiz.size,
                            colors = ButtonDefaults.buttonColors(containerColor = secondary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tr_lesson_submit_quiz")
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
                                Text("Skor: %$percent ($correct/${lesson.quiz.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (correct < lesson.quiz.size) {
                                        "Yanlış sorular Zayıf Konu Tekrar Havuzuna eklendi."
                                    } else {
                                        "Kusursuz! Tüm sorular doğru."
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = secondary)) {
                                    Text("Ders Yoluna Dön")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Prev / Next controls
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) {
                    OutlinedButton(onClick = { autoPlayingSeyir = false; step-- }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Önceki")
                    }
                }
                if (step < 3) {
                    Button(
                        onClick = { autoPlayingSeyir = false; step++ },
                        colors = ButtonDefaults.buttonColors(containerColor = secondary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tr_lesson_next_step")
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

private fun roleBadgeColor(role: String, defaultAccent: Color): Color = when (role) {
    "durak" -> ConservatoryEmerald
    "guclu" -> defaultAccent
    "yeden" -> Color(0xFF1B5E6B)
    "asma" -> BrassGold
    else -> Color(0xFF7B6E62)
}

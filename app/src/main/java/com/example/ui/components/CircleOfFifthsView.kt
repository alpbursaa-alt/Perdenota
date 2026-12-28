package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.ActiveNoteDisplay
import com.example.data.model.CircleKeyInfo
import com.example.data.model.CircleOfFifthsData
import com.example.ui.theme.BrassGold
import com.example.ui.theme.ConservatoryEmerald
import com.example.ui.theme.MonoFontFamily
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class CofQuizPrompt(
    val questionTr: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationTr: String,
    val highlightKeyIndex: Int
)

@Composable
fun CircleOfFifthsSection(
    activeNotes: List<ActiveNoteDisplay>,
    lastNote: ActiveNoteDisplay?,
    isPlaying: Boolean,
    onPlaySteps: (List<List<Int>>, Long) -> Unit,
    onStop: () -> Unit,
    onAwardQuizXp: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 = Keşif, 1 = Quiz
    var selectedKeyIdx by rememberSaveable { mutableIntStateOf(0) }
    var minorFocused by rememberSaveable { mutableStateOf(false) }

    // Quiz state
    var quizSeed by rememberSaveable { mutableIntStateOf(1) }
    var quizScore by rememberSaveable { mutableIntStateOf(0) }
    var quizAnsweredCount by rememberSaveable { mutableIntStateOf(0) }
    var pickedOption by rememberSaveable { mutableIntStateOf(-1) }

    val currentKey = CircleOfFifthsData.keys[selectedKeyIdx]
    val subIdx = CircleOfFifthsData.subdominantIndex(selectedKeyIdx)
    val domIdx = CircleOfFifthsData.dominantIndex(selectedKeyIdx)
    val haptics = LocalHapticFeedback.current

    val quizPrompt = remember(quizSeed) { generateCofQuizPrompt(quizSeed) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = mode == 0,
                onClick = { mode = 0 },
                modifier = Modifier.testTag("cof_mode_explore"),
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                icon = { Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(18.dp)) }
            ) { Text("Keşif") }
            SegmentedButton(
                selected = mode == 1,
                onClick = { mode = 1 },
                modifier = Modifier.testTag("cof_mode_quiz"),
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                icon = { Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp)) }
            ) { Text("Quiz Modu") }
        }

        // Radial Interactive Wheel
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("circle_of_fifths_wheel_card"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 1.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                CircleOfFifthsWheel(
                    selectedIndex = if (mode == 1 && pickedOption >= 0) quizPrompt.highlightKeyIndex else selectedKeyIdx,
                    minorFocused = minorFocused,
                    subIdx = if (mode == 0) subIdx else -1,
                    domIdx = if (mode == 0) domIdx else -1,
                    centerTitle = if (mode == 0) {
                        if (minorFocused) currentKey.minorLabel else currentKey.majorLabel
                    } else {
                        "?"
                    },
                    centerSubtitle = if (mode == 0) {
                        currentKey.signatureAccidentalLabel
                    } else {
                        "Skor: $quizScore/$quizAnsweredCount"
                    },
                    onTapWedge = { idx, isMinor ->
                        if (mode == 0) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedKeyIdx = idx
                            minorFocused = isMinor
                            val k = CircleOfFifthsData.keys[idx]
                            val chord = if (isMinor) {
                                listOf(k.tonicMidi - 3, k.tonicMidi, k.tonicMidi + 4)
                            } else {
                                k.diatonicMajorChords.first().midiNotes
                            }
                            onPlaySteps(listOf(chord), 650L)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .aspectRatio(1f)
                )
            }
        }

        if (mode == 0) {
            // Live Staff showing chords played from the wheel
            StaffNotationCard(
                activeNotes = activeNotes,
                lastNote = lastNote,
                accentColor = MaterialTheme.colorScheme.primary,
                title = "Canlı Porte"
            )

            // Detailed Key Info Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (minorFocused) {
                                    "${currentKey.minorNameTr} (${currentKey.minorLabel})"
                                } else {
                                    "${currentKey.majorNameTr} (${currentKey.majorLabel})"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val accDetail = if (currentKey.sharpsOrFlatsList.isEmpty()) {
                                "Donanımda arıza yok (tümü doğal)"
                            } else {
                                "${currentKey.signatureAccidentalLabel}: ${currentKey.sharpsOrFlatsList.joinToString(", ")}"
                            }
                            Text(
                                text = accDetail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Mini Key Signature Treble Clef
                    KeySignatureMiniStaff(keyInfo = currentKey)

                    // Play buttons row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onPlaySteps(currentKey.majorScaleStepsMidi, 280L) },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("cof_play_major_scale")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Majör Dizi")
                        }
                        OutlinedButton(
                            onClick = { onPlaySteps(currentKey.relativeMinorScaleStepsMidi, 280L) },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("cof_play_minor_scale")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("İlgili Minör")
                        }
                        OutlinedButton(
                            onClick = { onPlaySteps(currentKey.cadenceProgressionMidi, 620L) },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("cof_play_cadence")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("I–IV–V–I")
                        }
                        if (isPlaying) {
                            OutlinedButton(
                                onClick = onStop,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Durdur", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Neighbor Keys
                    Text(
                        text = "Yakın Tonlar ve İlgili Minör",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val subKey = CircleOfFifthsData.keys[subIdx]
                        val domKey = CircleOfFifthsData.keys[domIdx]
                        FilterChip(
                            selected = minorFocused,
                            onClick = {
                                minorFocused = true
                                val chord = listOf(currentKey.tonicMidi - 3, currentKey.tonicMidi, currentKey.tonicMidi + 4)
                                onPlaySteps(listOf(chord), 650L)
                            },
                            label = { Text("İlgili: ${currentKey.minorLabel}") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                selectedKeyIdx = subIdx
                                minorFocused = false
                                onPlaySteps(listOf(subKey.diatonicMajorChords.first().midiNotes), 650L)
                            },
                            label = { Text("IV: ${subKey.majorLabel}") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                selectedKeyIdx = domIdx
                                minorFocused = false
                                onPlaySteps(listOf(domKey.diatonicMajorChords.first().midiNotes), 650L)
                            },
                            label = { Text("V: ${domKey.majorLabel}") }
                        )
                    }

                    // 7 Diatonic Chords
                    Text(
                        text = "Diyatonik Akorlar (dinlemek için dokunun)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        currentKey.diatonicMajorChords.forEach { chord ->
                            Surface(
                                onClick = { onPlaySteps(listOf(chord.midiNotes), 720L) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("cof_chord_${chord.roman}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = chord.roman,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = chord.chordName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = chord.functionTr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Quiz Mode Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cof_quiz_card"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Beşliler Çemberi Quizi",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Skor: $quizScore / $quizAnsweredCount",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = quizPrompt.questionTr,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    quizPrompt.options.forEachIndexed { idx, opt ->
                        val answered = pickedOption >= 0
                        val isCorrect = idx == quizPrompt.correctIndex
                        val isPicked = idx == pickedOption
                        val bg = when {
                            answered && isCorrect -> MaterialTheme.colorScheme.tertiaryContainer
                            answered && isPicked && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        }
                        val border = when {
                            answered && isCorrect -> MaterialTheme.colorScheme.tertiary
                            answered && isPicked && !isCorrect -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }

                        Surface(
                            onClick = {
                                if (!answered) {
                                    pickedOption = idx
                                    quizAnsweredCount++
                                    if (isCorrect) {
                                        quizScore++
                                        onAwardQuizXp(10)
                                    }
                                    selectedKeyIdx = quizPrompt.highlightKeyIndex
                                    minorFocused = false
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = bg,
                            border = BorderStroke(1.dp, border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cof_quiz_option_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                if (answered && isCorrect) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Doğru", tint = MaterialTheme.colorScheme.tertiary)
                                } else if (answered && isPicked) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Yanlış", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = pickedOption >= 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = quizPrompt.explanationTr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    pickedOption = -1
                                    quizSeed++
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cof_quiz_next"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sonraki Soru")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircleOfFifthsWheel(
    selectedIndex: Int,
    minorFocused: Boolean,
    subIdx: Int,
    domIdx: Int,
    centerTitle: String,
    centerSubtitle: String,
    onTapWedge: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondary = MaterialTheme.colorScheme.secondary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val outline = MaterialTheme.colorScheme.outlineVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surface = MaterialTheme.colorScheme.surface

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = offset.x - cx
                        val dy = offset.y - cy
                        val dist = hypot(dx, dy)
                        val maxR = minOf(cx, cy)
                        if (dist in (maxR * 0.34f)..maxR) {
                            var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            deg = (deg + 90f + 15f + 360f) % 360f
                            val wedge = (deg / 30f).toInt().coerceIn(0, 11)
                            val isMinor = dist < maxR * 0.66f
                            onTapWedge(wedge, isMinor)
                        }
                    }
                }
        ) {
            val maxR = minOf(size.width, size.height) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = maxR
            val midR = maxR * 0.66f
            val innerR = maxR * 0.34f

            val majorTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val minorTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }

            CircleOfFifthsData.keys.forEach { key ->
                val idx = key.index
                val startAngle = -90f - 15f + idx * 30f
                val isSelected = idx == selectedIndex
                val isNeighbor = idx == subIdx || idx == domIdx

                val majorFill = when {
                    isSelected && !minorFocused -> primary
                    isSelected && minorFocused -> primaryContainer
                    isNeighbor -> BrassGold.copy(alpha = 0.34f)
                    else -> surfaceVariant.copy(alpha = 0.55f)
                }
                val minorFill = when {
                    isSelected && minorFocused -> secondary
                    isSelected && !minorFocused -> ConservatoryEmerald.copy(alpha = 0.25f)
                    isNeighbor -> BrassGold.copy(alpha = 0.16f)
                    else -> surface
                }

                // Outer Major sector
                drawArc(
                    color = majorFill,
                    startAngle = startAngle,
                    sweepAngle = 30f,
                    useCenter = true,
                    topLeft = Offset(center.x - outerR, center.y - outerR),
                    size = Size(outerR * 2, outerR * 2)
                )
                drawArc(
                    color = outline,
                    startAngle = startAngle,
                    sweepAngle = 30f,
                    useCenter = true,
                    topLeft = Offset(center.x - outerR, center.y - outerR),
                    size = Size(outerR * 2, outerR * 2),
                    style = Stroke(width = 2f)
                )

                // Inner Minor sector
                drawArc(
                    color = minorFill,
                    startAngle = startAngle,
                    sweepAngle = 30f,
                    useCenter = true,
                    topLeft = Offset(center.x - midR, center.y - midR),
                    size = Size(midR * 2, midR * 2)
                )
                drawArc(
                    color = outline,
                    startAngle = startAngle,
                    sweepAngle = 30f,
                    useCenter = true,
                    topLeft = Offset(center.x - midR, center.y - midR),
                    size = Size(midR * 2, midR * 2),
                    style = Stroke(width = 1.6f)
                )

                // Labels
                val angleRad = Math.toRadians((-90f + idx * 30f).toDouble())
                val majLabelR = (outerR + midR) / 2f
                val minLabelR = (midR + innerR) / 2f

                majorTextPaint.textSize = outerR * (if (key.majorLabel.length > 3) 0.088f else 0.115f)
                majorTextPaint.color = if (isSelected && !minorFocused) Color.White.toArgb() else onSurface.toArgb()
                val majX = center.x + (majLabelR * cos(angleRad)).toFloat()
                val majY = center.y + (majLabelR * sin(angleRad)).toFloat() + majorTextPaint.textSize * 0.35f
                drawContext.canvas.nativeCanvas.drawText(key.majorLabel, majX, majY, majorTextPaint)

                minorTextPaint.textSize = outerR * (if (key.minorLabel.length > 3) 0.072f else 0.088f)
                minorTextPaint.color = if (isSelected && minorFocused) Color.White.toArgb() else onSurface.copy(alpha = 0.8f).toArgb()
                val minX = center.x + (minLabelR * cos(angleRad)).toFloat()
                val minY = center.y + (minLabelR * sin(angleRad)).toFloat() + minorTextPaint.textSize * 0.35f
                drawContext.canvas.nativeCanvas.drawText(key.minorLabel, minX, minY, minorTextPaint)
            }

            // Center disc
            drawCircle(color = surface, radius = innerR, center = center)
            drawCircle(color = primary.copy(alpha = 0.4f), radius = innerR, center = center, style = Stroke(width = 3f))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (minorFocused) secondary else primary
            )
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun KeySignatureMiniStaff(keyInfo: CircleKeyInfo) {
    val lineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    val ink = MaterialTheme.colorScheme.onSurface

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
    ) {
        val spacing = size.height / 7.5f
        val bottomY = size.height * 0.76f
        val stepH = spacing / 2f

        for (i in 0..4) {
            val y = bottomY - i * spacing
            drawLine(lineColor, Offset(8f, y), Offset(size.width - 8f, y), strokeWidth = 1.6f, cap = StrokeCap.Round)
        }

        val clefPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink.toArgb()
            textSize = spacing * 4.4f
            typeface = Typeface.SERIF
        }
        drawContext.canvas.nativeCanvas.drawText("𝄞", 12f, bottomY + spacing * 0.55f, clefPaint)

        val sym = if (keyInfo.signatureCount >= 0) "♯" else "♭"
        val symPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink.toArgb()
            textSize = spacing * 1.7f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        keyInfo.keySignatureStaffSteps.forEachIndexed { i, step ->
            val x = 76f + i * 26f
            val y = bottomY - (step - 2) * stepH + spacing * 0.45f
            drawContext.canvas.nativeCanvas.drawText(sym, x, y, symPaint)
        }
    }
}

private fun generateCofQuizPrompt(seed: Int): CofQuizPrompt {
    val rng = Random(seed * 7919)
    val key = CircleOfFifthsData.keys[rng.nextInt(12)]
    val qType = rng.nextInt(3)

    return when (qType) {
        0 -> { // Relative minor
            val distractors = CircleOfFifthsData.keys.filter { it.index != key.index }.shuffled(rng).take(3)
            val options = (listOf(key.minorNameTr) + distractors.map { it.minorNameTr }).shuffled(rng)
            CofQuizPrompt(
                questionTr = "${key.majorNameTr} (${key.majorLabel}) tonunun ilgili minörü hangisidir?",
                options = options,
                correctIndex = options.indexOf(key.minorNameTr),
                explanationTr = "${key.majorNameTr} ve ${key.minorNameTr} aynı donanımı (${key.signatureAccidentalLabel}) paylaşır.",
                highlightKeyIndex = key.index
            )
        }
        1 -> { // Key signature
            val distractors = CircleOfFifthsData.keys
                .map { it.signatureAccidentalLabel }
                .distinct()
                .filter { it != key.signatureAccidentalLabel }
                .shuffled(rng)
                .take(3)
            val options = (listOf(key.signatureAccidentalLabel) + distractors).shuffled(rng)
            CofQuizPrompt(
                questionTr = "${key.majorNameTr} (${key.majorLabel}) donanımında kaç arıza bulunur?",
                options = options,
                correctIndex = options.indexOf(key.signatureAccidentalLabel),
                explanationTr = if (key.sharpsOrFlatsList.isEmpty()) {
                    "Do Majör tonunda hiç diyez veya bemol yoktur."
                } else {
                    "${key.majorNameTr} donanımı: ${key.sharpsOrFlatsList.joinToString(", ")}."
                },
                highlightKeyIndex = key.index
            )
        }
        else -> { // Dominant V neighbor
            val dom = CircleOfFifthsData.keys[CircleOfFifthsData.dominantIndex(key.index)]
            val distractors = CircleOfFifthsData.keys.filter { it.index != dom.index && it.index != key.index }.shuffled(rng).take(3)
            val options = (listOf(dom.majorNameTr) + distractors.map { it.majorNameTr }).shuffled(rng)
            CofQuizPrompt(
                questionTr = "Beşliler Çemberi'nde ${key.majorNameTr} (${key.majorLabel}) tonunun saat yönündeki baskın (V) komşusu hangisidir?",
                options = options,
                correctIndex = options.indexOf(dom.majorNameTr),
                explanationTr = "${key.majorNameTr} tonundan bir tam 5'li çıkınca ${dom.majorNameTr} (${dom.majorLabel}) elde edilir.",
                highlightKeyIndex = dom.index
            )
        }
    }
}

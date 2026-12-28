package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ActiveNoteDisplay
import com.example.data.model.GeckiExercise
import com.example.data.model.InstrumentVisualizerType
import com.example.data.model.MusicSection
import com.example.data.model.TurkishTheoryData
import com.example.ui.theme.MonoFontFamily

/**
 * Dual-passage modulation (geçki) diagnosis workshop.
 * Plays segment A -> segment B synchronously on Staff + Instrument Visualizer
 * and asks the learner to diagnose both starting and target dörtlü/çeşni via chips.
 */
@Composable
fun GeckiWorkshopSection(
    theory: TurkishTheoryData?,
    activeNotes: List<ActiveNoteDisplay>,
    lastNote: ActiveNoteDisplay?,
    instrumentNameTr: String,
    visualizerType: InstrumentVisualizerType,
    isPlaying: Boolean,
    onPlayCommas: (List<Int>, Long) -> Unit,
    onStop: () -> Unit,
    onCorrectXp: (Int) -> Unit,
    onRecordWrong: (questionId: String, topic: String, qText: String, options: List<String>, correctIdx: Int, explanation: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val exercises = theory?.geckiExercises.orEmpty()
    val dortluler = theory?.dortluler.orEmpty()
    if (theory == null || exercises.isEmpty()) return

    var index by rememberSaveable { mutableIntStateOf(0) }
    val exercise: GeckiExercise = exercises[index % exercises.size]

    var pickedStart by rememberSaveable(exercise.id) { mutableStateOf<String?>(null) }
    var pickedTarget by rememberSaveable(exercise.id) { mutableStateOf<String?>(null) }
    var checked by rememberSaveable(exercise.id) { mutableStateOf(false) }

    val startOk = pickedStart == exercise.startDortluId
    val targetOk = pickedTarget == exercise.targetDortluId
    val bothOk = startOk && targetOk

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header card with prev/next exercise navigation
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Alıştırma ${index + 1} / ${exercises.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = exercise.titleTr,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { index = (index - 1 + exercises.size) % exercises.size },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("gecki_prev_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Önceki alıştırma", modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(
                        onClick = { index = (index + 1) % exercises.size },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("gecki_next_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Sonraki alıştırma", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Live Staff & Instrument
        StaffNotationCard(
            activeNotes = activeNotes,
            lastNote = lastNote,
            accentColor = MaterialTheme.colorScheme.secondary,
            title = "Geçki Ezgisi · Canlı Porte"
        )
        InstrumentVisualizerCard(
            instrumentNameTr = instrumentNameTr,
            visualizerType = visualizerType,
            activeNotes = activeNotes,
            lastNote = lastNote,
            accentColor = MaterialTheme.colorScheme.secondary
        )

        // Playback Controls for A, B, and A -> B
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onPlayCommas(exercise.partACommas + exercise.partBCommas, 450L) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.testTag("gecki_play_all")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("A → B Çal")
            }
            OutlinedButton(
                onClick = { onPlayCommas(exercise.partACommas, 470L) },
                modifier = Modifier.testTag("gecki_play_a")
            ) {
                Text("Sadece A")
            }
            OutlinedButton(
                onClick = { onPlayCommas(exercise.partBCommas, 470L) },
                modifier = Modifier.testTag("gecki_play_b")
            ) {
                Text("Sadece B")
            }
            if (isPlaying) {
                OutlinedButton(onClick = onStop) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Durdur", modifier = Modifier.size(18.dp))
                }
            }
        }

        // Perde sequence preview (reveals names so learner sees exact accidentals)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("A Bölümü (Başlangıç)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    text = exercise.partACommas.joinToString(" → ") {
                        val p = theory.findPerde(it)
                        if (p.accidentalSymbol.isNotEmpty()) "${p.nameTr}(${p.accidentalSymbol})" else p.nameTr
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(2.dp))
                Text("B Bölümü (Geçki)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                Text(
                    text = exercise.partBCommas.joinToString(" → ") {
                        val p = theory.findPerde(it)
                        if (p.accidentalSymbol.isNotEmpty()) "${p.nameTr}(${p.accidentalSymbol})" else p.nameTr
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Dual Dörtlü Diagnosis Chips
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1) Başlangıç Çeşnisi (A Bölümü)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dortluler.forEach { d ->
                        FilterChip(
                            selected = pickedStart == d.id,
                            onClick = { if (!checked) pickedStart = d.id },
                            label = { Text("${d.nameTr.removeSuffix(" Dörtlüsü")} (${d.intervals.joinToString("-")})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                Text("2) Geçki Yapılan Çeşni (B Bölümü)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dortluler.forEach { d ->
                        FilterChip(
                            selected = pickedTarget == d.id,
                            onClick = { if (!checked) pickedTarget = d.id },
                            label = { Text("${d.nameTr.removeSuffix(" Dörtlüsü")} (${d.intervals.joinToString("-")})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.secondary
                            )
                        )
                    }
                }

                if (!checked) {
                    Button(
                        onClick = {
                            checked = true
                            if (bothOk) {
                                onCorrectXp(15)
                            } else {
                                val opts = listOf(
                                    "${exercise.startLabelTr} → ${exercise.targetLabelTr}",
                                    "${exercise.targetLabelTr} → ${exercise.startLabelTr}",
                                    "Çargâh (9-9-4) → Kürdî (4-9-9)",
                                    "Rast (9-8-5) → Uşşak (8-5-9)"
                                ).distinct()
                                onRecordWrong(
                                    "gk_${exercise.id}",
                                    "Geçki: ${exercise.titleTr}",
                                    "${exercise.titleTr} geçişinde hangi iki çeşni duyuldu?",
                                    opts,
                                    0,
                                    exercise.explanationTr
                                )
                            }
                        },
                        enabled = pickedStart != null && pickedTarget != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gecki_check_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text("Teşhisi Kontrol Et")
                    }
                }

                AnimatedVisibility(visible = checked) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (bothOk) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (bothOk) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = if (bothOk) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = if (bothOk) "Doğru Teşhis! +15 XP" else "Doğrusu: ${exercise.startLabelTr} → ${exercise.targetLabelTr}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(exercise.explanationTr, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    checked = false
                                    pickedStart = null
                                    pickedTarget = null
                                }) { Text("Tekrar Dene") }
                                Button(
                                    onClick = {
                                        index = (index + 1) % exercises.size
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) { Text("Sonraki Geçki") }
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.audio.TunerReading
import com.example.data.model.AhenkProfile
import com.example.data.model.GameGenerator
import com.example.data.model.KomaViewMode
import com.example.data.model.MusicMath
import com.example.data.model.PerdeDefinition
import com.example.data.model.SingTarget
import com.example.data.model.TurkishTheoryData
import com.example.ui.theme.ConservatoryEmerald
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun EchoMelodyGameSection(
    turkishTheory: TurkishTheoryData?,
    referenceA4Hz: Double,
    ahenk: AhenkProfile,
    westernOctaveStart: Int,
    activeWesternMidis: Set<Int>,
    activeTurkishCommas: Set<Int>,
    onShiftOctave: (Int) -> Unit,
    onWesternNoteDown: (Int) -> Unit,
    onWesternNoteUp: (Int) -> Unit,
    onTurkishPerdeDown: (Int, PerdeDefinition) -> Unit,
    onTurkishPerdeUp: (Int) -> Unit,
    onPlayWesternSteps: (List<List<Int>>, Long) -> Unit,
    onPlayTurkishCommas: (List<Int>, Long) -> Unit,
    onWin: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isTurkish by rememberSaveable { mutableStateOf(false) }
    var length by rememberSaveable { mutableIntStateOf(3) }
    var roundSeed by rememberSaveable { mutableIntStateOf(0) }
    var showHint by rememberSaveable(roundSeed, isTurkish, length) { mutableStateOf(false) }

    val challenge = remember(isTurkish, length, roundSeed, turkishTheory) {
        GameGenerator.generateEchoChallenge(isTurkish, length, turkishTheory)
    }

    var progressIdx by remember(challenge.id) { mutableIntStateOf(0) }
    var statusText by remember(challenge.id) { mutableStateOf("Önce ezgiyi dinleyin, sonra klavyeden sırayla çalın.") }
    var won by remember(challenge.id) { mutableStateOf(false) }

    fun handleTap(key: Int) {
        if (won) return
        val expected = challenge.targetKeys.getOrNull(progressIdx) ?: return
        if (key == expected) {
            progressIdx++
            if (progressIdx >= challenge.targetKeys.size) {
                won = true
                statusText = "Tebrikler! Ezgiyi eksiksiz tekrarladınız (+20 XP)."
                onWin()
            } else {
                statusText = "Doğru! ${progressIdx}/${challenge.targetKeys.size} tamamlandı."
            }
        } else {
            progressIdx = 0
            statusText = "Farklı ses bastınız, baştan deneyin."
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !isTurkish,
                onClick = { isTurkish = false; roundSeed++ },
                modifier = Modifier.weight(1f).testTag("echo_mode_western"),
                label = { Text("Batı (Piyano)") }
            )
            FilterChip(
                selected = isTurkish,
                onClick = { isTurkish = true; roundSeed++ },
                modifier = Modifier.weight(1f).testTag("echo_mode_turkish"),
                label = { Text("Türk (Perde)") }
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Uzunluk:", style = MaterialTheme.typography.labelMedium)
            listOf(3, 4, 5).forEach { len ->
                FilterChip(
                    selected = length == len,
                    onClick = { length = len; roundSeed++ },
                    label = { Text("$len nota") }
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = if (won) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (won) ConservatoryEmerald else MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(challenge.titleTr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(statusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                // Progress slots
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    challenge.targetLabels.forEachIndexed { idx, lbl ->
                        val matched = idx < progressIdx
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (matched) ConservatoryEmerald.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = if (matched || showHint || won) lbl else "${idx + 1}. ?",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = if (matched) ConservatoryEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (challenge.isTurkish) {
                                onPlayTurkishCommas(challenge.targetKeys, 520L)
                            } else {
                                onPlayWesternSteps(challenge.targetKeys.map { listOf(it) }, 520L)
                            }
                        },
                        modifier = Modifier.testTag("echo_listen_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ezgiyi Dinle")
                    }
                    OutlinedButton(onClick = { showHint = !showHint }) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("İpucu")
                    }
                    OutlinedButton(onClick = { roundSeed++ }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (isTurkish) {
            KomaPerdeKeyboardCard(
                perdeler = turkishTheory?.perdelerFromRast.orEmpty(),
                dortluler = emptyList(),
                viewMode = KomaViewMode.BASE,
                selectedDortlu = null,
                showBesliExtension = false,
                activeCommas = activeTurkishCommas,
                referenceA4Hz = referenceA4Hz,
                ahenk = ahenk,
                onSelectViewMode = {},
                onSelectDortlu = {},
                onToggleBesli = {},
                onPerdeDown = { comma, perde ->
                    onTurkishPerdeDown(comma, perde)
                    handleTap(comma)
                },
                onPerdeUp = onTurkishPerdeUp
            )
        } else {
            PianoKeyboardCard(
                octaveStart = westernOctaveStart,
                activeMidis = activeWesternMidis,
                referenceA4Hz = referenceA4Hz,
                onShiftOctave = onShiftOctave,
                onNoteDown = { midi ->
                    onWesternNoteDown(midi)
                    handleTap(midi)
                },
                onNoteUp = onWesternNoteUp
            )
        }
    }
}

@Composable
fun SingTargetGameSection(
    isMicListening: Boolean,
    reading: TunerReading?,
    referenceA4Hz: Double,
    ahenk: AhenkProfile,
    onStartMic: () -> Unit,
    onStopMic: () -> Unit,
    onSetTunerTurkishMode: (Boolean) -> Unit,
    onPlayTarget: (SingTarget) -> Unit,
    onWin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isTurkish by rememberSaveable { mutableStateOf(false) }
    val targets = remember(isTurkish) { GameGenerator.singTargets(isTurkish) }
    var targetIdx by rememberSaveable(isTurkish) { mutableIntStateOf(0) }
    var toleranceCents by rememberSaveable { mutableFloatStateOf(22f) }
    var holdProgress by remember(isTurkish, targetIdx) { mutableFloatStateOf(0f) }
    var won by remember(isTurkish, targetIdx) { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }

    val target = targets[targetIdx.coerceIn(0, targets.lastIndex)]
    val targetHz = if (target.isTurkish) {
        MusicMath.turkishCommaToHz(target.pitchKey, referenceA4Hz, ahenk.commaOffsetFromWritten)
    } else {
        MusicMath.midiToHz(target.pitchKey, referenceA4Hz)
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDenied = false
            onSetTunerTurkishMode(isTurkish)
            onStartMic()
        } else {
            permissionDenied = true
        }
    }

    DisposableEffect(Unit) {
        onDispose { onStopMic() }
    }

    // Track cumulative hold duration inside tolerance window
    val centsDiff = reading?.let { MusicMath.centsBetween(it.frequencyHz, targetHz) }
    val isHitNow = isMicListening && centsDiff != null && abs(centsDiff) <= toleranceCents

    LaunchedEffect(isHitNow, won) {
        if (won) return@LaunchedEffect
        while (isHitNow && !won) {
            delay(80L)
            holdProgress = (holdProgress + 0.08f).coerceAtMost(1f)
            if (holdProgress >= 1f) {
                won = true
                onWin()
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !isTurkish,
                onClick = { isTurkish = false; onSetTunerTurkishMode(false) },
                modifier = Modifier.weight(1f).testTag("sing_mode_western"),
                label = { Text("Batı Notaları") }
            )
            FilterChip(
                selected = isTurkish,
                onClick = { isTurkish = true; onSetTunerTurkishMode(true) },
                modifier = Modifier.weight(1f).testTag("sing_mode_turkish"),
                label = { Text("Türk Perdeleri") }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            targets.forEachIndexed { idx, t ->
                FilterChip(
                    selected = idx == targetIdx,
                    onClick = { targetIdx = idx },
                    label = { Text(t.labelTr) }
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = if (won) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(if (isHitNow || won) 2.dp else 1.dp, if (isHitNow || won) ConservatoryEmerald else MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Hedef Ses", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(target.labelTr, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = "${target.subtitleTr} · ${String.format("%.1f", targetHz)} Hz",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = if (reading != null) {
                        val sign = if ((centsDiff ?: 0.0) >= 0) "+" else ""
                        "Sesiniz: ${String.format("%.1f", reading.frequencyHz)} Hz ($sign${String.format("%.0f", centsDiff ?: 0.0)} sent)"
                    } else if (isMicListening) "Ses bekleniyor..." else "Mikrofonu açıp hedef sesi söyleyin",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isHitNow) ConservatoryEmerald else MaterialTheme.colorScheme.onSurface
                )

                LinearProgressIndicator(
                    progress = { holdProgress },
                    modifier = Modifier.fillMaxWidth().height(10.dp),
                    color = ConservatoryEmerald,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                AnimatedVisibility(visible = won) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ConservatoryEmerald)
                        Text("Harika! Hedefi tutturdunuz (+25 XP).", fontWeight = FontWeight.SemiBold, color = ConservatoryEmerald)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onPlayTarget(target) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hedefi Dinle")
                    }
                    Button(
                        onClick = {
                            if (isMicListening) {
                                onStopMic()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    permissionDenied = false
                                    onSetTunerTurkishMode(isTurkish)
                                    onStartMic()
                                } else {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("sing_mic_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMicListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(if (isMicListening) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isMicListening) "Durdur" else "Söyle")
                    }
                }

                if (won) {
                    OutlinedButton(onClick = { targetIdx = (targetIdx + 1) % targets.size }) {
                        Text("Sonraki Hedefe Geç")
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Tolerans: ±${toleranceCents.toInt()} sent",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily)
                    )
                    Slider(
                        value = toleranceCents,
                        onValueChange = { toleranceCents = it },
                        valueRange = 8f..40f
                    )
                }

                if (permissionDenied) {
                    Text(
                        text = "Bu oyun için mikrofon izni gereklidir. Tekrar deneyip izin verin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

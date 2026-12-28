package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.RhythmLibrary
import com.example.data.model.UsulStroke
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun UsulMetronomeSection(
    isPlaying: Boolean,
    activeBeatIndex: Int,
    selectedPatternId: String,
    bpm: Int,
    loadedPercussionCount: Int,
    onSelectPattern: (String) -> Unit,
    onBpmChange: (Int) -> Unit,
    onStartStop: (Boolean) -> Unit,
    onHapticEnabledChange: (Boolean) -> Unit,
    hapticEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var showTurkishUsul by rememberSaveable { mutableStateOf(true) }
    var lastTapMillis by remember { mutableLongStateOf(0L) }
    var tapCount by remember { mutableIntStateOf(0) }
    var tapSumMs by remember { mutableLongStateOf(0L) }

    val filteredPatterns = remember(showTurkishUsul) {
        RhythmLibrary.patterns.filter { it.isTurkishUsul == showTurkishUsul }
    }
    val pattern = RhythmLibrary.patterns.find { it.id == selectedPatternId }
        ?: filteredPatterns.first()

    // Trigger subtle tactile pulse on beat transitions if enabled
    LaunchedEffect(activeBeatIndex, isPlaying, hapticEnabled) {
        if (isPlaying && hapticEnabled && activeBeatIndex in pattern.beats.indices) {
            val beat = pattern.beats[activeBeatIndex]
            val constant = if (beat.stroke.isStrong) {
                HapticFeedbackConstants.CONTEXT_CLICK
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
            view.performHapticFeedback(constant)
        }
    }

    val currentBeat = if (isPlaying && activeBeatIndex in pattern.beats.indices) {
        pattern.beats[activeBeatIndex]
    } else null

    val pulseScale by animateFloatAsState(
        targetValue = when {
            currentBeat?.stroke == UsulStroke.DUM -> 1.12f
            currentBeat != null -> 1.05f
            else -> 1.0f
        },
        animationSpec = spring(stiffness = 400f, dampingRatio = 0.55f),
        label = "beatPulse"
    )
    val accentColor by animateColorAsState(
        targetValue = when {
            currentBeat?.stroke == UsulStroke.DUM -> MaterialTheme.colorScheme.secondary
            currentBeat != null -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "beatColor"
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Turkish Usul vs Western Meter toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = showTurkishUsul,
                onClick = {
                    showTurkishUsul = true
                    val firstTr = RhythmLibrary.patterns.first { it.isTurkishUsul }
                    onSelectPattern(firstTr.id)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("usul_mode_turkish"),
                label = { Text("Türk Usulleri") }
            )
            FilterChip(
                selected = !showTurkishUsul,
                onClick = {
                    showTurkishUsul = false
                    val firstW = RhythmLibrary.patterns.first { !it.isTurkishUsul }
                    onSelectPattern(firstW.id)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("usul_mode_western"),
                label = { Text("Batı Ölçüleri") }
            )
        }

        // Pattern chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filteredPatterns.forEach { p ->
                FilterChip(
                    selected = p.id == pattern.id,
                    onClick = { onSelectPattern(p.id) },
                    modifier = Modifier.testTag("usul_pattern_${p.id}"),
                    label = { Text("${p.nameTr} (${p.signatureLabel})") }
                )
            }
        }

        // Main Animated Beat Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${pattern.nameTr} · ${pattern.signatureLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = pattern.descriptionTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Pulsing circle showing current Düm / Tek
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            if (currentBeat != null) accentColor.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = currentBeat?.stroke?.labelTr ?: "Hazır",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (currentBeat != null) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$bpm BPM",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Stroke sequence pills (Düm - Tek - Teke)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    pattern.beats.forEachIndexed { idx, beat ->
                        val active = isPlaying && activeBeatIndex == idx
                        val bg = when {
                            active && beat.stroke.isStrong -> MaterialTheme.colorScheme.secondary
                            active -> MaterialTheme.colorScheme.primary
                            beat.stroke.isStrong -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val fg = when {
                            active -> MaterialTheme.colorScheme.onPrimary
                            beat.stroke.isStrong -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = bg
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = beat.stroke.labelTr,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (beat.stroke.isStrong) FontWeight.Bold else FontWeight.Medium,
                                    color = fg
                                )
                                Text(
                                    text = "${beat.units} br",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = fg.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                // BPM slider & fine controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { onBpmChange((bpm - 1).coerceIn(40, 208)) },
                        modifier = Modifier.testTag("usul_bpm_minus")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Tempoyu azalt")
                    }
                    Slider(
                        value = bpm.toFloat(),
                        onValueChange = { onBpmChange(it.toInt()) },
                        valueRange = 40f..208f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("usul_bpm_slider")
                    )
                    IconButton(
                        onClick = { onBpmChange((bpm + 1).coerceIn(40, 208)) },
                        modifier = Modifier.testTag("usul_bpm_plus")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tempoyu artır")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val now = System.currentTimeMillis()
                            if (now - lastTapMillis in 220..2000) {
                                tapSumMs += (now - lastTapMillis)
                                tapCount++
                                val avgMs = tapSumMs.toDouble() / tapCount
                                val detectedBpm = (60_000.0 / avgMs).toInt().coerceIn(40, 208)
                                onBpmChange(detectedBpm)
                            } else {
                                tapSumMs = 0L
                                tapCount = 0
                            }
                            lastTapMillis = now
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("usul_tap_tempo_button")
                    ) {
                        Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Dokun Tempo")
                    }

                    Button(
                        onClick = { onStartStop(!isPlaying) },
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("usul_play_toggle_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPlaying) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isPlaying) "Durdur" else "Başlat")
                    }
                }

                // Haptic toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Vibration,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text("Dokunsal Vuruş (Titreşim)", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = hapticEnabled,
                        onCheckedChange = onHapticEnabledChange,
                        modifier = Modifier.testTag("usul_haptic_switch")
                    )
                }
            }
        }

        // Honest sample-status banner (no synthetic metronome clicks)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (loadedPercussionCount > 0) {
                        "assets/samples/percussion/ içinden $loadedPercussionCount gerçek vuruş örneği yüklendi."
                    } else {
                        "Sentetik bip/klik kullanılmaz. Görsel ve titreşimle çalışır; gerçek ses için assets/samples/percussion/ klasörüne dum.wav, tek.wav, teke.wav ekleyebilirsiniz."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

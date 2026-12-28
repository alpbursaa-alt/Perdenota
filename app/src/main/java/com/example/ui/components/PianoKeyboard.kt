package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MusicMath
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PianoEbony
import com.example.ui.theme.PianoEbonyPressed
import com.example.ui.theme.PianoIvory
import com.example.ui.theme.PianoIvoryPressed

private val whiteNoteShortTr = mapOf(
    0 to "Do", 2 to "Re", 4 to "Mi", 5 to "Fa", 7 to "Sol", 9 to "La", 11 to "Si"
)

/**
 * Multi-touch polyphonic Western piano keyboard with glissando support and octave selector.
 */
@Composable
fun PianoKeyboardCard(
    octaveStart: Int,
    activeMidis: Set<Int>,
    referenceA4Hz: Double,
    onShiftOctave: (Int) -> Unit,
    onNoteDown: (Int) -> Unit,
    onNoteUp: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val startMidi = (octaveStart + 1) * 12 // e.g. octaveStart=3 -> C3 (48)
    val endMidi = startMidi + 24           // 2 full octaves (C3..C5 inclusive -> 15 white keys)
    val whiteMidis = remember(startMidi) { (startMidi..endMidi).filter { !MusicMath.isBlackKey(it) } }
    val haptics = LocalHapticFeedback.current
    val currentOnNoteDown by rememberUpdatedState(onNoteDown)
    val currentOnNoteUp by rememberUpdatedState(onNoteUp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("piano_keyboard_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Octave switcher bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onShiftOctave(-1) },
                        enabled = octaveStart > 2,
                        modifier = Modifier.testTag("piano_octave_down")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Bir oktav pest"
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "C$octaveStart – C${octaveStart + 2}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(
                        onClick = { onShiftOctave(1) },
                        enabled = octaveStart < 5,
                        modifier = Modifier.testTag("piano_octave_up")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Bir oktav tiz"
                        )
                    }
                }
                Text(
                    text = "A4 = ${String.format("%.1f", referenceA4Hz)} Hz",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }

            Spacer(Modifier.height(6.dp))

            // Multi-touch keyboard hit area
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1A1714))
                    .padding(3.dp)
            ) {
                val totalW = constraints.maxWidth.toFloat()
                val totalH = constraints.maxHeight.toFloat()
                val boardMaxWidth = maxWidth
                val boardMaxHeight = maxHeight
                val whiteCount = whiteMidis.size
                val whiteW = totalW / whiteCount
                val blackW = whiteW * 0.62f
                val blackH = totalH * 0.60f

                val blackKeyRects = remember(startMidi, totalW, totalH) {
                    val map = linkedMapOf<Int, Rect>()
                    whiteMidis.forEachIndexed { idx, midi ->
                        val next = midi + 1
                        if (next <= endMidi && MusicMath.isBlackKey(next)) {
                            val left = (idx + 1) * whiteW - blackW / 2f
                            map[next] = Rect(left, 0f, left + blackW, blackH)
                        }
                    }
                    map
                }

                val pointerNotes = remember { mutableStateMapOf<Long, Int>() }

                fun hitTestMidi(x: Float, y: Float): Int? {
                    if (x < 0f || x > totalW || y < 0f || y > totalH) return null
                    // Black keys have priority
                    for ((midi, rect) in blackKeyRects) {
                        if (rect.contains(androidx.compose.ui.geometry.Offset(x, y))) {
                            return midi
                        }
                    }
                    val idx = (x / whiteW).toInt().coerceIn(0, whiteMidis.lastIndex)
                    return whiteMidis[idx]
                }

                // Multi-touch handler supporting chords and smooth sliding
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(startMidi, totalW, totalH) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val touchedByPointer = mutableMapOf<Long, Int?>()
                                    event.changes.forEach { change ->
                                        val id = change.id.value
                                        if (change.pressed) {
                                            val hit = hitTestMidi(change.position.x, change.position.y)
                                            touchedByPointer[id] = hit
                                            val prev = pointerNotes[id]
                                            if (prev != hit) {
                                                if (prev != null) {
                                                    pointerNotes.remove(id)
                                                    if (!pointerNotes.values.contains(prev)) {
                                                        currentOnNoteUp(prev)
                                                    }
                                                }
                                                if (hit != null) {
                                                    val wasDown = pointerNotes.values.contains(hit)
                                                    pointerNotes[id] = hit
                                                    if (!wasDown) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        currentOnNoteDown(hit)
                                                    }
                                                }
                                            }
                                            change.consume()
                                        } else {
                                            val prev = pointerNotes.remove(id)
                                            if (prev != null && !pointerNotes.values.contains(prev)) {
                                                currentOnNoteUp(prev)
                                            }
                                        }
                                    }
                                    if (event.type == PointerEventType.Release && event.changes.none { it.pressed }) {
                                        val remaining = pointerNotes.values.toSet()
                                        pointerNotes.clear()
                                        remaining.forEach { currentOnNoteUp(it) }
                                    }
                                }
                            }
                        }
                ) {
                    // White keys layer
                    Row(modifier = Modifier.fillMaxSize()) {
                        whiteMidis.forEach { midi ->
                            val isPressed = midi in activeMidis
                            val pc = midi % 12
                            val octave = (midi / 12) - 1
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(horizontal = 0.75.dp)
                                    .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                                    .background(
                                        if (isPressed) {
                                            Brush.verticalGradient(listOf(PianoIvoryPressed, Color(0xFF91CCD5)))
                                        } else {
                                            Brush.verticalGradient(listOf(PianoIvory, Color(0xFFF0EAE0)))
                                        }
                                    )
                                    .border(
                                        width = if (isPressed) 1.5.dp else 0.6.dp,
                                        color = if (isPressed) MaterialTheme.colorScheme.primary else Color(0xFFCDC4B6),
                                        shape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
                                    ),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                ) {
                                    Text(
                                        text = whiteNoteShortTr[pc].orEmpty(),
                                        fontSize = 10.sp,
                                        fontWeight = if (pc == 0 || isPressed) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isPressed) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            Color(0xFF3E362F)
                                        },
                                        maxLines = 1
                                    )
                                    if (pc == 0) {
                                        Text(
                                            text = "C$octave",
                                            fontSize = 9.sp,
                                            fontFamily = MonoFontFamily,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Black keys layer
                    val blackWidthDp = (boardMaxWidth / whiteCount) * 0.62f
                    val blackHeightDp = boardMaxHeight * 0.60f
                    whiteMidis.forEachIndexed { idx, midi ->
                        val next = midi + 1
                        if (next <= endMidi && MusicMath.isBlackKey(next)) {
                            val isPressed = next in activeMidis
                            val startOffsetDp = (boardMaxWidth / whiteCount) * (idx + 1) - (blackWidthDp / 2f)
                            Box(
                                modifier = Modifier
                                    .padding(start = startOffsetDp)
                                    .size(width = blackWidthDp, height = blackHeightDp)
                                    .clip(RoundedCornerShape(bottomStart = 7.dp, bottomEnd = 7.dp))
                                    .background(
                                        if (isPressed) {
                                            Brush.verticalGradient(listOf(PianoEbonyPressed, Color(0xFF2E8596)))
                                        } else {
                                            Brush.verticalGradient(listOf(Color(0xFF3B3530), PianoEbony))
                                        }
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isPressed) Color(0xFF8CD9E5) else Color(0xFF14110E),
                                        shape = RoundedCornerShape(bottomStart = 7.dp, bottomEnd = 7.dp)
                                    )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Çoklu dokunma destekli: aynı anda birden fazla tuşa basarak akor deneyebilirsiniz.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

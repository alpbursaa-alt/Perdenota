package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ActiveNoteDisplay
import com.example.data.model.InstrumentVisualizerType
import com.example.data.model.MusicMath
import kotlin.math.roundToInt

/**
 * Synchronized instrument visualizer (Piano mini-map, Guitar/Violin/Cello fingerboard,
 * Tanbur tied-fret perde bağı, Ud fretless neck, Ney 7-hole diagram, Kanun string bank).
 */
@Composable
fun InstrumentVisualizerCard(
    instrumentNameTr: String,
    visualizerType: InstrumentVisualizerType,
    activeNotes: List<ActiveNoteDisplay>,
    lastNote: ActiveNoteDisplay?,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val displayed = activeNotes.ifEmpty { listOfNotNull(lastNote) }
    val isLive = activeNotes.isNotEmpty()
    val subtitle = when (visualizerType) {
        InstrumentVisualizerType.PIANO -> "Mini Tuş Haritası (C2–C6)"
        InstrumentVisualizerType.FRETTED_WESTERN -> "Gitar Klavyesi (Mi–La–Re–Sol–Si–Mi)"
        InstrumentVisualizerType.BOWED_VIOLIN -> "Keman Sapı (Sol–Re–La–Mi)"
        InstrumentVisualizerType.BOWED_CELLO -> "Çello Sapı (Do–Sol–Re–La)"
        InstrumentVisualizerType.FRETTED_TANBUR -> "Tanbur Perde Bağı (53 Koma)"
        InstrumentVisualizerType.FRETLESS_UD -> "Ud Sapı (Perdesiz · Koma Konum)"
        InstrumentVisualizerType.NEY -> "Ney Delik Şeması (Kontrol Edilmeli)"
        InstrumentVisualizerType.KANUN -> "Kanun Tel & Mandal Dizisi"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("instrument_visualizer_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = instrumentNameTr,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            when (visualizerType) {
                InstrumentVisualizerType.PIANO -> MiniPianoMap(displayed, isLive, accentColor)
                InstrumentVisualizerType.FRETTED_WESTERN -> StringedBoardView(
                    openMidis = listOf(64, 59, 55, 50, 45, 40),
                    openNames = listOf("E4", "B3", "G3", "D3", "A2", "E2"),
                    fretCount = 12,
                    showFrets = true,
                    notes = displayed,
                    isLive = isLive,
                    accentColor = accentColor,
                    woodDark = Color(0xFF4C3323),
                    woodLight = Color(0xFF6B4A34)
                )
                InstrumentVisualizerType.BOWED_VIOLIN -> StringedBoardView(
                    openMidis = listOf(76, 69, 62, 55),
                    openNames = listOf("Mi", "La", "Re", "Sol"),
                    fretCount = 12,
                    showFrets = false,
                    notes = displayed,
                    isLive = isLive,
                    accentColor = accentColor,
                    woodDark = Color(0xFF231F1D),
                    woodLight = Color(0xFF3A322D)
                )
                InstrumentVisualizerType.BOWED_CELLO -> StringedBoardView(
                    openMidis = listOf(57, 50, 43, 36),
                    openNames = listOf("La", "Re", "Sol", "Do"),
                    fretCount = 12,
                    showFrets = false,
                    notes = displayed,
                    isLive = isLive,
                    accentColor = accentColor,
                    woodDark = Color(0xFF261F1C),
                    woodLight = Color(0xFF3E312B)
                )
                InstrumentVisualizerType.FRETTED_TANBUR -> TanburPerdeVisualizer(displayed, isLive, accentColor)
                InstrumentVisualizerType.FRETLESS_UD -> UdNeckVisualizer(displayed, isLive, accentColor)
                InstrumentVisualizerType.NEY -> NeyFingeringVisualizer(displayed, isLive, accentColor)
                InstrumentVisualizerType.KANUN -> KanunStringsVisualizer(displayed, isLive, accentColor)
            }
        }
    }
}

@Composable
private fun MiniPianoMap(
    notes: List<ActiveNoteDisplay>,
    isLive: Boolean,
    accentColor: Color
) {
    val activeMidis = notes.map { it.midiLikePitch.roundToInt() }.toSet()
    val whiteOutline = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        val startMidi = 36 // C2
        val endMidi = 84   // C6
        val whiteMidis = (startMidi..endMidi).filter { !MusicMath.isBlackKey(it) }
        val keyW = size.width / whiteMidis.size
        val keyH = size.height

        whiteMidis.forEachIndexed { idx, midi ->
            val x = idx * keyW
            val active = midi in activeMidis
            drawRect(
                color = when {
                    active && isLive -> accentColor
                    active -> accentColor.copy(alpha = 0.45f)
                    else -> Color(0xFFFFFDF9)
                },
                topLeft = Offset(x, 0f),
                size = Size(keyW, keyH)
            )
            drawRect(
                color = whiteOutline,
                topLeft = Offset(x, 0f),
                size = Size(keyW, keyH),
                style = Stroke(width = 1f)
            )
            if (midi % 12 == 0) {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = (if (active) Color.White else labelColor).toArgb()
                    textSize = 18f
                    textAlign = Paint.Align.CENTER
                }
                drawContext.canvas.nativeCanvas.drawText("C${midi / 12 - 1}", x + keyW / 2f, keyH - 6f, p)
            }
        }

        // Black keys overlay
        whiteMidis.forEachIndexed { idx, midi ->
            val next = midi + 1
            if (next <= endMidi && MusicMath.isBlackKey(next)) {
                val bx = (idx + 0.68f) * keyW
                val bw = keyW * 0.64f
                val active = next in activeMidis
                drawRoundRect(
                    color = when {
                        active && isLive -> accentColor
                        active -> accentColor.copy(alpha = 0.6f)
                        else -> Color(0xFF231F1C)
                    },
                    topLeft = Offset(bx, 0f),
                    size = Size(bw, keyH * 0.6f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }
    }
}

@Composable
private fun StringedBoardView(
    openMidis: List<Int>,
    openNames: List<String>,
    fretCount: Int,
    showFrets: Boolean,
    notes: List<ActiveNoteDisplay>,
    isLive: Boolean,
    accentColor: Color,
    woodDark: Color,
    woodLight: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height((openMidis.size * 12 + 12).coerceIn(66, 92).dp)
    ) {
        val labelW = 46f
        val nutX = labelW + 8f
        val boardW = size.width - nutX - 10f
        val boardH = size.height - 6f
        val topY = 3f

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(woodLight, woodDark)),
            topLeft = Offset(nutX, topY),
            size = Size(boardW, boardH),
            cornerRadius = CornerRadius(10f, 10f)
        )

        // Nut
        drawLine(
            color = Color(0xFFF3E6D3),
            start = Offset(nutX + 2f, topY),
            end = Offset(nutX + 2f, topY + boardH),
            strokeWidth = 5f
        )

        // Frets or subtle position guides
        for (f in 1..fretCount) {
            val fx = nutX + (f.toFloat() / fretCount) * boardW
            drawLine(
                color = if (showFrets) Color(0xFFD6C3A5).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
                start = Offset(fx, topY + 2f),
                end = Offset(fx, topY + boardH - 2f),
                strokeWidth = if (showFrets) 2f else 1.2f
            )
            if (f in listOf(3, 5, 7, 9, 12)) {
                drawCircle(
                    color = Color(0xFFF3E6D3).copy(alpha = 0.35f),
                    radius = if (f == 12) 5f else 3.5f,
                    center = Offset(nutX + ((f - 0.5f) / fretCount) * boardW, topY + boardH / 2f)
                )
            }
        }

        // Strings
        val stringCount = openMidis.size
        val stepY = boardH / (stringCount + 0.6f)
        val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFF5D534A).toArgb()
            textSize = 22f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        openMidis.forEachIndexed { i, _ ->
            val y = topY + (i + 0.8f) * stepY
            drawContext.canvas.nativeCanvas.drawText(openNames[i], labelW, y + 7f, txtPaint)
            drawLine(
                color = Color(0xFFEAE1D5).copy(alpha = 0.88f),
                start = Offset(nutX, y),
                end = Offset(nutX + boardW, y),
                strokeWidth = 1.4f + (i * 0.4f)
            )
        }

        // Active markers: pick best playable string for each note
        notes.forEach { note ->
            val targetPitch = note.midiLikePitch
            var bestString = -1
            var bestFret = Double.MAX_VALUE
            openMidis.forEachIndexed { idx, openMidi ->
                val diff = targetPitch - openMidi
                if (diff >= -0.3 && diff <= fretCount + 0.3 && diff < bestFret) {
                    bestFret = diff.coerceAtLeast(0.0)
                    bestString = idx
                }
            }
            if (bestString >= 0) {
                val y = topY + (bestString + 0.8f) * stepY
                val x = nutX + (bestFret.toFloat() / fretCount) * boardW
                drawCircle(
                    color = if (isLive) accentColor else accentColor.copy(alpha = 0.45f),
                    radius = 11f,
                    center = Offset(x.coerceIn(nutX + 6f, nutX + boardW - 6f), y)
                )
                drawCircle(
                    color = Color.White,
                    radius = 11f,
                    center = Offset(x.coerceIn(nutX + 6f, nutX + boardW - 6f), y),
                    style = Stroke(width = 2.2f)
                )
            }
        }
    }
}

@Composable
private fun TanburPerdeVisualizer(
    notes: List<ActiveNoteDisplay>,
    isLive: Boolean,
    accentColor: Color
) {
    // Key AEU tied-fret positions inside one 53-comma octave (Rast -> Gerdâniye)
    val tiedFrets = listOf(0, 4, 5, 9, 13, 14, 17, 18, 22, 26, 27, 31, 35, 36, 40, 44, 45, 48, 49, 53)
    val baseFrets = setOf(0, 9, 17, 18, 22, 31, 40, 44, 48, 53)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
    ) {
        val leftX = 24f
        val neckW = size.width - 48f
        val neckY = 16f
        val neckH = 30f

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF8C5A34), Color(0xFF56341C))),
            topLeft = Offset(leftX, neckY),
            size = Size(neckW, neckH),
            cornerRadius = CornerRadius(10f, 10f)
        )

        // Tied perde frets along the neck
        tiedFrets.forEach { comma ->
            val fx = leftX + (comma / 53f) * neckW
            val isBase = comma in baseFrets
            drawLine(
                color = if (isBase) Color(0xFFF8E6CE) else Color(0xFFD5B08C).copy(alpha = 0.65f),
                start = Offset(fx, neckY - 2f),
                end = Offset(fx, neckY + neckH + 2f),
                strokeWidth = if (isBase) 2.5f else 1.3f
            )
        }

        // Double melody strings
        listOf(0.32f, 0.44f, 0.68f).forEach { ratio ->
            drawLine(
                color = Color(0xFFF3E7D3).copy(alpha = 0.85f),
                start = Offset(leftX - 8f, neckY + neckH * ratio),
                end = Offset(leftX + neckW + 8f, neckY + neckH * ratio),
                strokeWidth = 1.6f
            )
        }

        // Active perde glow markers
        notes.forEach { note ->
            val comma = note.commaIndexInOctave ?: return@forEach
            val mx = leftX + (comma / 53f) * neckW
            val my = neckY + neckH * 0.38f
            drawCircle(
                color = if (isLive) accentColor else accentColor.copy(alpha = 0.45f),
                radius = 12f,
                center = Offset(mx, my)
            )
            drawCircle(
                color = Color.White,
                radius = 12f,
                center = Offset(mx, my),
                style = Stroke(width = 2.4f)
            )
        }

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFF6B5C4E).toArgb()
            textSize = 20f
            textAlign = Paint.Align.LEFT
        }
        drawContext.canvas.nativeCanvas.drawText("0 · Rast", leftX, size.height - 2f, p)
        p.textAlign = Paint.Align.CENTER
        drawContext.canvas.nativeCanvas.drawText("22 · Çargâh", leftX + (22f / 53f) * neckW, size.height - 2f, p)
        p.textAlign = Paint.Align.RIGHT
        drawContext.canvas.nativeCanvas.drawText("53 · Gerdâniye", leftX + neckW, size.height - 2f, p)
    }
}

@Composable
private fun UdNeckVisualizer(
    notes: List<ActiveNoteDisplay>,
    isLive: Boolean,
    accentColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
    ) {
        val leftX = 24f
        val neckW = size.width - 48f
        val neckY = 12f
        val neckH = 38f

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF3A2920), Color(0xFF1F1611))),
            topLeft = Offset(leftX, neckY),
            size = Size(neckW, neckH),
            cornerRadius = CornerRadius(10f, 10f)
        )

        // Subtle reference ticks only (fretless!)
        listOf(0, 9, 22, 31, 40, 53).forEach { comma ->
            val fx = leftX + (comma / 53f) * neckW
            drawLine(
                color = Color.White.copy(alpha = 0.16f),
                start = Offset(fx, neckY),
                end = Offset(fx, neckY + neckH),
                strokeWidth = 1.2f
            )
        }

        // 5 string courses
        for (i in 0..4) {
            val y = neckY + 6f + i * ((neckH - 12f) / 4f)
            drawLine(
                color = Color(0xFFE9DEC9).copy(alpha = 0.8f),
                start = Offset(leftX, y),
                end = Offset(leftX + neckW, y),
                strokeWidth = 1.4f + (i * 0.25f)
            )
        }

        notes.forEach { note ->
            val comma = note.commaIndexInOctave ?: return@forEach
            val mx = leftX + (comma / 53f) * neckW
            val my = neckY + neckH * 0.5f
            drawCircle(
                color = if (isLive) accentColor else accentColor.copy(alpha = 0.45f),
                radius = 12f,
                center = Offset(mx, my)
            )
            drawCircle(
                color = Color.White,
                radius = 12f,
                center = Offset(mx, my),
                style = Stroke(width = 2.4f)
            )
        }

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFF6B5C4E).toArgb()
            textSize = 20f
        }
        drawContext.canvas.nativeCanvas.drawText("Perdesiz klavye · 0–53 koma ekseni", leftX, size.height - 2f, p)
    }
}

@Composable
private fun NeyFingeringVisualizer(
    notes: List<ActiveNoteDisplay>,
    isLive: Boolean,
    accentColor: Color
) {
    // Simplified illustrative ney fingering (0..6 front holes + back thumb hole), explicitly marked kontrol edilmeli
    val latestComma = notes.lastOrNull()?.commaIndexInOctave
    val closedFrontCount = when {
        latestComma == null -> 0
        latestComma <= 5 -> 6
        latestComma <= 13 -> 5
        latestComma <= 20 -> 4
        latestComma <= 29 -> 3
        latestComma <= 38 -> 2
        latestComma <= 46 -> 1
        else -> 0
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        val tubeX = 24f
        val tubeW = size.width - 48f
        val tubeY = 14f
        val tubeH = 26f

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFC59B5F), Color(0xFF8A6232))),
            topLeft = Offset(tubeX, tubeY),
            size = Size(tubeW, tubeH),
            cornerRadius = CornerRadius(13f, 13f)
        )

        // Bamboo knots
        listOf(0.18f, 0.45f, 0.72f).forEach { r ->
            val kx = tubeX + r * tubeW
            drawLine(
                color = Color(0xFF5A3D1D),
                start = Offset(kx, tubeY),
                end = Offset(kx, tubeY + tubeH),
                strokeWidth = 3f
            )
        }

        // 7 holes (6 front + 1 thumb indicator on far left)
        val holeCount = 7
        for (i in 0 until holeCount) {
            val hx = tubeX + (0.14f + i * 0.12f) * tubeW
            val isClosed = latestComma != null && i < closedFrontCount + 1
            drawCircle(
                color = when {
                    isClosed && isLive -> accentColor
                    isClosed -> accentColor.copy(alpha = 0.55f)
                    else -> Color(0xFF2B1B0E)
                },
                radius = 9f,
                center = Offset(hx, tubeY + tubeH / 2f)
            )
            drawCircle(
                color = Color(0xFFF6E7CE),
                radius = 9f,
                center = Offset(hx, tubeY + tubeH / 2f),
                style = Stroke(width = 1.6f)
            )
        }

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFF7D5A36).toArgb()
            textSize = 19f
        }
        drawContext.canvas.nativeCanvas.drawText(
            "Temsili şema — ney boğum/üfleme pozisyonları ahenke göre kontrol edilmeli",
            tubeX,
            size.height - 2f,
            p
        )
    }
}

@Composable
private fun KanunStringsVisualizer(
    notes: List<ActiveNoteDisplay>,
    isLive: Boolean,
    accentColor: Color
) {
    val activeCommas = notes.mapNotNull { it.commaIndexInOctave }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        val leftX = 24f
        val rightX = size.width - 24f
        val w = rightX - leftX
        val courses = 10

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFF0DFC6), Color(0xFFE0C59D))),
            topLeft = Offset(leftX, 6f),
            size = Size(w, 46f),
            cornerRadius = CornerRadius(10f, 10f)
        )

        for (i in 0 until courses) {
            val y = 10f + i * (38f / (courses - 1))
            val approxComma = (i * 53f / (courses - 1))
            val isHighlighted = activeCommas.any { kotlin.math.abs(it - approxComma) <= 3.5f }
            drawLine(
                color = if (isHighlighted && isLive) accentColor else Color(0xFF78624C).copy(alpha = 0.65f),
                start = Offset(leftX + 10f, y),
                end = Offset(rightX - 10f, y),
                strokeWidth = if (isHighlighted) 3.4f else 1.4f
            )
            // Brass mandal indicator on the left side
            drawCircle(
                color = if (isHighlighted) accentColor else Color(0xFFC9963A),
                radius = if (isHighlighted) 5f else 3f,
                center = Offset(leftX + 26f, y)
            )
        }

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFF6B5C4E).toArgb()
            textSize = 19f
        }
        drawContext.canvas.nativeCanvas.drawText("Mandal noktaları ve aktif tel grubu (temsili)", leftX, size.height - 1f, p)
    }
}

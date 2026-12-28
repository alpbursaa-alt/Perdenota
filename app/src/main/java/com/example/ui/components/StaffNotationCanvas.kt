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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ActiveNoteDisplay
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Synchronized Treble Clef (Sol Anahtarı) musical staff rendered on Canvas.
 * Displays polyphonic Western chords and Turkish Arel-Ezgi-Uzdilek microtonal accidentals
 * with accurate ledger lines, note stems, and live/last-played visual states.
 */
@Composable
fun StaffNotationCard(
    activeNotes: List<ActiveNoteDisplay>,
    lastNote: ActiveNoteDisplay?,
    accentColor: Color,
    title: String,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.72f)
    val clefColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val displayed = activeNotes.ifEmpty { listOfNotNull(lastNote) }
    val isLive = activeNotes.isNotEmpty()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("staff_notation_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (isLive) "${displayed.size} ses · Canlı" else "Sol Anahtarı",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                val staffLineSpacing = size.height / 9.2f
                // Bottom line (E4) is diatonicStep = 2; Top line (F5) is diatonicStep = 10
                val bottomLineY = size.height * 0.70f
                val stepHeight = staffLineSpacing / 2f
                val leftMargin = 14f
                val rightMargin = size.width - 14f

                // 5 staff lines
                for (i in 0..4) {
                    val y = bottomLineY - i * staffLineSpacing
                    drawLine(
                        color = lineColor,
                        start = Offset(leftMargin, y),
                        end = Offset(rightMargin, y),
                        strokeWidth = 2.0f,
                        cap = StrokeCap.Round
                    )
                }

                // Stylized G-clef symbol rendered cleanly with native serif typeface
                val clefPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = clefColor.toArgb()
                    textSize = staffLineSpacing * 5.0f
                    typeface = Typeface.SERIF
                }
                drawContext.canvas.nativeCanvas.drawText(
                    "𝄞",
                    leftMargin + 8f,
                    bottomLineY + staffLineSpacing * 0.65f,
                    clefPaint
                )

                // Draw barline at right edge
                drawLine(
                    color = lineColor,
                    start = Offset(rightMargin, bottomLineY - 4 * staffLineSpacing),
                    end = Offset(rightMargin, bottomLineY),
                    strokeWidth = 2.5f
                )

                // Draw notes spread cleanly across the staff when multiple are held
                val sorted = displayed.sortedBy { it.diatonicStaffStep }
                val noteStartX = (leftMargin + staffLineSpacing * 4.4f).coerceAtMost(size.width * 0.32f)
                val usableWidth = (rightMargin - noteStartX - 36f).coerceAtLeast(40f)
                val useChordColumn = sorted.size <= 4

                sorted.forEachIndexed { idx, note ->
                    val noteX = if (useChordColumn) {
                        val center = noteStartX + usableWidth * 0.42f
                        // Slight horizontal stagger for adjacent diatonic seconds to avoid overlap
                        val prevClose = idx > 0 && (note.diatonicStaffStep - sorted[idx - 1].diatonicStaffStep) <= 1
                        if (prevClose) center + staffLineSpacing * 1.15f else center
                    } else {
                        val fraction = idx.toFloat() / (sorted.size - 1).coerceAtLeast(1)
                        noteStartX + fraction * usableWidth
                    }

                    val step = note.diatonicStaffStep.coerceIn(-4, 16)
                    val noteY = bottomLineY - (step - 2) * stepHeight
                    val headColor = if (isLive) accentColor else mutedColor

                    drawLedgerLines(
                        centerX = noteX,
                        step = step,
                        bottomLineY = bottomLineY,
                        stepHeight = stepHeight,
                        lineSpacing = staffLineSpacing,
                        color = lineColor
                    )

                    // Accidental symbol (Western or Turkish Arel-Ezgi-Uzdilek comma symbol)
                    if (note.accidentalSymbol.isNotEmpty()) {
                        val accPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = headColor.toArgb()
                            textSize = staffLineSpacing * 1.45f
                            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                            textAlign = Paint.Align.RIGHT
                        }
                        drawContext.canvas.nativeCanvas.drawText(
                            note.accidentalSymbol,
                            noteX - staffLineSpacing * 0.92f,
                            noteY + staffLineSpacing * 0.45f,
                            accPaint
                        )
                    }

                    // Slightly tilted elliptical note head
                    val rx = staffLineSpacing * 0.62f
                    val ry = staffLineSpacing * 0.44f
                    rotate(degrees = -20f, pivot = Offset(noteX, noteY)) {
                        drawOval(
                            color = headColor,
                            topLeft = Offset(noteX - rx, noteY - ry),
                            size = Size(rx * 2f, ry * 2f)
                        )
                    }

                    // Stem direction: down if above middle line (B4 = step 6), else up
                    val stemLength = staffLineSpacing * 3.1f
                    if (step >= 6) {
                        drawLine(
                            color = headColor,
                            start = Offset(noteX - rx * 0.85f, noteY + 2f),
                            end = Offset(noteX - rx * 0.85f, noteY + stemLength),
                            strokeWidth = 2.6f,
                            cap = StrokeCap.Round
                        )
                    } else {
                        drawLine(
                            color = headColor,
                            start = Offset(noteX + rx * 0.85f, noteY - 2f),
                            end = Offset(noteX + rx * 0.85f, noteY - stemLength),
                            strokeWidth = 2.6f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Small name label under/right for single notes or up to 3 notes
                    if (sorted.size <= 3) {
                        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = (if (isLive) clefColor else mutedColor).toArgb()
                            textSize = staffLineSpacing * 0.92f
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            textAlign = Paint.Align.LEFT
                        }
                        drawContext.canvas.nativeCanvas.drawText(
                            note.labelTr,
                            noteX + staffLineSpacing * 1.15f,
                            noteY + staffLineSpacing * 0.3f,
                            lblPaint
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawLedgerLines(
    centerX: Float,
    step: Int,
    bottomLineY: Float,
    stepHeight: Float,
    lineSpacing: Float,
    color: Color
) {
    val halfWidth = lineSpacing * 1.0f
    // Below staff: C4 = 0, A3 = -2, F3 = -4
    if (step <= 0) {
        val lowestEven = floor(step / 2.0).toInt() * 2
        var s = 0
        while (s >= lowestEven) {
            val y = bottomLineY - (s - 2) * stepHeight
            drawLine(
                color = color,
                start = Offset(centerX - halfWidth, y),
                end = Offset(centerX + halfWidth, y),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round
            )
            s -= 2
        }
    }
    // Above staff: A5 = 12, C6 = 14, E6 = 16
    if (step >= 12) {
        val highestEven = ceil(step / 2.0).toInt() * 2
        var s = 12
        while (s <= highestEven) {
            val y = bottomLineY - (s - 2) * stepHeight
            drawLine(
                color = color,
                start = Offset(centerX - halfWidth, y),
                end = Offset(centerX + halfWidth, y),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round
            )
            s += 2
        }
    }
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AhenkProfile
import com.example.data.model.DortluPattern
import com.example.data.model.KomaViewMode
import com.example.data.model.MusicMath
import com.example.data.model.PerdeDefinition
import com.example.ui.theme.BrassGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TurkishPerdeAccidental
import com.example.ui.theme.TurkishPerdeActive
import com.example.ui.theme.TurkishPerdeBase

/**
 * Interactive 53-comma Arel-Ezgi-Uzdilek perde keyboard with 3 view filters
 * and optional Dörtlü/Beşli interval highlighting (9-9-4, 9-4-9, 4-9-9, 9-8-5, 8-5-9, 5-12-5).
 */
@Composable
fun KomaPerdeKeyboardCard(
    perdeler: List<PerdeDefinition>,
    dortluler: List<DortluPattern>,
    viewMode: KomaViewMode,
    selectedDortlu: DortluPattern?,
    showBesliExtension: Boolean,
    activeCommas: Set<Int>,
    referenceA4Hz: Double,
    ahenk: AhenkProfile,
    onSelectViewMode: (KomaViewMode) -> Unit,
    onSelectDortlu: (String?) -> Unit,
    onToggleBesli: () -> Unit,
    onPerdeDown: (Int, PerdeDefinition) -> Unit,
    onPerdeUp: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val displayedKeys: List<PerdeDefinition> = remember(perdeler, viewMode) {
        when (viewMode) {
            KomaViewMode.BASE -> perdeler.filter { it.isBase }
            KomaViewMode.COMMON -> perdeler
            KomaViewMode.FULL_53 -> {
                val byComma = perdeler.associateBy { it.comma }
                (0..53).map { c ->
                    byComma[c] ?: interpolatePerdeForComma(c, perdeler)
                }
            }
        }
    }

    // Dörtlü/Beşli highlights starting from Dügâh (9) for Uşşak/Hicaz/Bûselik/Kürdî, or Rast (0) for Rast/Çargâh
    val anchorComma = remember(selectedDortlu) {
        when (selectedDortlu?.id) {
            "rast_4", "cargah_4" -> 0
            else -> 9
        }
    }
    val highlightedCommas: Set<Int> = remember(selectedDortlu, showBesliExtension, anchorComma) {
        if (selectedDortlu == null) {
            emptySet()
        } else {
            val offsets = if (showBesliExtension) {
                selectedDortlu.cumulativeBesliOffsets
            } else {
                selectedDortlu.cumulativeDortluOffsets
            }
            offsets.map { anchorComma + it }.toSet()
        }
    }

    val haptics = LocalHapticFeedback.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("koma_perde_keyboard_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // View mode filter chips (Temel / Sık Kullanılan / 53 Koma)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KomaViewMode.entries.forEach { mode ->
                    val selected = viewMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectViewMode(mode) },
                        modifier = Modifier.testTag("koma_mode_${mode.id}"),
                        label = {
                            Text(
                                text = mode.labelTr,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.secondary
                        )
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Dörtlü / Beşli highlighter row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                dortluler.forEach { d ->
                    val selected = selectedDortlu?.id == d.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectDortlu(d.id) },
                        modifier = Modifier.testTag("dortlu_chip_${d.id}"),
                        label = {
                            Text(
                                text = "${d.nameTr.removeSuffix(" Dörtlüsü")} (${d.intervals.joinToString("-")})",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassGold.copy(alpha = 0.22f),
                            selectedLabelColor = MaterialTheme.colorScheme.secondary
                        )
                    )
                }
                if (selectedDortlu != null) {
                    FilterChip(
                        selected = showBesliExtension,
                        onClick = onToggleBesli,
                        modifier = Modifier.testTag("toggle_besli_chip"),
                        label = { Text("+9 Koma (Beşli)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Horizontal scrollable koma perde keys
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                displayedKeys.forEach { perde ->
                    val isPressed = perde.comma in activeCommas
                    val isDortluHighlight = perde.comma in highlightedCommas
                    val hz = MusicMath.turkishCommaToHz(
                        commaFromRastG4 = perde.comma,
                        referenceA4Hz = referenceA4Hz,
                        ahenkCommaOffset = ahenk.commaOffsetFromWritten
                    )
                    val keyWidth = if (viewMode == KomaViewMode.FULL_53) 50.dp else 62.dp

                    val bgBrush = when {
                        isPressed -> Brush.verticalGradient(
                            listOf(TurkishPerdeActive, Color(0xFFB84D14))
                        )
                        isDortluHighlight -> Brush.verticalGradient(
                            listOf(Color(0xFFFFECC9), Color(0xFFF3D496))
                        )
                        perde.isBase -> Brush.verticalGradient(
                            listOf(TurkishPerdeBase, Color(0xFFF6E9D8))
                        )
                        else -> Brush.verticalGradient(
                            listOf(TurkishPerdeAccidental, Color(0xFFE5CEB2))
                        )
                    }
                    val borderColor = when {
                        isPressed -> Color(0xFFFFCCA3)
                        isDortluHighlight -> BrassGold
                        perde.isBase -> MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        else -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                    }

                    Box(
                        modifier = Modifier
                            .width(keyWidth)
                            .height(172.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgBrush)
                            .border(
                                width = if (isPressed || isDortluHighlight) 2.dp else 1.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .pointerInput(perde.comma, referenceA4Hz, ahenk.id) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPerdeDown(perde.comma, perde)
                                    waitForUpOrCancellation()
                                    onPerdeUp(perde.comma)
                                }
                            }
                            .testTag("perde_key_${perde.comma}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 3.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Comma number pill
                            Text(
                                text = "K${perde.comma}",
                                fontSize = 10.sp,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isPressed) Color.White else MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.height(6.dp))
                            // Accidental symbol
                            Text(
                                text = perde.accidentalSymbol.ifEmpty { "♮" },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isPressed -> Color.White
                                    perde.accidentalSymbol.isEmpty() -> Color(0xFF7B6E62).copy(alpha = 0.45f)
                                    else -> MaterialTheme.colorScheme.secondary
                                }
                            )
                            Spacer(Modifier.weight(1f))
                            // Perde name
                            Text(
                                text = perde.nameTr,
                                fontSize = if (viewMode == KomaViewMode.FULL_53) 9.sp else 11.sp,
                                lineHeight = 12.sp,
                                fontWeight = if (perde.isBase || isPressed || isDortluHighlight) FontWeight.Bold else FontWeight.Medium,
                                color = if (isPressed) Color.White else Color(0xFF2D221A),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            // Live Hz readout
                            Text(
                                text = "${String.format("%.0f", hz)} Hz",
                                fontSize = 9.sp,
                                fontFamily = MonoFontFamily,
                                color = if (isPressed) Color.White.copy(alpha = 0.9f) else Color(0xFF6B5B4E)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Yatay kaydırarak tüm ${displayedKeys.size} perdeye ulaşabilirsiniz · Ahenk: ${ahenk.nameTr}" +
                    if (ahenk.kontrolEdilmeli) " (kontrol edilmeli)" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun interpolatePerdeForComma(comma: Int, known: List<PerdeDefinition>): PerdeDefinition {
    val lower = known.lastOrNull { it.comma < comma } ?: known.first()
    val diff = comma - lower.comma
    return PerdeDefinition(
        comma = comma,
        nameTr = "${lower.nameTr} +$diff",
        westernNote = lower.westernNote,
        staffStepOffset = lower.staffStepOffset,
        accidentalSymbol = if (diff > 0) "♯$diff" else "",
        isBase = false,
        kontrolEdilmeli = false
    )
}

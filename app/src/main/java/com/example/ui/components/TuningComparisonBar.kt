package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AhenkProfile
import com.example.data.model.MusicMath
import com.example.data.model.TurkishTheoryData
import com.example.ui.theme.MonoFontFamily

/**
 * Interactive 12-TET vs. 53-comma (AEU) tuning comparison card showing exact Hz and cent delta
 * with side-by-side playback buttons using the real sample engine.
 */
@Composable
fun TuningComparisonCard(
    selectedComma: Int,
    theory: TurkishTheoryData?,
    referenceA4Hz: Double,
    ahenk: AhenkProfile,
    onPlayWestern: (Double, String) -> Unit,
    onPlayTurkish: (Double, String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (theory == null) return
    var expanded by rememberSaveable { mutableStateOf(true) }

    val perde = theory.findPerde(selectedComma)
    val cmp = MusicMath.compareTurkishTo12Tet(
        commaFromRast = selectedComma,
        perdeNameTr = perde.nameTr,
        referenceA4Hz = referenceA4Hz,
        ahenkCommaOffset = ahenk.commaOffsetFromWritten
    )
    val signedCents = String.format("%+.1f sent", cmp.centsDiffTurkishMinusWestern)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val trackBg = MaterialTheme.colorScheme.surfaceVariant
    val outline = MaterialTheme.colorScheme.outline

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tuning_comparison_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CompareArrows,
                    contentDescription = "Sistem karşılaştırması",
                    tint = secondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "12-TET vs. 53 Koma Karşılaştırma",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${cmp.perdeNameTr} (K${cmp.commaIndex}) ↔ ${cmp.nearestWesternLabelTr}  ·  $signedCents",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = secondary
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Gizle" else "Göster"
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Cents deviation gauge (-50 to +50)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                    ) {
                        val cy = size.height / 2f
                        val barH = 12f
                        val pad = 16f
                        val barW = size.width - pad * 2f

                        // Track
                        drawRoundRect(
                            color = trackBg,
                            topLeft = Offset(pad, cy - barH / 2f),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
                        )

                        // Center 12-TET reference line
                        val centerX = pad + barW / 2f
                        drawLine(
                            color = primary,
                            start = Offset(centerX, 2f),
                            end = Offset(centerX, size.height - 2f),
                            strokeWidth = 3.5f
                        )

                        // Turkish 53-comma marker
                        val clamped = cmp.centsDiffTurkishMinusWestern.toFloat().coerceIn(-50f, 50f)
                        val turkX = centerX + (clamped / 50f) * (barW / 2f)
                        val spanStart = minOf(centerX, turkX)
                        val spanWidth = kotlin.math.abs(turkX - centerX).coerceAtLeast(2f)
                        drawRect(
                            color = secondary.copy(alpha = 0.45f),
                            topLeft = Offset(spanStart, cy - barH / 2f),
                            size = Size(spanWidth, barH)
                        )
                        drawCircle(
                            color = secondary,
                            radius = 10f,
                            center = Offset(turkX, cy)
                        )
                        drawCircle(
                            color = androidx.compose.ui.graphics.Color.White,
                            radius = 4f,
                            center = Offset(turkX, cy)
                        )
                        // Subtle edge ticks
                        drawLine(outline, Offset(pad, cy - 8f), Offset(pad, cy + 8f), strokeWidth = 1.5f)
                        drawLine(outline, Offset(pad + barW, cy - 8f), Offset(pad + barW, cy + 8f), strokeWidth = 1.5f)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Batı (12-TET)", style = MaterialTheme.typography.labelSmall, color = primary)
                            Text(
                                text = "${String.format("%.2f", cmp.westernHz)} Hz",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Sapma", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = signedCents,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                color = secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Türk (53 Koma)", style = MaterialTheme.typography.labelSmall, color = secondary)
                            Text(
                                text = "${String.format("%.2f", cmp.turkishHz)} Hz",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onPlayWestern(cmp.westernHz, "12-TET ${cmp.nearestWesternLabelTr}") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cmp_play_western"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = primary)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("12-TET Çal")
                        }
                        Button(
                            onClick = { onPlayTurkish(cmp.turkishHz, "53 Koma ${cmp.perdeNameTr}") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cmp_play_turkish"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = secondary)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("53 Koma Çal")
                        }
                    }
                }
            }
        }
    }
}

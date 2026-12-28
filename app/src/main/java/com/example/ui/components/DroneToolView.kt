package com.example.ui.components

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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AhenkProfile
import com.example.data.model.InstrumentStatus
import com.example.data.model.MusicMath
import com.example.ui.theme.MonoFontFamily

data class DronePitchOption(
    val id: String,
    val labelTr: String,
    val pitchKey: Int, // MIDI if Western, commaFromRast if Turkish
    val isTurkish: Boolean
)

val turkishDroneOptions = listOf(
    DronePitchOption("tr_rast", "Rast", 0, true),
    DronePitchOption("tr_dugah", "Dügâh", 9, true),
    DronePitchOption("tr_segah", "Segâh", 17, true),
    DronePitchOption("tr_cargah", "Çargâh", 22, true),
    DronePitchOption("tr_neva", "Nevâ", 31, true),
    DronePitchOption("tr_huseyni", "Hüseynî", 40, true)
)

val westernDroneOptions = listOf(
    DronePitchOption("w_c3", "Do3 (C3)", 48, false),
    DronePitchOption("w_d3", "Re3 (D3)", 50, false),
    DronePitchOption("w_e3", "Mi3 (E3)", 52, false),
    DronePitchOption("w_f3", "Fa3 (F3)", 53, false),
    DronePitchOption("w_g3", "Sol3 (G3)", 55, false),
    DronePitchOption("w_a3", "La3 (A3)", 57, false),
    DronePitchOption("w_b3", "Si3 (B3)", 59, false)
)

@Composable
fun DroneToolSection(
    isDroneActive: Boolean,
    isTurkishMode: Boolean,
    selectedPitchId: String,
    addFifth: Boolean,
    referenceA4Hz: Double,
    ahenk: AhenkProfile,
    availableInstruments: List<InstrumentStatus>,
    selectedInstrumentId: String,
    onSelectInstrument: (String) -> Unit,
    onToggleTurkishMode: (Boolean) -> Unit,
    onSelectPitch: (DronePitchOption) -> Unit,
    onToggleFifth: (Boolean) -> Unit,
    onToggleDroneActive: (DronePitchOption) -> Unit,
    onOpenStudioGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val options = if (isTurkishMode) turkishDroneOptions else westernDroneOptions
    val currentOption = options.find { it.id == selectedPitchId } ?: options.first()
    val currentInstrument = availableInstruments.find { it.manifest.id == selectedInstrumentId }

    val rootHz = if (currentOption.isTurkish) {
        MusicMath.turkishCommaToHz(currentOption.pitchKey, referenceA4Hz, ahenk.commaOffsetFromWritten)
    } else {
        MusicMath.midiToHz(currentOption.pitchKey, referenceA4Hz)
    }
    val fifthHz = if (currentOption.isTurkish) {
        MusicMath.turkishCommaToHz(currentOption.pitchKey + 31, referenceA4Hz, ahenk.commaOffsetFromWritten)
    } else {
        MusicMath.midiToHz(currentOption.pitchKey + 7, referenceA4Hz)
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = isTurkishMode,
                onClick = { onToggleTurkishMode(true) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("drone_mode_turkish"),
                label = { Text("Türk Karar Sesi") }
            )
            FilterChip(
                selected = !isTurkishMode,
                onClick = { onToggleTurkishMode(false) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("drone_mode_western"),
                label = { Text("Batı Pedal Sesi") }
            )
        }

        InstrumentSelectorStrip(
            instruments = availableInstruments,
            selectedId = selectedInstrumentId,
            accentColor = if (isTurkishMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            accentContainer = if (isTurkishMode) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
            onSelect = onSelectInstrument
        )

        MissingSampleBanner(status = currentInstrument, onOpenGuide = onOpenStudioGuide)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (isDroneActive) 2.dp else 1.dp,
                color = if (isDroneActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDroneActive) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Dron durumu",
                            tint = if (isDroneActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentOption.labelTr,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = buildString {
                                append("Kök: ${String.format("%.1f", rootHz)} Hz")
                                if (addFifth) append(" · Beşli: ${String.format("%.1f", fifthHz)} Hz")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Pitch selection strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEach { opt ->
                        FilterChip(
                            selected = opt.id == currentOption.id,
                            onClick = { onSelectPitch(opt) },
                            modifier = Modifier.testTag("drone_pitch_${opt.id}"),
                            label = { Text(opt.labelTr) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Beşli Dem Ekle", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (isTurkishMode) "+31 koma (tam beşli)" else "+7 yarım ses (tam beşli)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = addFifth,
                        onCheckedChange = onToggleFifth,
                        modifier = Modifier.testTag("drone_fifth_switch")
                    )
                }

                Button(
                    onClick = { onToggleDroneActive(currentOption) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("drone_toggle_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDroneActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = if (isDroneActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (isDroneActive) "Dronu Durdur" else "Karar Sesini Çal")
                }

                Text(
                    text = "Ney, keman ve çello gibi döngü destekli WAV örneklerinde kesintisiz sürdürülür.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

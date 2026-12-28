package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SavedMelodyEntity
import com.example.data.model.ActiveNoteDisplay
import com.example.data.model.AhenkProfile
import com.example.data.model.KomaViewMode
import com.example.data.model.PerdeDefinition
import com.example.data.model.RecordedNoteEvent
import com.example.data.model.TurkishTheoryData
import com.example.ui.theme.MonoFontFamily

@Composable
fun MelodyRecorderSection(
    isRecording: Boolean,
    isPlayingBack: Boolean,
    draftEvents: List<RecordedNoteEvent>,
    savedMelodies: List<SavedMelodyEntity>,
    activeNotes: List<ActiveNoteDisplay>,
    lastNote: ActiveNoteDisplay?,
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
    onStartRecording: (isTurkish: Boolean) -> Unit,
    onStopRecording: () -> Unit,
    onClearDraft: () -> Unit,
    onPlayDraft: (speed: Float) -> Unit,
    onSaveDraft: (title: String, isTurkish: Boolean) -> Unit,
    onPlaySaved: (SavedMelodyEntity, Float) -> Unit,
    onStopPlayback: () -> Unit,
    onDeleteSaved: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var useTurkishKeyboard by rememberSaveable { mutableStateOf(false) }
    var titleInput by rememberSaveable { mutableStateOf("") }
    var speed by rememberSaveable { mutableFloatStateOf(1.0f) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Keyboard mode switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !useTurkishKeyboard,
                onClick = { if (!isRecording) useTurkishKeyboard = false },
                modifier = Modifier
                    .weight(1f)
                    .testTag("recorder_mode_western"),
                label = { Text("Batı Piyano") }
            )
            FilterChip(
                selected = useTurkishKeyboard,
                onClick = { if (!isRecording) useTurkishKeyboard = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("recorder_mode_turkish"),
                label = { Text("Türk Perde") }
            )
        }

        // Control Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.dp,
                if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isRecording) "Kayıt Alınıyor..." else "Ezgi Kayıt Atölyesi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${draftEvents.size} nota",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (isRecording) onStopRecording() else onStartRecording(useTurkishKeyboard)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("recorder_toggle_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isRecording) "Kaydı Bitir" else "Kaydet")
                    }

                    OutlinedButton(
                        onClick = {
                            if (isPlayingBack) onStopPlayback() else onPlayDraft(speed)
                        },
                        enabled = !isRecording && (draftEvents.isNotEmpty() || isPlayingBack),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("recorder_play_draft_button")
                    ) {
                        Icon(
                            imageVector = if (isPlayingBack) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isPlayingBack) "Durdur" else "Dinle")
                    }
                }

                // Speed chips
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Hız:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(0.75f to "0.75×", 1.0f to "1×", 1.25f to "1.25×").forEach { (valSpd, lbl) ->
                        FilterChip(
                            selected = speed == valSpd,
                            onClick = { speed = valSpd },
                            label = { Text(lbl) }
                        )
                    }
                }

                // Save input if draft exists
                if (!isRecording && draftEvents.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            placeholder = { Text("Ezgi adı (ör. Rast Deneme)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("recorder_title_input")
                        )
                        Button(
                            onClick = {
                                onSaveDraft(titleInput, useTurkishKeyboard)
                                titleInput = ""
                            },
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("recorder_save_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = "Kaydet", modifier = Modifier.size(18.dp))
                        }
                    }
                    OutlinedButton(
                        onClick = onClearDraft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Taslağı Temizle")
                    }
                }
            }
        }

        // Live Staff preview
        StaffNotationCard(
            activeNotes = activeNotes,
            lastNote = lastNote,
            accentColor = if (useTurkishKeyboard) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            title = "Canlı Porte"
        )

        // Built-in playable keyboard
        if (useTurkishKeyboard) {
            KomaPerdeKeyboardCard(
                perdeler = turkishTheory?.perdelerFromRast.orEmpty(),
                dortluler = emptyList(),
                viewMode = KomaViewMode.COMMON,
                selectedDortlu = null,
                showBesliExtension = false,
                activeCommas = activeTurkishCommas,
                referenceA4Hz = referenceA4Hz,
                ahenk = ahenk,
                onSelectViewMode = {},
                onSelectDortlu = {},
                onToggleBesli = {},
                onPerdeDown = onTurkishPerdeDown,
                onPerdeUp = onTurkishPerdeUp
            )
        } else {
            PianoKeyboardCard(
                octaveStart = westernOctaveStart,
                activeMidis = activeWesternMidis,
                referenceA4Hz = referenceA4Hz,
                onShiftOctave = onShiftOctave,
                onNoteDown = onWesternNoteDown,
                onNoteUp = onWesternNoteUp
            )
        }

        // Saved Melodies Library (from Room)
        if (savedMelodies.isNotEmpty()) {
            SectionHeading(
                title = "Kayıtlı Ezgiler (${savedMelodies.size})",
                subtitle = "Cihazdaki Room veritabanında çevrimdışı saklanır."
            )
            savedMelodies.forEach { melody ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("saved_melody_${melody.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(melody.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${if (melody.section == "turkish") "Türk" else "Batı"} · ${melody.noteCount} nota · ${String.format("%.1f", melody.durationMs / 1000f)} sn",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onPlaySaved(melody, speed) },
                            modifier = Modifier.testTag("play_melody_${melody.id}")
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Ezgiyi çal",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { onDeleteSaved(melody.id) },
                            modifier = Modifier.testTag("delete_melody_${melody.id}")
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Ezgiyi sil",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

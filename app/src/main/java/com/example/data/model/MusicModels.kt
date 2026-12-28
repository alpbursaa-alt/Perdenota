package com.example.data.model

import kotlin.math.pow

enum class MusicSection(val id: String, val labelTr: String) {
    WESTERN("western", "Batı Müziği"),
    TURKISH("turkish", "Türk Müziği")
}

enum class InstrumentVisualizerType {
    PIANO,
    FRETTED_WESTERN,
    BOWED_VIOLIN,
    BOWED_CELLO,
    NEY,
    FRETTED_TANBUR,
    FRETLESS_UD,
    KANUN;

    companion object {
        fun fromJson(raw: String): InstrumentVisualizerType = when (raw.lowercase()) {
            "piano" -> PIANO
            "fretted_western" -> FRETTED_WESTERN
            "bowed_violin" -> BOWED_VIOLIN
            "bowed_cello" -> BOWED_CELLO
            "ney" -> NEY
            "fretted_tanbur" -> FRETTED_TANBUR
            "fretless_ud" -> FRETLESS_UD
            "kanun" -> KANUN
            else -> PIANO
        }
    }
}

data class SampleEntry(
    val file: String,
    val rootHz: Double,
    val rootMidi: Int?,
    val minHz: Double?,
    val maxHz: Double?,
    val loopStartFrame: Int?,
    val loopEndFrame: Int?,
    val crossfadeFrames: Int,
    val gain: Float
)

data class InstrumentManifest(
    val id: String,
    val nameTr: String,
    val section: MusicSection,
    val supportsLoop: Boolean,
    val recommendedSpacing: String,
    val defaultAttackMs: Float,
    val defaultReleaseMs: Float,
    val defaultGain: Float,
    val visualizer: InstrumentVisualizerType,
    val samples: List<SampleEntry>
)

data class InstrumentStatus(
    val manifest: InstrumentManifest,
    val loadedSampleCount: Int,
    val declaredSampleCount: Int,
    val unmanifestedFiles: List<String>,
    val missingFiles: List<String>,
    val loadError: String? = null
) {
    val hasSamples: Boolean get() = loadedSampleCount > 0
}

data class TurkishAccidental(
    val id: String,
    val nameTr: String,
    val commas: Int,
    val symbol: String,
    val kontrolEdilmeli: Boolean
)

data class AhenkProfile(
    val id: String,
    val nameTr: String,
    val semitoneOffsetFromWritten: Int,
    val commaOffsetFromWritten: Int,
    val description: String,
    val kontrolEdilmeli: Boolean,
    val kontrolNotu: String?
)

data class DortluPattern(
    val id: String,
    val nameTr: String,
    val intervals: List<Int>,
    val besliAddition: Int,
    val description: String,
    val kontrolEdilmeli: Boolean
) {
    /** Cumulative comma offsets from start note (0, i0, i0+i1, 22). */
    val cumulativeDortluOffsets: List<Int>
        get() {
            val result = mutableListOf(0)
            var acc = 0
            intervals.forEach { step ->
                acc += step
                result.add(acc)
            }
            return result
        }

    /** Cumulative comma offsets including +9 koma for beşli (0, ..., 22, 31). */
    val cumulativeBesliOffsets: List<Int>
        get() = cumulativeDortluOffsets + listOf(cumulativeDortluOffsets.last() + besliAddition)
}

data class PerdeDefinition(
    val comma: Int,
    val nameTr: String,
    val westernNote: String,
    val staffStepOffset: Int, // 0 = G (Rast on treble clef 2nd line), 1 = A, 2 = B, ...
    val accidentalSymbol: String,
    val isBase: Boolean,
    val kontrolEdilmeli: Boolean,
    val kontrolNotu: String? = null
)

data class PlannedMakam(
    val id: String,
    val nameTr: String,
    val durak: String,
    val guclu: String,
    val kontrolEdilmeli: Boolean
)

data class SeyirStep(
    val comma: Int,
    val role: String, // "durak", "guclu", "yeden", "asma", "seyir"
    val noteTr: String
) {
    val roleLabelTr: String
        get() = when (role) {
            "durak" -> "Durak"
            "guclu" -> "Güçlü"
            "yeden" -> "Yeden"
            "asma" -> "Asma"
            else -> "Seyir"
        }
}

data class MakamDefinition(
    val id: String,
    val nameTr: String,
    val structureLabelTr: String,
    val formulaLabelTr: String,
    val durak: String,
    val durakComma: Int,
    val guclu: String,
    val gucluComma: Int,
    val yeden: String,
    val yedenComma: Int,
    val seyirTypeTr: String,
    val scaleCommas: List<Int>,
    val moodTr: String,
    val donanimTr: String,
    val seyirSteps: List<SeyirStep>
)

data class GeckiExercise(
    val id: String,
    val titleTr: String,
    val partACommas: List<Int>,
    val partBCommas: List<Int>,
    val startDortluId: String,
    val targetDortluId: String,
    val startLabelTr: String,
    val targetLabelTr: String,
    val explanationTr: String
)

data class PitchComparison(
    val perdeNameTr: String,
    val commaIndex: Int,
    val turkishHz: Double,
    val nearestWesternMidi: Int,
    val nearestWesternLabelTr: String,
    val westernHz: Double,
    val centsDiffTurkishMinusWestern: Double
)

data class TurkishTheoryData(
    val system: String,
    val commasPerOctave: Int,
    val generalVerificationNote: String,
    val accidentals: List<TurkishAccidental>,
    val ahenkler: List<AhenkProfile>,
    val dortluler: List<DortluPattern>,
    val perdelerFromRast: List<PerdeDefinition>,
    val extendedPerdeler: List<PerdeDefinition>,
    val makamlar: List<MakamDefinition>,
    val geckiExercises: List<GeckiExercise>,
    val plannedMakamlar: List<PlannedMakam>
) {
    /** Finds a perde by exact comma including negative yeden (Irak -5) and upper octaves (Muhayyer 62). */
    fun findPerde(comma: Int): PerdeDefinition {
        perdelerFromRast.find { it.comma == comma }?.let { return it }
        extendedPerdeler.find { it.comma == comma }?.let { return it }
        // Modulo octave fallback
        val octaveShift = kotlin.math.floor(comma / 53.0).toInt()
        val mod = ((comma % 53) + 53) % 53
        val base = perdelerFromRast.find { it.comma == mod }
            ?: perdelerFromRast.lastOrNull { it.comma < mod }
            ?: perdelerFromRast.first()
        val prefix = when {
            octaveShift < 0 -> "Kaba "
            octaveShift > 0 -> "Tiz "
            else -> ""
        }
        return base.copy(
            comma = comma,
            nameTr = "$prefix${base.nameTr}",
            staffStepOffset = base.staffStepOffset + octaveShift * 7
        )
    }
}

enum class KomaViewMode(val id: String, val labelTr: String) {
    BASE("base", "Temel"),
    COMMON("common", "Sık Kullanılan"),
    FULL_53("full53", "53 Koma")
}

/**
 * Represents any active note (Western MIDI or Turkish 53-comma) displayed simultaneously
 * on the musical staff and instrument visualizer.
 */
data class ActiveNoteDisplay(
    val id: String,
    val labelTr: String,
    val subtitle: String,
    val frequencyHz: Double,
    val midiLikePitch: Double, // continuous MIDI pitch for fretboard/piano positioning
    val diatonicStaffStep: Int, // 0 = C4 (middle C), 1 = D4, 2 = E4, 3 = F4, 4 = G4, ...
    val accidentalSymbol: String, // "", "♯", "♭", "♯⁴", "♭¹", etc.
    val isTurkish: Boolean,
    val commaIndexInOctave: Int? = null
)

object MusicMath {
    const val COMMAS_PER_OCTAVE = 53.0

    fun midiToHz(midi: Int, referenceA4Hz: Double): Double {
        return referenceA4Hz * 2.0.pow((midi - 69) / 12.0)
    }

    /**
     * Exact Holder/Arel-Ezgi-Uzdilek 53-comma frequency from a written reference pitch (Rast = G4).
     * Applies the selected ahenk comma offset so sounding frequency shifts accurately.
     */
    fun turkishCommaToHz(
        commaFromRastG4: Int,
        referenceA4Hz: Double,
        ahenkCommaOffset: Int
    ): Double {
        // Written Rast (G4) sits 9 commas below written Dügâh (A4 = referenceA4Hz).
        // Therefore written Dügâh is commaFromRastG4 == 9.
        val commasFromWrittenA4 = (commaFromRastG4 - 9) + ahenkCommaOffset
        return referenceA4Hz * 2.0.pow(commasFromWrittenA4 / COMMAS_PER_OCTAVE)
    }

    fun hzToContinuousMidi(hz: Double, referenceA4Hz: Double): Double {
        if (hz <= 0.0 || referenceA4Hz <= 0.0) return 69.0
        return 69.0 + 12.0 * kotlin.math.ln(hz / referenceA4Hz) / kotlin.math.ln(2.0)
    }

    fun centsBetween(actualHz: Double, targetHz: Double): Double {
        if (actualHz <= 0.0 || targetHz <= 0.0) return 0.0
        return 1200.0 * kotlin.math.ln(actualHz / targetHz) / kotlin.math.ln(2.0)
    }

    fun compareTurkishTo12Tet(
        commaFromRast: Int,
        perdeNameTr: String,
        referenceA4Hz: Double,
        ahenkCommaOffset: Int
    ): PitchComparison {
        val turkishHz = turkishCommaToHz(commaFromRast, referenceA4Hz, ahenkCommaOffset)
        val continuousMidi = hzToContinuousMidi(turkishHz, referenceA4Hz)
        val nearestMidi = kotlin.math.round(continuousMidi).toInt()
        val westernHz = midiToHz(nearestMidi, referenceA4Hz)
        val centsDiff = centsBetween(turkishHz, westernHz)
        val westernDisplay = westernNoteToDisplay(nearestMidi, referenceA4Hz)
        return PitchComparison(
            perdeNameTr = perdeNameTr,
            commaIndex = commaFromRast,
            turkishHz = turkishHz,
            nearestWesternMidi = nearestMidi,
            nearestWesternLabelTr = "${westernDisplay.labelTr} (${westernDisplay.subtitle})",
            westernHz = westernHz,
            centsDiffTurkishMinusWestern = centsDiff
        )
    }

    private val westernTurkishNames = listOf(
        "Do", "Do♯", "Re", "Re♯", "Mi", "Fa", "Fa♯", "Sol", "Sol♯", "La", "La♯", "Si"
    )
    private val westernIntlNames = listOf(
        "C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B"
    )
    private val chromaticToDiatonic = listOf(0, 0, 1, 1, 2, 3, 3, 4, 4, 5, 5, 6)
    private val chromaticAccidentals = listOf("", "♯", "", "♯", "", "", "♯", "", "♯", "", "♯", "")

    fun isBlackKey(midi: Int): Boolean {
        val pc = ((midi % 12) + 12) % 12
        return pc == 1 || pc == 3 || pc == 6 || pc == 8 || pc == 10
    }

    fun westernNoteToDisplay(midi: Int, referenceA4Hz: Double): ActiveNoteDisplay {
        val pc = ((midi % 12) + 12) % 12
        val octave = (midi / 12) - 1
        val diatonicStep = (octave - 4) * 7 + chromaticToDiatonic[pc]
        val hz = midiToHz(midi, referenceA4Hz)
        return ActiveNoteDisplay(
            id = "w_$midi",
            labelTr = "${westernTurkishNames[pc]}$octave",
            subtitle = "${westernIntlNames[pc]}$octave",
            frequencyHz = hz,
            midiLikePitch = midi.toDouble(),
            diatonicStaffStep = diatonicStep,
            accidentalSymbol = chromaticAccidentals[pc],
            isTurkish = false
        )
    }

    fun turkishPerdeToDisplay(
        commaFromRast: Int,
        perde: PerdeDefinition,
        referenceA4Hz: Double,
        ahenk: AhenkProfile
    ): ActiveNoteDisplay {
        val hz = turkishCommaToHz(commaFromRast, referenceA4Hz, ahenk.commaOffsetFromWritten)
        val writtenHz = turkishCommaToHz(commaFromRast, referenceA4Hz, 0)
        // Rast = G4 -> diatonicStep relative to C4 is +4
        val staffStep = 4 + perde.staffStepOffset
        return ActiveNoteDisplay(
            id = "t_$commaFromRast",
            labelTr = perde.nameTr,
            subtitle = "Koma $commaFromRast",
            frequencyHz = hz,
            midiLikePitch = hzToContinuousMidi(writtenHz, referenceA4Hz),
            diatonicStaffStep = staffStep,
            accidentalSymbol = perde.accidentalSymbol,
            isTurkish = true,
            commaIndexInOctave = ((commaFromRast % 53) + 53) % 53
        )
    }
}

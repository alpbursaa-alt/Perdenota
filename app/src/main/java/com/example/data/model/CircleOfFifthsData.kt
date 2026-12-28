package com.example.data.model

data class DiatonicChordInfo(
    val roman: String,
    val chordName: String,
    val functionTr: String,
    val midiNotes: List<Int>
)

data class CircleKeyInfo(
    val index: Int, // 0..11 clockwise starting at C at 12 o'clock
    val majorLabel: String,
    val majorNameTr: String,
    val minorLabel: String,
    val minorNameTr: String,
    val tonicMidi: Int, // around C4 (60)
    val signatureCount: Int, // positive = sharps, negative = flats, 0 = none
    val signatureAccidentalLabel: String,
    val sharpsOrFlatsList: List<String>,
    val keySignatureStaffSteps: List<Int> // diatonic treble clef steps for sharps/flats
) {
    val diatonicMajorChords: List<DiatonicChordInfo>
        get() {
            val scaleSemitones = listOf(0, 2, 4, 5, 7, 9, 11)
            val romans = listOf("I", "ii", "iii", "IV", "V", "vi", "vii°")
            val suffixes = listOf("", "m", "m", "", "", "m", "dim")
            val functions = listOf("Tonik", "Alt-Baskın", "Tonik", "Alt-Baskın", "Baskın", "Tonik", "Baskın")
            val noteNamesSharp = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")
            val noteNamesFlat = listOf("C", "D♭", "D", "E♭", "E", "F", "G♭", "G", "A♭", "A", "B♭", "B")
            val names = if (signatureCount < 0) noteNamesFlat else noteNamesSharp

            return List(7) { deg ->
                val r = tonicMidi + scaleSemitones[deg]
                val t = tonicMidi + scaleSemitones[(deg + 2) % 7] + if (deg + 2 >= 7) 12 else 0
                val f = tonicMidi + scaleSemitones[(deg + 4) % 7] + if (deg + 4 >= 7) 12 else 0
                val pc = ((r % 12) + 12) % 12
                DiatonicChordInfo(
                    roman = romans[deg],
                    chordName = "${names[pc]}${suffixes[deg]}",
                    functionTr = functions[deg],
                    midiNotes = listOf(r, t, f)
                )
            }
        }

    val majorScaleStepsMidi: List<List<Int>>
        get() {
            val semitones = listOf(0, 2, 4, 5, 7, 9, 11, 12)
            return semitones.map { listOf(tonicMidi + it) }
        }

    val relativeMinorScaleStepsMidi: List<List<Int>>
        get() {
            val minorRoot = tonicMidi - 3
            val semitones = listOf(0, 2, 3, 5, 7, 8, 10, 12)
            return semitones.map { listOf(minorRoot + it) }
        }

    val cadenceProgressionMidi: List<List<Int>>
        get() {
            val c = diatonicMajorChords
            return listOf(c[0].midiNotes, c[3].midiNotes, c[4].midiNotes, c[0].midiNotes)
        }
}

object CircleOfFifthsData {
    // Treble clef key signature positions:
    // Sharp order: F5(10), C5(7), G5(11), D5(8), A4(5), E5(9), B4(6)
    private val sharpSteps = listOf(10, 7, 11, 8, 5, 9, 6)
    // Flat order: B4(6), E5(9), A4(5), D5(8), G4(4), C5(7), F4(3)
    private val flatSteps = listOf(6, 9, 5, 8, 4, 7, 3)

    private val sharpNames = listOf("F♯", "C♯", "G♯", "D♯", "A♯", "E♯", "B♯")
    private val flatNames = listOf("B♭", "E♭", "A♭", "D♭", "G♭", "C♭", "F♭")

    val keys: List<CircleKeyInfo> = listOf(
        CircleKeyInfo(0, "C", "Do Majör", "Am", "La Minör", 60, 0, "Arıza yok", emptyList(), emptyList()),
        CircleKeyInfo(1, "G", "Sol Majör", "Em", "Mi Minör", 67, 1, "1 Diyez", sharpNames.take(1), sharpSteps.take(1)),
        CircleKeyInfo(2, "D", "Re Majör", "Bm", "Si Minör", 62, 2, "2 Diyez", sharpNames.take(2), sharpSteps.take(2)),
        CircleKeyInfo(3, "A", "La Majör", "F♯m", "Fa♯ Minör", 69, 3, "3 Diyez", sharpNames.take(3), sharpSteps.take(3)),
        CircleKeyInfo(4, "E", "Mi Majör", "C♯m", "Do♯ Minör", 64, 4, "4 Diyez", sharpNames.take(4), sharpSteps.take(4)),
        CircleKeyInfo(5, "B", "Si Majör", "G♯m", "Sol♯ Minör", 59, 5, "5 Diyez", sharpNames.take(5), sharpSteps.take(5)),
        CircleKeyInfo(6, "F♯/G♭", "Fa♯ / Sol♭ Majör", "D♯m", "Re♯/Mi♭ Minör", 66, 6, "6 Diyez / 6 Bemol", sharpNames.take(6), sharpSteps.take(6)),
        CircleKeyInfo(7, "D♭", "Re♭ Majör", "B♭m", "Si♭ Minör", 61, -5, "5 Bemol", flatNames.take(5), flatSteps.take(5)),
        CircleKeyInfo(8, "A♭", "La♭ Majör", "Fm", "Fa Minör", 68, -4, "4 Bemol", flatNames.take(4), flatSteps.take(4)),
        CircleKeyInfo(9, "E♭", "Mi♭ Majör", "Cm", "Do Minör", 63, -3, "3 Bemol", flatNames.take(3), flatSteps.take(3)),
        CircleKeyInfo(10, "B♭", "Si♭ Majör", "Gm", "Sol Minör", 58, -2, "2 Bemol", flatNames.take(2), flatSteps.take(2)),
        CircleKeyInfo(11, "F", "Fa Majör", "Dm", "Re Minör", 65, -1, "1 Bemol", flatNames.take(1), flatSteps.take(1))
    )

    fun subdominantIndex(idx: Int): Int = (idx + 11) % 12
    fun dominantIndex(idx: Int): Int = (idx + 1) % 12
}

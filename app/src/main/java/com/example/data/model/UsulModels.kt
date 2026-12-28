package com.example.data.model

enum class UsulStroke(val id: String, val labelTr: String, val isStrong: Boolean) {
    DUM("dum", "Düm", true),
    TEK("tek", "Tek", false),
    TEKE("teke", "Teke", false),
    REST("rest", "Es", false)
}

data class UsulBeat(
    val stroke: UsulStroke,
    val units: Int = 1 // relative subdivision duration (e.g., 1 = eighth, 2 = quarter)
)

data class RhythmPattern(
    val id: String,
    val nameTr: String,
    val signatureLabel: String,
    val isTurkishUsul: Boolean,
    val defaultBpm: Int,
    val descriptionTr: String,
    val beats: List<UsulBeat>
) {
    val totalUnits: Int get() = beats.sumOf { it.units }
}

object RhythmLibrary {
    val patterns: List<RhythmPattern> = listOf(
        // Batı Metronom Ölçüleri
        RhythmPattern(
            id = "west_2_4",
            nameTr = "İkili (2/4)",
            signatureLabel = "2/4",
            isTurkishUsul = false,
            defaultBpm = 96,
            descriptionTr = "Kuvvetli – zayıf yürüyüş ölçüsü.",
            beats = listOf(
                UsulBeat(UsulStroke.DUM, 1),
                UsulBeat(UsulStroke.TEK, 1)
            )
        ),
        RhythmPattern(
            id = "west_3_4",
            nameTr = "Üçlü (3/4)",
            signatureLabel = "3/4",
            isTurkishUsul = false,
            defaultBpm = 104,
            descriptionTr = "Vals hissi veren üç zamanlı ölçü.",
            beats = listOf(
                UsulBeat(UsulStroke.DUM, 1),
                UsulBeat(UsulStroke.TEK, 1),
                UsulBeat(UsulStroke.TEK, 1)
            )
        ),
        RhythmPattern(
            id = "west_4_4",
            nameTr = "Dörtlü (4/4)",
            signatureLabel = "4/4",
            isTurkishUsul = false,
            defaultBpm = 100,
            descriptionTr = "Standart dört zamanlı metronom.",
            beats = listOf(
                UsulBeat(UsulStroke.DUM, 1),
                UsulBeat(UsulStroke.TEK, 1),
                UsulBeat(UsulStroke.TEK, 1),
                UsulBeat(UsulStroke.TEK, 1)
            )
        ),
        RhythmPattern(
            id = "west_6_8",
            nameTr = "Bileşik Altılı (6/8)",
            signatureLabel = "6/8",
            isTurkishUsul = false,
            defaultBpm = 116,
            descriptionTr = "3+3 gruplanan akıcı altı zamanlı ölçü.",
            beats = listOf(
                UsulBeat(UsulStroke.DUM, 1),
                UsulBeat(UsulStroke.TEKE, 1),
                UsulBeat(UsulStroke.TEKE, 1),
                UsulBeat(UsulStroke.TEK, 1),
                UsulBeat(UsulStroke.TEKE, 1),
                UsulBeat(UsulStroke.TEKE, 1)
            )
        ),

        // Türk Müziği Usulleri (Düm - Tek)
        RhythmPattern(
            id = "tr_sofyan",
            nameTr = "Sofyan",
            signatureLabel = "4/4",
            isTurkishUsul = true,
            defaultBpm = 92,
            descriptionTr = "Düm (2) – Te-ke (2) kalıbıyla en temel dört zamanlı usul.",
            beats = listOf(
                UsulBeat(UsulStroke.DUM, 2),
                UsulBeat(UsulStroke.TEK, 1),
                UsulBeat(UsulStroke.TEKE, 1)
            )
        ),
        RhythmPattern(
            id = "tr_semai",
            nameTr = "Semâî",
            signatureLabel = "3/4",
            isTurkishUsul = true,
            defaultBpm = 100,
            descriptionTr = "Düm – Tek – Tek üç zamanlı sade ve zarif usul.",
            beats = listOf(
                UsulBeat(UsulStroke.DUM, 1),
                UsulBeat(UsulStroke.TEK, 1),
                UsulBeat(UsulStroke.TEK, 1)
            )
        ),
        RhythmPattern(
            id = "tr_turk_aksagi",
            nameTr = "Türk Aksağı",
            signatureLabel = "5/8",
            isTurkishUsul = true,
            defaultBpm = 128,
            descriptionTr = "2 + 3 gruplamalı: Düm (2) – Tek (1) – Tek (2).",
            beats = listOf(
                UsulBeat(UsulStroke.DUM, 2),
                UsulBeat(UsulStroke.TEK, 1),
                UsulBeat(UsulStroke.TEK, 2)
            )
        ),
        RhythmPattern(
            id = "tr_duyek",
            nameTr = "Düyek",
            signatureLabel = "8/8",
            isTurkishUsul = true,
            defaultBpm = 112,
            descriptionTr = "Düm (2) – Tek (1) – Tek (1) – Düm (2) – Tek (2).",
            beats = listOf(
                UsulBeat(UsulStroke.DUM, 2),
                UsulBeat(UsulStroke.TEK, 1),
                UsulBeat(UsulStroke.TEK, 1),
                UsulBeat(UsulStroke.DUM, 2),
                UsulBeat(UsulStroke.TEK, 2)
            )
        ),
        RhythmPattern(
            id = "tr_aksak",
            nameTr = "Aksak",
            signatureLabel = "9/8",
            isTurkishUsul = true,
            defaultBpm = 132,
            descriptionTr = "2 + 2 + 2 + 3 gruplamalı: Düm (2) – Tek (2) – Düm (2) – Tek (1) – Te-ke (2).",
            beats = listOf(
                UsulBeat(UsulStroke.DUM, 2),
                UsulBeat(UsulStroke.TEK, 2),
                UsulBeat(UsulStroke.DUM, 2),
                UsulBeat(UsulStroke.TEK, 1),
                UsulBeat(UsulStroke.TEKE, 2)
            )
        )
    )

    fun unitDurationMs(pattern: RhythmPattern, bpm: Int): Long {
        val safeBpm = bpm.coerceIn(40, 220)
        // For 8th-note grouped patterns (5/8, 6/8, 8/8, 9/8), bpm represents eighth/pulse speed clearly.
        val isEighthBased = pattern.signatureLabel.endsWith("/8")
        val msPerQuarter = 60_000.0 / safeBpm
        val unitMs = if (isEighthBased) msPerQuarter / 2.0 else {
            // In Sofyan, units sum to 4 (quarter notes); in 2/4, 3/4, 4/4 each unit is 1 quarter note
            msPerQuarter
        }
        return unitMs.toLong().coerceAtLeast(80L)
    }
}

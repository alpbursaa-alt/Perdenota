package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

data class RecordedNoteEvent(
    val offsetMs: Long,
    val durationMs: Long,
    val labelTr: String,
    val frequencyHz: Double,
    val isTurkish: Boolean,
    val pitchKey: Int, // MIDI for Western, commaFromRast for Turkish
    val diatonicStaffStep: Int,
    val accidentalSymbol: String
)

object MelodyCodec {
    fun encode(events: List<RecordedNoteEvent>): String {
        val arr = JSONArray()
        events.forEach { ev ->
            arr.put(
                JSONObject().apply {
                    put("o", ev.offsetMs)
                    put("d", ev.durationMs)
                    put("l", ev.labelTr)
                    put("f", ev.frequencyHz)
                    put("t", ev.isTurkish)
                    put("p", ev.pitchKey)
                    put("s", ev.diatonicStaffStep)
                    put("a", ev.accidentalSymbol)
                }
            )
        }
        return arr.toString()
    }

    fun decode(json: String): List<RecordedNoteEvent> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                RecordedNoteEvent(
                    offsetMs = obj.optLong("o", 0L),
                    durationMs = obj.optLong("d", 360L).coerceAtLeast(100L),
                    labelTr = obj.optString("l", "Nota"),
                    frequencyHz = obj.optDouble("f", 440.0),
                    isTurkish = obj.optBoolean("t", false),
                    pitchKey = obj.optInt("p", 60),
                    diatonicStaffStep = obj.optInt("s", 0),
                    accidentalSymbol = obj.optString("a", "")
                )
            }
        }.getOrDefault(emptyList())
    }
}

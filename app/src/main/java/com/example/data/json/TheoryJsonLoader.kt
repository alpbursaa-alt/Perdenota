package com.example.data.json

import android.content.res.AssetManager
import com.example.data.model.AhenkProfile
import com.example.data.model.DortluPattern
import com.example.data.model.GeckiExercise
import com.example.data.model.InstrumentManifest
import com.example.data.model.InstrumentVisualizerType
import com.example.data.model.MakamDefinition
import com.example.data.model.MusicSection
import com.example.data.model.PerdeDefinition
import com.example.data.model.PlannedMakam
import com.example.data.model.SampleEntry
import com.example.data.model.SeyirStep
import com.example.data.model.TurkishAccidental
import com.example.data.model.TurkishTheoryData
import org.json.JSONArray
import org.json.JSONObject

class TheoryJsonLoader(private val assets: AssetManager) {

    fun loadSamplesManifestRaw(): String {
        return readAssetText("samples/samples_manifest.json")
    }

    fun loadReadmeGuide(): String {
        return readAssetText("samples/README_ORNEKLER.md")
    }

    fun loadInstrumentManifests(): List<InstrumentManifest> {
        val raw = loadSamplesManifestRaw()
        val root = JSONObject(raw)
        val arr = root.getJSONArray("instruments")
        val list = mutableListOf<InstrumentManifest>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val section = if (obj.optString("section") == "turkish") {
                MusicSection.TURKISH
            } else {
                MusicSection.WESTERN
            }
            val samplesArr = obj.optJSONArray("samples") ?: JSONArray()
            val samples = mutableListOf<SampleEntry>()
            for (j in 0 until samplesArr.length()) {
                val s = samplesArr.getJSONObject(j)
                samples.add(
                    SampleEntry(
                        file = s.getString("file"),
                        rootHz = s.getDouble("rootHz"),
                        rootMidi = if (s.has("rootMidi") && !s.isNull("rootMidi")) s.getInt("rootMidi") else null,
                        minHz = if (s.has("minHz") && !s.isNull("minHz")) s.getDouble("minHz") else null,
                        maxHz = if (s.has("maxHz") && !s.isNull("maxHz")) s.getDouble("maxHz") else null,
                        loopStartFrame = if (s.has("loopStartFrame") && !s.isNull("loopStartFrame")) s.getInt("loopStartFrame") else null,
                        loopEndFrame = if (s.has("loopEndFrame") && !s.isNull("loopEndFrame")) s.getInt("loopEndFrame") else null,
                        crossfadeFrames = s.optInt("crossfadeFrames", 2048).coerceAtLeast(0),
                        gain = s.optDouble("gain", 1.0).toFloat().coerceIn(0.05f, 2.0f)
                    )
                )
            }
            list.add(
                InstrumentManifest(
                    id = obj.getString("id"),
                    nameTr = obj.getString("nameTr"),
                    section = section,
                    supportsLoop = obj.optBoolean("supportsLoop", false),
                    recommendedSpacing = obj.optString("recommendedSpacing", "3-4 yarım seste bir"),
                    defaultAttackMs = obj.optDouble("defaultAttackMs", 4.0).toFloat(),
                    defaultReleaseMs = obj.optDouble("defaultReleaseMs", 240.0).toFloat(),
                    defaultGain = obj.optDouble("defaultGain", 0.9).toFloat(),
                    visualizer = InstrumentVisualizerType.fromJson(obj.optString("visualizer", "piano")),
                    samples = samples
                )
            )
        }
        return list
    }

    fun loadTurkishTheory(): TurkishTheoryData {
        val root = JSONObject(readAssetText("data/turkish_theory.json"))

        val accidentals = mutableListOf<TurkishAccidental>()
        val accArr = root.getJSONArray("accidentals")
        for (i in 0 until accArr.length()) {
            val o = accArr.getJSONObject(i)
            accidentals.add(
                TurkishAccidental(
                    id = o.getString("id"),
                    nameTr = o.getString("nameTr"),
                    commas = o.getInt("commas"),
                    symbol = o.optString("symbol", ""),
                    kontrolEdilmeli = o.optBoolean("kontrolEdilmeli", false)
                )
            )
        }

        val ahenkler = mutableListOf<AhenkProfile>()
        val ahenkArr = root.getJSONArray("ahenkler")
        for (i in 0 until ahenkArr.length()) {
            val o = ahenkArr.getJSONObject(i)
            ahenkler.add(
                AhenkProfile(
                    id = o.getString("id"),
                    nameTr = o.getString("nameTr"),
                    semitoneOffsetFromWritten = o.getInt("semitoneOffsetFromWritten"),
                    commaOffsetFromWritten = o.getInt("commaOffsetFromWritten"),
                    description = o.optString("description", ""),
                    kontrolEdilmeli = o.optBoolean("kontrolEdilmeli", false),
                    kontrolNotu = o.optString("kontrolNotu", "").ifBlank { null }
                )
            )
        }

        val dortluler = mutableListOf<DortluPattern>()
        val dArr = root.getJSONArray("dortluler")
        for (i in 0 until dArr.length()) {
            val o = dArr.getJSONObject(i)
            val ivArr = o.getJSONArray("intervals")
            val ivList = List(ivArr.length()) { idx -> ivArr.getInt(idx) }
            dortluler.add(
                DortluPattern(
                    id = o.getString("id"),
                    nameTr = o.getString("nameTr"),
                    intervals = ivList,
                    besliAddition = o.optInt("besliAddition", 9),
                    description = o.optString("description", ""),
                    kontrolEdilmeli = o.optBoolean("kontrolEdilmeli", false)
                )
            )
        }

        val perdeler = mutableListOf<PerdeDefinition>()
        val pArr = root.getJSONArray("perdelerOneOctaveFromRast")
        for (i in 0 until pArr.length()) {
            val o = pArr.getJSONObject(i)
            perdeler.add(
                PerdeDefinition(
                    comma = o.getInt("comma"),
                    nameTr = o.getString("nameTr"),
                    westernNote = o.getString("westernNote"),
                    staffStepOffset = o.getInt("staffStepOffset"),
                    accidentalSymbol = o.optString("accidentalSymbol", ""),
                    isBase = o.optBoolean("isBase", false),
                    kontrolEdilmeli = o.optBoolean("kontrolEdilmeli", false),
                    kontrolNotu = o.optString("kontrolNotu", "").ifBlank { null }
                )
            )
        }

        val extendedPerdeler = mutableListOf<PerdeDefinition>()
        val extArr = root.optJSONArray("extendedPerdeler") ?: JSONArray()
        for (i in 0 until extArr.length()) {
            val o = extArr.getJSONObject(i)
            extendedPerdeler.add(
                PerdeDefinition(
                    comma = o.getInt("comma"),
                    nameTr = o.getString("nameTr"),
                    westernNote = o.getString("westernNote"),
                    staffStepOffset = o.getInt("staffStepOffset"),
                    accidentalSymbol = o.optString("accidentalSymbol", ""),
                    isBase = o.optBoolean("isBase", false),
                    kontrolEdilmeli = o.optBoolean("kontrolEdilmeli", false),
                    kontrolNotu = o.optString("kontrolNotu", "").ifBlank { null }
                )
            )
        }

        val makamlar = mutableListOf<MakamDefinition>()
        val mkArr = root.optJSONArray("makamlar") ?: JSONArray()
        for (i in 0 until mkArr.length()) {
            val o = mkArr.getJSONObject(i)
            val scaleArr = o.getJSONArray("scaleCommas")
            val scaleList = List(scaleArr.length()) { idx -> scaleArr.getInt(idx) }
            val seyirArr = o.getJSONArray("seyirSteps")
            val seyirList = List(seyirArr.length()) { idx ->
                val s = seyirArr.getJSONObject(idx)
                SeyirStep(
                    comma = s.getInt("comma"),
                    role = s.optString("role", "seyir"),
                    noteTr = s.optString("noteTr", "")
                )
            }
            makamlar.add(
                MakamDefinition(
                    id = o.getString("id"),
                    nameTr = o.getString("nameTr"),
                    structureLabelTr = o.getString("structureLabelTr"),
                    formulaLabelTr = o.getString("formulaLabelTr"),
                    durak = o.getString("durak"),
                    durakComma = o.getInt("durakComma"),
                    guclu = o.getString("guclu"),
                    gucluComma = o.getInt("gucluComma"),
                    yeden = o.getString("yeden"),
                    yedenComma = o.getInt("yedenComma"),
                    seyirTypeTr = o.getString("seyirTypeTr"),
                    scaleCommas = scaleList,
                    moodTr = o.optString("moodTr", ""),
                    donanimTr = o.optString("donanimTr", ""),
                    seyirSteps = seyirList
                )
            )
        }

        val geckiList = mutableListOf<GeckiExercise>()
        val gkArr = root.optJSONArray("geckiExercises") ?: JSONArray()
        for (i in 0 until gkArr.length()) {
            val o = gkArr.getJSONObject(i)
            val aArr = o.getJSONArray("partACommas")
            val bArr = o.getJSONArray("partBCommas")
            geckiList.add(
                GeckiExercise(
                    id = o.getString("id"),
                    titleTr = o.getString("titleTr"),
                    partACommas = List(aArr.length()) { idx -> aArr.getInt(idx) },
                    partBCommas = List(bArr.length()) { idx -> bArr.getInt(idx) },
                    startDortluId = o.getString("startDortluId"),
                    targetDortluId = o.getString("targetDortluId"),
                    startLabelTr = o.getString("startLabelTr"),
                    targetLabelTr = o.getString("targetLabelTr"),
                    explanationTr = o.getString("explanationTr")
                )
            )
        }

        val makams = mutableListOf<PlannedMakam>()
        val mArr = root.getJSONArray("plannedMakamlar")
        for (i in 0 until mArr.length()) {
            val o = mArr.getJSONObject(i)
            makams.add(
                PlannedMakam(
                    id = o.getString("id"),
                    nameTr = o.getString("nameTr"),
                    durak = o.getString("durak"),
                    guclu = o.getString("guclu"),
                    kontrolEdilmeli = o.optBoolean("kontrolEdilmeli", false)
                )
            )
        }

        return TurkishTheoryData(
            system = root.optString("system", "Arel-Ezgi-Uzdilek"),
            commasPerOctave = root.optInt("commasPerOctave", 53),
            generalVerificationNote = root.optString("generalVerificationNote", ""),
            accidentals = accidentals,
            ahenkler = ahenkler,
            dortluler = dortluler,
            perdelerFromRast = perdeler,
            extendedPerdeler = extendedPerdeler,
            makamlar = makamlar,
            geckiExercises = geckiList,
            plannedMakamlar = makams
        )
    }

    private fun readAssetText(path: String): String {
        return assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
}

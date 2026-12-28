package com.example.data.model

import com.example.data.local.GameStatsEntity
import com.example.data.local.LessonProgressEntity
import com.example.data.local.UserProgressEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

enum class EarCategory(val id: String, val labelTr: String, val subtitleTr: String) {
    INTERVAL("interval", "Aralık", "Batı ikili–oktav aralıkları"),
    CHORD("chord", "Akor", "Majör, minör, eksilmiş, 7'li"),
    MODE("mode", "Mod", "İyonyen, Doryen, Frijyen..."),
    DORTLU("dortlu", "Dörtlü", "Türk müziği 4'lü çeşnileri"),
    MAKAM("makam", "Makam", "6 temel Türk makamı seyri")
}

data class EarQuestion(
    val id: String,
    val category: EarCategory,
    val promptTr: String,
    val hintTr: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationTr: String,
    val isTurkish: Boolean,
    val westernStepsMidi: List<List<Int>> = emptyList(),
    val turkishCommas: List<Int> = emptyList()
)

data class EchoChallenge(
    val id: String,
    val isTurkish: Boolean,
    val targetKeys: List<Int>, // MIDI for Western, commaFromRast for Turkish
    val targetLabels: List<String>,
    val titleTr: String
)

data class SingTarget(
    val id: String,
    val labelTr: String,
    val subtitleTr: String,
    val isTurkish: Boolean,
    val pitchKey: Int // MIDI or commaFromRast
)

data class BadgeSpec(
    val id: String,
    val titleTr: String,
    val descriptionTr: String,
    val isUnlocked: (UserProgressEntity, List<LessonProgressEntity>, GameStatsEntity) -> Boolean
)

object BadgeCatalog {
    val badges: List<BadgeSpec> = listOf(
        BadgeSpec(
            id = "first_step",
            titleTr = "İlk Adım",
            descriptionTr = "Klavyede en az 10 nota veya perde çal.",
            isUnlocked = { user, _, _ -> user.notesPlayedCount >= 10 }
        ),
        BadgeSpec(
            id = "western_scholar",
            titleTr = "Batı Kaşifi",
            descriptionTr = "En az 3 Batı müziği dersi tamamla.",
            isUnlocked = { _, lessons, _ -> lessons.count { it.section == "western" && it.completed } >= 3 }
        ),
        BadgeSpec(
            id = "turkish_scholar",
            titleTr = "Makam Yolcusu",
            descriptionTr = "En az 3 Türk müziği dersi tamamla.",
            isUnlocked = { _, lessons, _ -> lessons.count { it.section == "turkish" && it.completed } >= 3 }
        ),
        BadgeSpec(
            id = "ear_sharp",
            titleTr = "Keskin Kulak",
            descriptionTr = "Kulak eğitiminde 10 doğru yanıt ver.",
            isUnlocked = { _, _, stats -> stats.earCorrect >= 10 }
        ),
        BadgeSpec(
            id = "echo_master",
            titleTr = "Ezgi Yankısı",
            descriptionTr = "Duyduğun ezgiyi tekrar çal oyununu 3 kez kazan.",
            isUnlocked = { _, _, stats -> stats.echoWins >= 3 }
        ),
        BadgeSpec(
            id = "voice_keeper",
            titleTr = "Duru Ses",
            descriptionTr = "Söyleyerek hedef tuttur oyununu 2 kez tamamla.",
            isUnlocked = { _, _, stats -> stats.singWins >= 2 }
        ),
        BadgeSpec(
            id = "daily_hero",
            titleTr = "Günlük Disiplin",
            descriptionTr = "Bir günlük meydan okumayı bitir.",
            isUnlocked = { _, _, stats -> stats.dailyCompletedCount >= 1 }
        ),
        BadgeSpec(
            id = "streak_3",
            titleTr = "İstikrarlı",
            descriptionTr = "3 günlük çalışma serisine ulaş.",
            isUnlocked = { user, _, _ -> user.currentStreakDays >= 3 }
        )
    )
}

object GameGenerator {

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
    }

    private val intervalDefs = listOf(
        "Küçük 2'li" to 1,
        "Büyük 2'li" to 2,
        "Küçük 3'lü" to 3,
        "Büyük 3'lü" to 4,
        "Tam 4'lü" to 5,
        "Tam 5'li" to 7,
        "Oktav" to 12
    )

    private val chordDefs = listOf(
        "Majör" to listOf(0, 4, 7),
        "Minör" to listOf(0, 3, 7),
        "Eksilmiş (°)" to listOf(0, 3, 6),
        "Artırılmış (+)" to listOf(0, 4, 8),
        "Majör 7'li" to listOf(0, 4, 7, 11),
        "Dominant 7'li" to listOf(0, 4, 7, 10)
    )

    private val modeDefs = listOf(
        "İyonyen (Majör)" to listOf(0, 2, 4, 5, 7, 9, 11, 12),
        "Doryen" to listOf(0, 2, 3, 5, 7, 9, 10, 12),
        "Frijyen" to listOf(0, 1, 3, 5, 7, 8, 10, 12),
        "Lidyen" to listOf(0, 2, 4, 6, 7, 9, 11, 12),
        "Miksolidyen" to listOf(0, 2, 4, 5, 7, 9, 10, 12),
        "Eolyen (Doğal Minör)" to listOf(0, 2, 3, 5, 7, 8, 10, 12)
    )

    fun generateEarQuestion(
        category: EarCategory,
        turkishTheory: TurkishTheoryData?,
        random: Random = Random.Default,
        idPrefix: String = "ear"
    ): EarQuestion {
        return when (category) {
            EarCategory.INTERVAL -> {
                val root = 60 + random.nextInt(0, 6) // C4..F4
                val answerIdxInDefs = random.nextInt(intervalDefs.size)
                val (label, semis) = intervalDefs[answerIdxInDefs]
                val distractors = intervalDefs.filter { it.first != label }.shuffled(random).take(3).map { it.first }
                val options = (distractors + label).shuffled(random)
                EarQuestion(
                    id = "${idPrefix}_int_${root}_$semis",
                    category = category,
                    promptTr = "Çalınan iki nota arasındaki aralık nedir?",
                    hintTr = "$semis yarım ses fark var.",
                    options = options,
                    correctIndex = options.indexOf(label),
                    explanationTr = "İki nota arasında $semis yarım ses bulunur: $label.",
                    isTurkish = false,
                    westernStepsMidi = listOf(listOf(root), listOf(root + semis), listOf(root, root + semis))
                )
            }

            EarCategory.CHORD -> {
                val root = 57 + random.nextInt(0, 6) // A3..D4
                val (label, tones) = chordDefs[random.nextInt(chordDefs.size)]
                val distractors = chordDefs.filter { it.first != label }.shuffled(random).take(3).map { it.first }
                val options = (distractors + label).shuffled(random)
                EarQuestion(
                    id = "${idPrefix}_ch_${root}_${label.hashCode()}",
                    category = category,
                    promptTr = "Duyulan akorun türü hangisidir?",
                    hintTr = "Yapı: ${tones.joinToString("-")}",
                    options = options,
                    correctIndex = options.indexOf(label),
                    explanationTr = "Çalınan sesler $label akoru yapısına (${tones.joinToString("-")}) aittir.",
                    isTurkish = false,
                    westernStepsMidi = listOf(tones.map { root + it }, tones.map { root + it })
                )
            }

            EarCategory.MODE -> {
                val root = 60 + random.nextInt(0, 3)
                val (label, tones) = modeDefs[random.nextInt(modeDefs.size)]
                val distractors = modeDefs.filter { it.first != label }.shuffled(random).take(3).map { it.first }
                val options = (distractors + label).shuffled(random)
                EarQuestion(
                    id = "${idPrefix}_mod_${root}_${label.hashCode()}",
                    category = category,
                    promptTr = "Bu dizi hangi Batı modudur?",
                    hintTr = "Yarım ses aralığı: ${tones.zipWithNext { a, b -> b - a }.joinToString("-")}",
                    options = options,
                    correctIndex = options.indexOf(label),
                    explanationTr = "$label modunun aralık dizilimi ${tones.zipWithNext { a, b -> b - a }.joinToString("-")} şeklindedir.",
                    isTurkish = false,
                    westernStepsMidi = tones.map { listOf(root + it) }
                )
            }

            EarCategory.DORTLU -> {
                val dortluler = turkishTheory?.dortluler.orEmpty()
                if (dortluler.isEmpty()) {
                    return generateEarQuestion(EarCategory.INTERVAL, null, random, idPrefix)
                }
                val target = dortluler[random.nextInt(dortluler.size)]
                val startComma = if (target.id == "rast") 0 else 9
                val commas = target.cumulativeDortluOffsets.map { startComma + it }
                val distractors = dortluler.filter { it.id != target.id }.shuffled(random).take(3).map { it.nameTr }
                val options = (distractors + target.nameTr).shuffled(random)
                EarQuestion(
                    id = "${idPrefix}_dort_${target.id}_$startComma",
                    category = category,
                    promptTr = "Çalınan dörtlü çeşni hangisidir?",
                    hintTr = "Koma aralıkları: ${target.intervals.joinToString("-")}",
                    options = options,
                    correctIndex = options.indexOf(target.nameTr),
                    explanationTr = "${target.nameTr} dörtlüsü ${target.intervals.joinToString("-")} koma aralığından oluşur.",
                    isTurkish = true,
                    turkishCommas = commas
                )
            }

            EarCategory.MAKAM -> {
                val makamlar = turkishTheory?.makamlar.orEmpty()
                if (makamlar.isEmpty()) {
                    return generateEarQuestion(EarCategory.MODE, null, random, idPrefix)
                }
                val target = makamlar[random.nextInt(makamlar.size)]
                val distractors = makamlar.filter { it.id != target.id }.shuffled(random).take(3).map { it.nameTr }
                val options = (distractors + target.nameTr).shuffled(random)
                EarQuestion(
                    id = "${idPrefix}_mkm_${target.id}",
                    category = category,
                    promptTr = "Bu seyir / dizi hangi makama aittir?",
                    hintTr = "Durak: ${target.durak} · Güçlü: ${target.guclu} · ${target.formulaLabelTr}",
                    options = options,
                    correctIndex = options.indexOf(target.nameTr),
                    explanationTr = "${target.nameTr}: ${target.structureLabelTr} (${target.seyirTypeTr}).",
                    isTurkish = true,
                    turkishCommas = target.seyirSteps.map { it.comma }.ifEmpty { target.scaleCommas }
                )
            }
        }
    }

    /**
     * Generates a deterministic 5-question daily challenge seeded by device date (offline).
     */
    fun generateDailyChallenge(
        dateKey: String,
        turkishTheory: TurkishTheoryData?
    ): List<EarQuestion> {
        val rng = Random(dateKey.hashCode().toLong() * 31L + 17L)
        return listOf(
            generateEarQuestion(EarCategory.INTERVAL, turkishTheory, rng, "daily_$dateKey"),
            generateEarQuestion(EarCategory.CHORD, turkishTheory, rng, "daily_$dateKey"),
            generateEarQuestion(EarCategory.MODE, turkishTheory, rng, "daily_$dateKey"),
            generateEarQuestion(EarCategory.DORTLU, turkishTheory, rng, "daily_$dateKey"),
            generateEarQuestion(EarCategory.MAKAM, turkishTheory, rng, "daily_$dateKey")
        )
    }

    fun generateEchoChallenge(
        isTurkish: Boolean,
        length: Int,
        turkishTheory: TurkishTheoryData?,
        random: Random = Random.Default
    ): EchoChallenge {
        val safeLen = length.coerceIn(3, 5)
        return if (isTurkish && turkishTheory != null) {
            val pool = listOf(0, 9, 17, 22, 31, 40) // Rast, Dügâh, Segâh, Çargâh, Nevâ, Hüseynî
            val chosen = List(safeLen) { pool[random.nextInt(pool.size)] }
            val labels = chosen.map { turkishTheory.findPerde(it).nameTr }
            EchoChallenge(
                id = "echo_tr_${System.currentTimeMillis()}",
                isTurkish = true,
                targetKeys = chosen,
                targetLabels = labels,
                titleTr = "$safeLen Perdeli Türk Ezgisi"
            )
        } else {
            val pool = listOf(60, 62, 64, 65, 67, 69, 71, 72) // C4 major
            val chosen = List(safeLen) { pool[random.nextInt(pool.size)] }
            val labels = chosen.map { MusicMath.westernNoteToDisplay(it, 440.0).labelTr }
            EchoChallenge(
                id = "echo_w_${System.currentTimeMillis()}",
                isTurkish = false,
                targetKeys = chosen,
                targetLabels = labels,
                titleTr = "$safeLen Notalı Batı Ezgisi"
            )
        }
    }

    fun singTargets(isTurkish: Boolean): List<SingTarget> = if (isTurkish) {
        listOf(
            SingTarget("s_rast", "Rast", "Koma 0 (G4)", true, 0),
            SingTarget("s_dugah", "Dügâh", "Koma 9 (A4)", true, 9),
            SingTarget("s_segah", "Segâh", "Koma 17 (B♭¹)", true, 17),
            SingTarget("s_cargah", "Çargâh", "Koma 22 (C5)", true, 22),
            SingTarget("s_neva", "Nevâ", "Koma 31 (D5)", true, 31)
        )
    } else {
        listOf(
            SingTarget("s_c4", "Do4 (C4)", "261.6 Hz", false, 60),
            SingTarget("s_d4", "Re4 (D4)", "293.7 Hz", false, 62),
            SingTarget("s_e4", "Mi4 (E4)", "329.6 Hz", false, 64),
            SingTarget("s_g4", "Sol4 (G4)", "392.0 Hz", false, 67),
            SingTarget("s_a4", "La4 (A4)", "440.0 Hz", false, 69)
        )
    }
}

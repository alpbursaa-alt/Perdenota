package com.example.data.model

data class TurkishPracticeTask(
    val promptTr: String,
    val targetCommas: Set<Int>,
    val hintTr: String
)

data class TurkishQuizQuestion(
    val id: String,
    val questionTr: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationTr: String,
    val audioCommas: List<Int>? = null
)

data class TurkishLesson(
    val id: String,
    val unitOrder: Int,
    val unitTitleTr: String,
    val titleTr: String,
    val durationLabelTr: String,
    val summaryParagraphs: List<String>,
    val keyPointsTr: List<String>,
    val makamId: String? = null,
    val seyirSteps: List<SeyirStep>,
    val practice: TurkishPracticeTask,
    val quiz: List<TurkishQuizQuestion>,
    val xpReward: Int = 25
)

object TurkishCurriculum {

    /**
     * Generates 8 spotless canonical AEU lessons dynamically from the editable JSON dataset
     * so curriculum text, seyir sequences, and practice targets never drift out of sync.
     */
    fun buildLessons(theory: TurkishTheoryData): List<TurkishLesson> {
        val list = mutableListOf<TurkishLesson>()

        // Lesson 1: 53 Koma & Arıza İşaretleri
        list.add(
            TurkishLesson(
                id = "t_koma_accidentals",
                unitOrder = 1,
                unitTitleTr = "53 Koma & Arızalar",
                titleTr = "Koma Sistemi ve Temel Arıza İşaretleri",
                durationLabelTr = "5 dk",
                summaryParagraphs = listOf(
                    "Arel-Ezgi-Uzdilek sisteminde bir tam oktav 53 eşit komaya bölünür. Tam ses (tanini) 9 koma, en küçük diyatonik yarım ses (bakiye) ise 4 komadır.",
                    "Türk müziğini Batı'nın 12 eşit yarım ses sisteminden ayıran en önemli fark, 1 komalık Segâh/Eviç ve 5–8 komalık ara perdelerin duyarlı biçimde kullanılmasıdır."
                ),
                keyPointsTr = listOf(
                    "Koma (♯¹ / ♭¹) = 1 koma · Segâh (Si ♭¹) ve Eviç (Fa ♯⁴)",
                    "Bakiye (B) = 4 koma (♯⁴ / ♭⁴)",
                    "Küçük Mücenneb (S) = 5 koma (♯⁵ / ♭⁵)",
                    "Büyük Mücenneb (K) = 8 koma (♯⁸ / ♭⁸)",
                    "Tanini (T) = 9 koma (tam ses)"
                ),
                seyirSteps = listOf(
                    SeyirStep(0, "durak", "Rast (0K) — Başlangıç noktası."),
                    SeyirStep(9, "seyir", "Dügâh (9K) — Rast'tan 1 tanini (9 koma) tiz."),
                    SeyirStep(13, "asma", "Kürdî (13K) — Dügâh'tan 1 bakiye (4 koma) tiz."),
                    SeyirStep(17, "asma", "Segâh (17K) — Bûselik'ten 1 koma pest."),
                    SeyirStep(18, "seyir", "Bûselik (18K) — Dügâh'tan 1 tanini (9 koma) tiz."),
                    SeyirStep(22, "seyir", "Çargâh (22K) — Rast'tan tam dörtlü (22 koma) tiz.")
                ),
                practice = TurkishPracticeTask(
                    promptTr = "Klavyede Dügâh (K9), Segâh (K17) ve Çargâh (K22) perdelerini bularak dokunun.",
                    targetCommas = setOf(9, 17, 22),
                    hintTr = "Segâh, Bûselik'in hemen solundaki 1 koma bemollü (♭¹) perdedir."
                ),
                quiz = listOf(
                    TurkishQuizQuestion(
                        id = "tq_koma_1",
                        questionTr = "Arel-Ezgi-Uzdilek sisteminde bir oktav kaç komadan oluşur?",
                        options = listOf("12 koma", "24 koma", "53 koma", "64 koma"),
                        correctIndex = 2,
                        explanationTr = "AEU sisteminde oktav 53 eşit Holder komasına ayrılır."
                    ),
                    TurkishQuizQuestion(
                        id = "tq_koma_2",
                        questionTr = "Bir tam ses (tanini) kaç komadır?",
                        options = listOf("4 koma", "5 koma", "8 koma", "9 koma"),
                        correctIndex = 3,
                        explanationTr = "Tanini = 9 koma, Bakiye = 4 koma, Küçük Mücenneb = 5 koma, Büyük Mücenneb = 8 komadır."
                    ),
                    TurkishQuizQuestion(
                        id = "tq_koma_3",
                        questionTr = "Rast (0) ile Çargâh (22) arasındaki aralık nedir?",
                        options = listOf("Tam dörtlü (22 koma)", "Tam beşli (31 koma)", "Tanini (9 koma)", "Oktav (53 koma)"),
                        correctIndex = 0,
                        explanationTr = "22 koma tam dörtlü, 31 koma tam beşlidir; toplamları 53 koma (1 oktav) eder.",
                        audioCommas = listOf(0, 9, 17, 22)
                    )
                )
            )
        )

        // Lesson 2: Dörtlüler ve Beşliler
        list.add(
            TurkishLesson(
                id = "t_dortlu_besli",
                unitOrder = 2,
                unitTitleTr = "Dörtlü & Beşliler",
                titleTr = "6 Temel Dörtlü ve +9 Koma Beşli Kuralı",
                durationLabelTr = "6 dk",
                summaryParagraphs = listOf(
                    "Basit makamlar, 22 komalık bir dörtlü ile 31 komalık bir beşlinin (dörtlü + 9 komalık tanini) birleşmesiyle kurulur: 22 + 31 = 53 koma.",
                    "Aşağıdaki altı temel dörtlü kalıbını kulaktan ve komasıyla tanımak, makamları ve geçkileri anında çözmenin anahtarıdır."
                ),
                keyPointsTr = theory.dortluler.map { "${it.nameTr}: ${it.intervals.joinToString("-")} (+9 beşli)" },
                seyirSteps = listOf(
                    SeyirStep(9, "durak", "Uşşak 4'lüsü başlangıç: Dügâh (9K)"),
                    SeyirStep(17, "asma", "Dügâh → Segâh: 8 koma (K)"),
                    SeyirStep(22, "seyir", "Segâh → Çargâh: 5 koma (S)"),
                    SeyirStep(31, "guclu", "Çargâh → Nevâ: 9 koma (T) — toplam 22 koma!"),
                    SeyirStep(40, "seyir", "Nevâ → Hüseynî: +9 koma ekleyince 31 komalık beşli!")
                ),
                practice = TurkishPracticeTask(
                    promptTr = "Dügâh üzerinde Hicaz dörtlüsünü (5-12-5) çalın: Dügâh (9), Dik Kürdî (14), Nîm Hicaz (26), Nevâ (31).",
                    targetCommas = setOf(9, 14, 26, 31),
                    hintTr = "Sık Kullanılan görünümünde K9, K14, K26 ve K31 tuşlarını takip edebilirsiniz."
                ),
                quiz = listOf(
                    TurkishQuizQuestion(
                        id = "tq_db_1",
                        questionTr = "5 - 12 - 5 koma aralığı hangi dörtlüye aittir?",
                        options = listOf("Rast", "Uşşak", "Hicaz", "Kürdî"),
                        correctIndex = 2,
                        explanationTr = "Hicaz dörtlüsü ortasındaki 12 komalık artık ikili ile hemen tanınır.",
                        audioCommas = listOf(9, 14, 26, 31)
                    ),
                    TurkishQuizQuestion(
                        id = "tq_db_2",
                        questionTr = "Herhangi bir dörtlüden beşli elde etmek için üstüne kaç koma eklenir?",
                        options = listOf("4 koma", "5 koma", "8 koma", "9 koma"),
                        correctIndex = 3,
                        explanationTr = "22 komalık dörtlüye 9 komalık tanini eklenerek 31 komalık beşli kurulur."
                    ),
                    TurkishQuizQuestion(
                        id = "tq_db_3",
                        questionTr = "9 - 8 - 5 koma dizilimi hangi dörtlüdür?",
                        options = listOf("Rast Dörtlüsü", "Çargâh Dörtlüsü", "Bûselik Dörtlüsü", "Uşşak Dörtlüsü"),
                        correctIndex = 0,
                        explanationTr = "Rast dörtlüsü T-K-S (9-8-5) şeklindedir."
                    )
                )
            )
        )

        // Lessons 3..8: The 6 canonical makams from JSON
        theory.makamlar.forEachIndexed { idx, m ->
            val scaleNotesText = m.scaleCommas.joinToString(" – ") { theory.findPerde(it).nameTr }
            val wrongMakamNames = theory.makamlar.filter { it.id != m.id }.map { it.nameTr }
            list.add(
                TurkishLesson(
                    id = "t_makam_${m.id}",
                    unitOrder = 3 + idx,
                    unitTitleTr = "${m.nameTr} Makamı",
                    titleTr = "${m.nameTr} · ${m.seyirTypeTr} Seyir ve Kuruluş",
                    durationLabelTr = "6 dk",
                    summaryParagraphs = listOf(
                        "${m.nameTr} makamı ${m.structureLabelTr} birleşiminden doğar (${m.formulaLabelTr}).",
                        "Durak (karar) perdesi ${m.durak}, güçlü (yarım karar) perdesi ${m.guclu}, yeden perdesi ${m.yeden}'dir. Hissiyatı: ${m.moodTr}"
                    ),
                    keyPointsTr = listOf(
                        "Durak (Karar): ${m.durak}",
                        "Güçlü (Yarım Karar): ${m.guclu}",
                        "Yeden: ${m.yeden}",
                        "Seyir: ${m.seyirTypeTr}",
                        "Donanım: ${m.donanimTr}",
                        "Dizi: $scaleNotesText"
                    ),
                    makamId = m.id,
                    seyirSteps = m.seyirSteps,
                    practice = TurkishPracticeTask(
                        promptTr = "${m.nameTr} makamının üç direğini çalın: Durak (${m.durak}), Güçlü (${m.guclu}) ve Yeden (${m.yeden}).",
                        targetCommas = setOf(m.durakComma, m.gucluComma, m.yedenComma),
                        hintTr = "Yeden: K${m.yedenComma} (${m.yeden}), Durak: K${m.durakComma} (${m.durak}), Güçlü: K${m.gucluComma} (${m.guclu})."
                    ),
                    quiz = listOf(
                        TurkishQuizQuestion(
                            id = "tq_${m.id}_1",
                            questionTr = "${m.nameTr} makamının güçlü (yarım karar) perdesi hangisidir?",
                            options = buildOptions(m.guclu, listOf("Nevâ", "Hüseynî", "Çargâh", "Segâh")),
                            correctIndex = buildOptions(m.guclu, listOf("Nevâ", "Hüseynî", "Çargâh", "Segâh")).indexOf(m.guclu),
                            explanationTr = "${m.nameTr} makamında yarım karar ${m.guclu} perdesinde yapılır."
                        ),
                        TurkishQuizQuestion(
                            id = "tq_${m.id}_2",
                            questionTr = "${m.nameTr} makamının seyir yönü hangisidir?",
                            options = listOf("Çıkıcı", "İnici-Çıkıcı", "Yalnızca inici", "Sabit (dron)"),
                            correctIndex = if (m.seyirTypeTr == "Çıkıcı") 0 else 1,
                            explanationTr = "${m.nameTr} kanonik olarak ${m.seyirTypeTr.lowercase()} bir makamdır.",
                            audioCommas = m.scaleCommas
                        ),
                        TurkishQuizQuestion(
                            id = "tq_${m.id}_3",
                            questionTr = "${m.structureLabelTr} formülü hangi makama aittir?",
                            options = buildOptions(m.nameTr, wrongMakamNames.take(3)),
                            correctIndex = buildOptions(m.nameTr, wrongMakamNames.take(3)).indexOf(m.nameTr),
                            explanationTr = "${m.nameTr} makamı ${m.formulaLabelTr} şeklinde 53 komaya tamamlanır."
                        )
                    )
                )
            )
        }

        return list
    }

    private fun buildOptions(correct: String, candidates: List<String>): List<String> {
        val pool = (listOf(correct) + candidates.filter { it != correct }).distinct().take(4)
        // Deterministic rotation so options don't jump on recomposition
        val shift = (correct.hashCode() and 0x7FFFFFFF) % pool.size
        return pool.indices.map { i -> pool[(i + shift) % pool.size] }
    }
}

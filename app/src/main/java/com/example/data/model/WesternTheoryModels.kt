package com.example.data.model

data class WesternAudioExample(
    val id: String,
    val titleTr: String,
    val subtitleTr: String,
    /** Each inner list is played simultaneously as a chord; outer list plays sequentially. */
    val stepsMidi: List<List<Int>>,
    val stepDelayMs: Long = 520L
)

data class WesternPracticeTask(
    val promptTr: String,
    val targetMidis: Set<Int>,
    val hintTr: String,
    val requireSimultaneous: Boolean = false
)

data class WesternQuizQuestion(
    val id: String,
    val questionTr: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationTr: String,
    val audioStepsMidi: List<List<Int>>? = null
)

data class WesternLesson(
    val id: String,
    val unitOrder: Int,
    val unitTitleTr: String,
    val titleTr: String,
    val durationLabelTr: String,
    val summaryParagraphs: List<String>,
    val keyPointsTr: List<String>,
    val examples: List<WesternAudioExample>,
    val practice: WesternPracticeTask,
    val quiz: List<WesternQuizQuestion>,
    val xpReward: Int = 25
)

object WesternCurriculum {

    val lessons: List<WesternLesson> = listOf(
        WesternLesson(
            id = "w_intervals",
            unitOrder = 1,
            unitTitleTr = "Aralıklar",
            titleTr = "Temel Aralıklar ve Duygusu",
            durationLabelTr = "5 dk",
            summaryParagraphs = listOf(
                "Aralık, iki nota arasındaki perde uzaklığıdır. Batı müziğinde uzaklık yarım ses (semitone) sayısıyla ölçülür.",
                "Tam aralıklar (Tam 4'lü, Tam 5'li, Oktav) güçlü ve kararlı tınlar. Büyük/Küçük 3'lü ve 6'lılar ise akorun majör (parlak) ya da minör (hüzünlü) karakterini belirler."
            ),
            keyPointsTr = listOf(
                "Küçük 3'lü = 3 yarım ses (Do → Mi♭) · Minör karakter",
                "Büyük 3'lü = 4 yarım ses (Do → Mi) · Majör karakter",
                "Tam 4'lü = 5 yarım ses (Do → Fa)",
                "Tam 5'li = 7 yarım ses (Do → Sol) · En güçlü uyumlu aralık",
                "Triton (Artık 4'lü / Eksik 5'li) = 6 yarım ses · Gerilimli"
            ),
            examples = listOf(
                WesternAudioExample(
                    id = "iv_m3",
                    titleTr = "Küçük 3'lü (Do – Re♯/Mi♭)",
                    subtitleTr = "3 yarım ses · Hüzünlü, içe dönük",
                    stepsMidi = listOf(listOf(60), listOf(63), listOf(60, 63)),
                    stepDelayMs = 460L
                ),
                WesternAudioExample(
                    id = "iv_M3",
                    titleTr = "Büyük 3'lü (Do – Mi)",
                    subtitleTr = "4 yarım ses · Parlak, majör",
                    stepsMidi = listOf(listOf(60), listOf(64), listOf(60, 64)),
                    stepDelayMs = 460L
                ),
                WesternAudioExample(
                    id = "iv_p4",
                    titleTr = "Tam 4'lü (Do – Fa)",
                    subtitleTr = "5 yarım ses · Açık, marş duygusu",
                    stepsMidi = listOf(listOf(60), listOf(65), listOf(60, 65)),
                    stepDelayMs = 460L
                ),
                WesternAudioExample(
                    id = "iv_tritone",
                    titleTr = "Triton / Artık 4'lü (Do – Fa♯)",
                    subtitleTr = "6 yarım ses · Çözülme isteyen gerilim",
                    stepsMidi = listOf(listOf(60), listOf(66), listOf(60, 66)),
                    stepDelayMs = 460L
                ),
                WesternAudioExample(
                    id = "iv_p5",
                    titleTr = "Tam 5'li (Do – Sol)",
                    subtitleTr = "7 yarım ses · Güçlü ve kararlı",
                    stepsMidi = listOf(listOf(60), listOf(67), listOf(60, 67)),
                    stepDelayMs = 460L
                ),
                WesternAudioExample(
                    id = "iv_p8",
                    titleTr = "Oktav (Do4 – Do5)",
                    subtitleTr = "12 yarım ses · Frekans iki katına çıkar",
                    stepsMidi = listOf(listOf(60), listOf(72), listOf(60, 72)),
                    stepDelayMs = 460L
                )
            ),
            practice = WesternPracticeTask(
                promptTr = "Do4 (C4) ile Sol4 (G4) notalarını bularak bir Tam 5'li aralığı çalın.",
                targetMidis = setOf(60, 67),
                hintTr = "C4 (Do) tuşundan sağa 7 yarım ses saydığınızda G4 (Sol) gelir."
            ),
            quiz = listOf(
                WesternQuizQuestion(
                    id = "q_iv_1",
                    questionTr = "Tam 5'li aralığı kaç yarım sesten oluşur?",
                    options = listOf("5 yarım ses", "6 yarım ses", "7 yarım ses", "8 yarım ses"),
                    correctIndex = 2,
                    explanationTr = "Tam 5'li (ör. Do–Sol) 7 yarım ses uzaklığındadır.",
                    audioStepsMidi = listOf(listOf(60), listOf(67), listOf(60, 67))
                ),
                WesternQuizQuestion(
                    id = "q_iv_2",
                    questionTr = "Bir akorun majör mü minör mü duyulduğunu belirleyen temel aralık hangisidir?",
                    options = listOf("Oktav", "Üçlü (Büyük/Küçük 3'lü)", "Tam 4'lü", "Tam 5'li"),
                    correctIndex = 1,
                    explanationTr = "Büyük 3'lü (4 yarım ses) majör, küçük 3'lü (3 yarım ses) minör renk verir."
                ),
                WesternQuizQuestion(
                    id = "q_iv_3",
                    questionTr = "6 yarım seslik gerilimli aralığın adı nedir?",
                    options = listOf("Tam 4'lü", "Küçük 6'lı", "Triton (Artık 4'lü)", "Büyük 3'lü"),
                    correctIndex = 2,
                    explanationTr = "Triton tam olarak oktavı iki eşit parçaya (6 + 6 yarım ses) böler.",
                    audioStepsMidi = listOf(listOf(60), listOf(66))
                )
            )
        ),
        WesternLesson(
            id = "w_major_minors",
            unitOrder = 2,
            unitTitleTr = "Majör ve Üç Minör",
            titleTr = "Majör, Doğal, Armonik ve Melodik Minör",
            durationLabelTr = "6 dk",
            summaryParagraphs = listOf(
                "Majör dizi T-T-Y-T-T-T-Y (Tam-Tam-Yarım-Tam-Tam-Tam-Yarım) yapısıyla parlak ve dengeli bir tını sunar.",
                "Minörün üç temel hali vardır: Doğal minör ilgili majörle aynı sesleri paylaşır; Armonik minörde 7. derece yarım ses tizleşerek güçlü bir yeden oluşturur; Melodik minör ise çıkıcıda 6. ve 7. dereceyi tizleştirerek artık ikili sıçramasını yumuşatır."
            ),
            keyPointsTr = listOf(
                "Do Majör: C – D – E – F – G – A – B – C",
                "La Doğal Minör: A – B – C – D – E – F – G – A",
                "La Armonik Minör: A – B – C – D – E – F – G♯ – A",
                "La Melodik Minör (çıkıcı): A – B – C – D – E – F♯ – G♯ – A"
            ),
            examples = listOf(
                WesternAudioExample(
                    id = "sc_major",
                    titleTr = "Do Majör Dizi",
                    subtitleTr = "2-2-1-2-2-2-1 yarım ses",
                    stepsMidi = listOf(60, 62, 64, 65, 67, 69, 71, 72).map { listOf(it) },
                    stepDelayMs = 300L
                ),
                WesternAudioExample(
                    id = "sc_nat_min",
                    titleTr = "La Doğal Minör",
                    subtitleTr = "2-1-2-2-1-2-2 · Yeden tam ses",
                    stepsMidi = listOf(57, 59, 60, 62, 64, 65, 67, 69).map { listOf(it) },
                    stepDelayMs = 300L
                ),
                WesternAudioExample(
                    id = "sc_harm_min",
                    titleTr = "La Armonik Minör",
                    subtitleTr = "G♯ yedeni · Fa–Sol♯ arası 3 yarım ses",
                    stepsMidi = listOf(57, 59, 60, 62, 64, 65, 68, 69).map { listOf(it) },
                    stepDelayMs = 320L
                ),
                WesternAudioExample(
                    id = "sc_mel_min",
                    titleTr = "La Melodik Minör (Çıkıcı → İnici)",
                    subtitleTr = "Çıkarken F♯–G♯, inerken doğal F–G",
                    stepsMidi = listOf(57, 59, 60, 62, 64, 66, 68, 69, 67, 65, 64, 62, 60, 59, 57).map { listOf(it) },
                    stepDelayMs = 260L
                )
            ),
            practice = WesternPracticeTask(
                promptTr = "La Armonik Minörün karakteristik son üçlüsünü çalın: Fa4 (F4), Sol♯4 (G♯4), La4 (A4).",
                targetMidis = setOf(65, 68, 69),
                hintTr = "F4 beyaz tuş, G♯4 siyah tuş (Sol ile La arası), A4 beyaz tuş."
            ),
            quiz = listOf(
                WesternQuizQuestion(
                    id = "q_sc_1",
                    questionTr = "La Doğal Minörü La Armonik Minör yapmak için hangi nota yarım ses tizleştirilir?",
                    options = listOf("6. derece (Fa)", "7. derece (Sol → Sol♯)", "3. derece (Do)", "2. derece (Si)"),
                    correctIndex = 1,
                    explanationTr = "Armonik minörde 7. derece yarım ses tizleşir ve toniğe güçlü yeden çözülümü sağlar.",
                    audioStepsMidi = listOf(64, 65, 68, 69).map { listOf(it) }
                ),
                WesternQuizQuestion(
                    id = "q_sc_2",
                    questionTr = "Melodik minörde çıkıcı olarak hangi dereceler tizleştirilir?",
                    options = listOf("Sadece 3.", "4. ve 5.", "6. ve 7.", "Sadece 7."),
                    correctIndex = 2,
                    explanationTr = "6. ve 7. derecelerin tizleşmesi armonik minördeki 3 yarım seslik sıçramayı pürüzsüzleştirir."
                ),
                WesternQuizQuestion(
                    id = "q_sc_3",
                    questionTr = "Majör dizinin aralık kalıbı hangisidir?",
                    options = listOf("T-T-Y-T-T-T-Y", "T-Y-T-T-Y-T-T", "Y-T-T-T-Y-T-T", "T-T-T-Y-T-T-Y"),
                    correctIndex = 0,
                    explanationTr = "Do Majörde yarım sesler yalnızca Mi–Fa (3–4) ve Si–Do (7–8) arasındadır."
                )
            )
        ),
        WesternLesson(
            id = "w_modes",
            unitOrder = 3,
            unitTitleTr = "Kilise Modları",
            titleTr = "7 Diyatonik Mod ve Karakter Notası",
            durationLabelTr = "7 dk",
            summaryParagraphs = listOf(
                "Aynı beyaz tuş dizisini farklı bir dereceden başlattığınızda bambaşka renkte 7 mod elde edilir.",
                "Her modun onu klasik majör veya minörden ayıran bir 'karakter notası' vardır: örneğin Doryen'in büyük 6'lısı, Lidyen'in artık 4'lüsü ve Miksolidyen'in küçük 7'lisi."
            ),
            keyPointsTr = listOf(
                "İyon (C–C): Klasik majör",
                "Doryen (D–D): Minör ama parlak 6. derece",
                "Frijyen (E–E): Karanlık, İspanyol rengi (♭2)",
                "Lidyen (F–F): Rüya gibi, yükseltilmiş 4. derece (♯4)",
                "Miksolidyen (G–G): Majör ama yumuşak 7. derece (♭7)",
                "Eolyen (A–A): Doğal minör",
                "Lokriyen (B–B): Kararsız, ♭2 ve ♭5"
            ),
            examples = listOf(
                WesternAudioExample(
                    id = "md_dorian",
                    titleTr = "Re Doryen (D–D)",
                    subtitleTr = "Karakter: Büyük 6'lı (Si natural)",
                    stepsMidi = listOf(62, 64, 65, 67, 69, 71, 72, 74).map { listOf(it) },
                    stepDelayMs = 280L
                ),
                WesternAudioExample(
                    id = "md_phrygian",
                    titleTr = "Mi Frijyen (E–E)",
                    subtitleTr = "Karakter: Küçük 2'li (Fa natural)",
                    stepsMidi = listOf(64, 65, 67, 69, 71, 72, 74, 76).map { listOf(it) },
                    stepDelayMs = 280L
                ),
                WesternAudioExample(
                    id = "md_lydian",
                    titleTr = "Fa Lidyen (F–F)",
                    subtitleTr = "Karakter: Artık 4'lü (Si natural)",
                    stepsMidi = listOf(65, 67, 69, 71, 72, 74, 76, 77).map { listOf(it) },
                    stepDelayMs = 280L
                ),
                WesternAudioExample(
                    id = "md_mixolydian",
                    titleTr = "Sol Miksolidyen (G–G)",
                    subtitleTr = "Karakter: Küçük 7'li (Fa natural)",
                    stepsMidi = listOf(67, 69, 71, 72, 74, 76, 77, 79).map { listOf(it) },
                    stepDelayMs = 280L
                )
            ),
            practice = WesternPracticeTask(
                promptTr = "Fa Lidyen'in ayırt edici triton çerçevesini çalın: Fa4 (F4) ve Si4 (B4).",
                targetMidis = setOf(65, 71),
                hintTr = "F4 beyaz tuş ve B4 (Si4) beyaz tuş birlikte ♯4 rengini verir."
            ),
            quiz = listOf(
                WesternQuizQuestion(
                    id = "q_md_1",
                    questionTr = "Do Majör'ün 2. derecesinden (Re) başlayıp beyaz tuşlarla çalınan mod hangisidir?",
                    options = listOf("Frijyen", "Doryen", "Lidyen", "Miksolidyen"),
                    correctIndex = 1,
                    explanationTr = "Re–Re beyaz tuş dizisi Doryen modudur.",
                    audioStepsMidi = listOf(62, 64, 65, 67, 69, 71, 72, 74).map { listOf(it) }
                ),
                WesternQuizQuestion(
                    id = "q_md_2",
                    questionTr = "Rüya gibi tınlayan ♯4 karakter notasına sahip mod hangisidir?",
                    options = listOf("Lidyen", "Eolyen", "Frijyen", "Lokriyen"),
                    correctIndex = 0,
                    explanationTr = "Lidyen majör dizinin 4. derecesinin yarım ses yükseltilmiş halidir."
                ),
                WesternQuizQuestion(
                    id = "q_md_3",
                    questionTr = "Miksolidyen modu majör diziden hangi farkla ayrılır?",
                    options = listOf("♭2", "♭3", "♯4", "♭7"),
                    correctIndex = 3,
                    explanationTr = "Miksolidyen'de 7. derece yarım ses pesttir (ör. G–G dizisinde F natural)."
                )
            )
        ),
        WesternLesson(
            id = "w_chords",
            unitOrder = 4,
            unitTitleTr = "Akorlar ve Çevrimler",
            titleTr = "Üçlü/Yedili Akorlar ve Çevrim Mantığı",
            durationLabelTr = "7 dk",
            summaryParagraphs = listOf(
                "Akorlar genellikle 3'lü aralıkların üst üste dizilmesiyle kurulur. 3 notalı üçlü akor (triad) kök, üçlü ve beşliden oluşur; 7'li akor bir üçlü daha ekler.",
                "Aynı notaların en pest sesini (bas) değiştirerek çevrim elde ederiz: Kök konum (bas=1.), 1. çevrim (bas=3.), 2. çevrim (bas=5.), yedili akorlarda 3. çevrim (bas=7.)."
            ),
            keyPointsTr = listOf(
                "Majör Üçlü (C): C – E – G (4 + 3 yarım ses)",
                "Minör Üçlü (Cm): C – E♭ – G (3 + 4 yarım ses)",
                "Eksik Üçlü (Cdim): C – E♭ – G♭ (3 + 3 yarım ses)",
                "Dominant 7'li (G7): G – B – D – F",
                "1. Çevrim C/E: E – G – C · 2. Çevrim C/G: G – C – E"
            ),
            examples = listOf(
                WesternAudioExample(
                    id = "ch_maj",
                    titleTr = "Do Majör (Kök) · C",
                    subtitleTr = "C – E – G",
                    stepsMidi = listOf(listOf(60), listOf(64), listOf(67), listOf(60, 64, 67)),
                    stepDelayMs = 360L
                ),
                WesternAudioExample(
                    id = "ch_inv1",
                    titleTr = "Do Majör 1. Çevrim · C/E",
                    subtitleTr = "Bas seste 3'lü: E – G – C",
                    stepsMidi = listOf(listOf(64, 67, 72)),
                    stepDelayMs = 600L
                ),
                WesternAudioExample(
                    id = "ch_inv2",
                    titleTr = "Do Majör 2. Çevrim · C/G",
                    subtitleTr = "Bas seste 5'li: G – C – E",
                    stepsMidi = listOf(listOf(55, 60, 64)),
                    stepDelayMs = 600L
                ),
                WesternAudioExample(
                    id = "ch_min",
                    titleTr = "Do Minör · Cm",
                    subtitleTr = "C – E♭ – G",
                    stepsMidi = listOf(listOf(60, 63, 67)),
                    stepDelayMs = 600L
                ),
                WesternAudioExample(
                    id = "ch_g7",
                    titleTr = "Sol Dominant 7 · G7 → C",
                    subtitleTr = "Gerilim (B–F tritonu) → Do Majör çözülümü",
                    stepsMidi = listOf(listOf(55, 59, 62, 65), listOf(60, 64, 67)),
                    stepDelayMs = 780L
                )
            ),
            practice = WesternPracticeTask(
                promptTr = "Do Majör üçlü akorunu oluşturan sesleri çalın: Do4 (C4), Mi4 (E4), Sol4 (G4).",
                targetMidis = setOf(60, 64, 67),
                hintTr = "C4, E4 ve G4 beyaz tuşlarını sırayla veya aynı anda basabilirsiniz."
            ),
            quiz = listOf(
                WesternQuizQuestion(
                    id = "q_ch_1",
                    questionTr = "C/E (1. çevrim Do Majör) akorunda en pest (bas) nota hangisidir?",
                    options = listOf("Do (C)", "Mi (E)", "Sol (G)", "Si (B)"),
                    correctIndex = 1,
                    explanationTr = "1. çevrimde akorun 3'lüsü (Mi) bas sesindedir."
                ),
                WesternQuizQuestion(
                    id = "q_ch_2",
                    questionTr = "Dominant 7'li (G7) akoruna güçlü çözülme eğilimi veren iç aralık hangisidir?",
                    options = listOf("Oktav", "Tam 5'li", "Triton (Si – Fa)", "Büyük 2'li"),
                    correctIndex = 2,
                    explanationTr = "B (yeden) → C ve F → E yarım seslik zıt hareketle çözülür.",
                    audioStepsMidi = listOf(listOf(59, 65), listOf(60, 64))
                ),
                WesternQuizQuestion(
                    id = "q_ch_3",
                    questionTr = "Minör üçlü akorun yarım ses aralık dizilimi nasıldır?",
                    options = listOf("4 + 3", "3 + 4", "3 + 3", "4 + 4"),
                    correctIndex = 1,
                    explanationTr = "Küçük 3'lü (3) üzerine Büyük 3'lü (4) eklenir."
                )
            )
        ),
        WesternLesson(
            id = "w_harmony_progressions",
            unitOrder = 5,
            unitTitleTr = "Diyatonik Armoni",
            titleTr = "Akor Yürüyüşleri ve Roma Rakamları",
            durationLabelTr = "6 dk",
            summaryParagraphs = listOf(
                "Bir majör tonda yalnızca o dizinin sesleriyle kurulan akorlar sabit bir kalıp oluşturur: I (Maj), ii (min), iii (min), IV (Maj), V (Maj), vi (min), vii° (eksik).",
                "Büyük harfler majörü, küçük harfler minörü gösterir. Bu evrensel dil sayesinde bir şarkı yürüyüşünü (ör. ii–V–I) saniyeler içinde istediğiniz tona aktarabilirsiniz."
            ),
            keyPointsTr = listOf(
                "Tonik (Karar): I, vi, iii",
                "Alt-Baskın (Uzaklaşma): IV, ii",
                "Baskın (Gerilim): V, vii°",
                "Klasik pop yürüyüşü: I – V – vi – IV",
                "Caz temeli: ii – V – I"
            ),
            examples = listOf(
                WesternAudioExample(
                    id = "pr_1451",
                    titleTr = "I – IV – V – I (Do Majör)",
                    subtitleTr = "C – F – G – C",
                    stepsMidi = listOf(
                        listOf(60, 64, 67),
                        listOf(53, 57, 60),
                        listOf(55, 59, 62),
                        listOf(60, 64, 67)
                    ),
                    stepDelayMs = 680L
                ),
                WesternAudioExample(
                    id = "pr_1564",
                    titleTr = "I – V – vi – IV (Modern Klasik)",
                    subtitleTr = "C – G – Am – F",
                    stepsMidi = listOf(
                        listOf(60, 64, 67),
                        listOf(55, 59, 62),
                        listOf(57, 60, 64),
                        listOf(53, 57, 60)
                    ),
                    stepDelayMs = 680L
                ),
                WesternAudioExample(
                    id = "pr_251",
                    titleTr = "ii7 – V7 – Imaj7 (Caz Yürüyüşü)",
                    subtitleTr = "Dm7 – G7 – Cmaj7",
                    stepsMidi = listOf(
                        listOf(50, 53, 57, 60),
                        listOf(55, 59, 62, 65),
                        listOf(60, 64, 67, 71)
                    ),
                    stepDelayMs = 780L
                )
            ),
            practice = WesternPracticeTask(
                promptTr = "Do Majör'de vi (ilgili minör · La minör) akorunu çalın: A3 (veya A4), C4, E4.",
                targetMidis = setOf(57, 60, 64),
                hintTr = "La (A3), Do (C4) ve Mi (E4) tuşlarını çalın."
            ),
            quiz = listOf(
                WesternQuizQuestion(
                    id = "q_pr_1",
                    questionTr = "Majör tonda 2. derece (ii) diyatonik akoru hangi niteliktedir?",
                    options = listOf("Majör", "Minör", "Eksik", "Artık"),
                    correctIndex = 1,
                    explanationTr = "Majör dizide ii, iii ve vi dereceleri minör üçlü akordur."
                ),
                WesternQuizQuestion(
                    id = "q_pr_2",
                    questionTr = "Do Majör'de 'ii – V – I' yürüyüşü hangi akorlardan oluşur?",
                    options = listOf("C – F – G", "Em – Am – C", "Dm – G – C", "Am – F – C"),
                    correctIndex = 2,
                    explanationTr = "Do Majör'de 2. derece Dm, 5. derece G ve 1. derece C'dir.",
                    audioStepsMidi = listOf(listOf(50, 53, 57), listOf(55, 59, 62), listOf(60, 64, 67))
                ),
                WesternQuizQuestion(
                    id = "q_pr_3",
                    questionTr = "Hangi akor grubu 'Baskın (Dominant / Gerilim)' işlevi görür?",
                    options = listOf("I ve vi", "IV ve ii", "V ve vii°", "I ve IV"),
                    correctIndex = 2,
                    explanationTr = "V ve vii° yeden sesi içerdiği için güçlü çözülme gerilimi yaratır."
                )
            )
        ),
        WesternLesson(
            id = "w_cadences",
            unitOrder = 6,
            unitTitleTr = "Kadanslar",
            titleTr = "Müzikal Noktalama: Dört Temel Kadans",
            durationLabelTr = "5 dk",
            summaryParagraphs = listOf(
                "Kadans, bir müzik cümlesinin sonundaki armonik noktalamadır. Kulağımıza cümlenin bittiğini, askıda kaldığını veya sürpriz yaptığını söyler.",
                "Dört temel kadans: Tam Kadans (nokta), Plagal Kadans (yumuşak 'Amin' kapanışı), Yarım Kadans (virgül/soru işareti) ve Aldatıcı Kadans (ünlem/sürpriz)."
            ),
            keyPointsTr = listOf(
                "Tam Kadans: V → I (kesin kapanış)",
                "Plagal Kadans: IV → I (yumuşak, ilahi kapanış)",
                "Yarım Kadans: herhangi bir akor → V (askıda kalma)",
                "Aldatıcı Kadans: V → vi (beklenmedik minör sürpriz)"
            ),
            examples = listOf(
                WesternAudioExample(
                    id = "cad_auth",
                    titleTr = "Tam Kadans (V → I)",
                    subtitleTr = "G → C · Kesin bitiş hissi",
                    stepsMidi = listOf(listOf(55, 59, 62, 65), listOf(60, 64, 67)),
                    stepDelayMs = 760L
                ),
                WesternAudioExample(
                    id = "cad_plagal",
                    titleTr = "Plagal Kadans (IV → I)",
                    subtitleTr = "F → C · Yumuşak 'Amin' kapanışı",
                    stepsMidi = listOf(listOf(53, 57, 60), listOf(60, 64, 67)),
                    stepDelayMs = 760L
                ),
                WesternAudioExample(
                    id = "cad_half",
                    titleTr = "Yarım Kadans (IV → V)",
                    subtitleTr = "F → G · Cümle havada kalır",
                    stepsMidi = listOf(listOf(53, 57, 60), listOf(55, 59, 62)),
                    stepDelayMs = 760L
                ),
                WesternAudioExample(
                    id = "cad_deceptive",
                    titleTr = "Aldatıcı Kadans (V → vi)",
                    subtitleTr = "G → Am · Beklenmedik sürpriz",
                    stepsMidi = listOf(listOf(55, 59, 62, 65), listOf(57, 60, 64)),
                    stepDelayMs = 760L
                )
            ),
            practice = WesternPracticeTask(
                promptTr = "Tam Kadansın baskın akorunu (Sol Majör · V) çalın: G3, B3, D4.",
                targetMidis = setOf(55, 59, 62),
                hintTr = "Sol3 (G3), Si3 (B3) ve Re4 (D4) tuşlarını çalın."
            ),
            quiz = listOf(
                WesternQuizQuestion(
                    id = "q_cad_1",
                    questionTr = "'V → vi' ilerleyişi hangi kadans türüdür?",
                    options = listOf("Tam Kadans", "Plagal Kadans", "Yarım Kadans", "Aldatıcı Kadans"),
                    correctIndex = 3,
                    explanationTr = "Kulağımız I beklerken vi (ilgili minör) gelir; buna aldatıcı kadans denir.",
                    audioStepsMidi = listOf(listOf(55, 59, 62), listOf(57, 60, 64))
                ),
                WesternQuizQuestion(
                    id = "q_cad_2",
                    questionTr = "'Amin' kadansı olarak da bilinen yumuşak kapanış hangisidir?",
                    options = listOf("IV → I (Plagal)", "V → I (Tam)", "ii → V (Yarım)", "V → vi (Aldatıcı)"),
                    correctIndex = 0,
                    explanationTr = "IV → I (ör. F → C) kilise müziğinden gelen yumuşak Plagal kadanstır."
                ),
                WesternQuizQuestion(
                    id = "q_cad_3",
                    questionTr = "Müzik cümlesini soru işareti gibi askıda bırakan kadans hangisidir?",
                    options = listOf("Tam Kadans", "Yarım Kadans (… → V)", "Plagal Kadans", "Aldatıcı Kadans"),
                    correctIndex = 1,
                    explanationTr = "Baskın (V) akorda durmak çözülme beklentisi yaratır."
                )
            )
        )
    )
}

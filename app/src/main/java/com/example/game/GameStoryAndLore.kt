package com.example.game

import androidx.compose.ui.graphics.Color

enum class BiomeCityStyle {
    MEROE_DESERT_CITY,
    NILE_PALACE_PORT,
    MARRA_VOLCANO_GAS,
    SUAKIN_CORAL_CITY,
    KASSALA_CANYON_STORM,
    SHADOW_CITADEL_KEEP
}

enum class BiomeId(
    val chapterNum: Int,
    val titleAr: String,
    val subtitleAr: String,
    val skyTop: Color,
    val skyBottom: Color,
    val farLayerColor: Color,
    val midCityColor: Color,
    val groundPrimary: Color,
    val groundHighlight: Color,
    val accentColor: Color,
    val gasColor: Color,
    val cityStyle: BiomeCityStyle,
    val hasWind: Boolean = false,
    val isSlippery: Boolean = false,
    val hasEmbers: Boolean = false,
    val hasToxicGas: Boolean = false
) {
    MEROE_PYRAMIDS(
        chapterNum = 1,
        titleAr = "أهرامات مروي ومدينة البجراوية",
        subtitleAr = "المراحل 1 - 20 • رمال البجراوية الذهبية وأسوار المعبد",
        skyTop = Color(0xFF281029),
        skyBottom = Color(0xFFD1603D),
        farLayerColor = Color(0xFF6B2D3E),
        midCityColor = Color(0xFF431C2D),
        groundPrimary = Color(0xFFB57630),
        groundHighlight = Color(0xFFF3C669),
        accentColor = Color(0xFFFFD166),
        gasColor = Color(0xFF7BE85A),
        cityStyle = BiomeCityStyle.MEROE_DESERT_CITY
    ),
    NILE_CATARACTS(
        chapterNum = 2,
        titleAr = "مدن النيل وشلالات الجندل",
        subtitleAr = "المراحل 21 - 40 • قصور النوبة وأبخرة المستنقعات",
        skyTop = Color(0xFF0A2033),
        skyBottom = Color(0xFF166D7A),
        farLayerColor = Color(0xFF0E3C4C),
        midCityColor = Color(0xFF092A38),
        groundPrimary = Color(0xFF28595E),
        groundHighlight = Color(0xFF56E3D7),
        accentColor = Color(0xFF00E5FF),
        gasColor = Color(0xFF42F59B),
        cityStyle = BiomeCityStyle.NILE_PALACE_PORT,
        isSlippery = true,
        hasToxicGas = true
    ),
    JEBEL_MARRA(
        chapterNum = 3,
        titleAr = "فوهات جبل مرة والغازات السامة",
        subtitleAr = "المراحل 41 - 60 • حمم دارفور وسحب الكبريت الخانقة",
        skyTop = Color(0xFF19070B),
        skyBottom = Color(0xFF8C1E1E),
        farLayerColor = Color(0xFF471015),
        midCityColor = Color(0xFF2B0B10),
        groundPrimary = Color(0xFF3E2228),
        groundHighlight = Color(0xFFFF6B35),
        accentColor = Color(0xFFFF9F1C),
        gasColor = Color(0xFF9EF01A),
        cityStyle = BiomeCityStyle.MARRA_VOLCANO_GAS,
        hasEmbers = true,
        hasToxicGas = true
    ),
    SUAKIN_ABYSS(
        chapterNum = 4,
        titleAr = "مدينة سواكن المرجانية العائمة",
        subtitleAr = "المراحل 61 - 80 • بوابات البحر الأحمر ورياح الهبوب",
        skyTop = Color(0xFF071724),
        skyBottom = Color(0xFF1B4F6B),
        farLayerColor = Color(0xFF103147),
        midCityColor = Color(0xFF0B2233),
        groundPrimary = Color(0xFF3B4F5E),
        groundHighlight = Color(0xFF83C5BE),
        accentColor = Color(0xFF72EFDD),
        gasColor = Color(0xFF64DFDF),
        cityStyle = BiomeCityStyle.SUAKIN_CORAL_CITY,
        hasWind = true,
        hasToxicGas = true
    ),
    TAKA_KASSALA(
        chapterNum = 5,
        titleAr = "جبال التاكا وأبراج كسلا",
        subtitleAr = "المراحل 81 - 100 • أسوار القاش وعواصف الصواعق",
        skyTop = Color(0xFF160F29),
        skyBottom = Color(0xFF4B2E78),
        farLayerColor = Color(0xFF2D1C4D),
        midCityColor = Color(0xFF1D1136),
        groundPrimary = Color(0xFF4A3B5C),
        groundHighlight = Color(0xFFC77DFF),
        accentColor = Color(0xFFE0AAFF),
        gasColor = Color(0xFFC77DFF),
        cityStyle = BiomeCityStyle.KASSALA_CANYON_STORM,
        hasWind = true,
        hasToxicGas = true
    ),
    ETERNAL_CITADEL(
        chapterNum = 6,
        titleAr = "القلعة الكوشية المحرّمة",
        subtitleAr = "المراحل 101 - 120 • عرش سلطان الظلال والسموم الملكية",
        skyTop = Color(0xFF08040E),
        skyBottom = Color(0xFF420C2F),
        farLayerColor = Color(0xFF24071E),
        midCityColor = Color(0xFF160414),
        groundPrimary = Color(0xFF261730),
        groundHighlight = Color(0xFFE63946),
        accentColor = Color(0xFFFFC83D),
        gasColor = Color(0xFFB5179E),
        cityStyle = BiomeCityStyle.SHADOW_CITADEL_KEEP,
        hasWind = true,
        hasEmbers = true,
        hasToxicGas = true
    );

    companion object {
        fun forStage(stage: Int): BiomeId = when {
            stage <= 20 -> MEROE_PYRAMIDS
            stage <= 40 -> NILE_CATARACTS
            stage <= 60 -> JEBEL_MARRA
            stage <= 80 -> SUAKIN_ABYSS
            stage <= 100 -> TAKA_KASSALA
            else -> ETERNAL_CITADEL
        }
    }
}

enum class SpeakerPortraitId {
    HERO_TAHARQA,
    COMMANDER_PIYE,
    QUEEN_AMANIRENAS,
    SCOUT_OSMAN,
    BOSS_SPHINX,
    BOSS_SOBEK,
    BOSS_EFREET,
    BOSS_SHARK,
    BOSS_SORCERER,
    BOSS_SULTAN
}

data class DialogueLine(
    val speaker: SpeakerPortraitId,
    val speakerNameAr: String,
    val speakerTitleAr: String,
    val textAr: String
)

enum class BossType(
    val stageNumber: Int,
    val nameAr: String,
    val titleAr: String,
    val introQuoteAr: String,
    val defeatQuoteAr: String,
    val maxHp: Int,
    val primaryColor: Color,
    val glowColor: Color,
    val portraitId: SpeakerPortraitId
) {
    IRON_SPHINX(
        stageNumber = 20,
        nameAr = "حارس البجراوية",
        titleAr = "قائد أسود مروي الحديدي",
        introQuoteAr = "قف مكانك يا تهارقا! أنا حارس البجراوية، ولن تتجاوز بوابة الأهرامات إلا على جثتي!",
        defeatQuoteAr = "رمحك اخترق درعي الحديدي... امضِ نحو مدن النيل يا حامي كوش!",
        maxHp = 26,
        primaryColor = Color(0xFFD4A373),
        glowColor = Color(0xFFFFC83D),
        portraitId = SpeakerPortraitId.BOSS_SPHINX
    ),
    BLUE_NILE_SOBEK(
        stageNumber = 40,
        nameAr = "سوبك النيل الأزرق",
        titleAr = "أمير التماسيح المصفّح",
        introQuoteAr = "النيل الأزرق تحت إمرتي! سحبت القوارب وسمّمت الجسور... ماذا سيفعل رمح واحد أمامي؟",
        defeatQuoteAr = "انحسر المد المظلم عن الجندل... استعد لهبوب الغازات في جبل مرة!",
        maxHp = 38,
        primaryColor = Color(0xFF2EC4B6),
        glowColor = Color(0xFF00E5FF),
        portraitId = SpeakerPortraitId.BOSS_SOBEK
    ),
    MARRA_EFREET(
        stageNumber = 60,
        nameAr = "مارد جبل مرة",
        titleAr = "قائد الحرس البركاني",
        introQuoteAr = "من قلب الكبريت والحمم أخرج إليك! تنفّس رماد دارفور وذُب في نيراني!",
        defeatQuoteAr = "تجمّد البركان أمام وثبة القاتل الكوشي... سواكن تنتظرك خلف الضباب!",
        maxHp = 52,
        primaryColor = Color(0xFFE63946),
        glowColor = Color(0xFFFF9F1C),
        portraitId = SpeakerPortraitId.BOSS_EFREET
    ),
    SUAKIN_SHARK(
        stageNumber = 80,
        nameAr = "قبطان سواكن الشبحي",
        titleAr = "حكم البحر الأحمر الملعون",
        introQuoteAr = "أسوار سواكن المرجانية صارت مقبرة للمغامرين... سأغرقك مع شبح الميناء!",
        defeatQuoteAr = "تحطّم صاري اللعنة! جبال التاكا هي محطتك قبل القصر المحرم.",
        maxHp = 68,
        primaryColor = Color(0xFF4CC9F0),
        glowColor = Color(0xFF72EFDD),
        portraitId = SpeakerPortraitId.BOSS_SHARK
    ),
    TAKA_SORCERER(
        stageNumber = 100,
        nameAr = "ساحر التاكا المظلم",
        titleAr = "وزير البرق والسموم",
        introQuoteAr = "اجتزت مئة مرحلة بالذكاء والقفز؟ هنا في كسلا تتحكم صواعقي بالسماء والأرض!",
        defeatQuoteAr = "انكسر صولجان العاصفة... باب سلطان الظلال مفتوح الآن في المرحلة 101!",
        maxHp = 88,
        primaryColor = Color(0xFF9D4EDD),
        glowColor = Color(0xFFE0AAFF),
        portraitId = SpeakerPortraitId.BOSS_SORCERER
    ),
    SHADOW_SULTAN(
        stageNumber = 120,
        nameAr = "سلطان الظلال الأعظم",
        titleAr = "سيد القلعة المحرّمة — الزعيم النهائي",
        introQuoteAr = "أهلاً بك في القاعة الملكية يا تهارقا! جيشي وقادتي سقطوا، لكن تاج كوش لن يخرج من قبضتي أبداً!",
        defeatQuoteAr = "انكسر سيف الظلال... أشرقت شمس مروي على السودان كله! المجد لك يا أسطورة كوش!",
        maxHp = 125,
        primaryColor = Color(0xFF3C096C),
        glowColor = Color(0xFFFF2A5F),
        portraitId = SpeakerPortraitId.BOSS_SULTAN
    );

    companion object {
        fun forStage(stage: Int): BossType? = entries.firstOrNull { it.stageNumber == stage }
    }
}

data class StoryChapter(
    val chapterNum: Int,
    val titleAr: String,
    val unlockStage: Int,
    val loreParagraphAr: String
)

object GameStoryAndLore {
    val storyChapters = listOf(
        StoryChapter(
            chapterNum = 1,
            titleAr = "الفصل الأول: ظلال فوق مروي",
            unlockStage = 1,
            loreParagraphAr = "في ليلة عاصفة اختفى فيها قمر النوبة، اقتحم «سلطان الظلال الأعظم» مدينة البجراوية وحطّم تاج مملكة كوش. ارتدى المحارب الشاب «الأمير تهارقا» عباءة الحرس الحمراء وحمل رمح مروي الذهبي، ليقفز فوق أسطح القصور وأهرامات الصحراء عبر 120 مرحلة دموية."
        ),
        StoryChapter(
            chapterNum = 2,
            titleAr = "الفصل الثاني: حصار مدن النيل",
            unlockStage = 21,
            loreParagraphAr = "بعد سقوط حارس البجراوية، نصبت الكنداكا «الملكة أماني ريناس» معسكراً على ضفاف النيل لتحذير تهارقا: الجندل مسمّم بأبخرة خضراء وجنود التماسيح يحملون الدروع الثقيلة. لا تواجههم من الأمام، اقفز خلفهم واضربهم من الخلف!"
        ),
        StoryChapter(
            chapterNum = 3,
            titleAr = "الفصل الثالث: فوهات جبل مرة السامة",
            unlockStage = 41,
            loreParagraphAr = "وسط صحاري دارفور البركانية، تتصاعد غازات الكبريت المميتة من شقوق الأرض. هنا تصبح المهارة والقفز على الجدران هما الفارق بين الحياة والموت."
        ),
        StoryChapter(
            chapterNum = 4,
            titleAr = "الفصل الرابع: أسوار سواكن المرجانية",
            unlockStage = 61,
            loreParagraphAr = "مدينة سواكن الأثرية غارقة في رياح الهبوب وقتلة الظل المقنّعين. تسلّق المآذن والأسطح، وحطّم جرار المؤن لتصل إلى قبطان سواكن."
        ),
        StoryChapter(
            chapterNum = 5,
            titleAr = "الفصل الخامس: ممر التاكا وكسلا",
            unlockStage = 81,
            loreParagraphAr = "بين صخور التاكا الشاهقة، يشتد ذكاء الأعداء وكثافة الغازات السامة والفخاخ المتأرجحة. القائد بعانخي ينتظرك عند البوابات ليشهد شجاعتك."
        ),
        StoryChapter(
            chapterNum = 6,
            titleAr = "الفصل السادس: القلعة المحرّمة والعرش الأبدي",
            unlockStage = 101,
            loreParagraphAr = "خلف البوابة المئوية، تواجه الحرس الملكي وسلطان الظلال في قتال ملحمي لاستعادة تاج السودان القديم!"
        )
    )

    val deathQuipsAr = listOf(
        "الشوك والغازات ما بترحم يا ود النيل! ركّز وواصل!",
        "تذكّر القفز على الجدران والاندفاع خلف الدروع!",
        "أعداء كوش أذكياء.. راقب علامة الإنذار (!) قبل الهجوم!",
        "السوداني ما بيستسلم! اقفز أعلى فوق سحب الغاز!",
        "حطّم الجرار الفخارية لتعويض القلوب والذهب!",
        "طوّر درع النيل والرمح في الدكان وارجع أقوى!"
    )

    val npcScoutQuotesAr = listOf(
        "احذر! حراس الدروع يصدّون الرمح من الأمام، اقفز خلفهم واضرب ظهورهم!",
        "سحب الغاز السامة تنفجر بانتظام.. انتظر لحظة هدوئها ثم اندفع!",
        "يمكنك التمسك بالجدران العالية والقفز منها لتصل إلى أسطح المدن!",
        "حطّم جرار الفخار بالرمح لتحصل على ذهب مروي وقلوب إضافية!",
        "رماة الظل يتراجعون عندما تقترب منهم.. فاجئهم بالاندفاع السريع!",
        "تقول الملكة أماني ريناس: كل 20 مرحلة ينتظرك قائد من قادة الظلام!"
    )

    fun introCutsceneForStage(stage: Int): List<DialogueLine>? {
        val boss = BossType.forStage(stage)
        if (boss != null) {
            return listOf(
                DialogueLine(
                    speaker = boss.portraitId,
                    speakerNameAr = boss.nameAr,
                    speakerTitleAr = boss.titleAr,
                    textAr = boss.introQuoteAr
                ),
                DialogueLine(
                    speaker = SpeakerPortraitId.HERO_TAHARQA,
                    speakerNameAr = "الأمير تهارقا",
                    speakerTitleAr = "سيد الرمح الكوشي",
                    textAr = "تاج مروي سيعود إلى النيل الليلة! استعد لمواجهة رمح كوش المشتعل!"
                )
            )
        }
        return when (stage) {
            1 -> listOf(
                DialogueLine(
                    speaker = SpeakerPortraitId.COMMANDER_PIYE,
                    speakerNameAr = "القائد بعانخي",
                    speakerTitleAr = "قائد حرس مروي",
                    textAr = "الأمير تهارقا! جيش الظلال سيطر على أهرامات البجراوية ومدينة مروي القديمة."
                ),
                DialogueLine(
                    speaker = SpeakerPortraitId.HERO_TAHARQA,
                    speakerNameAr = "الأمير تهارقا",
                    speakerTitleAr = "سيد الرمح الكوشي",
                    textAr = "لن أتركهم يدنّسون أرض الأجداد يا قائد! سأعبر الصحراء والمدن حتى عرش السلطان."
                ),
                DialogueLine(
                    speaker = SpeakerPortraitId.COMMANDER_PIYE,
                    speakerNameAr = "القائد بعانخي",
                    speakerTitleAr = "قائد حرس مروي",
                    textAr = "استخدم القفز على الجدران لتسلق الأبراج، واحذر من فخاخ الأشواك وقتلة الظل!"
                )
            )
            5 -> listOf(
                DialogueLine(
                    speaker = SpeakerPortraitId.SCOUT_OSMAN,
                    speakerNameAr = "الكشّاف عثمان",
                    speakerTitleAr = "عيون البادية",
                    textAr = "انتبه يا أمير! أمامنا حراس يحملون دروعاً برونزية ثقيلة، ورماحك ترتد عن درعهم من الأمام!"
                ),
                DialogueLine(
                    speaker = SpeakerPortraitId.HERO_TAHARQA,
                    speakerNameAr = "الأمير تهارقا",
                    speakerTitleAr = "سيد الرمح الكوشي",
                    textAr = "إذاً سأقفز فوق رؤوسهم أو أندفع خلف ظهورهم مثل الصقر!"
                )
            )
            10 -> listOf(
                DialogueLine(
                    speaker = SpeakerPortraitId.QUEEN_AMANIRENAS,
                    speakerNameAr = "الكنداكا أماني ريناس",
                    speakerTitleAr = "ملكة كوش المحاربة",
                    textAr = "أحسنت التقدم يا تهارقا! بدأت غازات السراديب السامة تتسرب من الشقوق.. تحرّك بسرعة فوق الأسطح."
                ),
                DialogueLine(
                    speaker = SpeakerPortraitId.HERO_TAHARQA,
                    speakerNameAr = "الأمير تهارقا",
                    speakerTitleAr = "سيد الرمح الكوشي",
                    textAr = "على أمرك يا جلالة الكنداكا، لن تهزمني غازاتهم ولا حراسهم!"
                )
            )
            21 -> listOf(
                DialogueLine(
                    speaker = SpeakerPortraitId.QUEEN_AMANIRENAS,
                    speakerNameAr = "الكنداكا أماني ريناس",
                    speakerTitleAr = "ملكة كوش المحاربة",
                    textAr = "سقط حارس البجراوية، لكن مدن النيل والجندل الآن تغلي بأبخرة سامة وحرس مدرّعين!"
                ),
                DialogueLine(
                    speaker = SpeakerPortraitId.HERO_TAHARQA,
                    speakerNameAr = "الأمير تهارقا",
                    speakerTitleAr = "سيد الرمح الكوشي",
                    textAr = "سأنقذ موانئ النيل من قبضة سوبك مهما اشتد الخطر."
                )
            )
            41 -> listOf(
                DialogueLine(
                    speaker = SpeakerPortraitId.COMMANDER_PIYE,
                    speakerNameAr = "القائد بعانخي",
                    speakerTitleAr = "قائد حرس مروي",
                    textAr = "وصلنا إلى جبل مرة! حمم بركانية وغازات كبريتية قاتلة تنفجر من الأرض كل بضع ثوانٍ."
                ),
                DialogueLine(
                    speaker = SpeakerPortraitId.HERO_TAHARQA,
                    speakerNameAr = "الأمير تهارقا",
                    speakerTitleAr = "سيد الرمح الكوشي",
                    textAr = "قهوة الجبنة ووثبة الغزال ستبقيني فوق هذه النيران!"
                )
            )
            61 -> listOf(
                DialogueLine(
                    speaker = SpeakerPortraitId.SCOUT_OSMAN,
                    speakerNameAr = "الكشّاف عثمان",
                    speakerTitleAr = "عيون سواكن",
                    textAr = "رياح البحر الأحمر في سواكن تدفعك بقوة في الهواء، وقتلة الظل يختبئون فوق أسطح المرجان!"
                )
            )
            81 -> listOf(
                DialogueLine(
                    speaker = SpeakerPortraitId.QUEEN_AMANIRENAS,
                    speakerNameAr = "الكنداكا أماني ريناس",
                    speakerTitleAr = "ملكة كوش المحاربة",
                    textAr = "هذه جبال التاكا في كسلا! لم يتبقَ سوى عشرين خطوة قبل اقتحام القلعة المحرّمة."
                )
            )
            101 -> listOf(
                DialogueLine(
                    speaker = SpeakerPortraitId.COMMANDER_PIYE,
                    speakerNameAr = "القائد بعانخي",
                    speakerTitleAr = "قائد حرس مروي",
                    textAr = "تلك هي القلعة الكوشية المحرّمة! كل حراس النخبة والغازات القاتلة بانتظارك بالداخل!"
                ),
                DialogueLine(
                    speaker = SpeakerPortraitId.HERO_TAHARQA,
                    speakerNameAr = "الأمير تهارقا",
                    speakerTitleAr = "سيد الرمح الكوشي",
                    textAr = "حان وقت استعادة تاج السودان الأسطوري للأبد!"
                )
            )
            else -> null
        }
    }

    private val stagePrefixes = listOf(
        "أسوار", "أبراج", "سوق", "وادي", "معبد",
        "ميناء", "فوهة", "جسر", "سطوح", "قلعة"
    )
    private val stageSuffixes = listOf(
        "مروي", "البجراوية", "الغازات", "الصحراء", "الذهب",
        "القمر", "النيل", "الظلال", "الأبطال", "السودان"
    )

    fun stageTitleAr(stage: Int): String {
        val boss = BossType.forStage(stage)
        if (boss != null) return "زعيم الفصل: ${boss.nameAr}"
        val prefix = stagePrefixes[(stage * 3 + 1) % stagePrefixes.size]
        val suffix = stageSuffixes[(stage * 7 + 2) % stageSuffixes.size]
        return "$prefix $suffix #$stage"
    }
}

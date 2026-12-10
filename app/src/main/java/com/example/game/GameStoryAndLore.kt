package com.example.game

import androidx.compose.ui.graphics.Color

enum class BiomeId(
    val chapterNum: Int,
    val titleAr: String,
    val subtitleAr: String,
    val skyTop: Color,
    val skyBottom: Color,
    val groundPrimary: Color,
    val groundHighlight: Color,
    val accentColor: Color,
    val hasWind: Boolean = false,
    val isSlippery: Boolean = false,
    val hasEmbers: Boolean = false
) {
    MEROE_PYRAMIDS(
        chapterNum = 1,
        titleAr = "أهرامات مروي الذهبية",
        subtitleAr = "المراحل 1 - 20 • رمال البجراوية الملعونة",
        skyTop = Color(0xFF33142C),
        skyBottom = Color(0xFFBA4B2F),
        groundPrimary = Color(0xFFC88A3B),
        groundHighlight = Color(0xFFF3C669),
        accentColor = Color(0xFFFFD166)
    ),
    NILE_CATARACTS(
        chapterNum = 2,
        titleAr = "شلالات النيل المسحور",
        subtitleAr = "المراحل 21 - 40 • جسور الجندل الزلقة",
        skyTop = Color(0xFF0A2438),
        skyBottom = Color(0xFF146C78),
        groundPrimary = Color(0xFF28595E),
        groundHighlight = Color(0xFF4ECDC4),
        accentColor = Color(0xFF00E5FF),
        isSlippery = true
    ),
    JEBEL_MARRA(
        chapterNum = 3,
        titleAr = "بركان جبل مرة",
        subtitleAr = "المراحل 41 - 60 • حمم دارفور المشتعلة",
        skyTop = Color(0xFF1B090C),
        skyBottom = Color(0xFF7D1919),
        groundPrimary = Color(0xFF3A2328),
        groundHighlight = Color(0xFFFF6B35),
        accentColor = Color(0xFFFF9F1C),
        hasEmbers = true
    ),
    SUAKIN_ABYSS(
        chapterNum = 4,
        titleAr = "أعماق سواكن الأثرية",
        subtitleAr = "المراحل 61 - 80 • رياح البحر الأحمر الغادرة",
        skyTop = Color(0xFF081B26),
        skyBottom = Color(0xFF19455E),
        groundPrimary = Color(0xFF364958),
        groundHighlight = Color(0xFF83C5BE),
        accentColor = Color(0xFF72EFDD),
        hasWind = true
    ),
    TAKA_KASSALA(
        chapterNum = 5,
        titleAr = "صخور التاكا وكسلا",
        subtitleAr = "المراحل 81 - 100 • عواصف الرعد والظلال",
        skyTop = Color(0xFF19132E),
        skyBottom = Color(0xFF472C6E),
        groundPrimary = Color(0xFF4A3B5C),
        groundHighlight = Color(0xFFC77DFF),
        accentColor = Color(0xFFE0AAFF),
        hasWind = true
    ),
    ETERNAL_CITADEL(
        chapterNum = 6,
        titleAr = "عرش الظلام الأبدي",
        subtitleAr = "المراحل 101 - 120 • القلعة الكوشية المحرّمة",
        skyTop = Color(0xFF0A0510),
        skyBottom = Color(0xFF360B2A),
        groundPrimary = Color(0xFF23182E),
        groundHighlight = Color(0xFFE63946),
        accentColor = Color(0xFFFFC83D),
        hasWind = true,
        hasEmbers = true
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

enum class BossType(
    val stageNumber: Int,
    val nameAr: String,
    val titleAr: String,
    val introQuoteAr: String,
    val defeatQuoteAr: String,
    val maxHp: Int,
    val primaryColor: Color,
    val glowColor: Color
) {
    IRON_SPHINX(
        stageNumber = 20,
        nameAr = "حارس البجراوية",
        titleAr = "أبو الهول الحديدي",
        introQuoteAr = "من يجرؤ على تدنيس أهرامات الأجداد؟ سأسحق عظامك بالصخر!",
        defeatQuoteAr = "رمحك الذهبي أيقظ مجد مروي... الطريق نحو النيل مفتوح يا تهارقا.",
        maxHp = 22,
        primaryColor = Color(0xFFD4A373),
        glowColor = Color(0xFFFFC83D)
    ),
    BLUE_NILE_SOBEK(
        stageNumber = 40,
        nameAr = "سوبك النيل الأزرق",
        titleAr = "ملك التماسيح الأسطوري",
        introQuoteAr = "تيار النيل يطيعني! لن تعبر هذا الجندل حياً أيها الأمير!",
        defeatQuoteAr = "هدأت أمواج النيل... خُذ جوهرة الجندل واتجه نحو الجبل المشتعل.",
        maxHp = 34,
        primaryColor = Color(0xFF2EC4B6),
        glowColor = Color(0xFF00E5FF)
    ),
    MARRA_EFREET(
        stageNumber = 60,
        nameAr = "مارد جبل مرة",
        titleAr = "عملاق الحمم البركانية",
        introQuoteAr = "أحترق منذ ألف عام! ستذوب جلابيتك ورمحك في بركاني!",
        defeatQuoteAr = "انطفأ جمري أمام عزيمة ود النيل... بحر سواكن ينتظرك.",
        maxHp = 48,
        primaryColor = Color(0xFFE63946),
        glowColor = Color(0xFFFF9F1C)
    ),
    SUAKIN_SHARK(
        stageNumber = 80,
        nameAr = "قرش سواكن الشبحي",
        titleAr = "شبح البحر الأحمر",
        introQuoteAr = "غَرِقَت أساطيل كاملة هنا! استعد لعاصفة المرجان المسموم!",
        defeatQuoteAr = "تحررت أرواح سواكن... لا تزال قمم التاكا تحرس السر الأكبر.",
        maxHp = 64,
        primaryColor = Color(0xFF4CC9F0),
        glowColor = Color(0xFF72EFDD)
    ),
    TAKA_SORCERER(
        stageNumber = 100,
        nameAr = "ساحر التاكا المظلم",
        titleAr = "سيد البرق والتعويذات",
        introQuoteAr = "مئة مرحلة لم تهزمك؟ صواعقي بين جبال التاكا ستُنهي أسطورتك!",
        defeatQuoteAr = "تبدد سحري... لم يبقَ سوى سلطان الظلال في عرشه الأبدي!",
        maxHp = 82,
        primaryColor = Color(0xFF9D4EDD),
        glowColor = Color(0xFFE0AAFF)
    ),
    SHADOW_SULTAN(
        stageNumber = 120,
        nameAr = "سلطان الظلال الأعظم",
        titleAr = "إبليس الرمال — الزعيم النهائي",
        introQuoteAr = "وصلت أخيراً يا ود النيل! تاج مروي لي للأبد، وهنا نهايتك المحتومة!",
        defeatQuoteAr = "مستحيل! عاد تاج كوش ليشع فوق أرض السودان... أنت الأسطورة الخالدة!",
        maxHp = 115,
        primaryColor = Color(0xFF240046),
        glowColor = Color(0xFFFF2A5F)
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
            titleAr = "الفصل الأول: سرقة تاج مروي",
            unlockStage = 1,
            loreParagraphAr = "في ليلة اختفى فيها قمر النوبة، هبط «سلطان الظلال الأعظم» من عواصف الصحراء وحطّم تاج مملكة كوش إلى شظايا ملعونة. نهض الفارس الشاب «الأمير تهارقا - ود النيل»، وارتدى جلابية الملوك البيضاء وحمل رمح مروي الذهبي، ليخوض 120 اختباراً قاسياً عبر أرض السودان لإعادة النور إلى النيل."
        ),
        StoryChapter(
            chapterNum = 2,
            titleAr = "الفصل الثاني: غضب الجندل وشلالات النيل",
            unlockStage = 21,
            loreParagraphAr = "بعد تحطيم حارس البجراوية الحديدي، انكشف للبطل أن لعنة الظلام سمّمت مجرى النيل الأزرق. صارت الصخور زلقة كالجليد، واستيقظ «سوبك» ملك التماسيح ليغلق الجسور القديمة. هنا لن ينفع التسرّع، فكل قفزة خاطئة تعني السقوط في الهاوية!"
        ),
        StoryChapter(
            chapterNum = 3,
            titleAr = "الفصل الثالث: لهيب جبل مرة",
            unlockStage = 41,
            loreParagraphAr = "اتجه تهارقا غرباً نحو قمم جبل مرة البركانية حيث تتساقط الجمرات من السماء وتتحول الصخور تحت قدميه إلى رماد خلال أجزاء من الثانية. لا ينجو هنا إلا من يمزج بين قهوة الجبنة للسرعة، ووثبة الغزال لتفادي المناشير المشتعلة."
        ),
        StoryChapter(
            chapterNum = 4,
            titleAr = "الفصل الرابع: همسات سواكن المرجانية",
            unlockStage = 61,
            loreParagraphAr = "في مدينة سواكن العائمة على البحر الأحمر، تهب رياح الهبوب البحرية بعنف لتدفع المحارب نحو الأشواك المرجانية. الأشباح والمنصات المختفية تختبر أعصاب اللاعبين بلا رحمة حتى مواجهة قرش سواكن الشبحي."
        ),
        StoryChapter(
            chapterNum = 5,
            titleAr = "الفصل الخامس: عاصفة التاكا وكسلا",
            unlockStage = 81,
            loreParagraphAr = "بين صخور التاكا الشاهقة، يشتد الضغط النفسي وتزداد الفخاخ المتزامنة. يطلق ساحر التاكا صواعقه وسهامه من كل زاوية، ليختبر ما إذا كان ود النيل يستحق الاقتراب من المراحل المئوية المستحيلة."
        ),
        StoryChapter(
            chapterNum = 6,
            titleAr = "الفصل السادس: العرش الأبدي وأسطورة الـ 120",
            unlockStage = 101,
            loreParagraphAr = "خلف بوابة المئة، لا مكان للأخطاء. كل فخ في القلعة الكوشية المحرّمة مصمم لرفع الضغط لأقصى درجة، حتى الوصول للمواجهة الأخيرة في المرحلة 120 ضد سلطان الظلال الأعظم لاستعادة التاج وكتابة اسمك في الخلود!"
        )
    )

    val deathQuipsAr = listOf(
        "أووبس! الشوك ما بيرحم يا ود النيل!",
        "ضغطك ارتفع؟ ركّز وارجع تاني يا بطل!",
        "السوداني ما بيستسلم! جرب قفزة أذكى!",
        "اللعنة! قفزة واحدة كانت بتفصلك عن النجاة!",
        "احذر الصخور المتفتتة.. الزمن ضدك!",
        "اشرب كركدي القوة من الدكان وارجع أقوى!",
        "الزعيم يضحك في الظلام.. لا تتركه ينتصر!"
    )

    private val stagePrefixes = listOf(
        "بوابة", "ممر", "وادي", "جرف", "برج",
        "سرداب", "جسر", "فخ", "متاهة", "قلعة"
    )
    private val stageSuffixes = listOf(
        "الرمال", "الأسرار", "الأشواك", "الرياح", "الذهب",
        "العقارب", "الظلال", "النجاة", "الموت", "الأبطال"
    )

    fun stageTitleAr(stage: Int): String {
        val boss = BossType.forStage(stage)
        if (boss != null) return "زعيم الفصل: ${boss.nameAr}"
        val prefix = stagePrefixes[(stage * 3 + 1) % stagePrefixes.size]
        val suffix = stageSuffixes[(stage * 7 + 2) % stageSuffixes.size]
        return "$prefix $suffix #$stage"
    }
}

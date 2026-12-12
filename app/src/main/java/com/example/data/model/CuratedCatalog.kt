package com.example.data.model

object CuratedCatalog {

    data class SeedResource(
        val docId: String,
        val title: String,
        val url: String,
        val skill: EnglishSkill,
        val method: ResearchMethod,
        val cefr: CefrLevel,
        val notes: String
    )

    data class SeedFlashcard(
        val docId: String,
        val frontEnglish: String,
        val backArabic: String,
        val exampleSentence: String,
        val skill: EnglishSkill
    )

    val researchStudies: List<ResearchStudyInfo> = listOf(
        ResearchStudyInfo(
            id = "krashen_input",
            researcher = "Stephen Krashen (1982)",
            titleArabic = "فرضية المُدخل المفهوم (Comprehensible Input i+1)",
            keyRuleArabic = "نكتسب اللغة عندما نفهم الرسائل المسموعة والمقروءة بمستوى أعلى بقليل من مستوانا الحالي (تغطية 95-98% من الكلمات).",
            howToApplyArabic = "اقرأ واستمع يومياً لمصادر متدرجة المستوى مثل News in Levels و VOA Learning English دون ترجمة كل كلمة.",
            recommendedSkill = EnglishSkill.READING,
            accentColor = EnglishSkill.READING.accentColor
        ),
        ResearchStudyInfo(
            id = "nation_strands",
            researcher = "Paul Nation (2007)",
            titleArabic = "الأرباع الأربعة لتوازن تعلّم اللغة (The Four Strands)",
            keyRuleArabic = "أفضل برنامج دراسي يقسّم الوقت بالتساوي (25% لكل ركن): مُدخل مفهوم، مُخرَج هادف، تعلّم مُركّز، وتطوير الطلاقة.",
            howToApplyArabic = "راقب مؤشر الأرباع الأربعة في الصفحة الرئيسية للتأكد أنك لا تحفظ الكلمات فقط بل تمارس الاستماع والتحدث والطلاقة أيضاً.",
            recommendedSkill = EnglishSkill.LISTENING,
            accentColor = EnglishSkill.LISTENING.accentColor
        ),
        ResearchStudyInfo(
            id = "ebbinghaus_srs",
            researcher = "Hermann Ebbinghaus & SM-2",
            titleArabic = "منحنى النسيان والتكرار المتباعد (Spaced Repetition)",
            keyRuleArabic = "يتلاشى 70% من المفردات الجديدة خلال 24 ساعة ما لم يُعاد استرجاعها بنشاط قبل لحظة النسيان مباشرة.",
            howToApplyArabic = "سجّل التراكيب الجديدة من قراءاتك واستماعك في تبويب المراجعة ليُجدوِلها التطبيق على فترات متزايدة (يوم، 3 أيام، 7 أيام...).",
            recommendedSkill = EnglishSkill.WRITING,
            accentColor = EnglishSkill.WRITING.accentColor
        ),
        ResearchStudyInfo(
            id = "swain_output",
            researcher = "Merrill Swain (1985)",
            titleArabic = "فرضية المُخرَج وملاحظة الفجوات (Output Hypothesis)",
            keyRuleArabic = "التحدث والكتابة يُجبران الدماغ على الانتقال من الفهم السطحي إلى بناء التراكيب النحوية واكتشاف ما ينقصك.",
            howToApplyArabic = "استخدم Write & Improve للكتابة مع تغذية راجعة فورية، ومارس التحدث بصوت مسموع عبر تمرين 4/3/2.",
            recommendedSkill = EnglishSkill.SPEAKING,
            accentColor = EnglishSkill.SPEAKING.accentColor
        ),
        ResearchStudyInfo(
            id = "arguelles_shadowing",
            researcher = "Arguelles & Nation (Fluency)",
            titleArabic = "التظليل الصوتي (Shadowing) وتقنية 4/3/2",
            keyRuleArabic = "ترديد الكلام المسموع فوراً يدرّب عضلات النطق والإيقاع، وتكرار نفس الموضوع خلال 4 ثم 3 ثم 2 دقائق يضاعف الطلاقة.",
            howToApplyArabic = "جرّب أداة الطلاقة المدمجة 4/3/2 في التطبيق أو مقاطع YouGlish لتقليد المتحدثين الأصليين يومياً لـ 10 دقائق.",
            recommendedSkill = EnglishSkill.SPEAKING,
            accentColor = EnglishSkill.SPEAKING.accentColor
        )
    )

    val seedResources: List<SeedResource> = listOf(
        // READING (القراءة)
        SeedResource(
            docId = "seed_read_news_levels",
            title = "News in Levels — أخبار متدرجة (i+1)",
            url = "https://www.newsinlevels.com",
            skill = EnglishSkill.READING,
            method = ResearchMethod.COMPREHENSIBLE_INPUT,
            cefr = CefrLevel.A1_A2,
            notes = "نفس الخبر بثلاثة مستويات لتطبيق قاعدة الفهم 95-98% قبل الانتقال للأصعب."
        ),
        SeedResource(
            docId = "seed_read_bc",
            title = "British Council — Reading Skills",
            url = "https://learnenglish.britishcouncil.org/skills/reading",
            skill = EnglishSkill.READING,
            method = ResearchMethod.COMPREHENSIBLE_INPUT,
            cefr = CefrLevel.B1_B2,
            notes = "نصوص مصنفة حسب الإطار الأوروبي CEFR مع تمارين استيعاب سريعة."
        ),
        SeedResource(
            docId = "seed_read_gutenberg",
            title = "Project Gutenberg — قصص قصيرة للقراءة الموسعة",
            url = "https://www.gutenberg.org",
            skill = EnglishSkill.READING,
            method = ResearchMethod.EXTENSIVE_READING,
            cefr = CefrLevel.C1_C2,
            notes = "للقراءة الممتعة المسترسلة التي ترفع سرعة القراءة ومخزون المفردات الضمني."
        ),
        SeedResource(
            docId = "seed_read_commonlit",
            title = "CommonLit — مقالات وقصص تحليلية",
            url = "https://www.commonlit.org/en/library",
            skill = EnglishSkill.READING,
            method = ResearchMethod.EXTENSIVE_READING,
            cefr = CefrLevel.B1_B2,
            notes = "مكتبة مجانية بمقالات متدرجة الصعوبة لتطوير القراءة الأكاديمية."
        ),

        // LISTENING (الاستماع)
        SeedResource(
            docId = "seed_listen_bbc6",
            title = "BBC 6 Minute English — بودكاست يومي مع النص",
            url = "https://www.bbc.co.uk/learningenglish/english/features/6-minute-english",
            skill = EnglishSkill.LISTENING,
            method = ResearchMethod.NARROW_LISTENING,
            cefr = CefrLevel.B1_B2,
            notes = "ممتاز للاستماع المزدوج: استمع أولاً ثم اقرأ النص لاكتشاف الكلمات الفائتة."
        ),
        SeedResource(
            docId = "seed_listen_voa",
            title = "VOA Learning English — استماع واضح السرعة",
            url = "https://learningenglish.voanews.com",
            skill = EnglishSkill.LISTENING,
            method = ResearchMethod.COMPREHENSIBLE_INPUT,
            cefr = CefrLevel.A1_A2,
            notes = "نطق واضح وبإيقاع مناسب لبناء الأذن الإنجليزية في المراحل التأسيسية."
        ),
        SeedResource(
            docId = "seed_listen_ted",
            title = "TED Talks — محاضرات مع نص تفاعلي",
            url = "https://www.ted.com/talks",
            skill = EnglishSkill.LISTENING,
            method = ResearchMethod.NARROW_LISTENING,
            cefr = CefrLevel.C1_C2,
            notes = "اختر 3 محاضرات في نفس التخصص لتطبيق مبدأ Narrow Listening وتكرار المفردات."
        ),
        SeedResource(
            docId = "seed_listen_luke",
            title = "Luke's ENGLISH Podcast — انغماس طويل",
            url = "https://teacherluke.co.uk",
            skill = EnglishSkill.LISTENING,
            method = ResearchMethod.COMPREHENSIBLE_INPUT,
            cefr = CefrLevel.B1_B2,
            notes = "حوارات طبيعية مطوّلة تعزّز الألفة مع اللهجة البريطانية والربط الصوتي."
        ),

        // SPEAKING (التحدث)
        SeedResource(
            docId = "seed_speak_youglish",
            title = "YouGlish — نطق حقيقي وتظليل صوتي",
            url = "https://youglish.com",
            skill = EnglishSkill.SPEAKING,
            method = ResearchMethod.SHADOWING,
            cefr = CefrLevel.B1_B2,
            notes = "ابحث عن أي عبارة وشاهدها في سياقات حقيقية ثم كررها بتقنية Shadowing."
        ),
        SeedResource(
            docId = "seed_speak_cambridge_pron",
            title = "Cambridge Dictionary — النطق الصوتي والنبرات",
            url = "https://dictionary.cambridge.org",
            skill = EnglishSkill.SPEAKING,
            method = ResearchMethod.SHADOWING,
            cefr = CefrLevel.A1_A2,
            notes = "لمقارنة النطق البريطاني والأمريكي وممارسة الترديد الدقيق."
        ),
        SeedResource(
            docId = "seed_speak_conv_exchange",
            title = "Conversation Exchange — تبادل لغوي حقيقي",
            url = "https://www.conversationexchange.com",
            skill = EnglishSkill.SPEAKING,
            method = ResearchMethod.OUTPUT_HYPOTHESIS,
            cefr = CefrLevel.B1_B2,
            notes = "تطبيق فرضية المُخرَج عبر حوارات صوتية حقيقية مع متحدثين آخرين."
        ),

        // WRITING (الكتابة)
        SeedResource(
            docId = "seed_write_cambridge",
            title = "Write & Improve (Cambridge) — تصحيح فوري",
            url = "https://writeandimprove.com",
            skill = EnglishSkill.WRITING,
            method = ResearchMethod.OUTPUT_HYPOTHESIS,
            cefr = CefrLevel.B1_B2,
            notes = "تكتب فقرة ويعطيك مستوى CEFR وملاحظات فورية لتسريع دورة التعلّم."
        ),
        SeedResource(
            docId = "seed_write_bc",
            title = "British Council — Writing Models",
            url = "https://learnenglish.britishcouncil.org/skills/writing",
            skill = EnglishSkill.WRITING,
            method = ResearchMethod.OUTPUT_HYPOTHESIS,
            cefr = CefrLevel.A1_A2,
            notes = "نماذج رسائل ومقالات قصيرة تتعلم منها الربط والأسلوب قبل الكتابة."
        ),
        SeedResource(
            docId = "seed_write_ludwig",
            title = "Ludwig.guru — فحص التراكيب السياقية",
            url = "https://ludwig.guru",
            skill = EnglishSkill.WRITING,
            method = ResearchMethod.SENTENCE_MINING,
            cefr = CefrLevel.C1_C2,
            notes = "تأكد من صحة التلازمات اللفظية (Collocations) في جمل موثوقة قبل استخدامها."
        )
    )

    val seedFlashcards: List<SeedFlashcard> = listOf(
        SeedFlashcard(
            docId = "seed_card_1",
            frontEnglish = "get the hang of something",
            backArabic = "يتقن مهارة أو يفهم طريقة عمل شيء ما بالممارسة",
            exampleSentence = "Speaking feels awkward at first, but you will soon get the hang of it.",
            skill = EnglishSkill.SPEAKING
        ),
        SeedFlashcard(
            docId = "seed_card_2",
            frontEnglish = "in the long run",
            backArabic = "على المدى الطويل",
            exampleSentence = "Daily comprehensible input pays off in the long run.",
            skill = EnglishSkill.READING
        ),
        SeedFlashcard(
            docId = "seed_card_3",
            frontEnglish = "make a point of doing something",
            backArabic = "يحرص دائماً على فعل شيء معيّن",
            exampleSentence = "I make a point of listening to English every morning.",
            skill = EnglishSkill.LISTENING
        ),
        SeedFlashcard(
            docId = "seed_card_4",
            frontEnglish = "shed light on",
            backArabic = "يسلّط الضوء على / يوضح",
            exampleSentence = "Recent studies shed light on how spaced repetition boosts memory.",
            skill = EnglishSkill.WRITING
        ),
        SeedFlashcard(
            docId = "seed_card_5",
            frontEnglish = "pick up on",
            backArabic = "يلتقط أو ينتبه إلى تفصيل دقيق",
            exampleSentence = "Active listeners quickly pick up on natural intonation.",
            skill = EnglishSkill.LISTENING
        ),
        SeedFlashcard(
            docId = "seed_card_6",
            frontEnglish = "bridge the gap",
            backArabic = "يردم الفجوة / يقرّب المسافة",
            exampleSentence = "Output practice helps bridge the gap between knowing and speaking.",
            skill = EnglishSkill.WRITING
        )
    )
}

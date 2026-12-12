package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.EmeraldSecondary
import com.example.ui.theme.ListeningTeal
import com.example.ui.theme.ListeningTealBg
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.ReadingBlue
import com.example.ui.theme.ReadingBlueBg
import com.example.ui.theme.SpeakingAmber
import com.example.ui.theme.SpeakingAmberBg
import com.example.ui.theme.WritingPlum
import com.example.ui.theme.WritingPlumBg
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class EnglishSkill(
    val docId: String,
    val arabicLabel: String,
    val englishLabel: String,
    val researchBasis: String,
    val defaultWeeklyMinutes: Long,
    val accentColor: Color,
    val tintColor: Color
) {
    READING(
        docId = "reading",
        arabicLabel = "القراءة",
        englishLabel = "Reading",
        researchBasis = "المُدخل المفهوم والقراءة المكثفة (Krashen i+1)",
        defaultWeeklyMinutes = 120L,
        accentColor = ReadingBlue,
        tintColor = ReadingBlueBg
    ),
    LISTENING(
        docId = "listening",
        arabicLabel = "الاستماع",
        englishLabel = "Listening",
        researchBasis = "الاستماع المُركّز والوعي الصوتي (Narrow Listening)",
        defaultWeeklyMinutes = 150L,
        accentColor = ListeningTeal,
        tintColor = ListeningTealBg
    ),
    SPEAKING(
        docId = "speaking",
        arabicLabel = "التحدث",
        englishLabel = "Speaking",
        researchBasis = "فرضية المُخرَج وتقنية 4/3/2 للطلاقة (Swain & Nation)",
        defaultWeeklyMinutes = 90L,
        accentColor = SpeakingAmber,
        tintColor = SpeakingAmberBg
    ),
    WRITING(
        docId = "writing",
        arabicLabel = "الكتابة",
        englishLabel = "Writing",
        researchBasis = "المُخرَج الواعي واقتناص الجمل (Sentence Mining)",
        defaultWeeklyMinutes = 60L,
        accentColor = WritingPlum,
        tintColor = WritingPlumBg
    );

    companion object {
        fun fromRaw(raw: String?): EnglishSkill =
            entries.firstOrNull { it.name == raw } ?: READING
    }
}

enum class ResearchStrand(
    val arabicTitle: String,
    val englishTitle: String,
    val description: String,
    val targetPercent: Int,
    val color: Color
) {
    MEANING_INPUT(
        arabicTitle = "المُدخل المفهوم",
        englishTitle = "Meaning-Focused Input",
        description = "قراءة واستماع لمحتوى مفهوم بنسبة 95-98% (Krashen)",
        targetPercent = 25,
        color = ReadingBlue
    ),
    MEANING_OUTPUT(
        arabicTitle = "المُخرَج الهادف",
        englishTitle = "Meaning-Focused Output",
        description = "ممارسة التحدث والكتابة لتوصيل أفكار حقيقية (Swain)",
        targetPercent = 25,
        color = SpeakingAmber
    ),
    LANGUAGE_FOCUSED(
        arabicTitle = "التعلّم المُركّز",
        englishTitle = "Language-Focused Learning",
        description = "التكرار المتباعد والمفردات والقواعد والنطق (Ebbinghaus)",
        targetPercent = 25,
        color = WritingPlum
    ),
    FLUENCY(
        arabicTitle = "تطوير الطلاقة",
        englishTitle = "Fluency Development",
        description = "التدريب السريع على مادة سهلة بلا كلمات جديدة (Nation 4/3/2)",
        targetPercent = 25,
        color = EmeraldSecondary
    );

    companion object {
        fun fromRaw(raw: String?): ResearchStrand =
            entries.firstOrNull { it.name == raw } ?: MEANING_INPUT
    }
}

enum class ResearchMethod(
    val arabicLabel: String,
    val studyCitation: String
) {
    COMPREHENSIBLE_INPUT("مُدخل مفهوم (i+1)", "Krashen 1982"),
    EXTENSIVE_READING("قراءة موسّعة", "Day & Bamford / Nation"),
    NARROW_LISTENING("استماع مُركّز بموضوع واحد", "Krashen 1996"),
    SHADOWING("تظليل صوتي (Shadowing)", "Arguelles"),
    OUTPUT_HYPOTHESIS("مُخرَج وتغذية راجعة", "Swain 1985"),
    FLUENCY_432("طلاقة 4/3/2", "Paul Nation"),
    ACTIVE_RECALL("استرجاع نشط متباعد", "Ebbinghaus / SM-2"),
    SENTENCE_MINING("اقتناص التراكيب", "Natural Approach");

    companion object {
        fun fromRaw(raw: String?): ResearchMethod =
            entries.firstOrNull { it.name == raw } ?: COMPREHENSIBLE_INPUT
    }
}

enum class CefrLevel(val code: String, val arabicLabel: String) {
    A1_A2("A1-A2", "مبتدئ - أساسي (A1-A2)"),
    B1_B2("B1-B2", "متوسط - فوق المتوسط (B1-B2)"),
    C1_C2("C1-C2", "متقدم - إتقان (C1-C2)");

    companion object {
        fun fromRaw(raw: String?): CefrLevel =
            entries.firstOrNull { it.code == raw } ?: B1_B2
    }
}

enum class ResourceStatus(val arabicLabel: String) {
    SAVED("محفوظ"),
    IN_PROGRESS("قيد الدراسة"),
    COMPLETED("مكتمل");

    companion object {
        fun fromRaw(raw: String?): ResourceStatus =
            entries.firstOrNull { it.name == raw } ?: SAVED
    }
}

enum class ResourceMediaType(
    val arabicLabel: String,
    val shortLabel: String,
    val unitLabel: String
) {
    WEB_LINK("رابط إلكتروني", "روابط", "دقيقة"),
    PDF_BOOK("كتاب PDF", "PDF", "صفحة"),
    AUDIOBOOK("كتاب صوتي", "كتب صوتية", "دقيقة"),
    COMIC("كوميكس / قصة مصورة", "كوميكس", "صفحة"),
    EBOOK("كتاب إلكتروني", "كتب", "فصل");

    companion object {
        fun fromRaw(raw: String?): ResourceMediaType =
            entries.firstOrNull { it.name == raw } ?: WEB_LINK
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val cefrLevel: String = CefrLevel.B1_B2.code,
    val dailyGoalMinutes: Long = 45L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SkillGoal(
    @DocumentId val id: String = "",
    val skillType: String = EnglishSkill.READING.name,
    val weeklyTargetMinutes: Long = 120L,
    val loggedMinutes: Long = 0L,
    val completedResourcesCount: Long = 0L,
    val sessionsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyResource(
    @DocumentId val id: String = "",
    val title: String = "",
    val url: String = "",
    val skillType: String = EnglishSkill.READING.name,
    val researchMethod: String = ResearchMethod.COMPREHENSIBLE_INPUT.name,
    val cefrLevel: String = CefrLevel.B1_B2.code,
    val status: String = ResourceStatus.SAVED.name,
    val notes: String = "",
    val minutesSpent: Long = 0L,
    val curatedFlag: Boolean = false,
    val mediaType: String = ResourceMediaType.WEB_LINK.name,
    val localUri: String = "",
    val currentUnit: Long = 0L,
    val totalUnits: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudySession(
    @DocumentId val id: String = "",
    val skillType: String = EnglishSkill.READING.name,
    val strandType: String = ResearchStrand.MEANING_INPUT.name,
    val durationMinutes: Long = 15L,
    val resourceTitle: String = "",
    val takeaway: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Flashcard(
    @DocumentId val id: String = "",
    val frontEnglish: String = "",
    val backArabic: String = "",
    val exampleSentence: String = "",
    val skillType: String = EnglishSkill.READING.name,
    val intervalDays: Long = 0L,
    val repetitions: Long = 0L,
    val easeFactor: Double = 2.5,
    val nextReviewEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ResearchStudyInfo(
    val id: String,
    val researcher: String,
    val titleArabic: String,
    val keyRuleArabic: String,
    val howToApplyArabic: String,
    val recommendedSkill: EnglishSkill,
    val accentColor: Color = NavyPrimary
)

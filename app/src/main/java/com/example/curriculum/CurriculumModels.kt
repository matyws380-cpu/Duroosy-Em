package com.example.curriculum

import androidx.compose.runtime.Immutable

enum class BacTrackId(val key: String, val labelAr: String, val descriptionAr: String) {
  CORE(
    key = "core",
    labelAr = "المواد الأساسية المشتركة",
    descriptionAr = "إجبارية لجميع طلاب الصف الثاني الثانوي بكالوريا (تُضاف للمجموع)",
  ),
  MEDICINE(
    key = "medicine",
    labelAr = "مسار الطب وعلوم الحياة",
    descriptionAr = "اختر مادة تخصصية واحدة: الفيزياء أو الرياضيات",
  ),
  ENGINEERING(
    key = "engineering",
    labelAr = "مسار الهندسة وعلوم الحاسب",
    descriptionAr = "اختر مادة تخصصية واحدة: الكيمياء أو البرمجة والذكاء الاصطناعي",
  ),
  BUSINESS(
    key = "business",
    labelAr = "مسار الأعمال",
    descriptionAr = "اختر مادة تخصصية واحدة: المحاسبة أو إدارة الأعمال",
  ),
  ARTS(
    key = "arts",
    labelAr = "مسار الآداب والفنون",
    descriptionAr = "اختر مادة تخصصية واحدة: علم النفس أو اللغة الأجنبية الثانية",
  ),
  ACTIVITIES(
    key = "activities",
    labelAr = "مواد وأنشطة إضافية",
    descriptionAr = "خارج المجموع الكلي (مواد نجاح ورسوب / أنشطة عملية)",
  );

  companion object {
    fun fromKey(raw: String?): BacTrackId =
      entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: CORE
  }
}

enum class BookVerificationStatus(val key: String, val labelAr: String) {
  NOT_FOUND("not_found", "لم يتم العثور عليه"),
  LINK_FOUND_ONLY("link_found_only", "تم العثور على الرابط فقط"),
  DOWNLOADED("downloaded", "تم تنزيل الملف"),
  COVER_VERIFIED("cover_verified", "تم التحقق من الغلاف والبيانات"),
  TOC_EXTRACTED("toc_extracted", "تم استخراج الفهرس"),
  LESSONS_EXTRACTED("lessons_extracted", "تم استخراج جميع الدروس"),
  CONTENT_REVIEWED("content_reviewed", "تمت مراجعة محتوى الدروس"),
  ASSESSMENTS_MATCHED("assessments_matched", "تمت مطابقة التقييمات"),
  READY_FOR_APPROVAL("ready_for_approval", "جاهز للاعتماد");

  companion object {
    fun fromKey(raw: String?): BookVerificationStatus =
      entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: LINK_FOUND_ONLY
  }
}

enum class VideoMatchLevel(val key: String, val labelAr: String) {
  FULL_MATCH("full_match", "تطابق كامل"),
  PARTIAL_MATCH("partial_match", "تطابق جزئي"),
  SUPPORTING("supporting", "شرح داعم للموضوع"),
  UNMATCHED("unmatched", "غير مطابق");

  companion object {
    fun fromKey(raw: String?): VideoMatchLevel =
      entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: SUPPORTING
  }
}

enum class VideoRole(val key: String, val labelAr: String) {
  PRIMARY_EXPLANATION("primary", "الشرح الأساسي"),
  EXTRA_EXPLANATION("extra", "شرح إضافي"),
  EXERCISES("exercises", "حل التدريبات"),
  REVIEW("review", "مراجعة الدرس");

  companion object {
    fun fromKey(raw: String?): VideoRole =
      entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: PRIMARY_EXPLANATION
  }
}

enum class PdfDocumentType(val key: String, val labelAr: String) {
  STUDENT_BOOK_PART1("student_part1", "كتاب الطالب – الجزء الأول"),
  STUDENT_BOOK_PART2("student_part2", "كتاب الطالب – الجزء الثاني"),
  ASSESSMENTS_BOOK("assessments", "كتاب التقييمات"),
  SUMMARY("summary", "ملخص"),
  WORKSHEET("worksheet", "ورقة عمل"),
  REVISION("revision", "مراجعة"),
  LESSON_FILE("lesson_file", "ملف مرتبط بالدرس");

  companion object {
    fun fromKey(raw: String?): PdfDocumentType =
      entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: STUDENT_BOOK_PART1
  }
}

enum class QuestionType(val key: String, val labelAr: String, val isObjective: Boolean) {
  MCQ("mcq", "اختيار من متعدد", true),
  TRUE_FALSE("true_false", "صح وخطأ", true),
  FILL_BLANK("fill_blank", "أكمل", false),
  EXPLAIN_WHY("explain_why", "علل", false),
  COMPARE("compare", "قارن", false),
  EXPLAIN("explain", "اشرح", false),
  NUMERIC_PROBLEM("numeric", "مسألة حسابية", false),
  APPLIED("applied", "سؤال تطبيقي", false),
  ESSAY("essay", "سؤال مقالي", false),
  CASE_ANALYSIS("case_analysis", "تحليل حالة", false),
  CODING("coding", "سؤال برمجي", false),
  DIAGRAM_TABLE("diagram_table", "رسم وجدول", false);

  companion object {
    fun fromKey(raw: String?): QuestionType =
      entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MCQ
  }
}

enum class LessonStudyStatus(val key: String, val labelAr: String) {
  NOT_STARTED("not_started", "لم يبدأ"),
  IN_PROGRESS("in_progress", "قيد الدراسة"),
  COMPLETED("completed", "مكتمل"),
}

enum class LessonContentStage(val key: String, val labelAr: String) {
  NOT_STARTED("NOT_STARTED", "لم يبدأ"),
  IN_PROGRESS("IN_PROGRESS", "قيد الإعداد"),
  CONTENT_ADDED("CONTENT_ADDED", "محتوى مضاف"),
  ACADEMIC_REVIEW("ACADEMIC_REVIEW", "مراجعة أكاديمية"),
  VERIFIED("VERIFIED", "موثّق"),
  BLOCKED("BLOCKED", "معلّق");

  companion object {
    fun fromKey(raw: String?): LessonContentStage =
      entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: ACADEMIC_REVIEW
  }
}

@Immutable
data class CurriculumSourceRef(
  val title: String,
  val url: String,
  val priority: Int = 1,
  val verifiedDate: String? = null,
  val note: String = "",
)

@Immutable
data class CurriculumVideo(
  val videoId: String,
  val title: String,
  val channelName: String,
  val teacherName: String = "",
  val url: String,
  val youtubeId: String? = null,
  val durationText: String? = null,
  val role: VideoRole = VideoRole.PRIMARY_EXPLANATION,
  val matchLevel: VideoMatchLevel = VideoMatchLevel.SUPPORTING,
  val isAvailable: Boolean = true,
  val requiresInternet: Boolean = true,
)

@Immutable
data class CurriculumPdfAsset(
  val assetId: String,
  val subjectId: String,
  val title: String,
  val documentType: PdfDocumentType,
  val language: String = "العربية",
  val sourceUrl: String,
  val isDirectPdf: Boolean = false,
  val sourceName: String = "المكتبة الإلكترونية لوزارة التربية والتعليم المصرية",
  val fileSizeBytes: Long? = null,
  val versionTag: String = "2026-2027",
  val lastUpdated: String? = null,
  val verificationStatus: BookVerificationStatus = BookVerificationStatus.LINK_FOUND_ONLY,
  val notes: String = "",
)

@Immutable
data class CurriculumTerm(
  val term: String,
  val definition: String,
  val englishTerm: String = "",
  val simpleExplanation: String = "",
  val example: String = "",
  val relatedTerms: List<String> = emptyList(),
)

@Immutable
data class CurriculumFormula(
  val title: String = "",
  val formula: String,
  val meaning: String = "",
  val symbolsAndUnits: List<String> = emptyList(),
  val whenToUse: String = "",
  val conditions: String = "",
  val derivation: String = "",
  val commonMistake: String = "",
)

@Immutable
data class CurriculumWorkedProblem(
  val title: String,
  val givens: List<String> = emptyList(),
  val required: String = "",
  val formula: String = "",
  val formulaReason: String = "",
  val substitution: String = "",
  val steps: List<String> = emptyList(),
  val finalAnswer: String = "",
  val unit: String = "",
  val sanityCheck: String = "",
  val difficulty: String = "متوسط",
)

@Immutable
data class CurriculumExperiment(
  val title: String,
  val goal: String = "",
  val tools: List<String> = emptyList(),
  val steps: List<String> = emptyList(),
  val observation: String = "",
  val result: String = "",
)

@Immutable
data class CurriculumTimelineEvent(
  val dateText: String,
  val event: String,
  val people: List<String> = emptyList(),
  val place: String = "",
  val causes: String = "",
  val results: String = "",
  val beforeAndAfter: String = "",
)

@Immutable
data class CurriculumPlace(
  val name: String,
  val type: String = "",
  val significance: String = "",
)

@Immutable
data class CurriculumPerson(
  val name: String,
  val period: String = "",
  val role: String = "",
  val achievements: String = "",
  val impact: String = "",
)

@Immutable
data class CurriculumComparisonTable(
  val title: String,
  val headers: List<String> = emptyList(),
  val rows: List<List<String>> = emptyList(),
)

@Immutable
data class CurriculumDiagramInfo(
  val title: String,
  val caption: String = "",
  val elements: List<String> = emptyList(),
)

@Immutable
data class LessonCompletenessReport(
  val percent: Int,
  val hasTextbookSource: Boolean,
  val hasSummaryLevel: Boolean,
  val hasDetailedExplanation: Boolean,
  val hasKeyTerms: Boolean,
  val hasKeyInfo: Boolean,
  val hasExamplesOrProblems: Boolean,
  val hasQuestions: Boolean,
  val qualityStatusLabelAr: String,
  val missingItemsAr: List<String>,
)

@Immutable
data class CurriculumExample(
  val title: String,
  val problem: String,
  val steps: List<String>,
  val finalAnswer: String,
  val isRealLife: Boolean = false,
)

@Immutable
data class CurriculumSection(
  val heading: String,
  val body: String,
  val isOfficialDistinction: Boolean = false,
)

@Immutable
data class CurriculumQuestion(
  val questionId: String,
  val lessonId: String,
  val type: QuestionType,
  val prompt: String,
  val options: List<String> = emptyList(),
  val correctOptionIndex: Int? = null,
  val modelAnswer: String,
  val explanation: String,
  val wrongOptionReasons: Map<Int, String> = emptyMap(),
  val difficulty: String = "متوسط",
  val skillMeasured: String = "",
  val marks: Int = 1,
  val sourceRef: String = "تأليف أصلي لمنصة دروسي (2026–2027)",
  val stageTag: String = "lesson_quiz",
)

@Immutable
data class CurriculumLesson(
  val lessonId: String,
  val subjectId: String,
  val partNumber: Int,
  val partTitle: String,
  val unitId: String,
  val unitTitle: String,
  val orderIndex: Int,
  val title: String,
  val pageStart: Int? = null,
  val pageEnd: Int? = null,
  val contentStatus: BookVerificationStatus = BookVerificationStatus.CONTENT_REVIEWED,
  val objectives: List<String> = emptyList(),
  val prerequisites: List<String> = emptyList(),
  val intro: String = "",
  val explanationSections: List<CurriculumSection> = emptyList(),
  val keyTerms: List<CurriculumTerm> = emptyList(),
  val examples: List<CurriculumExample> = emptyList(),
  val formulasOrRules: List<String> = emptyList(),
  val commonMistakes: List<String> = emptyList(),
  val summaryPoints: List<String> = emptyList(),
  val memorizePoints: List<String> = emptyList(),
  val quickCheckQuestions: List<String> = emptyList(),
  val videos: List<CurriculumVideo> = emptyList(),
  val suggestedVideoSearchQuery: String = "",
  val linkedPdfIds: List<String> = emptyList(),
  val questions: List<CurriculumQuestion> = emptyList(),
  val sources: List<CurriculumSourceRef> = emptyList(),
  val lastVerified: String? = null,
  val editorialNote: String = "",
  val estimatedMinutes: Int = 20,
  val codeSnippet: String? = null,
  val codeLanguage: String? = null,
  val contentStage: LessonContentStage = LessonContentStage.ACADEMIC_REVIEW,
  val textbookSource: String = "",
  val textbookContentStatus: String = "",
  val summarySource: String = "",
  val summaryContentStatus: String = "",
  val summarySections: List<CurriculumSection> = emptyList(),
  val formulas: List<CurriculumFormula> = emptyList(),
  val workedProblems: List<CurriculumWorkedProblem> = emptyList(),
  val experiments: List<CurriculumExperiment> = emptyList(),
  val timelineEvents: List<CurriculumTimelineEvent> = emptyList(),
  val places: List<CurriculumPlace> = emptyList(),
  val people: List<CurriculumPerson> = emptyList(),
  val comparisons: List<CurriculumComparisonTable> = emptyList(),
  val diagrams: List<CurriculumDiagramInfo> = emptyList(),
  val finalReviewPoints: List<String> = emptyList(),
  val examTips: List<String> = emptyList(),
) {
  /**
   * Computes an honest structural completeness report for the lesson.
   * Never auto-promotes contentStage to VERIFIED; that requires explicit human/academic review.
   */
  fun completenessReport(subjectHasDirectPdf: Boolean): LessonCompletenessReport {
    val hasTextbook = textbookSource.isNotBlank() || linkedPdfIds.isNotEmpty() || subjectHasDirectPdf || pageStart != null
    val hasSummary = summarySections.isNotEmpty() || summaryPoints.isNotEmpty()
    val hasExplanation = explanationSections.size >= 2 || (explanationSections.isNotEmpty() && explanationSections.sumOf { it.body.length } >= 250)
    val hasTerms = keyTerms.isNotEmpty()
    val hasKeyInfo =
      objectives.isNotEmpty() ||
        memorizePoints.isNotEmpty() ||
        commonMistakes.isNotEmpty() ||
        timelineEvents.isNotEmpty() ||
        places.isNotEmpty() ||
        people.isNotEmpty() ||
        comparisons.isNotEmpty()
    val hasExamples = examples.isNotEmpty() || workedProblems.isNotEmpty() || experiments.isNotEmpty() || formulas.isNotEmpty()
    val hasQuiz = questions.size >= 3

    val checks = listOf(hasTextbook, hasSummary, hasExplanation, hasTerms, hasKeyInfo, hasExamples, hasQuiz)
    val pct = (checks.count { it } * 100) / checks.size
    val missing = buildList {
      if (!hasTextbook) add("مصدر الكتاب المدرسي الرسمي")
      if (!hasSummary) add("الملخص الدراسي المنفصل")
      if (!hasExplanation) add("شرح تفصيلي كافٍ")
      if (!hasTerms) add("المصطلحات والتعريفات")
      if (!hasKeyInfo) add("أهم النقاط/الأحداث/المقارنات")
      if (!hasExamples) add("الأمثلة أو المسائل أو التجارب")
      if (!hasQuiz) add("تدريبات كافية (3 أسئلة على الأقل)")
    }
    val statusLabel =
      when {
        !hasTextbook -> "SOURCE_MISSING • مصدر الكتاب ناقص"
        contentStage == LessonContentStage.VERIFIED && missing.isEmpty() -> "VERIFIED • موثّق بالكامل"
        missing.isNotEmpty() -> "CONTENT_INCOMPLETE • محتوى غير مكتمل"
        contentStage == LessonContentStage.CONTENT_ADDED -> "READY_FOR_APPROVAL • جاهز للاعتماد"
        else -> "ACADEMIC_REVIEW • قيد المراجعة العلمية"
      }
    return LessonCompletenessReport(
      percent = pct,
      hasTextbookSource = hasTextbook,
      hasSummaryLevel = hasSummary,
      hasDetailedExplanation = hasExplanation,
      hasKeyTerms = hasTerms,
      hasKeyInfo = hasKeyInfo,
      hasExamplesOrProblems = hasExamples,
      hasQuestions = hasQuiz,
      qualityStatusLabelAr = statusLabel,
      missingItemsAr = missing,
    )
  }
}

@Immutable
data class CurriculumUnit(
  val unitId: String,
  val title: String,
  val orderIndex: Int,
  val lessons: List<CurriculumLesson>,
)

@Immutable
data class CurriculumPart(
  val partNumber: Int,
  val title: String,
  val units: List<CurriculumUnit>,
)

@Immutable
data class CurriculumSubject(
  val subjectId: String,
  val titleAr: String,
  val subtitleAr: String,
  val track: BacTrackId,
  val isMandatoryInTrack: Boolean,
  val isExcludedFromTotal: Boolean = false,
  val maxGrade: Int = 100,
  val availableLanguages: List<String> = listOf("العربية"),
  val colorHex: Long = 0xFF1247A8,
  val verificationStatus: BookVerificationStatus = BookVerificationStatus.COVER_VERIFIED,
  val verificationNote: String = "",
  val parts: List<CurriculumPart> = emptyList(),
  val pdfAssets: List<CurriculumPdfAsset> = emptyList(),
  val sources: List<CurriculumSourceRef> = emptyList(),
) {
  val allLessons: List<CurriculumLesson>
    get() = parts.flatMap { p -> p.units.flatMap { u -> u.lessons } }
}

@Immutable
data class CurriculumCatalogPayload(
  val schemaVersion: Int,
  val academicYear: String,
  val gradeLabelAr: String,
  val generatedAt: String,
  val editorialDisclaimerAr: String,
  val subjects: List<CurriculumSubject>,
) {
  val allLessons: List<CurriculumLesson>
    get() = subjects.flatMap { it.allLessons }

  val allPdfAssets: List<CurriculumPdfAsset>
    get() = subjects.flatMap { it.pdfAssets }
}

@Immutable
data class LessonProgressRecord(
  val lessonId: String,
  val videoWatched: Boolean = false,
  val explanationRead: Boolean = false,
  val exercisesDone: Boolean = false,
  val quizCompleted: Boolean = false,
  val bestQuizScorePercent: Int = 0,
  val attemptsCount: Int = 0,
  val lastUpdatedMillis: Long = 0L,
) {
  val status: LessonStudyStatus
    get() =
      when {
        // Watching video alone must NOT mark the lesson completed
        explanationRead && (exercisesDone || quizCompleted) -> LessonStudyStatus.COMPLETED
        videoWatched || explanationRead || exercisesDone || quizCompleted -> LessonStudyStatus.IN_PROGRESS
        else -> LessonStudyStatus.NOT_STARTED
      }

  val progressPercent: Int
    get() = progressPercentFor(hasVideos = true)

  fun progressPercentFor(hasVideos: Boolean): Int {
    var pts = 0
    if (hasVideos) {
      if (videoWatched) pts += 25
      if (explanationRead) pts += 35
      if (exercisesDone || quizCompleted) pts += 40
    } else {
      if (explanationRead) pts += 45
      if (exercisesDone || quizCompleted) pts += 55
    }
    return pts.coerceIn(0, 100)
  }
}

@Immutable
data class CurriculumPdfBookmark(
  val assetId: String,
  val lastPage: Int = 0,
  val bookmarkedPages: Set<Int> = emptySet(),
  val pageNotes: Map<Int, String> = emptyMap(),
  val updatedAtMillis: Long = 0L,
)

@Immutable
data class StudentCurriculumProgress(
  val selectedTrack: BacTrackId = BacTrackId.ENGINEERING,
  val selectedSpecializationSubjectId: String = "programming_ai",
  val lessons: Map<String, LessonProgressRecord> = emptyMap(),
  val videoPositionsSeconds: Map<String, Int> = emptyMap(),
  val weakQuestionIds: Set<String> = emptySet(),
  val bookmarkedLessonIds: Set<String> = emptySet(),
  val readingFontScale: Float = 1.0f,
  val nightReadingMode: Boolean = false,
  val lessonScrollPositions: Map<String, Int> = emptyMap(),
  val pdfBookmarks: Map<String, CurriculumPdfBookmark> = emptyMap(),
  val personalNotes: Map<String, String> = emptyMap(),
  val lastOpenedLessonId: String? = null,
  val lastSyncedMillis: Long = 0L,
)

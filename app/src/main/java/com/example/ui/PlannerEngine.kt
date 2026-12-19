package com.example.ui

import com.example.data.LessonWithSubject
import com.example.data.StudyWeekDay
import com.example.data.SubjectWithLessons
import java.util.Calendar

enum class PlanningHorizon(val labelAr: String, val daysCount: Int) {
  DAILY("اليوم والغد", 2),
  WEEKLY("الأسبوعي الذكي", 7),
  MONTHLY("الشهري (30 يوماً)", 30),
}

enum class NextBestActionType {
  URGENT_EXAM_RESCUE,
  DUE_FLASHCARDS,
  UNRESOLVED_ERRORS,
  START_FOCUS_LESSON,
  ADD_FIRST_LESSONS,
}

data class NextBestAction(
  val type: NextBestActionType,
  val titleAr: String,
  val subtitleAr: String,
  val ctaLabelAr: String,
  val subjectId: Long? = null,
  val lessonWithSubject: LessonWithSubject? = null,
)

object PlannerEngine {
  fun buildSchedule(
    pending: List<LessonWithSubject>,
    hoursPerDay: Int,
    restWeekDaysSet: Set<Int> = emptySet(),
    horizon: PlanningHorizon = PlanningHorizon.WEEKLY,
    todayIndex: Int = StudyWeekDay.today().index,
  ): List<SmartDayPlan> {
    if (pending.isEmpty()) return emptyList()
    val dailyBudgetMinutes = (hoursPerDay.coerceIn(1, 12) * 60)
    val effectiveRestDays = if (restWeekDaysSet.size >= 7) emptySet() else restWeekDaysSet
    val plans = mutableListOf<SmartDayPlan>()
    var queue = pending
    var offset = 0

    while (queue.isNotEmpty() && offset < horizon.daysCount) {
      val dayOfWeekIdx = (todayIndex + offset) % 7
      val weekDay = StudyWeekDay.fromIndex(dayOfWeekIdx)
      val baseLabel =
        when (offset) {
          0 -> "اليوم (${weekDay.labelAr})"
          1 -> "بكرة (${weekDay.labelAr})"
          2 -> "بعد يومين (${weekDay.labelAr})"
          else -> "${weekDay.labelAr} • يوم ${offset + 1}"
        }

      if (dayOfWeekIdx in effectiveRestDays) {
        plans.add(
          SmartDayPlan(
            dayOffset = offset,
            labelAr = "$baseLabel — يوم راحة",
            lessons = emptyList(),
            totalMinutes = 0,
            isRestDay = true,
          )
        )
        offset++
        continue
      }

      val todayBucket = mutableListOf<LessonWithSubject>()
      var usedMinutes = 0
      val remaining = mutableListOf<LessonWithSubject>()
      for (item in queue) {
        val mins = item.lesson.estimatedMinutes.coerceAtLeast(15)
        if (todayBucket.isEmpty() || usedMinutes + mins <= dailyBudgetMinutes) {
          todayBucket.add(item)
          usedMinutes += mins
        } else {
          remaining.add(item)
        }
      }
      plans.add(
        SmartDayPlan(
          dayOffset = offset,
          labelAr = baseLabel,
          lessons = todayBucket,
          totalMinutes = usedMinutes,
          isRestDay = false,
        )
      )
      queue = remaining
      offset++
    }
    return plans
  }

  fun recommendNextBestAction(
    pendingLessons: List<LessonWithSubject>,
    upcomingExams: List<SubjectWithLessons>,
    dueFlashcardsCount: Int,
    unresolvedErrorsCount: Int,
    errorLogSubjectId: Long?,
    flashcardSubjectId: Long?,
  ): NextBestAction {
    val urgentExam =
      upcomingExams.firstOrNull { group ->
        val days = group.subject.daysUntilExam() ?: 99
        days in 0..3 && group.pendingCount > 0
      }
    if (urgentExam != null) {
      val days = urgentExam.subject.daysUntilExam() ?: 0
      return NextBestAction(
        type = NextBestActionType.URGENT_EXAM_RESCUE,
        titleAr = "امتحان ${urgentExam.subject.name} خلال ${if (days == 0) "اليوم" else "$days أيام"}",
        subtitleAr = "فعّل خطة إنقاذ الامتحان الآن لترتيب الدروس الحرجة واختصار وقت المراجعة.",
        ctaLabelAr = "خطة الإنقاذ",
        subjectId = urgentExam.subject.id,
      )
    }

    if (dueFlashcardsCount >= 5) {
      return NextBestAction(
        type = NextBestActionType.DUE_FLASHCARDS,
        titleAr = "عندك $dueFlashcardsCount بطاقة مراجعة مستحقة",
        subtitleAr = "جلسة مراجعة متباعدة من 5 دقائق الآن تثبت القوانين والمصطلحات قبل ما تنساها.",
        ctaLabelAr = "راجع الآن",
        subjectId = flashcardSubjectId,
      )
    }

    if (unresolvedErrorsCount >= 3) {
      return NextBestAction(
        type = NextBestActionType.UNRESOLVED_ERRORS,
        titleAr = "$unresolvedErrorsCount أخطاء تنتظر إعادة الاختبار",
        subtitleAr = "مراجعة دفتر الأخطاء ترفع درجاتك أسرع من قراءة دروس جديدة.",
        ctaLabelAr = "اختبر أخطائي",
        subjectId = errorLogSubjectId,
      )
    }

    val topLesson = pendingLessons.firstOrNull()
    if (topLesson != null) {
      return NextBestAction(
        type = NextBestActionType.START_FOCUS_LESSON,
        titleAr = "خطوتك القادمة: ${topLesson.lesson.title}",
        subtitleAr = "في مادة ${topLesson.subject.name} • تقدير ${topLesson.lesson.estimatedMinutes} دقيقة لرفع تقدمك اليوم.",
        ctaLabelAr = "ابدأ جلسة التركيز",
        subjectId = topLesson.subject.id,
        lessonWithSubject = topLesson,
      )
    }

    return NextBestAction(
      type = NextBestActionType.ADD_FIRST_LESSONS,
      titleAr = "رحلتك جاهزة — أضف أول دروسك أو ملزمتك",
      subtitleAr = "ارفع ملف PDF ليقوم المساعد باستخراج الدروس والبطاقات تلقائياً.",
      ctaLabelAr = "اذهب للمواد",
    )
  }

  fun currentWeekDayIndex(): Int {
    val calDay = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    return StudyWeekDay.entries.firstOrNull { it.calendarDayOfWeek == calDay }?.index ?: 0
  }
}

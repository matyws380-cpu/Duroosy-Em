package com.example.community

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class CommunityStatus(val key: String, val labelAr: String) {
  NEW("NEW", "جديد"),
  REVIEWING("REVIEWING", "قيد المراجعة"),
  PLANNED("PLANNED", "مخطط للتنفيذ"),
  IN_PROGRESS("IN_PROGRESS", "جارٍ التنفيذ"),
  DONE("DONE", "تم التنفيذ"),
  WONT_FIX("WONT_FIX", "لن يتم التنفيذ");

  companion object {
    fun fromKey(key: String?): CommunityStatus =
      entries.firstOrNull { it.key == key } ?: NEW
  }
}

enum class AppSectionCategory(val labelAr: String) {
  GENERAL("عام"),
  HOME("الرئيسية"),
  SUBJECTS("المواد والدروس"),
  PLANNER("الجدول والخطة"),
  TUTOR("المساعد الذكي"),
  EXAMS("الامتحانات"),
  LIBRARY("المكتبة وPDF"),
  UPDATES("التحديثات"),
}

enum class BugCategory(val labelAr: String) {
  CRASH("تعطل مفاجئ"),
  UI("مشكلة تصميم أو خط"),
  AI_TUTOR("المساعد الذكي"),
  PDF_FILES("الملازم وPDF"),
  NOTIFICATIONS("الإشعارات"),
  UPDATES("نظام التحديث"),
  OTHER("أخرى"),
}

@Keep
@IgnoreExtraProperties
data class AppRating(
  @DocumentId val id: String = "",
  val authorUid: String = "",
  val authorDisplayName: String = "",
  val stars: Int = 5,
  val section: String = "عام",
  val comment: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CommunityOpinion(
  @DocumentId val id: String = "",
  val authorUid: String = "",
  val authorDisplayName: String = "",
  val likedText: String = "",
  val dislikedText: String = "",
  val improvementText: String = "",
  val section: String = "عام",
  val likesCount: Long = 0L,
  val commentsCount: Long = 0L,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OpinionComment(
  @DocumentId val id: String = "",
  val authorUid: String = "",
  val authorDisplayName: String = "",
  val text: String = "",
  val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FeatureSuggestion(
  @DocumentId val id: String = "",
  val authorUid: String = "",
  val authorDisplayName: String = "",
  val title: String = "",
  val description: String = "",
  val section: String = "عام",
  val votesCount: Long = 0L,
  val status: String = CommunityStatus.NEW.key,
  val adminReply: String = "",
  val mergedIntoId: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  val statusEnum: CommunityStatus
    get() = CommunityStatus.fromKey(status)
}

@Keep
@IgnoreExtraProperties
data class BugReport(
  @DocumentId val id: String = "",
  val authorUid: String = "",
  val referenceCode: String = "",
  val category: String = BugCategory.OTHER.labelAr,
  val description: String = "",
  val appVersion: String = "",
  val deviceModel: String = "",
  val androidVersion: String = "",
  val attachmentNote: String = "",
  val status: String = CommunityStatus.NEW.key,
  val adminReply: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  val statusEnum: CommunityStatus
    get() = CommunityStatus.fromKey(status)
}

@Keep
@IgnoreExtraProperties
data class ContentReport(
  @DocumentId val id: String = "",
  val reporterUid: String = "",
  val targetType: String = "OPINION",
  val targetId: String = "",
  val parentId: String = "",
  val reason: String = "",
  val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserNotificationItem(
  @DocumentId val id: String = "",
  val title: String = "",
  val message: String = "",
  val status: String = CommunityStatus.NEW.key,
  val read: Boolean = false,
  val createdAt: Timestamp? = null,
)

data class CommunityRatingSummary(
  val averageStars: Double = 0.0,
  val totalCount: Int = 0,
  val myRating: AppRating? = null,
)

data class PagedResult<T>(
  val items: List<T>,
  val hasMore: Boolean,
)

object CommunityValidation {
  fun sanitizeDisplayName(raw: String): String = raw.trim().ifBlank { "طالب دروسي" }.take(60)

  fun generateBugReferenceCode(nowMillis: Long = System.currentTimeMillis()): String {
    val tail = (nowMillis % 1_000_000L).toString().padStart(6, '0')
    return "DR-$tail"
  }

  fun isRateLimitExceeded(lastPostMillis: Long, nowMillis: Long, minIntervalMillis: Long = 15_000L): Boolean =
    lastPostMillis > 0L && (nowMillis - lastPostMillis) < minIntervalMillis

  fun computeAverageRating(ratings: List<AppRating>): Double {
    if (ratings.isEmpty()) return 0.0
    return ratings.map { it.stars.coerceIn(1, 5) }.average()
  }
}

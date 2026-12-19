package com.example.community

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommunityRepository(private val context: Context) {

  private val db: FirebaseFirestore by lazy {
    val databaseId = context.getString(R.string.firestore_database_id)
    FirebaseFirestore.getInstance(databaseId)
  }

  private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

  private val pageSize = 15L
  private val lastWriteMillisMap = mutableMapOf<String, Long>()

  private var lastOpinionCursor: DocumentSnapshot? = null
  private var lastSuggestionCursor: DocumentSnapshot? = null

  private fun requireUid(): String =
    auth.currentUser?.uid ?: throw IllegalStateException("يرجى تسجيل الدخول بحساب Google أولاً.")

  private fun checkRateLimit(actionKey: String) {
    val now = System.currentTimeMillis()
    val prev = lastWriteMillisMap[actionKey] ?: 0L
    if (CommunityValidation.isRateLimitExceeded(prev, now)) {
      throw IllegalStateException("يرجى الانتظار بضع ثوانٍ قبل إرسال مشاركة جديدة.")
    }
    lastWriteMillisMap[actionKey] = now
  }

  /**
   * Verifies admin permission server-side via `/admins/{uid}` existence check
   * (plus verified bootstrap email matching firestore.rules). Never relies on UI hiding alone.
   */
  suspend fun checkIsAdmin(): Boolean {
    val user = auth.currentUser ?: return false
    if (user.email.equals("matyws380@gmail.com", ignoreCase = true) && user.isEmailVerified) {
      return true
    }
    return runCatching {
      val doc = db.collection("admins").document(user.uid).get().await()
      doc.exists()
    }.getOrDefault(false)
  }

  // --- App Ratings ---
  suspend fun fetchRatingsSummary(): Result<CommunityRatingSummary> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
    return try {
      val snap =
        db.collection("app_ratings")
          .orderBy("updatedAt", Query.Direction.DESCENDING)
          .limit(100)
          .get()
          .await()
      val ratings =
        snap.documents.mapNotNull { doc ->
          doc.toObject(AppRating::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
      val mine =
        ratings.firstOrNull { it.authorUid == uid }
          ?: db.collection("app_ratings").document(uid).get().await()
            .toObject(AppRating::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      Result.success(
        CommunityRatingSummary(
          averageStars = CommunityValidation.computeAverageRating(ratings),
          totalCount = ratings.size,
          myRating = mine,
        )
      )
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.LIST, "app_ratings")))
    }
  }

  suspend fun submitOrUpdateRating(
    displayName: String,
    stars: Int,
    section: String,
    comment: String,
  ): Result<Unit> {
    val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
    val cleanStars = stars.coerceIn(1, 5)
    val cleanName = CommunityValidation.sanitizeDisplayName(displayName)
    val cleanComment = comment.trim().take(600)
    val cleanSection = section.trim().take(40)
    val ref = db.collection("app_ratings").document(uid)
    return try {
      db.runTransaction { tx ->
        val existing = tx.get(ref)
        if (existing.exists()) {
          tx.update(
            ref,
            mapOf(
              "authorDisplayName" to cleanName,
              "stars" to cleanStars,
              "section" to cleanSection,
              "comment" to cleanComment,
              "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null },
          )
        } else {
          tx.set(
            ref,
            mapOf(
              "authorUid" to uid,
              "authorDisplayName" to cleanName,
              "stars" to cleanStars,
              "section" to cleanSection,
              "comment" to cleanComment,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null },
          )
        }
      }.await()
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.WRITE, "app_ratings/$uid")))
    }
  }

  // --- Community Opinions ---
  suspend fun fetchOpinions(resetPagination: Boolean, sortByActivity: Boolean): Result<PagedResult<CommunityOpinion>> {
    return try {
      if (resetPagination) lastOpinionCursor = null
      var query =
        db.collection("community_opinions")
          .orderBy(if (sortByActivity) "likesCount" else "createdAt", Query.Direction.DESCENDING)
          .limit(pageSize)
      val cursor = lastOpinionCursor
      if (!resetPagination && cursor != null) {
        query = query.startAfter(cursor)
      }
      val snap = query.get().await()
      lastOpinionCursor = snap.documents.lastOrNull()
      val items =
        snap.documents.mapNotNull {
          it.toObject(CommunityOpinion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
      Result.success(PagedResult(items, snap.size().toLong() >= pageSize))
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.LIST, "community_opinions")))
    }
  }

  suspend fun postOpinion(
    displayName: String,
    liked: String,
    disliked: String,
    improvement: String,
    section: String,
  ): Result<String> {
    val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
    val cleanLiked = liked.trim().take(600)
    val cleanDisliked = disliked.trim().take(600)
    val cleanImp = improvement.trim().take(600)
    if (cleanLiked.isEmpty() && cleanDisliked.isEmpty() && cleanImp.isEmpty()) {
      return Result.failure(IllegalArgumentException("اكتب ملاحظة واحدة على الأقل قبل الإرسال."))
    }
    return try {
      checkRateLimit("opinion")
      val data =
        mapOf(
          "authorUid" to uid,
          "authorDisplayName" to CommunityValidation.sanitizeDisplayName(displayName),
          "likedText" to cleanLiked,
          "dislikedText" to cleanDisliked,
          "improvementText" to cleanImp,
          "section" to section.trim().take(40),
          "likesCount" to 0L,
          "commentsCount" to 0L,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
      val ref = db.collection("community_opinions").add(data).await()
      Result.success(ref.id)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.CREATE, "community_opinions")))
    }
  }

  suspend fun toggleOpinionLike(opinionId: String): Result<Boolean> {
    val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
    val parentRef = db.collection("community_opinions").document(opinionId)
    val likeRef = parentRef.collection("likes").document(uid)
    return try {
      val nowLiked =
        db.runTransaction { tx ->
          val parent = tx.get(parentRef)
          val currentCount = parent.getLong("likesCount") ?: 0L
          val existingLike = tx.get(likeRef)
          if (existingLike.exists()) {
            tx.delete(likeRef)
            tx.update(parentRef, "likesCount", (currentCount - 1L).coerceAtLeast(0L))
            false
          } else {
            tx.set(likeRef, mapOf("userUid" to uid, "createdAt" to FieldValue.serverTimestamp()))
            tx.update(parentRef, "likesCount", currentCount + 1L)
            true
          }
        }.await()
      Result.success(nowLiked)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, "community_opinions/$opinionId/likes")))
    }
  }

  suspend fun fetchOpinionComments(opinionId: String): Result<List<OpinionComment>> {
    return try {
      val snap =
        db.collection("community_opinions").document(opinionId)
          .collection("comments")
          .orderBy("createdAt", Query.Direction.ASCENDING)
          .limit(50)
          .get()
          .await()
      val items =
        snap.documents.mapNotNull {
          it.toObject(OpinionComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
      Result.success(items)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.LIST, "community_opinions/$opinionId/comments")))
    }
  }

  suspend fun addOpinionComment(opinionId: String, displayName: String, text: String): Result<Unit> {
    val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
    val cleanText = text.trim().take(500)
    if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("اكتب تعليقاً أولاً."))
    val parentRef = db.collection("community_opinions").document(opinionId)
    val commentRef = parentRef.collection("comments").document()
    return try {
      checkRateLimit("comment")
      db.runTransaction { tx ->
        val parent = tx.get(parentRef)
        val count = parent.getLong("commentsCount") ?: 0L
        tx.set(
          commentRef,
          mapOf(
            "authorUid" to uid,
            "authorDisplayName" to CommunityValidation.sanitizeDisplayName(displayName),
            "text" to cleanText,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(parentRef, "commentsCount", count + 1L)
      }.await()
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.CREATE, "community_opinions/$opinionId/comments")))
    }
  }

  suspend fun deleteOpinion(opinionId: String): Result<Unit> {
    return try {
      db.collection("community_opinions").document(opinionId).delete().await()
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.DELETE, "community_opinions/$opinionId")))
    }
  }

  suspend fun deleteComment(opinionId: String, commentId: String): Result<Unit> {
    val parentRef = db.collection("community_opinions").document(opinionId)
    val commentRef = parentRef.collection("comments").document(commentId)
    return try {
      db.runTransaction { tx ->
        val parent = tx.get(parentRef)
        val count = parent.getLong("commentsCount") ?: 0L
        tx.delete(commentRef)
        tx.update(parentRef, "commentsCount", (count - 1L).coerceAtLeast(0L))
      }.await()
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.DELETE, "community_opinions/$opinionId/comments/$commentId")))
    }
  }

  // --- Feature Suggestions ---
  suspend fun fetchSuggestions(resetPagination: Boolean, sortByVotes: Boolean = true): Result<PagedResult<FeatureSuggestion>> {
    return try {
      if (resetPagination) lastSuggestionCursor = null
      var query =
        db.collection("feature_suggestions")
          .orderBy(if (sortByVotes) "votesCount" else "createdAt", Query.Direction.DESCENDING)
          .limit(pageSize)
      val cursor = lastSuggestionCursor
      if (!resetPagination && cursor != null) {
        query = query.startAfter(cursor)
      }
      val snap = query.get().await()
      lastSuggestionCursor = snap.documents.lastOrNull()
      val items =
        snap.documents.mapNotNull {
          it.toObject(FeatureSuggestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
      Result.success(PagedResult(items, snap.size().toLong() >= pageSize))
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.LIST, "feature_suggestions")))
    }
  }

  suspend fun submitSuggestion(
    displayName: String,
    title: String,
    description: String,
    section: String,
  ): Result<String> {
    val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
    val cleanTitle = title.trim().take(120)
    val cleanDesc = description.trim().take(1200)
    if (cleanTitle.isEmpty() || cleanDesc.isEmpty()) {
      return Result.failure(IllegalArgumentException("يرجى كتابة عنوان ووصف الاقتراح."))
    }
    return try {
      checkRateLimit("suggestion")
      val ref =
        db.collection("feature_suggestions")
          .add(
            mapOf(
              "authorUid" to uid,
              "authorDisplayName" to CommunityValidation.sanitizeDisplayName(displayName),
              "title" to cleanTitle,
              "description" to cleanDesc,
              "section" to section.trim().take(40),
              "votesCount" to 0L,
              "status" to CommunityStatus.NEW.key,
              "adminReply" to "",
              "mergedIntoId" to "",
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
      Result.success(ref.id)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.CREATE, "feature_suggestions")))
    }
  }

  suspend fun toggleSuggestionVote(suggestionId: String): Result<Boolean> {
    val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
    val parentRef = db.collection("feature_suggestions").document(suggestionId)
    val voteRef = parentRef.collection("votes").document(uid)
    return try {
      val nowVoted =
        db.runTransaction { tx ->
          val parent = tx.get(parentRef)
          val count = parent.getLong("votesCount") ?: 0L
          val existing = tx.get(voteRef)
          if (existing.exists()) {
            tx.delete(voteRef)
            tx.update(parentRef, "votesCount", (count - 1L).coerceAtLeast(0L))
            false
          } else {
            tx.set(voteRef, mapOf("userUid" to uid, "createdAt" to FieldValue.serverTimestamp()))
            tx.update(parentRef, "votesCount", count + 1L)
            true
          }
        }.await()
      Result.success(nowVoted)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, "feature_suggestions/$suggestionId/votes")))
    }
  }

  suspend fun fetchMyVotedSuggestionIds(suggestionIds: List<String>): Set<String> {
    val uid = auth.currentUser?.uid ?: return emptySet()
    val result = mutableSetOf<String>()
    suggestionIds.forEach { sid ->
      runCatching {
        if (db.collection("feature_suggestions").document(sid).collection("votes").document(uid).get().await().exists()) {
          result.add(sid)
        }
      }
    }
    return result
  }

  // --- Bug Reports ---
  suspend fun submitBugReport(
    category: String,
    description: String,
    includeDeviceInfo: Boolean,
    attachmentNote: String,
  ): Result<String> {
    val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
    val cleanDesc = description.trim().take(1500)
    if (cleanDesc.isEmpty()) {
      return Result.failure(IllegalArgumentException("يرجى وصف المشكلة قبل الإرسال."))
    }
    val refCode = CommunityValidation.generateBugReferenceCode()
    return try {
      checkRateLimit("bug_report")
      db.collection("bug_reports")
        .add(
          mapOf(
            "authorUid" to uid,
            "referenceCode" to refCode,
            "category" to category.trim().take(60),
            "description" to cleanDesc,
            "appVersion" to BuildConfig.VERSION_NAME,
            "deviceModel" to if (includeDeviceInfo) "${Build.MANUFACTURER} ${Build.MODEL}".take(80) else "",
            "androidVersion" to if (includeDeviceInfo) "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})".take(32) else "",
            "attachmentNote" to attachmentNote.trim().take(200),
            "status" to CommunityStatus.NEW.key,
            "adminReply" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      Result.success(refCode)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.CREATE, "bug_reports")))
    }
  }

  suspend fun fetchMyBugReports(): Result<List<BugReport>> {
    val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
    return try {
      val snap =
        db.collection("bug_reports")
          .whereEqualTo("authorUid", uid)
          .orderBy("createdAt", Query.Direction.DESCENDING)
          .limit(30)
          .get()
          .await()
      val items =
        snap.documents.mapNotNull {
          it.toObject(BugReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
      Result.success(items)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.LIST, "bug_reports")))
    }
  }

  // --- Content Abuse Reporting ---
  suspend fun submitAbuseReport(targetType: String, targetId: String, parentId: String, reason: String): Result<Unit> {
    val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
    val cleanReason = reason.trim().take(400)
    if (cleanReason.isEmpty()) return Result.failure(IllegalArgumentException("يرجى توضيح سبب البلاغ."))
    return try {
      db.collection("content_reports")
        .add(
          mapOf(
            "reporterUid" to uid,
            "targetType" to targetType,
            "targetId" to targetId.take(128),
            "parentId" to parentId.take(128),
            "reason" to cleanReason,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.CREATE, "content_reports")))
    }
  }

  // --- User Status Notifications ---
  fun observeMyStatusNotifications(): Flow<List<UserNotificationItem>> {
    val uid = auth.currentUser?.uid ?: return kotlinx.coroutines.flow.flowOf(emptyList())
    return db.collection("user_notifications").document(uid)
      .collection("items")
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .limit(20)
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull {
          it.toObject(UserNotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        if (e.cause is CancellationException) throw (e.cause as CancellationException)
        handleFirestoreError(e, OperationType.LIST, "user_notifications/$uid/items")
        emit(emptyList())
      }
  }

  // --- Admin Operations (enforced server-side by firestore.rules) ---
  suspend fun fetchAllBugReportsForAdmin(): Result<List<BugReport>> {
    return try {
      val snap =
        db.collection("bug_reports")
          .orderBy("createdAt", Query.Direction.DESCENDING)
          .limit(50)
          .get()
          .await()
      Result.success(
        snap.documents.mapNotNull {
          it.toObject(BugReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
      )
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.LIST, "bug_reports(admin)")))
    }
  }

  suspend fun fetchContentReportsForAdmin(): Result<List<ContentReport>> {
    return try {
      val snap =
        db.collection("content_reports")
          .orderBy("createdAt", Query.Direction.DESCENDING)
          .limit(50)
          .get()
          .await()
      Result.success(
        snap.documents.mapNotNull {
          it.toObject(ContentReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
      )
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.LIST, "content_reports(admin)")))
    }
  }

  suspend fun adminUpdateSuggestion(
    suggestion: FeatureSuggestion,
    newStatus: CommunityStatus,
    adminReply: String,
  ): Result<Unit> {
    return try {
      db.collection("feature_suggestions").document(suggestion.id)
        .update(
          mapOf(
            "status" to newStatus.key,
            "adminReply" to adminReply.trim().take(800),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      if (suggestion.authorUid.isNotBlank()) {
        sendStatusNotification(
          userId = suggestion.authorUid,
          title = "تحديث حالة اقتراحك: ${suggestion.title.take(40)}",
          message = "أصبحت الحالة: ${newStatus.labelAr}" + if (adminReply.isNotBlank()) " — ${adminReply.take(180)}" else "",
          status = newStatus,
        )
      }
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, "feature_suggestions/${suggestion.id}")))
    }
  }

  /** Merges duplicate suggestion into targetSuggestionId while preserving combined vote count. */
  suspend fun adminMergeSuggestions(source: FeatureSuggestion, targetId: String): Result<Unit> {
    if (source.id == targetId) return Result.failure(IllegalArgumentException("لا يمكن دمج الاقتراح مع نفسه."))
    val srcRef = db.collection("feature_suggestions").document(source.id)
    val dstRef = db.collection("feature_suggestions").document(targetId)
    return try {
      db.runTransaction { tx ->
        val srcSnap = tx.get(srcRef)
        val dstSnap = tx.get(dstRef)
        val srcVotes = srcSnap.getLong("votesCount") ?: 0L
        val dstVotes = dstSnap.getLong("votesCount") ?: 0L
        tx.update(
          dstRef,
          mapOf(
            "votesCount" to (dstVotes + srcVotes),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          srcRef,
          mapOf(
            "status" to CommunityStatus.WONT_FIX.key,
            "mergedIntoId" to targetId,
            "adminReply" to "تم دمج هذا الاقتراح مع اقتراح مشابه مع الاحتفاظ بعدد الأصوات.",
            "votesCount" to 0L,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, "feature_suggestions/merge")))
    }
  }

  suspend fun adminUpdateBugReport(
    report: BugReport,
    newStatus: CommunityStatus,
    adminReply: String,
  ): Result<Unit> {
    return try {
      db.collection("bug_reports").document(report.id)
        .update(
          mapOf(
            "status" to newStatus.key,
            "adminReply" to adminReply.trim().take(800),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      if (report.authorUid.isNotBlank()) {
        sendStatusNotification(
          userId = report.authorUid,
          title = "تحديث بلاغك (${report.referenceCode})",
          message = "أصبحت الحالة: ${newStatus.labelAr}" + if (adminReply.isNotBlank()) " — ${adminReply.take(180)}" else "",
          status = newStatus,
        )
      }
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.UPDATE, "bug_reports/${report.id}")))
    }
  }

  suspend fun adminDeleteContentReport(reportId: String): Result<Unit> {
    return try {
      db.collection("content_reports").document(reportId).delete().await()
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(IllegalStateException(handleFirestoreError(e, OperationType.DELETE, "content_reports/$reportId")))
    }
  }

  private suspend fun sendStatusNotification(
    userId: String,
    title: String,
    message: String,
    status: CommunityStatus,
  ) {
    runCatching {
      db.collection("user_notifications").document(userId)
        .collection("items")
        .add(
          mapOf(
            "title" to title.take(120),
            "message" to message.take(400),
            "status" to status.key,
            "read" to false,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        ).await()
    }
  }
}

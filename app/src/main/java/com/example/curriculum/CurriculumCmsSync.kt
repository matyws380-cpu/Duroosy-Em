package com.example.curriculum

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed class CmsSyncResult {
  data class Updated(
    val versionTag: String,
    val subjectsCount: Int,
    val lessonsCount: Int,
  ) : CmsSyncResult()

  data object SkippedUnauthenticated : CmsSyncResult()

  data object NoRemoteManifest : CmsSyncResult()

  data class Failed(val messageAr: String) : CmsSyncResult()
}

/**
 * Optional read-only Firestore CMS sync for Egyptian Baccalaureate curriculum updates.
 * Strictly offline-first: bundled JSON assets remain the authoritative fallback when signed out,
 * offline, or when no remote manifest document exists.
 */
object CurriculumCmsSync {
  private const val COLLECTION_MANIFEST = "curriculum_manifest"
  private const val DOC_ACTIVE = "active"
  private const val REMOTE_OVERRIDE_FILE = "curriculum/bac_2026_2027_remote.json"

  suspend fun syncManifestIfAvailable(context: Context): CmsSyncResult =
    withContext(Dispatchers.IO) {
      val appCtx = context.applicationContext
      val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        ?: return@withContext CmsSyncResult.SkippedUnauthenticated

      if (currentUser.uid.isBlank()) {
        return@withContext CmsSyncResult.SkippedUnauthenticated
      }

      try {
        val databaseId = appCtx.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        val snapshot = db.collection(COLLECTION_MANIFEST).document(DOC_ACTIVE).get().await()
        if (!snapshot.exists()) {
          return@withContext CmsSyncResult.NoRemoteManifest
        }

        val payloadJson = snapshot.getString("payload_json").orEmpty().trim()
        if (payloadJson.isEmpty()) {
          return@withContext CmsSyncResult.Failed("النسخة السحابية لا تحتوي على بيانات منهج صالحة.")
        }

        val parsed =
          runCatching { CurriculumRepository.parseCatalogJson(payloadJson) }.getOrNull()
            ?: return@withContext CmsSyncResult.Failed("تعذر قراءة صيغة المنهج السحابي.")

        if (!isValidCatalogPayload(parsed)) {
          return@withContext CmsSyncResult.Failed("فشل التحقق من تكامل بيانات المنهج السحابي.")
        }

        val targetFile = File(appCtx.filesDir, REMOTE_OVERRIDE_FILE)
        targetFile.parentFile?.mkdirs()
        val tmpFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        tmpFile.writeText(payloadJson, Charsets.UTF_8)
        if (!tmpFile.renameTo(targetFile)) {
          tmpFile.copyTo(targetFile, overwrite = true)
          tmpFile.delete()
        }

        CurriculumRepository.loadCatalog(appCtx, forceReload = true)
        val versionTag = snapshot.getString("version_tag").orEmpty().ifBlank { parsed.generatedAt }
        CmsSyncResult.Updated(
          versionTag = versionTag,
          subjectsCount = parsed.subjects.size,
          lessonsCount = parsed.allLessons.size,
        )
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Exception) {
        CmsSyncResult.Failed("تعذر الاتصال بقاعدة البيانات السحابية حالياً؛ يستمر التطبيق بالمحتوى المحلي.")
      }
    }

  internal fun isValidCatalogPayload(payload: CurriculumCatalogPayload): Boolean {
    if (payload.subjects.isEmpty()) return false
    val subjectIds = payload.subjects.map { it.subjectId }
    if (subjectIds.size != subjectIds.toSet().size) return false
    val lessonIds = payload.allLessons.map { it.lessonId }
    if (lessonIds.size != lessonIds.toSet().size) return false
    val questionIds = payload.allLessons.flatMap { l -> l.questions.map { it.questionId } }
    if (questionIds.size != questionIds.toSet().size) return false
    return true
  }

  fun hasRemoteOverride(context: Context): Boolean =
    File(context.applicationContext.filesDir, REMOTE_OVERRIDE_FILE).exists()

  fun clearRemoteOverride(context: Context): Boolean {
    val file = File(context.applicationContext.filesDir, REMOTE_OVERRIDE_FILE)
    return if (file.exists()) file.delete() else true
  }
}

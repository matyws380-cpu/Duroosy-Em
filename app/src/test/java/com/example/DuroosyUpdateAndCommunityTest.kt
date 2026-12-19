package com.example

import com.example.community.AppRating
import com.example.community.CommunityStatus
import com.example.community.CommunityValidation
import com.example.data.AppThemeStyle
import com.example.data.CuratedChannelKind
import com.example.data.EducationalCatalog
import com.example.data.YouTubePlaylistHelper
import com.example.update.UpdateCenterState
import com.example.update.UpdateConfig
import com.example.update.UpdateInfo
import com.example.update.UpdateRepository
import com.example.update.UpdateVersionComparator
import com.example.update.VerificationErrorReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ar")
class DuroosyUpdateAndCommunityTest {

  private val validSha256 = "a".repeat(64)

  private fun sampleUpdateInfo(
    versionCode: Int = 6,
    minSupportedVersionCode: Int = 4,
    forceUpdate: Boolean = false,
  ) = UpdateInfo(
    versionName = "5.1",
    versionCode = versionCode,
    apkUrl = "https://github.com/example/duroosy-android/releases/download/v5.1/duroosy-5.1.apk",
    sha256 = validSha256,
    sizeBytes = 50L * 1024L * 1024L,
    minSupportedVersionCode = minSupportedVersionCode,
    forceUpdate = forceUpdate,
    releaseDate = "2026-12-18",
    changelogAr = listOf("تطوير المساعد الذكي", "تحسين سرعة الأداء"),
    changelogEn = listOf("AI Tutor upgrade"),
  )

  @Test
  fun parseLatestJson_supportsCanonicalKeys() {
    val json =
      """
      {
        "versionCode": 7,
        "versionName": "5.2",
        "apkUrl": "https://github.com/duroosy/app/releases/download/v5.2/app.apk",
        "sha256": "$validSha256",
        "sizeBytes": 42000000,
        "minSupportedVersionCode": 5,
        "forceUpdate": true,
        "releaseDate": "2026-12-20",
        "changelogAr": ["تحسين التصميم", "إصلاح خطأ التنبيهات"],
        "changelogEn": ["UI polish"]
      }
      """.trimIndent()

    val info = UpdateRepository.parseLatestJson(json)
    assertEquals(7, info.versionCode)
    assertEquals("5.2", info.versionName)
    assertEquals(5, info.minSupportedVersionCode)
    assertTrue(info.forceUpdate)
    assertEquals("2026-12-20", info.releaseDate)
    assertEquals(listOf("تحسين التصميم", "إصلاح خطأ التنبيهات"), info.changelogAr)
    assertEquals(listOf("UI polish"), info.changelogEn)
  }

  @Test
  fun parseLatestJson_supportsAliasKeys() {
    val json =
      """
      {
        "versionCode": 8,
        "versionName": "5.3",
        "apkUrl": "https://objects.githubusercontent.com/duroosy/releases/app-5.3.apk",
        "sha256": "${"B".repeat(64)}",
        "sizeBytes": 38000000,
        "minimumSupportedVersion": 6,
        "forceUpdate": false,
        "publishedAt": "2026-12-25",
        "releaseNotesAr": ["ميزة جديدة", "تحسين الاستقرار"],
        "releaseNotesEn": ["New feature"]
      }
      """.trimIndent()

    val info = UpdateRepository.parseLatestJson(json)
    assertEquals(8, info.versionCode)
    assertEquals("b".repeat(64), info.sha256)
    assertEquals(6, info.minSupportedVersionCode)
    assertFalse(info.forceUpdate)
    assertEquals("2026-12-25", info.releaseDate)
    assertEquals(listOf("ميزة جديدة", "تحسين الاستقرار"), info.changelogAr)
    assertEquals(listOf("New feature"), info.changelogEn)
  }

  @Test(expected = IllegalArgumentException::class)
  fun parseLatestJson_rejectsInsecureHttpUrl() {
    val json =
      """
      {
        "versionCode": 7,
        "versionName": "5.2",
        "apkUrl": "http://github.com/duroosy/app/releases/download/v5.2/app.apk",
        "sha256": "$validSha256"
      }
      """.trimIndent()
    UpdateRepository.parseLatestJson(json)
  }

  @Test(expected = IllegalArgumentException::class)
  fun parseLatestJson_rejectsNonGithubUrl() {
    val json =
      """
      {
        "versionCode": 7,
        "versionName": "5.2",
        "apkUrl": "https://evil.example.com/app.apk",
        "sha256": "$validSha256"
      }
      """.trimIndent()
    UpdateRepository.parseLatestJson(json)
  }

  @Test
  fun updateVersionComparator_checksUrlsForceAndTelemetry() {
    assertTrue(UpdateVersionComparator.isNewer(5, 6))
    assertFalse(UpdateVersionComparator.isNewer(5, 5))
    assertFalse(UpdateVersionComparator.isNewer(6, 5))

    assertTrue(UpdateVersionComparator.isForceRequired(3, sampleUpdateInfo(minSupportedVersionCode = 5)))
    assertTrue(UpdateVersionComparator.isForceRequired(6, sampleUpdateInfo(forceUpdate = true)))
    assertFalse(UpdateVersionComparator.isForceRequired(5, sampleUpdateInfo(minSupportedVersionCode = 5)))

    assertTrue(UpdateVersionComparator.isAllowedApkUrl("https://github.com/owner/repo/releases/download/v5/app.apk"))
    assertTrue(UpdateVersionComparator.isAllowedApkUrl("https://objects.githubusercontent.com/file.apk"))
    assertFalse(UpdateVersionComparator.isAllowedApkUrl("http://github.com/owner/repo/app.apk"))
    assertFalse(UpdateVersionComparator.isAllowedApkUrl("https://example.org/app.apk"))

    assertEquals(75, UpdateVersionComparator.computePercent(75L, 100L))
    assertEquals(0, UpdateVersionComparator.computePercent(10L, 0L))
    assertEquals(100, UpdateVersionComparator.computePercent(150L, 100L))

    assertEquals(10L, UpdateVersionComparator.estimateEtaSeconds(50L, 100L, 5L))
    assertNull(UpdateVersionComparator.estimateEtaSeconds(50L, 100L, 0L))
    assertEquals(0L, UpdateVersionComparator.estimateEtaSeconds(100L, 100L, 5L))

    assertEquals("0 MB", UpdateVersionComparator.formatBytesMb(0L))
    assertEquals("1.00 MB", UpdateVersionComparator.formatBytesMb(1024L * 1024L))
    assertEquals("12.0 MB", UpdateVersionComparator.formatBytesMb(12L * 1024L * 1024L))

    assertEquals("—", UpdateVersionComparator.formatSpeed(0L))
    assertEquals("512 KB/s", UpdateVersionComparator.formatSpeed(512L * 1024L))
    assertEquals("2.0 MB/s", UpdateVersionComparator.formatSpeed(2L * 1024L * 1024L))

    assertEquals("—", UpdateVersionComparator.formatEtaArabic(null))
    assertEquals("30 ثانية", UpdateVersionComparator.formatEtaArabic(30L))
    assertEquals("دقيقة واحدة", UpdateVersionComparator.formatEtaArabic(65L))
    assertEquals("دقيقة و25 ث", UpdateVersionComparator.formatEtaArabic(85L))
    assertEquals("3 دقائق", UpdateVersionComparator.formatEtaArabic(180L))
    assertEquals("أكثر من ساعة", UpdateVersionComparator.formatEtaArabic(3600L))
  }

  @Test
  fun updateCenterStates_coverAllTwelveLifecycleStatesAndErrors() {
    val info = sampleUpdateInfo()
    val states: List<UpdateCenterState> =
      listOf(
        UpdateCenterState.Checking,
        UpdateCenterState.UpToDate,
        UpdateCenterState.NotConfigured("غير مهيأ"),
        UpdateCenterState.Offline("دون اتصال"),
        UpdateCenterState.Available(info, isForced = false),
        UpdateCenterState.Downloading(info, 25L, 100L, 5L, 15L, 25),
        UpdateCenterState.Paused(info, 25L, 100L),
        UpdateCenterState.Resuming(info, 25L, 100L),
        UpdateCenterState.Verifying(info),
        UpdateCenterState.ReadyToInstall(info, "/tmp/duroosy-6.apk"),
        UpdateCenterState.InstallCancelled(info, "/tmp/duroosy-6.apk"),
        UpdateCenterState.DownloadFailed(info, "انقطع الاتصال", 25L),
        UpdateCenterState.VerificationFailed(info, VerificationErrorReason.SIGNATURE_MISMATCH.messageAr),
        UpdateCenterState.InstallFailed(info, "/tmp/duroosy-6.apk", "فشل التثبيت"),
      )

    assertEquals(14, states.size)
    assertTrue(VerificationErrorReason.entries.all { it.messageAr.isNotBlank() })
  }

  @Test
  fun communityValidationAndStatus_workCorrectly() {
    assertEquals("طالب دروسي", CommunityValidation.sanitizeDisplayName("   "))
    assertEquals("أحمد", CommunityValidation.sanitizeDisplayName("  أحمد  "))
    assertEquals(60, CommunityValidation.sanitizeDisplayName("أ".repeat(90)).length)

    assertEquals("DR-004200", CommunityValidation.generateBugReferenceCode(4200L))
    assertEquals("DR-123456", CommunityValidation.generateBugReferenceCode(99_123_456L))

    assertTrue(CommunityValidation.isRateLimitExceeded(10_000L, 20_000L))
    assertFalse(CommunityValidation.isRateLimitExceeded(10_000L, 30_000L))
    assertFalse(CommunityValidation.isRateLimitExceeded(0L, 1_000L))

    assertEquals(0.0, CommunityValidation.computeAverageRating(emptyList()), 0.001)
    val avg =
      CommunityValidation.computeAverageRating(
        listOf(
          AppRating(stars = 5),
          AppRating(stars = 4),
          AppRating(stars = 3),
        )
      )
    assertEquals(4.0, avg, 0.001)

    assertEquals(CommunityStatus.NEW, CommunityStatus.fromKey(null))
    assertEquals(CommunityStatus.NEW, CommunityStatus.fromKey("UNKNOWN"))
    assertEquals(CommunityStatus.REVIEWING, CommunityStatus.fromKey("REVIEWING"))
    assertEquals(CommunityStatus.PLANNED, CommunityStatus.fromKey("PLANNED"))
    assertEquals(CommunityStatus.IN_PROGRESS, CommunityStatus.fromKey("IN_PROGRESS"))
    assertEquals(CommunityStatus.DONE, CommunityStatus.fromKey("DONE"))
    assertEquals(CommunityStatus.WONT_FIX, CommunityStatus.fromKey("WONT_FIX"))
  }

  @Test
  fun updateConfigAndThemes_areConfiguredProperly() {
    assertEquals("matyws380-cpu", UpdateConfig.GITHUB_OWNER)
    assertEquals("Duroosy-Em", UpdateConfig.GITHUB_REPO)
    assertTrue(UpdateConfig.isConfigured)
    assertTrue(UpdateConfig.latestJsonUrl.contains("matyws380-cpu/Duroosy-Em"))
    assertTrue(AppThemeStyle.entries.size >= 12)
  }

  @Test
  fun youtubeChannelExtractionAndCatalogIds_areValid() {
    val sampleId = "UCdur25RCItdfoXA89ORWSkw"
    assertEquals(sampleId, YouTubePlaylistHelper.extractChannelIdFromHtml("{\"channelId\":\"$sampleId\"}"))
    assertEquals(sampleId, YouTubePlaylistHelper.extractChannelIdFromHtml("{\"externalId\":\"$sampleId\"}"))
    assertEquals(sampleId, YouTubePlaylistHelper.extractChannelIdFromHtml("{\"browseId\":\"$sampleId\"}"))
    assertEquals(sampleId, YouTubePlaylistHelper.extractChannelIdFromHtml("<meta itemprop=\"identifier\" content=\"$sampleId\">"))
    assertEquals(sampleId, YouTubePlaylistHelper.extractChannelIdFromHtml("https://www.youtube.com/feeds/videos.xml?channel_id=$sampleId"))
    assertNull(YouTubePlaylistHelper.extractChannelIdFromHtml("<html>no channel here</html>"))

    val subjectSamples = listOf("اللغة العربية", "اللغة الإنجليزية", "التاريخ", "الفيزياء", "الرياضيات", "الكيمياء", "البرمجة", "عام")
    val channelIdRegex = Regex("^UC[A-Za-z0-9_-]{22}$")
    subjectSamples.forEach { subj ->
      EducationalCatalog.curatedChannelsForSubject(subj).forEach { ch ->
        if (ch.kind == CuratedChannelKind.CHANNEL_ID) {
          assertTrue("Invalid channel ID for $subj: ${ch.channelIdOrPlaylistUrl}", channelIdRegex.matches(ch.channelIdOrPlaylistUrl))
        }
      }
    }
  }
}

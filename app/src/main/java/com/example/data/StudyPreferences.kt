package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studyPrefsDataStore by preferencesDataStore(name = "duroosy_preferences")

enum class AppThemeStyle(
  val labelAr: String,
  val accentPreviewHex: Long,
  val secondaryPreviewHex: Long = 0xFFE5B64B,
  val darkBgPreviewHex: Long = 0xFF071B3A,
) {
  COSMIC_VIOLET("أزرق ملكي فاخر", 0xFF1247A8, 0xFFE5B64B, 0xFF071B3A),
  ROYAL_INDIGO("نيلي إمبراطوري", 0xFF3F38A8, 0xFFF59E0B, 0xFF0E1022),
  EMERALD_STUDIO("زمردي هادئ", 0xFF0E685C, 0xFFD97706, 0xFF0F1917),
  OCEAN_CYAN("محيطي سماوي", 0xFF0369A1, 0xFF38BDF8, 0xFF0A1826),
  ROSE_BERRY("ياقوتي وردي", 0xFFBE185D, 0xFFF472B6, 0xFF1D0D1A),
  AMBER_GOLD("ذهبي دافئ", 0xFFB45309, 0xFFFBBF24, 0xFF1A140B),
  CRIMSON_PRO("قرمزي جريء", 0xFFB91C1C, 0xFFFB7185, 0xFF1D0E10),
  FOREST_MINT("أخضر غابات", 0xFF15803D, 0xFF4ADE80, 0xFF0B1A11),
  MIDNIGHT_TEAL("بترولي ليلي", 0xFF0F766E, 0xFF2DD4BF, 0xFF081A1A),
  SUNSET_CORAL("غروب مرجاني", 0xFFC2410C, 0xFFFB923C, 0xFF1D110A),
  LAVENDER_DREAM("لافندر ناعم", 0xFF6D28D9, 0xFFC084FC, 0xFF140D24),
  GRAPHITE_MONO("رمادي احترافي", 0xFF334155, 0xFF60A5FA, 0xFF0F1318),
}

enum class DarkModePreference(val labelAr: String) {
  DARK("ليلي"),
  LIGHT("نهاري"),
  SYSTEM("تلقائي"),
}

enum class UiDensityMode(val labelAr: String) {
  COMFORTABLE("مريح"),
  COMPACT("مضغوط"),
}

enum class AppLanguage(val labelAr: String, val tag: String) {
  ARABIC("العربية", "ar"),
  ENGLISH("English", "en"),
}

enum class AiTutorLevel(val labelAr: String, val promptInstruction: String) {
  SIMPLIFIED(
    "مبسط (أساسيات)",
    "اشرح بأسلوب مبسط جداً مناسب لمبتدئ، مع أمثلة يومية واضحة وبدون مصطلحات معقدة دون شرحها.",
  ),
  BALANCED(
    "متوسط (منهجي)",
    "اشرح بأسلوب منهجي متوازن واضح مع ربط المفاهيم بالقوانين وأمثلة تطبيقية مباشرة.",
  ),
  ADVANCED(
    "متقدم (تحدي الامتحان)",
    "اشرح بعمق علمي وتفصيل متقدم مع ربط الأفكار غير المباشرة وفخاخ الامتحانات العليا.",
  ),
}

enum class EducationCountry(val labelAr: String) {
  EGYPT("مصر"),
  SAUDI("السعودية"),
  MOROCCO("المغرب"),
  UAE("الإمارات"),
  GENERAL("منهج عام"),
}

enum class StudyStage(val labelAr: String) {
  BAC_2("البكالوريا / تانية بكالوريا"),
  HIGH_SCHOOL_3("الثالث الثانوي / التوجيهي"),
  HIGH_SCHOOL_1_2("الأول / الثاني الثانوي"),
  PREP("المرحلة الإعدادية / المتوسطة"),
  UNIVERSITY("الجامعة"),
}

data class BacSubjectSeed(
  val name: String,
  val iconKey: String,
  val colorIndex: Int,
  val isExcludedFromTotal: Boolean = false,
)

enum class BacTrack(
  val labelAr: String,
  val subjects: List<Triple<String, String, Int>>,
  val seeds: List<BacSubjectSeed> = subjects.map { BacSubjectSeed(it.first, it.second, it.third) },
) {
  EGY_BAC_MED_PHYS(
    "البكالوريا • مسار الطب وعلوم الحياة (تخصص فيزياء)",
    listOf(
      Triple("اللغة العربية", "menu_book", 2),
      Triple("اللغة الإنجليزية", "translate", 5),
      Triple("التاريخ المصري", "history_edu", 4),
      Triple("الفيزياء", "science", 0),
    ),
    seeds =
      listOf(
        BacSubjectSeed("اللغة العربية", "menu_book", 2),
        BacSubjectSeed("اللغة الإنجليزية", "translate", 5),
        BacSubjectSeed("التاريخ المصري", "history_edu", 4),
        BacSubjectSeed("الفيزياء", "science", 0),
        BacSubjectSeed("التربية الدينية", "auto_stories", 3, isExcludedFromTotal = true),
      ),
  ),
  EGY_BAC_MED_MATH(
    "البكالوريا • مسار الطب وعلوم الحياة (تخصص رياضيات)",
    listOf(
      Triple("اللغة العربية", "menu_book", 2),
      Triple("اللغة الإنجليزية", "translate", 5),
      Triple("التاريخ المصري", "history_edu", 4),
      Triple("الرياضيات", "calculate", 1),
    ),
    seeds =
      listOf(
        BacSubjectSeed("اللغة العربية", "menu_book", 2),
        BacSubjectSeed("اللغة الإنجليزية", "translate", 5),
        BacSubjectSeed("التاريخ المصري", "history_edu", 4),
        BacSubjectSeed("الرياضيات", "calculate", 1),
        BacSubjectSeed("التربية الدينية", "auto_stories", 3, isExcludedFromTotal = true),
      ),
  ),
  EGY_BAC_ENG_CHEM(
    "البكالوريا • مسار الهندسة وعلوم الحاسب (تخصص كيمياء)",
    listOf(
      Triple("اللغة العربية", "menu_book", 2),
      Triple("اللغة الإنجليزية", "translate", 5),
      Triple("التاريخ المصري", "history_edu", 4),
      Triple("الكيمياء", "biotech", 3),
    ),
    seeds =
      listOf(
        BacSubjectSeed("اللغة العربية", "menu_book", 2),
        BacSubjectSeed("اللغة الإنجليزية", "translate", 5),
        BacSubjectSeed("التاريخ المصري", "history_edu", 4),
        BacSubjectSeed("الكيمياء", "biotech", 3),
        BacSubjectSeed("التربية الدينية", "auto_stories", 1, isExcludedFromTotal = true),
      ),
  ),
  EGY_BAC_ENG_CS(
    "البكالوريا • مسار الهندسة وعلوم الحاسب (تخصص برمجة)",
    listOf(
      Triple("اللغة العربية", "menu_book", 2),
      Triple("اللغة الإنجليزية", "translate", 5),
      Triple("التاريخ المصري", "history_edu", 4),
      Triple("البرمجة وعلوم الحاسب", "computer", 0),
    ),
    seeds =
      listOf(
        BacSubjectSeed("اللغة العربية", "menu_book", 2),
        BacSubjectSeed("اللغة الإنجليزية", "translate", 5),
        BacSubjectSeed("التاريخ المصري", "history_edu", 4),
        BacSubjectSeed("البرمجة وعلوم الحاسب", "computer", 0),
        BacSubjectSeed("التربية الدينية", "auto_stories", 3, isExcludedFromTotal = true),
      ),
  ),
  EGY_BAC_BIZ_ACC(
    "البكالوريا • مسار الأعمال (تخصص محاسبة)",
    listOf(
      Triple("اللغة العربية", "menu_book", 2),
      Triple("اللغة الإنجليزية", "translate", 5),
      Triple("التاريخ المصري", "history_edu", 4),
      Triple("المحاسبة", "calculate", 1),
    ),
    seeds =
      listOf(
        BacSubjectSeed("اللغة العربية", "menu_book", 2),
        BacSubjectSeed("اللغة الإنجليزية", "translate", 5),
        BacSubjectSeed("التاريخ المصري", "history_edu", 4),
        BacSubjectSeed("المحاسبة", "calculate", 1),
        BacSubjectSeed("التربية الدينية", "auto_stories", 3, isExcludedFromTotal = true),
      ),
  ),
  EGY_BAC_BIZ_MGT(
    "البكالوريا • مسار الأعمال (تخصص إدارة الأعمال)",
    listOf(
      Triple("اللغة العربية", "menu_book", 2),
      Triple("اللغة الإنجليزية", "translate", 5),
      Triple("التاريخ المصري", "history_edu", 4),
      Triple("إدارة الأعمال", "palette", 0),
    ),
    seeds =
      listOf(
        BacSubjectSeed("اللغة العربية", "menu_book", 2),
        BacSubjectSeed("اللغة الإنجليزية", "translate", 5),
        BacSubjectSeed("التاريخ المصري", "history_edu", 4),
        BacSubjectSeed("إدارة الأعمال", "palette", 0),
        BacSubjectSeed("التربية الدينية", "auto_stories", 3, isExcludedFromTotal = true),
      ),
  ),
  EGY_BAC_ARTS_PSY(
    "البكالوريا • مسار الآداب والفنون (تخصص علم نفس)",
    listOf(
      Triple("اللغة العربية", "menu_book", 2),
      Triple("اللغة الإنجليزية", "translate", 5),
      Triple("التاريخ المصري", "history_edu", 4),
      Triple("علم النفس", "biotech", 3),
    ),
    seeds =
      listOf(
        BacSubjectSeed("اللغة العربية", "menu_book", 2),
        BacSubjectSeed("اللغة الإنجليزية", "translate", 5),
        BacSubjectSeed("التاريخ المصري", "history_edu", 4),
        BacSubjectSeed("علم النفس", "biotech", 3),
        BacSubjectSeed("التربية الدينية", "auto_stories", 1, isExcludedFromTotal = true),
      ),
  ),
  EGY_BAC_ARTS_FR(
    "البكالوريا • مسار الآداب والفنون (تخصص فرنسية)",
    listOf(
      Triple("اللغة العربية", "menu_book", 2),
      Triple("اللغة الإنجليزية", "translate", 5),
      Triple("التاريخ المصري", "history_edu", 4),
      Triple("اللغة الفرنسية", "translate", 0),
    ),
    seeds =
      listOf(
        BacSubjectSeed("اللغة العربية", "menu_book", 2),
        BacSubjectSeed("اللغة الإنجليزية", "translate", 5),
        BacSubjectSeed("التاريخ المصري", "history_edu", 4),
        BacSubjectSeed("اللغة الفرنسية", "translate", 0),
        BacSubjectSeed("التربية الدينية", "auto_stories", 3, isExcludedFromTotal = true),
      ),
  ),
  BAC_SCIENCE_EXP(
    "علوم تجريبية",
    listOf(
      Triple("الرياضيات", "calculate", 1),
      Triple("الفيزياء", "science", 0),
      Triple("الكيمياء", "biotech", 3),
      Triple("اللغة العربية", "menu_book", 2),
      Triple("اللغة الإنجليزية", "translate", 5),
    ),
  ),
  BAC_SCIENCE_MATH(
    "علوم رياضية",
    listOf(
      Triple("الرياضيات", "calculate", 1),
      Triple("الفيزياء", "science", 0),
      Triple("اللغة الإنجليزية", "translate", 5),
      Triple("اللغة العربية", "menu_book", 2),
      Triple("البرمجة وعلوم الحاسب", "computer", 3),
    ),
  ),
  BAC_ARTS(
    "آداب وإنسانيات",
    listOf(
      Triple("اللغة العربية", "menu_book", 2),
      Triple("علم النفس", "history_edu", 3),
      Triple("التاريخ المصري", "history_edu", 4),
      Triple("اللغة الإنجليزية", "translate", 5),
      Triple("اللغة الفرنسية", "translate", 0),
    ),
  ),
  NONE("عام / تخصيص يدوي", emptyList()),
}

data class StudyUserPreferences(
  val dailyLessonGoal: Int = 3,
  val defaultFocusMinutes: Int = 25,
  val vibrateOnTimerEnd: Boolean = true,
  val reminderEnabled: Boolean = false,
  val reminderHour: Int = 19,
  val reminderMinute: Int = 0,
  val themeStyle: AppThemeStyle = AppThemeStyle.COSMIC_VIOLET,
  val darkMode: DarkModePreference = DarkModePreference.DARK,
  val bacTrack: BacTrack = BacTrack.NONE,
  val studentName: String = "أحمد",
  val hasCompletedOnboarding: Boolean = false,
  val autoPlanHoursPerDay: Int = 4,
  val country: EducationCountry = EducationCountry.EGYPT,
  val studyStage: StudyStage = StudyStage.BAC_2,
  val aiTutorLevel: AiTutorLevel = AiTutorLevel.BALANCED,
  val uiDensity: UiDensityMode = UiDensityMode.COMFORTABLE,
  val fontScale: Float = 1.0f,
  val reduceMotion: Boolean = false,
  val appLanguage: AppLanguage = AppLanguage.ARABIC,
  val soundEnabled: Boolean = true,
  val uiSoundsEnabled: Boolean = true,
  val ambientVolume: Float = 0.7f,
  val hapticsEnabled: Boolean = true,
  val quietHoursEnabled: Boolean = false,
  val quietStartHour: Int = 23,
  val quietEndHour: Int = 7,
  val restWeekDaysCsv: String = "",
  val homeHiddenSectionsCsv: String = "",
  val onboardingSavedStep: Int = 0,
  val activeFocusLessonId: Long? = null,
  val activeFocusEndWallMillis: Long = 0L,
  val activeFocusTotalSeconds: Int = 25 * 60,
  val activeFocusPausedRemainingSeconds: Int = 0,
  val activeFocusIsRunning: Boolean = false,
  val dynamicColorEnabled: Boolean = false,
  val aiStyleHint: String = "BALANCED",
  val aiVoiceSpeed: Float = 1.0f,
  val lastUpdateCheckMillis: Long = 0L,
  val skippedUpdateVersionCode: Int = 0,
  val autoCheckUpdates: Boolean = true,
  val autoDownloadUpdates: Boolean = false,
  val wifiOnlyUpdates: Boolean = true,
  val updateNotificationsEnabled: Boolean = true,
  val pendingUpdateApkPath: String = "",
  val pendingUpdateVersionCode: Int = 0,
  val pendingUpdateVersionName: String = "",
  val pendingUpdateSha256: String = "",
  val updateInstallCancelled: Boolean = false,
  val updateDownloadBytes: Long = 0L,
  val updateTotalBytes: Long = 0L,
  val updateStatusKey: String = "IDLE",
  val lastNotifiedUpdateVersionCode: Int = 0,
  val customBgPath: String = "",
  val customBgDimAlpha: Float = 0.58f,
  val customBgCardOpacity: Float = 0.88f,
) {
  val restWeekDaysSet: Set<Int>
    get() = restWeekDaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()

  val homeHiddenSectionsSet: Set<String>
    get() = homeHiddenSectionsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

class StudyPreferencesRepository(private val context: Context) {
  private object Keys {
    val DAILY_GOAL = intPreferencesKey("daily_lesson_goal")
    val DEFAULT_FOCUS_MINUTES = intPreferencesKey("default_focus_minutes")
    val VIBRATE_ON_TIMER_END = booleanPreferencesKey("vibrate_on_timer_end")
    val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
    val REMINDER_HOUR = intPreferencesKey("reminder_hour")
    val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    val THEME_STYLE = stringPreferencesKey("theme_style")
    val DARK_MODE = stringPreferencesKey("dark_mode")
    val BAC_TRACK = stringPreferencesKey("bac_track")
    val STUDENT_NAME = stringPreferencesKey("student_name")
    val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    val AUTO_PLAN_HOURS = intPreferencesKey("auto_plan_hours_per_day")
    val COUNTRY = stringPreferencesKey("education_country")
    val STUDY_STAGE = stringPreferencesKey("study_stage")
    val AI_TUTOR_LEVEL = stringPreferencesKey("ai_tutor_level")
    val UI_DENSITY = stringPreferencesKey("ui_density")
    val FONT_SCALE = floatPreferencesKey("font_scale")
    val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
    val APP_LANGUAGE = stringPreferencesKey("app_language")
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val UI_SOUNDS_ENABLED = booleanPreferencesKey("ui_sounds_enabled")
    val AMBIENT_VOLUME = floatPreferencesKey("ambient_volume")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
    val QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
    val QUIET_END_HOUR = intPreferencesKey("quiet_end_hour")
    val REST_WEEK_DAYS_CSV = stringPreferencesKey("rest_week_days_csv")
    val HOME_HIDDEN_SECTIONS_CSV = stringPreferencesKey("home_hidden_sections_csv")
    val ONBOARDING_SAVED_STEP = intPreferencesKey("onboarding_saved_step")
    val FOCUS_LESSON_ID = longPreferencesKey("active_focus_lesson_id")
    val FOCUS_END_WALL_MILLIS = longPreferencesKey("active_focus_end_wall_millis")
    val FOCUS_TOTAL_SECONDS = intPreferencesKey("active_focus_total_seconds")
    val FOCUS_PAUSED_REMAINING = intPreferencesKey("active_focus_paused_remaining")
    val FOCUS_IS_RUNNING = booleanPreferencesKey("active_focus_is_running")
    val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
    val AI_STYLE_HINT = stringPreferencesKey("ai_style_hint")
    val AI_VOICE_SPEED = floatPreferencesKey("ai_voice_speed")
    val LAST_UPDATE_CHECK_MILLIS = longPreferencesKey("last_update_check_millis")
    val SKIPPED_UPDATE_VERSION = intPreferencesKey("skipped_update_version_code")
    val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
    val AUTO_DOWNLOAD_UPDATES = booleanPreferencesKey("auto_download_updates")
    val WIFI_ONLY_UPDATES = booleanPreferencesKey("wifi_only_updates")
    val UPDATE_NOTIFICATIONS_ENABLED = booleanPreferencesKey("update_notifications_enabled")
    val PENDING_UPDATE_APK_PATH = stringPreferencesKey("pending_update_apk_path")
    val PENDING_UPDATE_VERSION_CODE = intPreferencesKey("pending_update_version_code")
    val PENDING_UPDATE_VERSION_NAME = stringPreferencesKey("pending_update_version_name")
    val PENDING_UPDATE_SHA256 = stringPreferencesKey("pending_update_sha256")
    val UPDATE_INSTALL_CANCELLED = booleanPreferencesKey("update_install_cancelled")
    val UPDATE_DOWNLOAD_BYTES = longPreferencesKey("update_download_bytes")
    val UPDATE_TOTAL_BYTES = longPreferencesKey("update_total_bytes")
    val UPDATE_STATUS_KEY = stringPreferencesKey("update_status_key")
    val LAST_NOTIFIED_UPDATE_VERSION = intPreferencesKey("last_notified_update_version_code")
    val CUSTOM_BG_PATH = stringPreferencesKey("custom_bg_path")
    val CUSTOM_BG_DIM_ALPHA = floatPreferencesKey("custom_bg_dim_alpha")
    val CUSTOM_BG_CARD_OPACITY = floatPreferencesKey("custom_bg_card_opacity")
  }

  val preferences: Flow<StudyUserPreferences> =
    context.studyPrefsDataStore.data.map { prefs ->
      val styleName = prefs[Keys.THEME_STYLE]
      val darkName = prefs[Keys.DARK_MODE]
      val trackName = prefs[Keys.BAC_TRACK]
      val countryName = prefs[Keys.COUNTRY]
      val stageName = prefs[Keys.STUDY_STAGE]
      val tutorLevelName = prefs[Keys.AI_TUTOR_LEVEL]
      val densityName = prefs[Keys.UI_DENSITY]
      val langName = prefs[Keys.APP_LANGUAGE]
      val focusLessonRaw = prefs[Keys.FOCUS_LESSON_ID] ?: -1L
      StudyUserPreferences(
        dailyLessonGoal = (prefs[Keys.DAILY_GOAL] ?: 3).coerceIn(1, 15),
        defaultFocusMinutes = (prefs[Keys.DEFAULT_FOCUS_MINUTES] ?: 25).coerceIn(10, 90),
        vibrateOnTimerEnd = prefs[Keys.VIBRATE_ON_TIMER_END] ?: true,
        reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
        reminderHour = (prefs[Keys.REMINDER_HOUR] ?: 19).coerceIn(0, 23),
        reminderMinute = (prefs[Keys.REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
        themeStyle =
          AppThemeStyle.entries.firstOrNull { it.name == styleName } ?: AppThemeStyle.COSMIC_VIOLET,
        darkMode =
          DarkModePreference.entries.firstOrNull { it.name == darkName } ?: DarkModePreference.DARK,
        bacTrack = BacTrack.entries.firstOrNull { it.name == trackName } ?: BacTrack.NONE,
        studentName = prefs[Keys.STUDENT_NAME]?.takeIf { it.isNotBlank() } ?: "أحمد",
        hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
        autoPlanHoursPerDay = (prefs[Keys.AUTO_PLAN_HOURS] ?: 4).coerceIn(1, 12),
        country =
          EducationCountry.entries.firstOrNull { it.name == countryName }
            ?: EducationCountry.EGYPT,
        studyStage =
          StudyStage.entries.firstOrNull { it.name == stageName } ?: StudyStage.BAC_2,
        aiTutorLevel =
          AiTutorLevel.entries.firstOrNull { it.name == tutorLevelName }
            ?: AiTutorLevel.BALANCED,
        uiDensity =
          UiDensityMode.entries.firstOrNull { it.name == densityName }
            ?: UiDensityMode.COMFORTABLE,
        fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
        reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
        appLanguage =
          AppLanguage.entries.firstOrNull { it.name == langName } ?: AppLanguage.ARABIC,
        soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
        uiSoundsEnabled = prefs[Keys.UI_SOUNDS_ENABLED] ?: true,
        ambientVolume = (prefs[Keys.AMBIENT_VOLUME] ?: 0.7f).coerceIn(0.1f, 1.0f),
        hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
        quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: false,
        quietStartHour = (prefs[Keys.QUIET_START_HOUR] ?: 23).coerceIn(0, 23),
        quietEndHour = (prefs[Keys.QUIET_END_HOUR] ?: 7).coerceIn(0, 23),
        restWeekDaysCsv = prefs[Keys.REST_WEEK_DAYS_CSV] ?: "",
        homeHiddenSectionsCsv = prefs[Keys.HOME_HIDDEN_SECTIONS_CSV] ?: "",
        onboardingSavedStep = (prefs[Keys.ONBOARDING_SAVED_STEP] ?: 0).coerceIn(0, 4),
        activeFocusLessonId = if (focusLessonRaw > 0L) focusLessonRaw else null,
        activeFocusEndWallMillis = prefs[Keys.FOCUS_END_WALL_MILLIS] ?: 0L,
        activeFocusTotalSeconds = (prefs[Keys.FOCUS_TOTAL_SECONDS] ?: (25 * 60)).coerceIn(60, 180 * 60),
        activeFocusPausedRemainingSeconds = (prefs[Keys.FOCUS_PAUSED_REMAINING] ?: 0).coerceAtLeast(0),
        activeFocusIsRunning = prefs[Keys.FOCUS_IS_RUNNING] ?: false,
        dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false,
        aiStyleHint = prefs[Keys.AI_STYLE_HINT]?.takeIf { it.isNotBlank() } ?: "BALANCED",
        aiVoiceSpeed = (prefs[Keys.AI_VOICE_SPEED] ?: 1.0f).coerceIn(0.6f, 1.8f),
        lastUpdateCheckMillis = prefs[Keys.LAST_UPDATE_CHECK_MILLIS] ?: 0L,
        skippedUpdateVersionCode = prefs[Keys.SKIPPED_UPDATE_VERSION] ?: 0,
        autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
        autoDownloadUpdates = prefs[Keys.AUTO_DOWNLOAD_UPDATES] ?: false,
        wifiOnlyUpdates = prefs[Keys.WIFI_ONLY_UPDATES] ?: true,
        updateNotificationsEnabled = prefs[Keys.UPDATE_NOTIFICATIONS_ENABLED] ?: true,
        pendingUpdateApkPath = prefs[Keys.PENDING_UPDATE_APK_PATH] ?: "",
        pendingUpdateVersionCode = prefs[Keys.PENDING_UPDATE_VERSION_CODE] ?: 0,
        pendingUpdateVersionName = prefs[Keys.PENDING_UPDATE_VERSION_NAME] ?: "",
        pendingUpdateSha256 = prefs[Keys.PENDING_UPDATE_SHA256] ?: "",
        updateInstallCancelled = prefs[Keys.UPDATE_INSTALL_CANCELLED] ?: false,
        updateDownloadBytes = (prefs[Keys.UPDATE_DOWNLOAD_BYTES] ?: 0L).coerceAtLeast(0L),
        updateTotalBytes = (prefs[Keys.UPDATE_TOTAL_BYTES] ?: 0L).coerceAtLeast(0L),
        updateStatusKey = prefs[Keys.UPDATE_STATUS_KEY]?.takeIf { it.isNotBlank() } ?: "IDLE",
        lastNotifiedUpdateVersionCode = prefs[Keys.LAST_NOTIFIED_UPDATE_VERSION] ?: 0,
        customBgPath = prefs[Keys.CUSTOM_BG_PATH] ?: "",
        customBgDimAlpha = (prefs[Keys.CUSTOM_BG_DIM_ALPHA] ?: 0.58f).coerceIn(0.2f, 0.88f),
        customBgCardOpacity = (prefs[Keys.CUSTOM_BG_CARD_OPACITY] ?: 0.88f).coerceIn(0.65f, 0.98f),
      )
    }

  suspend fun setDailyLessonGoal(goal: Int) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.DAILY_GOAL] = goal.coerceIn(1, 15) }
  }

  suspend fun setDefaultFocusMinutes(minutes: Int) {
    context.studyPrefsDataStore.edit { prefs ->
      prefs[Keys.DEFAULT_FOCUS_MINUTES] = minutes.coerceIn(10, 90)
    }
  }

  suspend fun setVibrateOnTimerEnd(enabled: Boolean) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.VIBRATE_ON_TIMER_END] = enabled }
  }

  suspend fun setReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
    context.studyPrefsDataStore.edit { prefs ->
      prefs[Keys.REMINDER_ENABLED] = enabled
      prefs[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
      prefs[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
    }
  }

  suspend fun setThemeStyle(style: AppThemeStyle) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.THEME_STYLE] = style.name }
  }

  suspend fun setDarkMode(mode: DarkModePreference) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.DARK_MODE] = mode.name }
  }

  suspend fun setBacTrack(track: BacTrack) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.BAC_TRACK] = track.name }
  }

  suspend fun setStudentName(name: String) {
    val clean = name.trim().ifEmpty { "أحمد" }
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.STUDENT_NAME] = clean }
  }

  suspend fun setHasCompletedOnboarding(completed: Boolean) {
    context.studyPrefsDataStore.edit { prefs ->
      prefs[Keys.HAS_COMPLETED_ONBOARDING] = completed
      if (completed) prefs[Keys.ONBOARDING_SAVED_STEP] = 0
    }
  }

  suspend fun setOnboardingSavedStep(step: Int) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.ONBOARDING_SAVED_STEP] = step.coerceIn(0, 4) }
  }

  suspend fun setAutoPlanHoursPerDay(hours: Int) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.AUTO_PLAN_HOURS] = hours.coerceIn(1, 12) }
  }

  suspend fun setCurriculumRegion(country: EducationCountry, stage: StudyStage) {
    context.studyPrefsDataStore.edit { prefs ->
      prefs[Keys.COUNTRY] = country.name
      prefs[Keys.STUDY_STAGE] = stage.name
    }
  }

  suspend fun setAiTutorLevel(level: AiTutorLevel) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.AI_TUTOR_LEVEL] = level.name }
  }

  suspend fun setUiPreferences(density: UiDensityMode, fontScale: Float, reduceMotion: Boolean) {
    context.studyPrefsDataStore.edit { prefs ->
      prefs[Keys.UI_DENSITY] = density.name
      prefs[Keys.FONT_SCALE] = fontScale.coerceIn(0.85f, 1.25f)
      prefs[Keys.REDUCE_MOTION] = reduceMotion
    }
  }

  suspend fun setAppLanguage(language: AppLanguage) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.APP_LANGUAGE] = language.name }
  }

  suspend fun setAudioAndHaptics(
    soundEnabled: Boolean,
    uiSoundsEnabled: Boolean,
    ambientVolume: Float,
    hapticsEnabled: Boolean,
  ) {
    context.studyPrefsDataStore.edit { prefs ->
      prefs[Keys.SOUND_ENABLED] = soundEnabled
      prefs[Keys.UI_SOUNDS_ENABLED] = uiSoundsEnabled
      prefs[Keys.AMBIENT_VOLUME] = ambientVolume.coerceIn(0.1f, 1.0f)
      prefs[Keys.HAPTICS_ENABLED] = hapticsEnabled
    }
  }

  suspend fun setQuietHours(enabled: Boolean, startHour: Int, endHour: Int) {
    context.studyPrefsDataStore.edit { prefs ->
      prefs[Keys.QUIET_HOURS_ENABLED] = enabled
      prefs[Keys.QUIET_START_HOUR] = startHour.coerceIn(0, 23)
      prefs[Keys.QUIET_END_HOUR] = endHour.coerceIn(0, 23)
    }
  }

  suspend fun setRestWeekDaysCsv(csv: String) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.REST_WEEK_DAYS_CSV] = csv }
  }

  suspend fun setHomeHiddenSectionsCsv(csv: String) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.HOME_HIDDEN_SECTIONS_CSV] = csv }
  }

  suspend fun saveFocusTimerState(
    lessonId: Long?,
    endWallMillis: Long,
    totalSeconds: Int,
    pausedRemainingSeconds: Int,
    isRunning: Boolean,
  ) {
    context.studyPrefsDataStore.edit { prefs ->
      prefs[Keys.FOCUS_LESSON_ID] = lessonId ?: -1L
      prefs[Keys.FOCUS_END_WALL_MILLIS] = endWallMillis
      prefs[Keys.FOCUS_TOTAL_SECONDS] = totalSeconds.coerceIn(60, 180 * 60)
      prefs[Keys.FOCUS_PAUSED_REMAINING] = pausedRemainingSeconds.coerceAtLeast(0)
      prefs[Keys.FOCUS_IS_RUNNING] = isRunning
    }
  }

  suspend fun setDynamicColorEnabled(enabled: Boolean) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.DYNAMIC_COLOR_ENABLED] = enabled }
  }

  suspend fun setAiStyleHint(style: String) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.AI_STYLE_HINT] = style }
  }

  suspend fun setAiVoiceSpeed(speed: Float) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.AI_VOICE_SPEED] = speed.coerceIn(0.6f, 1.8f) }
  }

  suspend fun setLastUpdateCheckMillis(millis: Long) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.LAST_UPDATE_CHECK_MILLIS] = millis }
  }

  suspend fun setSkippedUpdateVersionCode(versionCode: Int) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.SKIPPED_UPDATE_VERSION] = versionCode }
  }

  suspend fun setUpdateSettings(
    autoCheck: Boolean,
    autoDownload: Boolean,
    wifiOnly: Boolean,
    notificationsEnabled: Boolean,
  ) {
    context.studyPrefsDataStore.edit { prefs ->
      prefs[Keys.AUTO_CHECK_UPDATES] = autoCheck
      prefs[Keys.AUTO_DOWNLOAD_UPDATES] = autoDownload
      prefs[Keys.WIFI_ONLY_UPDATES] = wifiOnly
      prefs[Keys.UPDATE_NOTIFICATIONS_ENABLED] = notificationsEnabled
    }
  }

  suspend fun saveUpdateProgress(
    statusKey: String,
    downloadedBytes: Long,
    totalBytes: Long,
    versionCode: Int = 0,
    versionName: String = "",
  ) {
    context.studyPrefsDataStore.edit { prefs ->
      prefs[Keys.UPDATE_STATUS_KEY] = statusKey
      prefs[Keys.UPDATE_DOWNLOAD_BYTES] = downloadedBytes.coerceAtLeast(0L)
      prefs[Keys.UPDATE_TOTAL_BYTES] = totalBytes.coerceAtLeast(0L)
      if (versionCode > 0) prefs[Keys.PENDING_UPDATE_VERSION_CODE] = versionCode
      if (versionName.isNotBlank()) prefs[Keys.PENDING_UPDATE_VERSION_NAME] = versionName
    }
  }

  suspend fun savePendingVerifiedUpdate(
    apkPath: String,
    versionCode: Int,
    versionName: String,
    sha256: String,
    installCancelled: Boolean = false,
  ) {
    context.studyPrefsDataStore.edit { prefs ->
      prefs[Keys.PENDING_UPDATE_APK_PATH] = apkPath
      prefs[Keys.PENDING_UPDATE_VERSION_CODE] = versionCode
      prefs[Keys.PENDING_UPDATE_VERSION_NAME] = versionName
      prefs[Keys.PENDING_UPDATE_SHA256] = sha256
      prefs[Keys.UPDATE_INSTALL_CANCELLED] = installCancelled
      prefs[Keys.UPDATE_STATUS_KEY] = if (installCancelled) "INSTALL_CANCELLED" else "READY_TO_INSTALL"
    }
  }

  suspend fun setUpdateInstallCancelled(cancelled: Boolean) {
    context.studyPrefsDataStore.edit { prefs ->
      prefs[Keys.UPDATE_INSTALL_CANCELLED] = cancelled
      if (cancelled) prefs[Keys.UPDATE_STATUS_KEY] = "INSTALL_CANCELLED"
    }
  }

  suspend fun clearPendingUpdateState() {
    context.studyPrefsDataStore.edit { prefs ->
      prefs[Keys.PENDING_UPDATE_APK_PATH] = ""
      prefs[Keys.PENDING_UPDATE_VERSION_CODE] = 0
      prefs[Keys.PENDING_UPDATE_VERSION_NAME] = ""
      prefs[Keys.PENDING_UPDATE_SHA256] = ""
      prefs[Keys.UPDATE_INSTALL_CANCELLED] = false
      prefs[Keys.UPDATE_DOWNLOAD_BYTES] = 0L
      prefs[Keys.UPDATE_TOTAL_BYTES] = 0L
      prefs[Keys.UPDATE_STATUS_KEY] = "IDLE"
    }
  }

  suspend fun setLastNotifiedUpdateVersionCode(versionCode: Int) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.LAST_NOTIFIED_UPDATE_VERSION] = versionCode }
  }

  suspend fun setCustomBackgroundPath(path: String) {
    context.studyPrefsDataStore.edit { prefs -> prefs[Keys.CUSTOM_BG_PATH] = path }
  }

  suspend fun setCustomBackgroundStyle(dimAlpha: Float, cardOpacity: Float) {
    context.studyPrefsDataStore.edit { prefs ->
      prefs[Keys.CUSTOM_BG_DIM_ALPHA] = dimAlpha.coerceIn(0.2f, 0.88f)
      prefs[Keys.CUSTOM_BG_CARD_OPACITY] = cardOpacity.coerceIn(0.65f, 0.98f)
    }
  }

  suspend fun clearAllPreferences() {
    context.studyPrefsDataStore.edit { it.clear() }
  }
}

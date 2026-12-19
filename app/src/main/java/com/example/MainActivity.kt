package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.AppLanguage
import com.example.data.DuroosyDatabase
import com.example.data.StudyPreferencesRepository
import com.example.data.StudyRepository
import com.example.ui.DuroosyApp
import com.example.ui.StudyViewModel
import com.example.ui.components.DuroosyLaunchSplashOverlay
import com.example.ui.theme.DuroosyTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()

    val database = DuroosyDatabase.getInstance(applicationContext)
    val repository =
      StudyRepository(
        subjectDao = database.subjectDao(),
        lessonDao = database.lessonDao(),
        weeklyClassDao = database.weeklyClassDao(),
        flashcardDao = database.flashcardDao(),
        subjectFileDao = database.subjectFileDao(),
        errorNoteDao = database.errorNoteDao(),
        examAttemptDao = database.examAttemptDao(),
        studySessionDao = database.studySessionDao(),
        tutorChatDao = database.tutorChatDao(),
        pdfBookmarkDao = database.pdfBookmarkDao(),
        mockExamDraftDao = database.mockExamDraftDao(),
        appNotificationDao = database.appNotificationDao(),
        memorizationDao = database.memorizationDao(),
        reflectionNoteDao = database.reflectionNoteDao(),
      )
    val preferencesRepository = StudyPreferencesRepository(applicationContext)

    setContent {
      val viewModel: StudyViewModel =
        viewModel(
          factory = StudyViewModel.factory(repository, preferencesRepository, database, applicationContext)
        )
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val prefs = uiState.preferences

      LaunchedEffect(prefs.appLanguage) {
        Locale.setDefault(Locale.forLanguageTag(prefs.appLanguage.tag))
      }

      LaunchedEffect(prefs.autoCheckUpdates, prefs.wifiOnlyUpdates) {
        com.example.update.UpdateScheduler.schedulePeriodicCheck(
          context = applicationContext,
          enabled = prefs.autoCheckUpdates,
          wifiOnly = prefs.wifiOnlyUpdates,
        )
      }

      val layoutDirection =
        if (prefs.appLanguage == AppLanguage.ENGLISH) LayoutDirection.Ltr else LayoutDirection.Rtl

      var showSplash by rememberSaveable { mutableStateOf(true) }

      CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        DuroosyTheme(
          themeStyle = prefs.themeStyle,
          darkMode = prefs.darkMode,
          uiDensity = prefs.uiDensity,
          fontScale = prefs.fontScale,
          reduceMotion = prefs.reduceMotion,
          dynamicColorEnabled = prefs.dynamicColorEnabled,
          customBgPath = prefs.customBgPath,
          customBgDimAlpha = prefs.customBgDimAlpha,
          customBgCardOpacity = prefs.customBgCardOpacity,
        ) {
          androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxSize(),
            color = androidx.compose.material3.MaterialTheme.colorScheme.background,
            contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
          ) {
            Box(modifier = Modifier.fillMaxSize()) {
              DuroosyApp(uiState = uiState, viewModel = viewModel)
              DuroosyLaunchSplashOverlay(
                visible = showSplash,
                onFinished = { showSplash = false },
              )
            }
          }
        }
      }
    }
  }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AppThemeStyle
import com.example.data.BacTrack
import com.example.data.DarkModePreference
import com.example.data.EducationCountry
import com.example.data.StudyStage
import com.example.data.StudyWeekDay
import com.example.data.UiDensityMode
import com.example.ui.components.CosmicBackground
import com.example.ui.components.CosmicBookLogoArt
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.GlowingGlassCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
  initialStep: Int = 0,
  initialStudentName: String = "أحمد",
  initialCountry: EducationCountry = EducationCountry.EGYPT,
  initialStage: StudyStage = StudyStage.BAC_2,
  initialTrack: BacTrack = BacTrack.EGY_BAC_MED_PHYS,
  onStepChange: (Int) -> Unit = {},
  onComplete: (
    studentName: String,
    country: EducationCountry,
    stage: StudyStage,
    track: BacTrack,
    alsoAddSubjects: Boolean,
    dailyGoal: Int,
    autoPlanHours: Int,
    restWeekDaysCsv: String,
    themeStyle: AppThemeStyle,
    darkMode: DarkModePreference,
    uiDensity: UiDensityMode,
  ) -> Unit,
) {
  var step by remember { mutableIntStateOf(initialStep.coerceIn(0, 4)) }
  var studentName by remember { mutableStateOf(initialStudentName.ifBlank { "أحمد" }) }
  var country by remember { mutableStateOf(initialCountry) }
  var stage by remember { mutableStateOf(initialStage) }
  var selectedTrack by remember {
    mutableStateOf(if (initialTrack == BacTrack.NONE) BacTrack.EGY_BAC_MED_PHYS else initialTrack)
  }
  var autoAddSubjects by remember { mutableStateOf(true) }
  var dailyGoal by remember { mutableIntStateOf(3) }
  var autoPlanHours by remember { mutableIntStateOf(4) }
  var restDays by remember { mutableStateOf(emptySet<Int>()) }
  var themeStyle by remember { mutableStateOf(AppThemeStyle.COSMIC_VIOLET) }
  var darkMode by remember { mutableStateOf(DarkModePreference.DARK) }
  var uiDensity by remember { mutableStateOf(UiDensityMode.COMFORTABLE) }

  CosmicBackground {
    Box(
      modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier =
          Modifier.widthIn(max = 600.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "دروسي • Duroosy 5.0",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary,
            )
            TextButton(
              onClick = {
                onComplete(
                  studentName.trim().ifEmpty { "أحمد" },
                  country,
                  stage,
                  BacTrack.NONE,
                  false,
                  dailyGoal,
                  autoPlanHours,
                  restDays.sorted().joinToString(","),
                  themeStyle,
                  darkMode,
                  uiDensity,
                )
              },
              modifier = Modifier.testTag("onboarding_skip_button"),
            ) {
              Text("تخطي الآن")
            }
          }
          LinearProgressIndicator(
            progress = { (step + 1) / 5f },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
          )
          Text(
            text = "الخطوة ${step + 1} من 5",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(14.dp),
          modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        ) {
          Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
            CosmicBookLogoArt(modifier = Modifier.fillMaxSize())
          }

          when (step) {
            0 -> OnboardingNameStep(studentName = studentName, onNameChange = { studentName = it })
            1 ->
              OnboardingRegionStep(
                country = country,
                stage = stage,
                onSelectCountry = { country = it },
                onSelectStage = { stage = it },
              )
            2 ->
              OnboardingTrackStep(
                country = country,
                stage = stage,
                selectedTrack = selectedTrack,
                autoAddSubjects = autoAddSubjects,
                onSelectTrack = { selectedTrack = it },
                onToggleAutoAdd = { autoAddSubjects = it },
              )
            3 ->
              OnboardingPlanPreferencesStep(
                dailyGoal = dailyGoal,
                autoPlanHours = autoPlanHours,
                restDays = restDays,
                onDailyGoalChange = { dailyGoal = it },
                onAutoPlanHoursChange = { autoPlanHours = it },
                onToggleRestDay = { idx ->
                  restDays = if (idx in restDays) restDays - idx else restDays + idx
                },
              )
            else ->
              OnboardingAppearanceStep(
                themeStyle = themeStyle,
                darkMode = darkMode,
                uiDensity = uiDensity,
                onSelectTheme = { themeStyle = it },
                onSelectDarkMode = { darkMode = it },
                onSelectDensity = { uiDensity = it },
              )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (step > 0) {
            OutlinedButton(
              onClick = {
                step--
                onStepChange(step)
              },
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Text("السابق")
            }
          }
          CosmicGradientButton(
            text = if (step < 4) "التالي" else "ابدأ رحلة التفوق",
            icon = if (step < 4) Icons.AutoMirrored.Filled.ArrowForward else Icons.Filled.RocketLaunch,
            onClick = {
              if (step < 4) {
                step++
                onStepChange(step)
              } else {
                onComplete(
                  studentName.trim().ifEmpty { "أحمد" },
                  country,
                  stage,
                  selectedTrack,
                  autoAddSubjects && selectedTrack.seeds.isNotEmpty(),
                  dailyGoal,
                  autoPlanHours,
                  restDays.sorted().joinToString(","),
                  themeStyle,
                  darkMode,
                  uiDensity,
                )
              }
            },
            modifier = Modifier.weight(2f).testTag("onboarding_next_button"),
          )
        }
      }
    }
  }
}

@Composable
private fun OnboardingNameStep(studentName: String, onNameChange: (String) -> Unit) {
  Text(
    text = "مرحباً بك في دروسي",
    style = MaterialTheme.typography.headlineMedium,
    fontWeight = FontWeight.ExtraBold,
    textAlign = TextAlign.Center,
  )
  Text(
    text = "منظمك الذكي للقضاء على المتراكم، توزيع خطة المذاكرة، والمراجعة المتباعدة مع مدرس شخصي بالذكاء الاصطناعي.",
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
  )
  GlowingGlassCard {
    Text("ما اسمك لكي نخصص تجربتك؟", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
      value = studentName,
      onValueChange = onNameChange,
      label = { Text("اسم الطالب") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input"),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingRegionStep(
  country: EducationCountry,
  stage: StudyStage,
  onSelectCountry: (EducationCountry) -> Unit,
  onSelectStage: (StudyStage) -> Unit,
) {
  Text("اختر دولتك ومرحلتك الدراسية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
  GlowingGlassCard {
    Text("الدولة / المنهج", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      EducationCountry.entries.forEach { item ->
        FilterChip(selected = country == item, onClick = { onSelectCountry(item) }, label = { Text(item.labelAr) })
      }
    }
    Spacer(Modifier.height(14.dp))
    Text("المرحلة الدراسية", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      StudyStage.entries.forEach { item ->
        val chosen = stage == item
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (chosen) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
          border = BorderStroke(1.dp, if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onSelectStage(item) },
        ) {
          Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(item.labelAr, fontWeight = FontWeight.SemiBold)
            if (chosen) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun OnboardingTrackStep(
  country: EducationCountry,
  stage: StudyStage,
  selectedTrack: BacTrack,
  autoAddSubjects: Boolean,
  onSelectTrack: (BacTrack) -> Unit,
  onToggleAutoAdd: (Boolean) -> Unit,
) {
  Text("حدّد مسارك وموادك الأساسية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
  GlowingGlassCard(contentPadding = PaddingValues(14.dp)) {
    val trackOptions =
      if (stage == StudyStage.BAC_2 || country == EducationCountry.EGYPT) {
        listOf(
          BacTrack.EGY_BAC_MED_PHYS, BacTrack.EGY_BAC_MED_MATH,
          BacTrack.EGY_BAC_ENG_CHEM, BacTrack.EGY_BAC_ENG_CS,
          BacTrack.EGY_BAC_BIZ_ACC, BacTrack.EGY_BAC_BIZ_MGT,
          BacTrack.EGY_BAC_ARTS_PSY, BacTrack.EGY_BAC_ARTS_FR, BacTrack.NONE,
        )
      } else {
        listOf(BacTrack.BAC_SCIENCE_EXP, BacTrack.BAC_SCIENCE_MATH, BacTrack.BAC_ARTS, BacTrack.NONE)
      }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      trackOptions.forEach { track ->
        val isSel = selectedTrack == track
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
          border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onSelectTrack(track) },
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
              Text(track.labelAr, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            if (track.seeds.isNotEmpty()) {
              Text(track.seeds.joinToString(" • ") { it.name }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
          }
        }
      }
    }
    if (selectedTrack.seeds.isNotEmpty()) {
      Spacer(Modifier.height(10.dp))
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { onToggleAutoAdd(!autoAddSubjects) }) {
        Checkbox(checked = autoAddSubjects, onCheckedChange = onToggleAutoAdd)
        Text("أضف هذه المواد تلقائياً لحسابي", style = MaterialTheme.typography.bodySmall)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingPlanPreferencesStep(
  dailyGoal: Int,
  autoPlanHours: Int,
  restDays: Set<Int>,
  onDailyGoalChange: (Int) -> Unit,
  onAutoPlanHoursChange: (Int) -> Unit,
  onToggleRestDay: (Int) -> Unit,
) {
  Text("ضبط إيقاع المذاكرة اليومي", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
  GlowingGlassCard {
    Text("هدف الدروس اليومي: $dailyGoal دروس", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf(2, 3, 4, 5, 6, 8).forEach { count ->
        FilterChip(selected = dailyGoal == count, onClick = { onDailyGoalChange(count) }, label = { Text("$count دروس") })
      }
    }
    Spacer(Modifier.height(12.dp))
    Text("ساعات المذاكرة المتاحة في الجدول: $autoPlanHours ساعات", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf(2, 3, 4, 6, 8).forEach { hrs ->
        FilterChip(selected = autoPlanHours == hrs, onClick = { onAutoPlanHoursChange(hrs) }, label = { Text("$hrs س") })
      }
    }
    Spacer(Modifier.height(12.dp))
    Text("أيام الراحة الأسبوعية (اختياري)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      StudyWeekDay.entries.forEach { day ->
        FilterChip(selected = day.index in restDays, onClick = { onToggleRestDay(day.index) }, label = { Text(day.labelAr) })
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingAppearanceStep(
  themeStyle: AppThemeStyle,
  darkMode: DarkModePreference,
  uiDensity: UiDensityMode,
  onSelectTheme: (AppThemeStyle) -> Unit,
  onSelectDarkMode: (DarkModePreference) -> Unit,
  onSelectDensity: (UiDensityMode) -> Unit,
) {
  Text("اختر المظهر المريح لعينيك", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
  GlowingGlassCard {
    Text("السمة اللونية", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      AppThemeStyle.entries.forEach { style ->
        FilterChip(
          selected = themeStyle == style,
          onClick = { onSelectTheme(style) },
          leadingIcon = { Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(style.accentPreviewHex))) },
          label = { Text(style.labelAr) },
        )
      }
    }
    Spacer(Modifier.height(12.dp))
    Text("وضع الإضاءة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      DarkModePreference.entries.forEach { mode ->
        FilterChip(selected = darkMode == mode, onClick = { onSelectDarkMode(mode) }, label = { Text(mode.labelAr) })
      }
    }
    Spacer(Modifier.height(12.dp))
    Text("كثافة البطاقات", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      UiDensityMode.entries.forEach { density ->
        FilterChip(selected = uiDensity == density, onClick = { onSelectDensity(density) }, label = { Text(density.labelAr) })
      }
    }
  }
}

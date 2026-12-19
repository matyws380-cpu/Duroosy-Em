package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.material3.minimumInteractiveComponentSize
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

private const val TOTAL_ONBOARDING_STEPS = 4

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
  // Always locked to Egyptian Baccalaureate 2nd Year (2026–2027) per product scope
  val lockedCountry = EducationCountry.EGYPT
  val lockedStage = StudyStage.BAC_2

  var step by remember { mutableIntStateOf(initialStep.coerceIn(0, TOTAL_ONBOARDING_STEPS - 1)) }
  var studentName by remember { mutableStateOf(initialStudentName.ifBlank { "أحمد" }) }
  var selectedTrack by remember {
    mutableStateOf(
      if (initialTrack.name.startsWith("EGY_BAC_")) initialTrack else BacTrack.EGY_BAC_MED_PHYS
    )
  }
  var autoAddSubjects by remember { mutableStateOf(true) }
  var dailyGoal by remember { mutableIntStateOf(3) }
  var autoPlanHours by remember { mutableIntStateOf(4) }
  var restDays by remember { mutableStateOf(emptySet<Int>()) }
  var themeStyle by remember { mutableStateOf(AppThemeStyle.COSMIC_VIOLET) }
  var darkMode by remember { mutableStateOf(DarkModePreference.DARK) }
  var uiDensity by remember { mutableStateOf(UiDensityMode.COMFORTABLE) }

  val stepTitles = remember { listOf("التعريف", "المسار", "الخطة", "المظهر") }

  CosmicBackground {
    Box(
      modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 14.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Header + sleek 4-step progress
        Column(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "دُرُوسي • Duroosy",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
              )
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
              ) {
                Text(
                  text = "2026–2027",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
            TextButton(
              onClick = {
                onComplete(
                  studentName.trim().ifEmpty { "أحمد" },
                  lockedCountry,
                  lockedStage,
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
              modifier = Modifier.minimumInteractiveComponentSize().testTag("onboarding_skip_button"),
            ) {
              Text("تخطي الآن")
            }
          }

          LinearProgressIndicator(
            progress = { (step + 1) / TOTAL_ONBOARDING_STEPS.toFloat() },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            stepTitles.forEachIndexed { idx, label ->
              val active = idx == step
              val completed = idx < step
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(18.dp)
                      .clip(CircleShape)
                      .background(
                        when {
                          completed -> MaterialTheme.colorScheme.primary
                          active -> MaterialTheme.colorScheme.primaryContainer
                          else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        }
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (completed) {
                    Icon(
                      Icons.Filled.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onPrimary,
                      modifier = Modifier.size(12.dp),
                    )
                  } else {
                    Text(
                      text = "${idx + 1}",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color =
                        if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (active || completed) FontWeight.Bold else FontWeight.Normal,
                  color =
                    if (active) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        // Scrollable step content with smooth transitions
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(14.dp),
          modifier =
            Modifier.weight(1f)
              .fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(vertical = 16.dp),
        ) {
          AnimatedContent(
            targetState = step,
            transitionSpec = {
              val direction = if (targetState > initialState) -1 else 1
              (slideInHorizontally { it * direction / 4 } + fadeIn()) togetherWith
                (slideOutHorizontally { -it * direction / 4 } + fadeOut())
            },
            label = "onboarding_step",
          ) { currentStep ->
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              when (currentStep) {
                0 -> OnboardingNameStep(studentName = studentName, onNameChange = { studentName = it })
                1 ->
                  OnboardingTrackStep(
                    selectedTrack = selectedTrack,
                    autoAddSubjects = autoAddSubjects,
                    onSelectTrack = { selectedTrack = it },
                    onToggleAutoAdd = { autoAddSubjects = it },
                  )
                2 ->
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
          }
        }

        // Bottom navigation bar
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (step > 0) {
            OutlinedButton(
              onClick = {
                step--
                onStepChange(step)
              },
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.weight(1f).height(50.dp).testTag("onboarding_prev_button"),
            ) {
              Text("السابق", fontWeight = FontWeight.Bold)
            }
          }
          CosmicGradientButton(
            text = if (step < TOTAL_ONBOARDING_STEPS - 1) "التالي" else "ابدأ رحلة التفوق",
            icon = if (step < TOTAL_ONBOARDING_STEPS - 1) Icons.AutoMirrored.Filled.ArrowForward else Icons.Filled.RocketLaunch,
            onClick = {
              if (step < TOTAL_ONBOARDING_STEPS - 1) {
                step++
                onStepChange(step)
              } else {
                onComplete(
                  studentName.trim().ifEmpty { "أحمد" },
                  lockedCountry,
                  lockedStage,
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
            modifier = Modifier.weight(2f).height(50.dp).testTag("onboarding_next_button"),
          )
        }
      }
    }
  }
}

@Composable
private fun OnboardingNameStep(studentName: String, onNameChange: (String) -> Unit) {
  Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
    CosmicBookLogoArt(modifier = Modifier.fillMaxSize())
  }
  Text(
    text = "مرحباً بك في دُرُوسي",
    style = MaterialTheme.typography.headlineMedium,
    fontWeight = FontWeight.ExtraBold,
    textAlign = TextAlign.Center,
  )
  Surface(
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        Icons.Filled.Verified,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = "الصف الثاني الثانوي • البكالوريا المصرية 2026–2027",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
      )
    }
  }
  Text(
    text = "منصتك المتكاملة لشرح الدروس، الكتب الرسمية، بنوك الأسئلة، خطة المذاكرة الذكية، والمساعد الشخصي دُرّي.",
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
    modifier = Modifier.padding(horizontal = 8.dp),
  )
  GlowingGlassCard(modifier = Modifier.fillMaxWidth()) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          Icons.Filled.Person,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          "ما اسمك لنخصص تجربتك؟",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }
      OutlinedTextField(
        value = studentName,
        onValueChange = onNameChange,
        label = { Text("اسم الطالب") },
        placeholder = { Text("مثال: أحمد، مريم، يوسف") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input"),
      )
    }
  }
}

@Composable
private fun OnboardingTrackStep(
  selectedTrack: BacTrack,
  autoAddSubjects: Boolean,
  onSelectTrack: (BacTrack) -> Unit,
  onToggleAutoAdd: (Boolean) -> Unit,
) {
  Icon(
    Icons.Filled.School,
    contentDescription = null,
    tint = MaterialTheme.colorScheme.primary,
    modifier = Modifier.size(40.dp),
  )
  Text(
    "اختر مسارك في تانية بكالوريا",
    style = MaterialTheme.typography.headlineSmall,
    fontWeight = FontWeight.ExtraBold,
    textAlign = TextAlign.Center,
  )
  Text(
    "المواد الأساسية المشتركة ثابتة لجميع الطلاب، وتختار مادة تخصصية واحدة حسب مسارك.",
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
  )
  GlowingGlassCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
    val trackOptions = remember {
      listOf(
        BacTrack.EGY_BAC_MED_PHYS,
        BacTrack.EGY_BAC_MED_MATH,
        BacTrack.EGY_BAC_ENG_CHEM,
        BacTrack.EGY_BAC_ENG_CS,
        BacTrack.EGY_BAC_BIZ_ACC,
        BacTrack.EGY_BAC_BIZ_MGT,
        BacTrack.EGY_BAC_ARTS_PSY,
        BacTrack.EGY_BAC_ARTS_FR,
        BacTrack.NONE,
      )
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      trackOptions.forEach { track ->
        val isSel = selectedTrack == track
        Surface(
          shape = RoundedCornerShape(14.dp),
          color =
            if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
          border =
            BorderStroke(
              width = if (isSel) 1.5.dp else 1.dp,
              color =
                if (isSel) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
            ),
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(14.dp))
              .clickable { onSelectTrack(track) }
              .testTag("onboarding_track_${track.name.lowercase()}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(26.dp)
                  .clip(CircleShape)
                  .background(
                    if (isSel) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                if (isSel) Icons.Filled.Check else Icons.Filled.School,
                contentDescription = null,
                tint =
                  if (isSel) MaterialTheme.colorScheme.onPrimary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                track.labelAr,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (track.seeds.isNotEmpty()) {
                Text(
                  track.seeds.joinToString(" • ") { it.name },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(top = 3.dp),
                )
              }
            }
          }
        }
      }
    }
    if (selectedTrack.seeds.isNotEmpty()) {
      Spacer(Modifier.height(10.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onToggleAutoAdd(!autoAddSubjects) }
            .padding(horizontal = 4.dp),
      ) {
        Checkbox(checked = autoAddSubjects, onCheckedChange = onToggleAutoAdd)
        Spacer(Modifier.width(4.dp))
        Text("أضف مواد هذا المسار تلقائياً لحسابي", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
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
  Icon(
    Icons.Filled.Schedule,
    contentDescription = null,
    tint = MaterialTheme.colorScheme.primary,
    modifier = Modifier.size(40.dp),
  )
  Text(
    "اضبط إيقاع مذاكرتك اليومي",
    style = MaterialTheme.typography.headlineSmall,
    fontWeight = FontWeight.ExtraBold,
    textAlign = TextAlign.Center,
  )
  Text(
    "يمكنك تعديل هذه الإعدادات لاحقاً في أي وقت من صفحة الإعدادات.",
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
  )
  GlowingGlassCard(modifier = Modifier.fillMaxWidth()) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("هدف الدروس اليومي: $dailyGoal دروس", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(2, 3, 4, 5, 6, 8).forEach { count ->
            FilterChip(
              selected = dailyGoal == count,
              onClick = { onDailyGoalChange(count) },
              label = { Text("$count دروس") },
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
          }
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("ساعات المذاكرة المتاحة يومياً: $autoPlanHours ساعات", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(2, 3, 4, 6, 8).forEach { hrs ->
            FilterChip(
              selected = autoPlanHours == hrs,
              onClick = { onAutoPlanHoursChange(hrs) },
              label = { Text("$hrs س") },
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
          }
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("أيام الراحة الأسبوعية (اختياري)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          StudyWeekDay.entries.forEach { day ->
            FilterChip(
              selected = day.index in restDays,
              onClick = { onToggleRestDay(day.index) },
              label = { Text(day.labelAr) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
          }
        }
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
  Icon(
    Icons.Filled.Palette,
    contentDescription = null,
    tint = MaterialTheme.colorScheme.primary,
    modifier = Modifier.size(40.dp),
  )
  Text(
    "اختر المظهر المريح لعينيك",
    style = MaterialTheme.typography.headlineSmall,
    fontWeight = FontWeight.ExtraBold,
    textAlign = TextAlign.Center,
  )
  Text(
    "تجربة قراءة مريحة للمذاكرة الطويلة ليلاً ونهاراً.",
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
  )
  GlowingGlassCard(modifier = Modifier.fillMaxWidth()) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("السمة اللونية", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          AppThemeStyle.entries.forEach { style ->
            FilterChip(
              selected = themeStyle == style,
              onClick = { onSelectTheme(style) },
              leadingIcon = { Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(style.accentPreviewHex))) },
              label = { Text(style.labelAr) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
          }
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("وضع الإضاءة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          DarkModePreference.entries.forEach { mode ->
            FilterChip(
              selected = darkMode == mode,
              onClick = { onSelectDarkMode(mode) },
              label = { Text(mode.labelAr) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
          }
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("كثافة البطاقات", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          UiDensityMode.entries.forEach { density ->
            FilterChip(
              selected = uiDensity == density,
              onClick = { onSelectDensity(density) },
              label = { Text(density.labelAr) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            )
          }
        }
      }
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
          Text(
            "جاهز! اضغط «ابدأ رحلة التفوق» للدخول إلى مناهجك ومهامك فوراً.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

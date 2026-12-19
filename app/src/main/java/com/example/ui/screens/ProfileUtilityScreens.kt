package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SubjectEntity
import com.example.ui.StudyUiState
import com.example.ui.components.CosmicBackground
import com.example.ui.components.GlowingGlassCard
import com.example.ui.theme.CosmicGold
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradeCalculatorScreen(
  uiState: StudyUiState,
  onBack: () -> Unit,
  onUpdateSubjectGrade: (SubjectEntity, Double?, Double, Boolean) -> Unit,
) {
  BackHandler(onBack = onBack)

  val earned = uiState.egyptianBacEarnedGrade
  val maxTotal = uiState.egyptianBacMaxGrade.coerceAtLeast(1.0)
  val percent = ((earned / maxTotal) * 100.0).roundToInt().coerceIn(0, 100)

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        TopAppBar(
          title = { Text("حاسبة المجموع (البكالوريا 400)") },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            GlowingGlassCard(accentColor = CosmicGold) {
              Text("مجموعك التقديري داخل المجموع", style = MaterialTheme.typography.labelLarge)
              Spacer(Modifier.height(4.dp))
              Text(
                text = "${earned.toInt()} / ${maxTotal.toInt()} ($percent%)",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = CosmicGold,
              )
              Text(
                text = "المواد غير المضافة للمجموع (مثل التربية الدينية) مستبعدة تلقائياً من الحساب النهائي.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          items(uiState.subjects, key = { it.subject.id }) { group ->
            val subj = group.subject
            var gradeText by remember(subj.id, subj.currentGrade) {
              mutableStateOf(subj.currentGrade?.toInt()?.toString().orEmpty())
            }
            var excluded by remember(subj.id, subj.isExcludedFromTotal) {
              mutableStateOf(subj.isExcludedFromTotal)
            }
            GlowingGlassCard(contentPadding = PaddingValues(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(subj.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Text("النهاية العظمى: ${subj.maxGrade.toInt()}", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedTextField(
                  value = gradeText,
                  onValueChange = { gradeText = it },
                  label = { Text("درجتك") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  modifier = Modifier.width(104.dp),
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.clickable {
                    excluded = !excluded
                    onUpdateSubjectGrade(subj, gradeText.toDoubleOrNull(), subj.maxGrade, excluded)
                  },
                ) {
                  Checkbox(
                    checked = excluded,
                    onCheckedChange = {
                      excluded = it
                      onUpdateSubjectGrade(subj, gradeText.toDoubleOrNull(), subj.maxGrade, it)
                    },
                  )
                  Text("خارج المجموع", style = MaterialTheme.typography.labelSmall)
                }
                TextButton(
                  onClick = {
                    onUpdateSubjectGrade(subj, gradeText.toDoubleOrNull(), subj.maxGrade, excluded)
                  }
                ) {
                  Text("تحديث الدرجة")
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutPrivacyScreen(onBack: () -> Unit) {
  BackHandler(onBack = onBack)

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        TopAppBar(
          title = { Text("حول التطبيق والخصوصية") },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp), contentAlignment = Alignment.TopCenter) {
        GlowingGlassCard(modifier = Modifier.widthIn(max = 680.dp)) {
          Text("دروسي • Duroosy 5.0", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
          Spacer(Modifier.height(10.dp))
          Text(
            text = "منصة مذاكرة ذكية متكاملة مع دُرّي AI لتنظيم المواد والمتراكم، المراجعة المتباعدة SM-2، بروفات الامتحانات، تحليل الملازم، ومساعد الحفظ وتدبر الفهم.",
            style = MaterialTheme.typography.bodyMedium,
          )
          Spacer(Modifier.height(14.dp))
          Text("الخصوصية وحماية البيانات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Spacer(Modifier.height(6.dp))
          Text(
            text = "• جميع موادك ودروسك وبطاقاتك وملفاتك PDF وسجلات الأخطاء والنسخ الاحتياطية (ZIP المشمولة بفحص SHA-256) تحفظ محلياً داخل جهازك ولا تُباع أو تُشارك مع أي طرف ثالث.\n• عند استخدام دُرّي AI أو تصحيح المسائل أو إنشاء الامتحانات، تُرسل البيانات التي تختارها فقط لحظة ضغطك على زر الإرسال لتقديم الإجابة.\n• الإدخال الصوتي يطلب إذن الميكروفون فقط عند الضغط على زر التحدث، وتتم المعالجة عبر خدمة التعرف الصوتي على جهازك.\n• التحقق من التحديثات يتصل فقط بملف latest.json على مستودع GitHub الرسمي للتطبيق، ولا يُثبت أي تحديث دون موافقتك وبعد التحقق من بصمة SHA-256.\n• يمكنك استعراض المساحة المستخدمة وتنظيف الملفات المؤقتة أو حذف جميع بياناتك في أي وقت من الإعدادات.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

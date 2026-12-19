package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Report
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.community.BugReport
import com.example.community.CommunityOpinion
import com.example.community.CommunityRepository
import com.example.community.CommunityStatus
import com.example.community.ContentReport
import com.example.community.FeatureSuggestion
import com.example.ui.components.GlowingGlassCard
import com.example.ui.theme.DoneEmerald
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.RoyalBlueBright
import com.example.ui.theme.UrgentCoral
import kotlinx.coroutines.launch

@Composable
fun CommunityAdminPanel(
  repository: CommunityRepository,
  suggestions: List<FeatureSuggestion>,
  opinions: List<CommunityOpinion>,
  totalRatingsCount: Int,
  averageStars: Double,
  onRefreshAll: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val scope = rememberCoroutineScope()
  var adminSubTab by remember { mutableStateOf(0) } // 0=Stats & Suggestions, 1=Bug Reports, 2=Abuse Reports
  var bugReports by remember { mutableStateOf<List<BugReport>>(emptyList()) }
  var contentReports by remember { mutableStateOf<List<ContentReport>>(emptyList()) }
  var editingSuggestion by remember { mutableStateOf<FeatureSuggestion?>(null) }
  var mergingSource by remember { mutableStateOf<FeatureSuggestion?>(null) }
  var editingBug by remember { mutableStateOf<BugReport?>(null) }

  fun reloadAdminData() {
    scope.launch {
      repository.fetchAllBugReportsForAdmin().onSuccess { bugReports = it }
      repository.fetchContentReportsForAdmin().onSuccess { contentReports = it }
    }
  }

  LaunchedEffect(Unit) { reloadAdminData() }

  editingSuggestion?.let { suggestion ->
    var selectedStatus by remember(suggestion.id) { mutableStateOf(suggestion.statusEnum) }
    var replyText by remember(suggestion.id) { mutableStateOf(suggestion.adminReply) }
    AlertDialog(
      onDismissRequest = { editingSuggestion = null },
      title = { Text("إدارة الاقتراح: ${suggestion.title.take(32)}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CommunityStatus.entries.forEach { status ->
              FilterChip(
                selected = selectedStatus == status,
                onClick = { selectedStatus = status },
                label = { Text(status.labelAr) },
              )
            }
          }
          OutlinedTextField(
            value = replyText,
            onValueChange = { replyText = it },
            label = { Text(if (selectedStatus == CommunityStatus.WONT_FIX) "سبب الرفض / الرد" else "رد الإدارة") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          scope.launch {
            repository.adminUpdateSuggestion(suggestion, selectedStatus, replyText)
              .onSuccess {
                onShowMessage("تم تحديث حالة الاقتراح وإشعار المستخدم ✓")
                editingSuggestion = null
                onRefreshAll()
              }
              .onFailure { onShowMessage(it.localizedMessage ?: "تعذر التحديث") }
          }
        }) { Text("حفظ") }
      },
      dismissButton = { TextButton(onClick = { editingSuggestion = null }) { Text("إلغاء") } },
    )
  }

  mergingSource?.let { source ->
    val targets = suggestions.filter { it.id != source.id && it.mergedIntoId.isBlank() }
    AlertDialog(
      onDismissRequest = { mergingSource = null },
      title = { Text("دمج الاقتراح مع حفظ الأصوات") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("اختر الاقتراح الرئيسي الذي ستُنقل إليه أصوات (${source.votesCount}):", style = MaterialTheme.typography.bodySmall)
          targets.take(6).forEach { target ->
            OutlinedButton(
              onClick = {
                scope.launch {
                  repository.adminMergeSuggestions(source, target.id)
                    .onSuccess {
                      onShowMessage("تم دمج الاقتراح مع الحفاظ على الأصوات ✓")
                      mergingSource = null
                      onRefreshAll()
                    }
                    .onFailure { onShowMessage(it.localizedMessage ?: "تعذر الدمج") }
                }
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("${target.title.take(28)} (${target.votesCount})")
            }
          }
          if (targets.isEmpty()) Text("لا توجد اقتراحات أخرى متاحة للدمج.", style = MaterialTheme.typography.bodySmall)
        }
      },
      confirmButton = {},
      dismissButton = { TextButton(onClick = { mergingSource = null }) { Text("إغلاق") } },
    )
  }

  editingBug?.let { bug ->
    var selectedStatus by remember(bug.id) { mutableStateOf(bug.statusEnum) }
    var replyText by remember(bug.id) { mutableStateOf(bug.adminReply) }
    AlertDialog(
      onDismissRequest = { editingBug = null },
      title = { Text("بلاغ ${bug.referenceCode}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(bug.description, style = MaterialTheme.typography.bodySmall)
          Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CommunityStatus.entries.forEach { status ->
              FilterChip(
                selected = selectedStatus == status,
                onClick = { selectedStatus = status },
                label = { Text(status.labelAr) },
              )
            }
          }
          OutlinedTextField(
            value = replyText,
            onValueChange = { replyText = it },
            label = { Text("رد الإدارة") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          scope.launch {
            repository.adminUpdateBugReport(bug, selectedStatus, replyText)
              .onSuccess {
                onShowMessage("تم تحديث البلاغ وإشعار صاحبه ✓")
                editingBug = null
                reloadAdminData()
              }
              .onFailure { onShowMessage(it.localizedMessage ?: "تعذر التحديث") }
          }
        }) { Text("حفظ") }
      },
      dismissButton = { TextButton(onClick = { editingBug = null }) { Text("إلغاء") } },
    )
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    GlowingGlassCard(accentColor = GoldAccent) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = GoldAccent)
        Text("لوحة إدارة المجتمع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
      }
      Spacer(Modifier.height(10.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AdminStatChip("التقييم", String.format("%.1f (%d)", averageStars, totalRatingsCount), Modifier.weight(1f))
        AdminStatChip("الآراء", "${opinions.size}", Modifier.weight(1f))
        AdminStatChip("الاقتراحات", "${suggestions.size}", Modifier.weight(1f))
        AdminStatChip("البلاغات", "${bugReports.size}", Modifier.weight(1f))
      }
    }

    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(selected = adminSubTab == 0, onClick = { adminSubTab = 0 }, label = { Text("الاقتراحات والآراء") })
      FilterChip(selected = adminSubTab == 1, onClick = { adminSubTab = 1 }, label = { Text("بلاغات الأعطال (${bugReports.size})") })
      FilterChip(selected = adminSubTab == 2, onClick = { adminSubTab = 2 }, label = { Text("البلاغات المخالفة (${contentReports.size})") })
    }

    when (adminSubTab) {
      0 -> {
        suggestions.forEach { s ->
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(s.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${s.votesCount} صوت • ${s.statusEnum.labelAr}", style = MaterialTheme.typography.labelSmall, color = RoyalBlueBright)
              }
              Text(s.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = { editingSuggestion = s },
                  modifier = Modifier.testTag("admin_edit_suggestion_${s.id}"),
                ) {
                  Icon(Icons.Filled.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("حالة / رد")
                }
                if (s.mergedIntoId.isBlank()) {
                  OutlinedButton(onClick = { mergingSource = s }) {
                    Icon(Icons.Filled.MergeType, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("دمج")
                  }
                }
              }
            }
          }
        }
        opinions.forEach { op ->
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text(op.authorDisplayName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                Text(
                  listOf(op.likedText, op.dislikedText, op.improvementText).filter { it.isNotBlank() }.joinToString(" • "),
                  style = MaterialTheme.typography.bodySmall,
                )
              }
              IconButton(
                onClick = {
                  scope.launch {
                    repository.deleteOpinion(op.id)
                      .onSuccess { onShowMessage("تم حذف الرأي"); onRefreshAll() }
                      .onFailure { onShowMessage(it.localizedMessage ?: "فشل الحذف") }
                  }
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.Delete, contentDescription = "حذف الرأي", tint = UrgentCoral)
              }
            }
          }
        }
      }

      1 -> {
        if (bugReports.isEmpty()) {
          Text("لا توجد بلاغات أعطال حالياً.", style = MaterialTheme.typography.bodySmall)
        }
        bugReports.forEach { bug ->
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, UrgentCoral.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.BugReport, contentDescription = null, tint = UrgentCoral, modifier = Modifier.size(18.dp))
                  Text("${bug.referenceCode} • ${bug.category}", fontWeight = FontWeight.Bold)
                }
                Text(bug.statusEnum.labelAr, style = MaterialTheme.typography.labelSmall, color = DoneEmerald)
              }
              Text(bug.description, style = MaterialTheme.typography.bodySmall)
              if (bug.deviceModel.isNotBlank() || bug.androidVersion.isNotBlank()) {
                Text(
                  "${bug.appVersion} • ${bug.deviceModel} • ${bug.androidVersion}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              OutlinedButton(onClick = { editingBug = bug }) { Text("تحديث الحالة والرد") }
            }
          }
        }
      }

      2 -> {
        if (contentReports.isEmpty()) {
          Text("لا توجد بلاغات إساءة حالياً.", style = MaterialTheme.typography.bodySmall)
        }
        contentReports.forEach { rep ->
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.Report, contentDescription = null, tint = UrgentCoral)
              Spacer(Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("${rep.targetType}: ${rep.reason}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                Text("معرّف المحتوى: ${rep.targetId}", style = MaterialTheme.typography.labelSmall)
              }
              IconButton(
                onClick = {
                  scope.launch {
                    repository.adminDeleteContentReport(rep.id)
                      .onSuccess { onShowMessage("تم إغلاق البلاغ"); reloadAdminData() }
                  }
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.Delete, contentDescription = "إغلاق البلاغ", tint = UrgentCoral)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdminStatChip(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

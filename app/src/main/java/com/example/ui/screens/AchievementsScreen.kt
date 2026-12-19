package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.StudyUiState
import com.example.ui.components.CosmicBackground
import com.example.ui.components.CosmicTrophyArt
import com.example.ui.components.GlowingGlassCard
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.DoneEmerald

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AchievementsScreen(
  uiState: StudyUiState,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        TopAppBar(
          title = { Text("الإنجازات والتحفيز") },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("achievements_back"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        LazyColumn(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          item {
            GlowingGlassCard(accentColor = CosmicGold) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Surface(
                    color = CosmicGold.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(50),
                  ) {
                    Text(
                      text = "المستوى ${uiState.studentLevel}",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.ExtraBold,
                      color = CosmicGold,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                  }
                  Text(
                    text = "${uiState.xpPoints} نقطة خبرة (XP)",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                  )
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      Icons.Filled.LocalFireDepartment,
                      contentDescription = null,
                      tint = CosmicMagenta,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = "سلسلة حالية: ${uiState.currentStreakDays} يوم • الأطول: ${uiState.longestStreakDays} يوم",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Box(modifier = Modifier.size(84.dp)) {
                  CosmicTrophyArt(modifier = Modifier.fillMaxSize())
                }
              }
              Spacer(Modifier.height(12.dp))
              LinearProgressIndicator(
                progress = { uiState.xpProgressToNextLevel },
                color = CosmicGold,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = "باقي ${250 - (uiState.xpPoints % 250)} XP للوصول للمستوى ${uiState.studentLevel + 1}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          item {
            Text(
              text = "مهام اليوم التحفيزية",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }

          items(uiState.dailyQuests) { quest ->
            GlowingGlassCard(
              accentColor = if (quest.completed) DoneEmerald else CosmicVioletPrimary,
              contentPadding = PaddingValues(14.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector =
                      if (quest.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (quest.completed) DoneEmerald else MaterialTheme.colorScheme.primary,
                  )
                  Text(quest.titleAr, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                  text = quest.progressText,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = if (quest.completed) DoneEmerald else MaterialTheme.colorScheme.primary,
                )
              }
              Spacer(Modifier.height(8.dp))
              LinearProgressIndicator(
                progress = { quest.fraction },
                color = if (quest.completed) DoneEmerald else CosmicVioletPrimary,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
              )
            }
          }

          item {
            Text(
              text = "أوسمة التفوق (${uiState.badges.count { it.unlocked }} / ${uiState.badges.size})",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }

          item {
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              uiState.badges.forEach { badge ->
                Surface(
                  shape = RoundedCornerShape(20.dp),
                  color =
                    if (badge.unlocked) MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                  border =
                    BorderStroke(
                      1.dp,
                      if (badge.unlocked) CosmicGold.copy(alpha = 0.55f)
                      else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                    ),
                  modifier = Modifier.fillMaxWidth(0.47f),
                ) {
                  Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(44.dp)
                          .clip(CircleShape)
                          .background(
                            if (badge.unlocked) Brush.linearGradient(listOf(CosmicGold, CosmicMagenta))
                            else Brush.linearGradient(
                              listOf(Color.Gray.copy(alpha = 0.3f), Color.Gray.copy(alpha = 0.3f))
                            )
                          ),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = if (badge.unlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = Color.White,
                      )
                    }
                    Text(
                      text = badge.titleAr,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = badge.descAr,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

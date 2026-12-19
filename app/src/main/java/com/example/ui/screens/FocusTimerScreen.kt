package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.FocusTimerState
import com.example.ui.components.AmbientSoundPlayer
import com.example.ui.components.CompletionRing
import com.example.ui.components.CosmicBackground
import com.example.ui.components.CosmicGradientButton
import com.example.ui.components.DorryExpression
import com.example.ui.components.DorryMascot
import com.example.ui.components.FocusAmbientMode
import com.example.ui.components.GlowingGlassCard
import com.example.ui.components.HapticManager
import com.example.ui.components.SoundManager
import com.example.ui.components.subjectColorForIndex
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicMagenta
import com.example.ui.theme.CosmicVioletPrimary
import com.example.ui.theme.DoneEmerald
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusTimerScreen(
  focusState: FocusTimerState,
  vibrateOnTimerEnd: Boolean,
  soundEnabled: Boolean = true,
  ambientVolume: Float = 0.7f,
  onAmbientVolumeChange: (Float) -> Unit = {},
  hapticsEnabled: Boolean = true,
  onSelectDurationMinutes: (Int) -> Unit,
  onAddMinutesDelta: (Int) -> Unit,
  onToggleRunning: () -> Unit,
  onReset: () -> Unit,
  onCompleteLesson: () -> Unit,
  onExit: () -> Unit,
) {
  BackHandler(onBack = onExit)

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val ambientPlayer = remember(context) { AmbientSoundPlayer(context.applicationContext) }
  var ambientMode by remember { mutableStateOf(FocusAmbientMode.OFF) }
  var keepScreenOn by remember { mutableStateOf(true) }

  LaunchedEffect(ambientVolume) {
    ambientPlayer.setVolume(ambientVolume)
  }

  LaunchedEffect(ambientMode, focusState.isRunning) {
    if (ambientMode != FocusAmbientMode.OFF && focusState.isRunning) {
      ambientPlayer.start(scope, ambientMode, ambientVolume)
    } else {
      ambientPlayer.stop()
    }
  }

  DisposableEffect(keepScreenOn, focusState.isRunning) {
    val window = (context as? Activity)?.window
    if (keepScreenOn && focusState.isRunning) {
      window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    } else {
      window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    onDispose {
      window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
  }

  DisposableEffect(Unit) {
    onDispose { ambientPlayer.stop() }
  }

  LaunchedEffect(focusState.completionSignal) {
    if (focusState.completionSignal > 0) {
      SoundManager.playTimerComplete(context, soundEnabled)
      HapticManager.triggerTimerComplete(context, vibrateOnTimerEnd && hapticsEnabled)
    }
  }

  val lessonItem = focusState.lessonWithSubject ?: return
  val subjectColor = subjectColorForIndex(lessonItem.subject.colorIndex)
  val progress =
    if (focusState.totalSeconds == 0) 0f
    else focusState.remainingSeconds.toFloat() / focusState.totalSeconds.toFloat()

  val mins = focusState.remainingSeconds / 60
  val secs = focusState.remainingSeconds % 60
  val formattedTime = String.format(Locale.US, "%02d:%02d", mins, secs)

  CosmicBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        TopAppBar(
          title = { Text(stringResource(R.string.focus_session_title)) },
          navigationIcon = {
            IconButton(
              onClick = {
                ambientPlayer.stop()
                onExit()
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("focus_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
              )
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          modifier =
            Modifier.widthIn(max = 560.dp)
              .fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(vertical = 14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Surface(
            color = subjectColor.copy(alpha = 0.16f),
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = lessonItem.subject.name,
              style = MaterialTheme.typography.labelLarge,
              color = subjectColor,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
          }

          Text(
            text = lessonItem.lesson.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
          )

          if (lessonItem.lesson.notes.isNotBlank()) {
            GlowingGlassCard(contentPadding = PaddingValues(12.dp)) {
              Text(
                text = lessonItem.lesson.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            listOf(5 to "استراحة 5 د", 15 to "15 د", 25 to "25 د", 45 to "45 د", 60 to "60 د").forEach { (minutesOption, label) ->
              val isSelected = focusState.totalSeconds == minutesOption * 60
              FilterChip(
                selected = isSelected,
                onClick = { onSelectDurationMinutes(minutesOption) },
                label = { Text(label) },
              )
            }
          }

          GlowingGlassCard(
            accentColor = subjectColor,
            contentPadding = PaddingValues(22.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              CompletionRing(
                progress = progress,
                ringSize = 220.dp,
                strokeWidth = 15.dp,
                activeColor = subjectColor,
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  DorryMascot(
                    expression =
                      when {
                        focusState.completionSignal > 0 && !focusState.isRunning && focusState.remainingSeconds == 0 -> DorryExpression.CELEBRATING
                        focusState.isRunning -> DorryExpression.STUDYING
                        focusState.totalSeconds == 5 * 60 -> DorryExpression.SLEEPING
                        else -> DorryExpression.ENCOURAGING
                      },
                    size = 44.dp,
                  )
                  Text(
                    text = formattedTime,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                  )
                  Text(
                    text =
                      when {
                        focusState.isRunning && focusState.totalSeconds == 5 * 60 -> "استراحة قصيرة مريحة"
                        focusState.isRunning -> "وضع التركيز العميق نشط"
                        else -> "جاهز للبدء"
                      },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (focusState.isRunning) CosmicCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                OutlinedButton(
                  onClick = { onAddMinutesDelta(1) },
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.testTag("focus_add_1m"),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("1 د")
                }
                OutlinedButton(
                  onClick = { onAddMinutesDelta(5) },
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.testTag("focus_add_5m"),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("5 د")
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                OutlinedButton(
                  onClick = onReset,
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.weight(1f).height(50.dp).testTag("focus_reset_button"),
                ) {
                  Icon(Icons.Filled.Refresh, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text(stringResource(R.string.focus_reset))
                }

                CosmicGradientButton(
                  text =
                    if (focusState.isRunning) stringResource(R.string.focus_pause)
                    else stringResource(R.string.focus_start),
                  icon = if (focusState.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                  onClick = onToggleRunning,
                  colors = listOf(CosmicVioletPrimary, CosmicMagenta),
                  modifier = Modifier.weight(1.3f).height(50.dp).testTag("focus_toggle_button"),
                )
              }
            }
          }

          GlowingGlassCard(contentPadding = PaddingValues(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = CosmicCyan, modifier = Modifier.size(18.dp))
                Text("أصوات مساعدة للتركيز", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
              }
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.LightMode, contentDescription = null, tint = subjectColor, modifier = Modifier.size(16.dp))
                Text("إبقاء الشاشة مضاءة", style = MaterialTheme.typography.labelSmall)
                Switch(
                  checked = keepScreenOn,
                  onCheckedChange = { keepScreenOn = it },
                  modifier = Modifier.testTag("focus_keep_screen_on_switch"),
                )
              }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FocusAmbientMode.entries.forEach { mode ->
                FilterChip(
                  selected = ambientMode == mode,
                  onClick = { ambientMode = mode },
                  label = { Text(mode.labelAr) },
                )
              }
            }
            if (ambientMode != FocusAmbientMode.OFF) {
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "مستوى الصوت", tint = CosmicCyan, modifier = Modifier.size(18.dp))
                Slider(
                  value = ambientVolume,
                  onValueChange = { vol ->
                    ambientPlayer.setVolume(vol)
                    onAmbientVolumeChange(vol)
                  },
                  valueRange = 0.1f..1.0f,
                  modifier = Modifier.weight(1f).testTag("focus_ambient_volume_slider"),
                )
                Text("${(ambientVolume * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
              }
            }
          }

          Button(
            onClick = {
              ambientPlayer.stop()
              onCompleteLesson()
            },
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DoneEmerald),
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("focus_complete_button"),
          ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.focus_complete_lesson), fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

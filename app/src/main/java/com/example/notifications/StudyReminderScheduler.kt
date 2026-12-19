package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppNotificationEntity
import com.example.data.DuroosyDatabase
import com.example.data.StudyPreferencesRepository
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val CHANNEL_ID = "duroosy_daily_reminder"
private const val FOCUS_CHANNEL_ID = "duroosy_focus_session"
private const val ALERTS_CHANNEL_ID = "duroosy_smart_alerts"
private const val NOTIFICATION_ID = 2001
private const val FOCUS_NOTIFICATION_ID = 2002
private const val SMART_ALERT_NOTIFICATION_ID = 2003
private const val REQUEST_CODE = 2001

class StudyReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val pendingResult = goAsync()
    val appCtx = context.applicationContext
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val prefs = StudyPreferencesRepository(appCtx).preferences.first()
        val nowHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (StudyReminderScheduler.isInQuietHours(
            hour = nowHour,
            quietHoursEnabled = prefs.quietHoursEnabled,
            quietStartHour = prefs.quietStartHour,
            quietEndHour = prefs.quietEndHour,
          )
        ) {
          return@launch
        }

        val title = "وقت المذاكرة في دروسي"
        val body = "راجع خطة النهاردة وخلّص درس جديد من المتراكم!"

        runCatching {
          DuroosyDatabase.getInstance(appCtx)
            .appNotificationDao()
            .insertNotification(
              AppNotificationEntity(
                type = "REMINDER",
                title = title,
                body = body,
              )
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          val granted =
            ContextCompat.checkSelfPermission(appCtx, Manifest.permission.POST_NOTIFICATIONS) ==
              PackageManager.PERMISSION_GRANTED
          if (!granted) return@launch
        }

        StudyReminderScheduler.ensureChannel(appCtx)

        val launchIntent =
          Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
          }
        val contentIntent =
          PendingIntent.getActivity(
            appCtx,
            REQUEST_CODE,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
          )

        val notification =
          NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_duroosy)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching { NotificationManagerCompat.from(appCtx).notify(NOTIFICATION_ID, notification) }
      } finally {
        pendingResult.finish()
      }
    }
  }
}

class StudyBootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    val supported =
      action == Intent.ACTION_BOOT_COMPLETED ||
        action == Intent.ACTION_MY_PACKAGE_REPLACED ||
        action == Intent.ACTION_TIME_CHANGED ||
        action == Intent.ACTION_TIMEZONE_CHANGED
    if (!supported) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val prefs = StudyPreferencesRepository(context.applicationContext).preferences.first()
        if (prefs.reminderEnabled) {
          StudyReminderScheduler.scheduleDaily(
            context = context.applicationContext,
            hour = prefs.reminderHour,
            minute = prefs.reminderMinute,
          )
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}

object StudyReminderScheduler {
  fun isInQuietHours(
    hour: Int,
    quietHoursEnabled: Boolean,
    quietStartHour: Int,
    quietEndHour: Int,
  ): Boolean {
    if (!quietHoursEnabled) return false
    val h = hour.coerceIn(0, 23)
    val start = quietStartHour.coerceIn(0, 23)
    val end = quietEndHour.coerceIn(0, 23)
    if (start == end) return false
    return if (start > end) {
      h >= start || h < end
    } else {
      h in start until end
    }
  }

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      val dailyChannel =
        NotificationChannel(
          CHANNEL_ID,
          "تذكير المذاكرة اليومي",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = "إشعار يومي لتذكيرك بمراجعة دروسك المتراكمة وخطة اليوم"
        }
      val focusChannel =
        NotificationChannel(
          FOCUS_CHANNEL_ID,
          "جلسة التركيز النشطة",
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = "يعرض مؤقت جلسة التركيز الجارية بهدوء بدون إزعاج"
        }
      val alertsChannel =
        NotificationChannel(
          ALERTS_CHANNEL_ID,
          "تنبيهات الامتحانات والمراجعة",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = "تنبيهات اقتراب الامتحان والبطاقات المستحقة للمراجعة"
        }
      manager?.createNotificationChannel(dailyChannel)
      manager?.createNotificationChannel(focusChannel)
      manager?.createNotificationChannel(alertsChannel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun showFocusOngoingNotification(
    context: Context,
    title: String,
    subtitle: String,
    remainingMinutes: Int,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannel(context)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val contentIntent =
      PendingIntent.getActivity(
        context,
        FOCUS_NOTIFICATION_ID,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val notification =
      NotificationCompat.Builder(context, FOCUS_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_stat_duroosy)
        .setContentTitle(title)
        .setContentText("$subtitle • متبقٍ نحو $remainingMinutes د")
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setContentIntent(contentIntent)
        .build()
    runCatching { NotificationManagerCompat.from(context).notify(FOCUS_NOTIFICATION_ID, notification) }
  }

  fun cancelFocusOngoingNotification(context: Context) {
    runCatching { NotificationManagerCompat.from(context).cancel(FOCUS_NOTIFICATION_ID) }
  }

  fun postSmartAlert(context: Context, title: String, body: String) {
    if (!hasNotificationPermission(context)) return
    ensureChannel(context)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val contentIntent =
      PendingIntent.getActivity(
        context,
        SMART_ALERT_NOTIFICATION_ID,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val notification =
      NotificationCompat.Builder(context, ALERTS_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_stat_duroosy)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()
    runCatching { NotificationManagerCompat.from(context).notify(SMART_ALERT_NOTIFICATION_ID, notification) }
  }

  fun scheduleDaily(context: Context, hour: Int, minute: Int) {
    ensureChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pendingIntent = buildPendingIntent(context)

    val now = Calendar.getInstance()
    val target =
      Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        set(Calendar.MINUTE, minute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (!after(now)) {
          add(Calendar.DAY_OF_YEAR, 1)
        }
      }

    alarmManager.setInexactRepeating(
      AlarmManager.RTC_WAKEUP,
      target.timeInMillis,
      AlarmManager.INTERVAL_DAY,
      pendingIntent,
    )
  }

  fun cancel(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    alarmManager.cancel(buildPendingIntent(context))
  }

  private fun buildPendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, StudyReminderReceiver::class.java)
    return PendingIntent.getBroadcast(
      context,
      REQUEST_CODE,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}

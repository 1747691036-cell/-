package com.deskpulse.app.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.glance.appwidget.updateAll
import com.deskpulse.app.DeskPulseApp
import com.deskpulse.app.MainActivity
import com.deskpulse.app.R
import com.deskpulse.app.data.model.WorkSessionRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate

class WorkTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickerJob: Job? = null
    private var workDurationSeconds = 60 * 60
    private var breakDurationSeconds = 5 * 60

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_WORK -> {
                workDurationSeconds = (intent.getIntExtra(EXTRA_WORK_MINUTES, 60)) * 60
                breakDurationSeconds = (intent.getIntExtra(EXTRA_BREAK_MINUTES, 5)) * 60
                startWorkSession()
            }
            ACTION_TOGGLE_PAUSE -> togglePause()
            ACTION_START_STAND_BREAK -> startStandingBreak()
            ACTION_SNOOZE -> snoozeTenMinutes()
            ACTION_SKIP_BREAK -> startNextWorkRound()
            ACTION_ALARM_TRIGGERED -> triggerStandReminder()
            ACTION_END_WORK -> endWorkSession()
        }
        return START_STICKY
    }

    private fun startWorkSession() {
        val now = System.currentTimeMillis()
        TimerStateHolder.update {
            WorkTimerUiState(
                phase = WorkPhase.WORKING,
                remainingSeconds = workDurationSeconds,
                totalPhaseSeconds = workDurationSeconds,
                isPaused = false,
                sessionStartMillis = now,
                accumulatedWorkSeconds = 0,
                standUpsCompleted = 0,
                waterCups = it.waterCups,
                currentStretchTip = WorkTimerUiState.STRETCH_TIPS.random(),
                lastSummary = null
            )
        }
        startForegroundInternal(buildOngoingNotification())
        scheduleExactBackupAlarm(workDurationSeconds)
        startTicker()
    }

    private fun startNextWorkRound() {
        cancelStandAlertNotification()
        TimerStateHolder.update {
            it.copy(
                phase = WorkPhase.WORKING,
                remainingSeconds = workDurationSeconds,
                totalPhaseSeconds = workDurationSeconds,
                isPaused = false
            )
        }
        updateOngoingNotification()
        scheduleExactBackupAlarm(workDurationSeconds)
        startTicker()
    }

    private fun startStandingBreak() {
        cancelStandAlertNotification()
        cancelBackupAlarm()
        TimerStateHolder.update {
            it.copy(
                phase = WorkPhase.STANDING_BREAK,
                remainingSeconds = breakDurationSeconds,
                totalPhaseSeconds = breakDurationSeconds,
                isPaused = false,
                standUpsCompleted = it.standUpsCompleted + 1,
                currentStretchTip = WorkTimerUiState.STRETCH_TIPS.random()
            )
        }
        updateOngoingNotification()
        startTicker()
    }

    private fun snoozeTenMinutes() {
        cancelStandAlertNotification()
        val snoozeSeconds = 10 * 60
        TimerStateHolder.update {
            it.copy(
                phase = WorkPhase.WORKING,
                remainingSeconds = snoozeSeconds,
                totalPhaseSeconds = snoozeSeconds,
                isPaused = false
            )
        }
        updateOngoingNotification()
        scheduleExactBackupAlarm(snoozeSeconds)
        startTicker()
    }

    private fun togglePause() {
        val current = TimerStateHolder.state.value
        if (current.phase == WorkPhase.IDLE || current.phase == WorkPhase.STAND_REMINDER) return
        val nextPaused = !current.isPaused
        TimerStateHolder.update { it.copy(isPaused = nextPaused) }
        if (nextPaused) {
            tickerJob?.cancel()
            cancelBackupAlarm()
        } else {
            if (current.phase == WorkPhase.WORKING) {
                scheduleExactBackupAlarm(current.remainingSeconds)
            }
            startTicker()
        }
        updateOngoingNotification()
    }

    private fun triggerStandReminder() {
        tickerJob?.cancel()
        cancelBackupAlarm()
        TimerStateHolder.update {
            it.copy(
                phase = WorkPhase.STAND_REMINDER,
                remainingSeconds = 0,
                isPaused = false,
                currentStretchTip = WorkTimerUiState.STRETCH_TIPS.random()
            )
        }
        vibrateAttention()
        postStandAlertNotification()
        updateOngoingNotification()
    }

    private fun endWorkSession() {
        tickerJob?.cancel()
        cancelBackupAlarm()
        cancelStandAlertNotification()

        val snap = TimerStateHolder.state.value
        val totalMinutes = (snap.accumulatedWorkSeconds / 60).coerceAtLeast(
            if (snap.sessionStartMillis > 0L) 1 else 0
        )

        if (snap.sessionStartMillis > 0L) {
            val app = application as DeskPulseApp
            serviceScope.launch(Dispatchers.IO) {
                app.container.workSessionDao.insert(
                    WorkSessionRecord(
                        dateKey = LocalDate.now().toString(),
                        startedAt = snap.sessionStartMillis,
                        endedAt = System.currentTimeMillis(),
                        totalWorkMinutes = totalMinutes,
                        standUpsCompleted = snap.standUpsCompleted,
                        waterCups = snap.waterCups
                    )
                )
            }
        }

        TimerStateHolder.update {
            WorkTimerUiState(
                phase = WorkPhase.IDLE,
                remainingSeconds = workDurationSeconds,
                totalPhaseSeconds = workDurationSeconds,
                waterCups = it.waterCups,
                lastSummary = if (snap.sessionStartMillis > 0L) {
                    DailySummary(
                        totalWorkMinutes = totalMinutes,
                        standUpsCompleted = snap.standUpsCompleted,
                        waterCups = snap.waterCups
                    )
                } else null
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                val current = TimerStateHolder.state.value
                if (current.isPaused) continue

                when (current.phase) {
                    WorkPhase.WORKING -> {
                        val next = current.remainingSeconds - 1
                        if (next <= 0) {
                            TimerStateHolder.update {
                                it.copy(accumulatedWorkSeconds = it.accumulatedWorkSeconds + 1)
                            }
                            triggerStandReminder()
                            break
                        } else {
                            TimerStateHolder.update {
                                it.copy(
                                    remainingSeconds = next,
                                    accumulatedWorkSeconds = it.accumulatedWorkSeconds + 1
                                )
                            }
                            if (next % 15 == 0) updateOngoingNotification()
                        }
                    }
                    WorkPhase.STANDING_BREAK -> {
                        val next = current.remainingSeconds - 1
                        if (next <= 0) {
                            startNextWorkRound()
                            break
                        } else {
                            TimerStateHolder.update { it.copy(remainingSeconds = next) }
                            if (next % 15 == 0) updateOngoingNotification()
                        }
                    }
                    else -> break
                }
            }
        }
    }

    private fun scheduleExactBackupAlarm(delaySeconds: Int) {
        val alarmManager = getSystemService(AlarmManager::class.java)
        val triggerAt = SystemClock.elapsedRealtime() + delaySeconds * 1000L
        val pi = backupAlarmPendingIntent()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
        }
    }

    private fun cancelBackupAlarm() {
        val alarmManager = getSystemService(AlarmManager::class.java)
        alarmManager.cancel(backupAlarmPendingIntent())
    }

    private fun backupAlarmPendingIntent(): PendingIntent {
        val intent = Intent(this, StandAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            this,
            REQ_BACKUP_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun startForegroundInternal(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIF_ID_ONGOING,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIF_ID_ONGOING, notification)
        }
    }

    private fun updateOngoingNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_ID_ONGOING, buildOngoingNotification())
        serviceScope.launch {
            try {
                com.deskpulse.app.widget.DeskPulseWidget().updateAll(this@WorkTimerService)
            } catch (_: Exception) {}
        }
    }

    private fun buildOngoingNotification(): Notification {
        val s = TimerStateHolder.state.value
        val title = when (s.phase) {
            WorkPhase.WORKING -> if (s.isPaused) "已暂停 · 剩余 ${s.formattedTime}" else "久坐计时中 · 剩余 ${s.formattedTime}"
            WorkPhase.STAND_REMINDER -> "已久坐到点，快起来活动一下！"
            WorkPhase.STANDING_BREAK -> "站立放松中 · 剩余 ${s.formattedTime}"
            WorkPhase.IDLE -> "DeskPulse 待命中"
        }
        val text = "今日已起身 ${s.standUpsCompleted} 次 · 喝水 ${s.waterCups} 杯"

        val openAppIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, DeskPulseApp.CHANNEL_ONGOING_TIMER)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)

        if (s.phase == WorkPhase.STAND_REMINDER) {
            builder.addAction(0, "已起身", serviceActionIntent(ACTION_START_STAND_BREAK, 101))
            builder.addAction(0, "延后10分", serviceActionIntent(ACTION_SNOOZE, 102))
        }
        builder.addAction(0, "离开座位", serviceActionIntent(ACTION_END_WORK, 103))
        return builder.build()
    }

    private fun postStandAlertNotification() {
        val openAppIntent = PendingIntent.getActivity(
            this, 1, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, DeskPulseApp.CHANNEL_STAND_ALERT)
            .setSmallIcon(R.drawable.ic_notification_timer)
            .setContentTitle("该起来站一会儿啦！")
            .setContentText(TimerStateHolder.state.value.currentStretchTip)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "开始站立休息", serviceActionIntent(ACTION_START_STAND_BREAK, 201))
            .addAction(0, "延后10分钟", serviceActionIntent(ACTION_SNOOZE, 202))
            .build()

        getSystemService(NotificationManager::class.java).notify(NOTIF_ID_ALERT, notif)
    }

    private fun cancelStandAlertNotification() {
        getSystemService(NotificationManager::class.java).cancel(NOTIF_ID_ALERT)
    }

    private fun serviceActionIntent(action: String, reqCode: Int): PendingIntent {
        val intent = Intent(this, WorkTimerService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this, reqCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun vibrateAttention() {
        val pattern = longArrayOf(0, 300, 180, 300, 180, 450)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(VibratorManager::class.java)
            vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
        }
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_WORK = "com.deskpulse.action.START_WORK"
        const val ACTION_TOGGLE_PAUSE = "com.deskpulse.action.TOGGLE_PAUSE"
        const val ACTION_START_STAND_BREAK = "com.deskpulse.action.START_STAND_BREAK"
        const val ACTION_SNOOZE = "com.deskpulse.action.SNOOZE"
        const val ACTION_SKIP_BREAK = "com.deskpulse.action.SKIP_BREAK"
        const val ACTION_END_WORK = "com.deskpulse.action.END_WORK"
        const val ACTION_ALARM_TRIGGERED = "com.deskpulse.action.ALARM_TRIGGERED"

        const val EXTRA_WORK_MINUTES = "extra_work_minutes"
        const val EXTRA_BREAK_MINUTES = "extra_break_minutes"

        private const val NOTIF_ID_ONGOING = 1001
        private const val NOTIF_ID_ALERT = 1002
        private const val REQ_BACKUP_ALARM = 3001

        fun sendCommand(
            context: Context,
            action: String,
            workMinutes: Int = 60,
            breakMinutes: Int = 5
        ) {
            val intent = Intent(context, WorkTimerService::class.java).apply {
                this.action = action
                putExtra(EXTRA_WORK_MINUTES, workMinutes)
                putExtra(EXTRA_BREAK_MINUTES, breakMinutes)
            }
            if (action == ACTION_START_WORK) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}

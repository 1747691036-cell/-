package com.deskpulse.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import com.deskpulse.app.data.AppContainer

class DeskPulseApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()
        com.deskpulse.app.widget.AihotRefreshWorker.scheduleHourly(this)
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java)

        val ongoingChannel = NotificationChannel(
            CHANNEL_ONGOING_TIMER,
            "久坐计时常驻状态",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "在通知栏静默显示当前专注倒计时与快捷操作"
            setShowBadge(false)
        }

        val standAlertChannel = NotificationChannel(
            CHANNEL_STAND_ALERT,
            "久坐起身提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "满 1 小时后发出声音与震动提醒起来活动"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 350, 200, 350, 200, 500)
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            setSound(
                soundUri,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }

        manager.createNotificationChannel(ongoingChannel)
        manager.createNotificationChannel(standAlertChannel)
    }

    companion object {
        const val CHANNEL_ONGOING_TIMER = "deskpulse_ongoing_timer"
        const val CHANNEL_STAND_ALERT = "deskpulse_stand_alert"
    }
}

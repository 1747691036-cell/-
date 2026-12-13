package com.deskpulse.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class StandAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (TimerStateHolder.state.value.phase == WorkPhase.WORKING &&
            !TimerStateHolder.state.value.isPaused
        ) {
            WorkTimerService.sendCommand(context, WorkTimerService.ACTION_ALARM_TRIGGERED)
        }
    }
}

package com.deskpulse.app.data

import android.content.Context
import com.deskpulse.app.data.db.DeskPulseDatabase
import com.deskpulse.app.data.prefs.TimerPreferences
import com.deskpulse.app.service.TimerStateHolder

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: DeskPulseDatabase = DeskPulseDatabase.build(appContext)
    val todoDao = database.todoDao()
    val workSessionDao = database.workSessionDao()
    val timerPreferences = TimerPreferences(appContext)
    val timerStateHolder = TimerStateHolder
}

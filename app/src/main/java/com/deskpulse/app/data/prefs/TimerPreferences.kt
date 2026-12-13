package com.deskpulse.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "deskpulse_prefs")

data class TimerSettings(
    val workIntervalMinutes: Int = 60,
    val standBreakMinutes: Int = 5,
    val hideWebBottomNav: Boolean = true
)

class TimerPreferences(private val context: Context) {

    private object Keys {
        val WORK_MINUTES = intPreferencesKey("work_interval_minutes")
        val BREAK_MINUTES = intPreferencesKey("stand_break_minutes")
        val HIDE_WEB_NAV = booleanPreferencesKey("hide_web_bottom_nav")
    }

    val settings: Flow<TimerSettings> = context.dataStore.data.map { prefs ->
        TimerSettings(
            workIntervalMinutes = prefs[Keys.WORK_MINUTES] ?: 60,
            standBreakMinutes = prefs[Keys.BREAK_MINUTES] ?: 5,
            hideWebBottomNav = prefs[Keys.HIDE_WEB_NAV] ?: true
        )
    }

    suspend fun updateWorkMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.WORK_MINUTES] = minutes.coerceIn(15, 120) }
    }

    suspend fun updateBreakMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.BREAK_MINUTES] = minutes.coerceIn(1, 20) }
    }
}

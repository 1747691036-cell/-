package com.deskpulse.app.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.deskpulse.app.MainActivity
import com.deskpulse.app.service.TimerStateHolder
import com.deskpulse.app.service.WorkPhase
import com.deskpulse.app.service.WorkTimerService

class ToggleSitActionCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val phase = TimerStateHolder.state.value.phase
        when (phase) {
            WorkPhase.IDLE -> WorkTimerService.sendCommand(context, WorkTimerService.ACTION_START_WORK)
            WorkPhase.STAND_REMINDER -> WorkTimerService.sendCommand(context, WorkTimerService.ACTION_START_STAND_BREAK)
            else -> WorkTimerService.sendCommand(context, WorkTimerService.ACTION_END_WORK)
        }
        DeskPulseWidget().updateAll(context)
    }
}

class DeskPulseWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = TimerStateHolder.state.value
        val btnText = when (state.phase) {
            WorkPhase.IDLE -> "开始坐下"
            WorkPhase.STAND_REMINDER -> "我已起身"
            else -> "离开座位"
        }
        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.surface)
                        .clickable(actionStartActivity<MainActivity>())
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = when (state.phase) {
                                WorkPhase.IDLE -> "未就座"
                                WorkPhase.WORKING -> "久坐计时中"
                                WorkPhase.STAND_REMINDER -> "该起身啦！"
                                WorkPhase.STANDING_BREAK -> "站立舒展中"
                            },
                            style = TextStyle(
                                color = GlanceTheme.colors.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        )
                    }
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = if (state.phase == WorkPhase.STAND_REMINDER) "起身活动" else state.formattedTime,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp
                        )
                    )
                    Text(
                        text = "已起身 ${state.standUpsCompleted} 次 · 喝水 ${state.waterCups} 杯",
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp)
                    )
                    Spacer(GlanceModifier.height(8.dp))
                    Button(
                        text = btnText,
                        onClick = actionRunCallback<ToggleSitActionCallback>()
                    )
                }
            }
        }
    }
}

class DeskPulseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DeskPulseWidget()
}

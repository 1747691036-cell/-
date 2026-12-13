package com.deskpulse.app.ui.timer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deskpulse.app.service.WorkPhase
import com.deskpulse.app.ui.theme.CoralStand
import com.deskpulse.app.ui.theme.EmeraldFocus
import com.deskpulse.app.ui.theme.IndigoIdle
import com.deskpulse.app.ui.theme.SkyBreak

@Composable
fun TimerScreen(
    viewModel: TimerViewModel,
    onJumpToAihot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.timerState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val pinnedTodo by viewModel.pinnedFocusTodo.collectAsStateWithLifecycle()
    val recentSessions by viewModel.recentSessions.collectAsStateWithLifecycle()
    var showSettingsSheet by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var showHistoryDialog by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val accentColor by animateColorAsState(
        targetValue = when (state.phase) {
            WorkPhase.IDLE -> IndigoIdle
            WorkPhase.WORKING -> EmeraldFocus
            WorkPhase.STAND_REMINDER -> CoralStand
            WorkPhase.STANDING_BREAK -> SkyBreak
        },
        animationSpec = tween(600),
        label = "accentColor"
    )

    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val ambientBrush = Brush.verticalGradient(
        colors = listOf(
            accentColor.copy(alpha = 0.16f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.background
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ambientBrush)
            .statusBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 112.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Status Row
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = when (state.phase) {
                            WorkPhase.IDLE -> "准备就绪"
                            WorkPhase.WORKING -> if (state.isPaused) "已暂停计时" else "久坐计时中"
                            WorkPhase.STAND_REMINDER -> "久坐时间到"
                            WorkPhase.STANDING_BREAK -> "站立舒展中"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "已起身 ${state.standUpsCompleted} 次 · 喝水 ${state.waterCups} 杯",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.IconButton(onClick = { showHistoryDialog = true }) {
                        Icon(
                            androidx.compose.material.icons.Icons.Rounded.History,
                            contentDescription = "健康记录",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    androidx.compose.material3.IconButton(onClick = { showSettingsSheet = true }) {
                        Icon(
                            androidx.compose.material.icons.Icons.Rounded.Tune,
                            contentDescription = "提醒设置",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { viewModel.addWaterCup() },
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.LocalDrink, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+1")
                    }
                }
            }

            // Center Breathing Countdown Ring
            Box(
                modifier = Modifier
                    .size(270.dp)
                    .scale(if (state.phase == WorkPhase.STAND_REMINDER) pulseScale else 1f),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 14.dp.toPx()
                    drawCircle(
                        color = trackColor,
                        style = Stroke(width = strokeWidth)
                    )
                    val sweep = when (state.phase) {
                        WorkPhase.IDLE -> 0f
                        WorkPhase.STAND_REMINDER -> 360f
                        else -> 360f * state.progress
                    }
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = when (state.phase) { WorkPhase.STAND_REMINDER -> "起身！"; WorkPhase.IDLE -> "%02d:00".format(settings.workIntervalMinutes); else -> state.formattedTime },
                        style = MaterialTheme.typography.displayLarge,
                        color = if (state.phase == WorkPhase.STAND_REMINDER) CoralStand else MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when (state.phase) {
                            WorkPhase.IDLE -> "点击下方「开始坐下」启动久坐提醒"
                            WorkPhase.WORKING -> "到点将提醒你起来站一会儿"
                            WorkPhase.STAND_REMINDER -> "离开椅子，舒展肩颈吧"
                            WorkPhase.STANDING_BREAK -> "结束后自动开启下一轮 60 分钟"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }

            // Context Card: Stretch Tip OR Pinned Focus Todo
            if (state.phase == WorkPhase.STAND_REMINDER || state.phase == WorkPhase.STANDING_BREAK) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = accentColor.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "微活动建议",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor
                        )
                        Text(
                            text = state.currentStretchTip,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(onClick = onJumpToAihot) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("站着顺便刷会儿 AIhot")
                        }
                    }
                }
            } else if (pinnedTodo != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "当前专注待办",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldFocus
                            )
                            Text(
                                text = pinnedTodo!!.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = { viewModel.completePinnedTodo(pinnedTodo!!) }) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("完成")
                        }
                    }
                }
            }

            // Primary Action Controls
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (state.phase) {
                    WorkPhase.IDLE -> {
                        Button(
                            onClick = { viewModel.startWork() },
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldFocus),
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("开始坐下 · 启动 ${settings.workIntervalMinutes} 分钟提醒", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    WorkPhase.WORKING -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { viewModel.togglePause() },
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.weight(1f).height(52.dp)
                            ) {
                                Icon(
                                    if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (state.isPaused) "继续计时" else "暂停一下")
                            }
                            OutlinedButton(
                                onClick = { viewModel.endWork() },
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.weight(1f).height(52.dp)
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, tint = CoralStand)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("离开座位", color = CoralStand)
                            }
                        }
                    }
                    WorkPhase.STAND_REMINDER -> {
                        Button(
                            onClick = { viewModel.startStandBreak() },
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CoralStand),
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) {
                            Text("我已起身 · 活动 5 分钟", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.snoozeTenMinutes() },
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Text("延后 10 分钟")
                            }
                            OutlinedButton(
                                onClick = { viewModel.endWork() },
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Text("离开座位")
                            }
                        }
                    }
                    WorkPhase.STANDING_BREAK -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { viewModel.skipBreak() },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SkyBreak),
                                modifier = Modifier.weight(1f).height(52.dp)
                            ) {
                                Text("活动完毕 · 下一轮")
                            }
                            OutlinedButton(
                                onClick = { viewModel.endWork() },
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.weight(1f).height(52.dp)
                            ) {
                                Text("离开座位")
                            }
                        }
                    }
                }
            }
        }
    }

    state.lastSummary?.let { summary ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissSummary() },
            title = { Text("本次健康战报") },
            text = {
                Text(
                    "辛苦了！本次就座累计 ${summary.totalWorkMinutes} 分钟，" +
                        "共按时起身活动 ${summary.standUpsCompleted} 次，喝水 ${summary.waterCups} 杯。"
                )
            },
            confirmButton = {
                Button(onClick = { viewModel.dismissSummary() }) {
                    Text("收下战报")
                }
            }
        )
    }

    if (showSettingsSheet) {
        AlertDialog(
            onDismissRequest = { showSettingsSheet = false },
            title = { Text("久坐提醒设置") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("单轮久坐提醒时长（分钟）", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 45, 60, 90).forEach { mins ->
                            androidx.compose.material3.FilterChip(
                                selected = settings.workIntervalMinutes == mins,
                                onClick = { viewModel.updateWorkMinutes(mins) },
                                label = { Text("${mins}m") }
                            )
                        }
                    }
                    Text("起身活动时长（分钟）", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 10).forEach { mins ->
                            androidx.compose.material3.FilterChip(
                                selected = settings.standBreakMinutes == mins,
                                onClick = { viewModel.updateBreakMinutes(mins) },
                                label = { Text("${mins}m") }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            try {
                                context.startActivity(
                                    android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                )
                            } catch (_: Exception) {}
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("去系统设置开启后台保活")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showSettingsSheet = false }) { Text("完成") }
            }
        )
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("近期久坐记录") },
            text = {
                if (recentSessions.isEmpty()) {
                    Text("还没有历史记录，点击「开始坐下」并完成一次记录后就会出现在这里。")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recentSessions.take(6).forEach { rec ->
                            Text(
                                "${rec.dateKey} · 就座 ${rec.totalWorkMinutes} 分 · 起身 ${rec.standUpsCompleted} 次 · 喝水 ${rec.waterCups} 杯",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showHistoryDialog = false }) { Text("关闭") }
            }
        )
    }
}

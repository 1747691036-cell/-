package com.deskpulse.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.deskpulse.app.service.WorkPhase
import com.deskpulse.app.ui.theme.CoralStand
import com.deskpulse.app.ui.theme.EmeraldFocus
import com.deskpulse.app.ui.theme.IndigoIdle
import com.deskpulse.app.ui.theme.SkyBreak
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

enum class MainTab(val title: String, val icon: ImageVector) {
    TODO("待办", Icons.Rounded.CheckCircle),
    TIMER("久坐", Icons.Rounded.Timer),
    AIHOT("AIhot", Icons.Rounded.AutoAwesome)
}

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun FloatingGlassBottomBar(
    selectedTab: MainTab,
    workPhase: WorkPhase,
    timerProgress: Float,
    hazeState: HazeState,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(32.dp)
    val phaseAccent by animateColorAsState(
        targetValue = when (workPhase) {
            WorkPhase.IDLE -> IndigoIdle
            WorkPhase.WORKING -> EmeraldFocus
            WorkPhase.STAND_REMINDER -> CoralStand
            WorkPhase.STANDING_BREAK -> SkyBreak
        },
        label = "phaseAccent"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(elevation = 16.dp, shape = shape, clip = false)
                .clip(shape)
                .hazeEffect(state = hazeState, style = HazeMaterials.ultraThin())
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.35f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    ),
                    shape = shape
                )
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val isCenter = tab == MainTab.TIMER
                val tint by animateColorAsState(
                    targetValue = when {
                        isCenter && workPhase != WorkPhase.IDLE -> phaseAccent
                        isSelected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    label = "tabTint"
                )
                val iconSize by animateDpAsState(
                    targetValue = if (isCenter) 26.dp else if (isSelected) 24.dp else 22.dp,
                    label = "iconSize"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(tab)
                        }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier.size(if (isCenter) 38.dp else 30.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCenter) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(phaseAccent.copy(alpha = if (isSelected) 0.18f else 0.10f))
                            )
                            if (workPhase == WorkPhase.WORKING || workPhase == WorkPhase.STANDING_BREAK) {
                                Canvas(modifier = Modifier.size(38.dp)) {
                                    drawArc(
                                        color = phaseAccent,
                                        startAngle = -90f,
                                        sweepAngle = 360f * timerProgress,
                                        useCenter = false,
                                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.title,
                            tint = tint,
                            modifier = Modifier.size(iconSize)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = tint
                    )
                }
            }
        }
    }
}

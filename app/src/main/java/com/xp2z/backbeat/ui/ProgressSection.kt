package com.xp2z.backbeat.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.xp2z.backbeat.ProgressArt
import com.xp2z.backbeat.ProgressStyle
import com.xp2z.backbeat.R

@StringRes
private fun ProgressStyle.label(): Int = when (this) {
    ProgressStyle.COMET -> R.string.style_comet
    ProgressStyle.RING -> R.string.style_ring
    ProgressStyle.LIQUID -> R.string.style_liquid
    ProgressStyle.SWEEP -> R.string.style_sweep
    ProgressStyle.RIPPLE -> R.string.style_ripple
    ProgressStyle.DISSOLVE -> R.string.style_dissolve
}

@StringRes
private fun ProgressStyle.description(): Int = when (this) {
    ProgressStyle.COMET -> R.string.style_comet_body
    ProgressStyle.RING -> R.string.style_ring_body
    ProgressStyle.LIQUID -> R.string.style_liquid_body
    ProgressStyle.SWEEP -> R.string.style_sweep_body
    ProgressStyle.RIPPLE -> R.string.style_ripple_body
    ProgressStyle.DISSOLVE -> R.string.style_dissolve_body
}

/** Every style plays its own looping demo, so people choose by seeing it move. */
@Composable
fun ProgressSection(selected: ProgressStyle, onSelect: (ProgressStyle) -> Unit) {
    val clock = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { clock.longValue = it - start }
    }
    val haptics = LocalHapticFeedback.current

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .selectableGroup()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ProgressStyle.entries.forEach { style ->
                StyleTile(style, style == selected, clock.longValue) {
                    if (style != selected) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(style)
                    }
                }
            }
        }
        AnimatedContent(
            targetState = selected,
            transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
            label = "styleDescription",
        ) {
            Text(
                stringResource(it.description()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 12.dp),
            )
        }
    }
}

@Composable
private fun StyleTile(style: ProgressStyle, selected: Boolean, timeMs: Long, onClick: () -> Unit) {
    val scale by animateFloatAsState(
        if (selected) 1f else 0.9f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "tileScale",
    )
    val ring by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.background,
        label = "tileRing",
    )
    val labelColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "tileLabel",
    )
    // Demo song: fills over 9 s, holds briefly, then starts again.
    val loop = timeMs % DEMO_LOOP_MS
    val progress = (loop / DEMO_FILL_MS.toFloat()).coerceAtMost(1f)
    val frame = ProgressArt.songFrame(style, progress, timeMs, paused = false, cover = null)

    Column(
        Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DotMatrix(
            frame,
            Modifier
                .scale(scale)
                .border(1.5.dp, ring, CircleShape)
                .padding(6.dp)
                .size(84.dp),
        )
        Text(
            stringResource(style.label()),
            style = MaterialTheme.typography.labelLarge,
            color = labelColor,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

private const val DEMO_FILL_MS = 9_000L
private const val DEMO_LOOP_MS = 10_500L

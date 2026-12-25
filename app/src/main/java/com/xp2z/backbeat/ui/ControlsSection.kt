package com.xp2z.backbeat.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.xp2z.backbeat.ControlAction
import com.xp2z.backbeat.Gesture
import com.xp2z.backbeat.R

private data class GestureInfo(val gesture: Gesture, @StringRes val title: Int, @StringRes val hint: Int)

private val GESTURES = listOf(
    GestureInfo(Gesture.PRESS, R.string.gesture_press, R.string.gesture_press_hint),
    GestureInfo(Gesture.LONG_PRESS, R.string.gesture_long_press, R.string.gesture_long_press_hint),
    GestureInfo(Gesture.SHAKE, R.string.gesture_shake, R.string.gesture_shake_hint),
)

@StringRes
fun ControlAction.label(): Int = when (this) {
    ControlAction.PLAY_PAUSE -> R.string.action_play_pause
    ControlAction.NEXT -> R.string.action_next
    ControlAction.PREVIOUS -> R.string.action_previous
    ControlAction.NONE -> R.string.action_none
}

/** One row per gesture; tapping a row reveals the choice of actions. One open at a time. */
@Composable
fun ControlsSection(
    actions: Map<Gesture, ControlAction>,
    onChange: (Gesture, ControlAction) -> Unit,
) {
    var expanded by remember { mutableStateOf<Gesture?>(null) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface),
    ) {
        GESTURES.forEachIndexed { index, info ->
            if (index > 0) Divider()
            GestureRow(
                info = info,
                action = actions.getValue(info.gesture),
                open = expanded == info.gesture,
                onToggle = { expanded = if (expanded == info.gesture) null else info.gesture },
                onSelect = { onChange(info.gesture, it) },
            )
        }
    }
}

@Composable
private fun GestureRow(
    info: GestureInfo,
    action: ControlAction,
    open: Boolean,
    onToggle: () -> Unit,
    onSelect: (ControlAction) -> Unit,
) {
    val chevron by animateFloatAsState(if (open) 180f else 0f, spring(stiffness = Spring.StiffnessMediumLow), label = "chevron")
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(info.title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(info.hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedContent(
                targetState = action,
                transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
                },
                label = "action",
            ) {
                Text(
                    stringResource(it.label()),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (it == ControlAction.NONE) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
            Text(
                "⌄",
                modifier = Modifier.padding(start = 10.dp).rotate(chevron),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
        ) {
            ActionPicker(selected = action, onSelect = onSelect)
        }
    }
}

@Composable
private fun ActionPicker(selected: ControlAction, onSelect: (ControlAction) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = 16.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ControlAction.entries.forEach { option ->
            val isSelected = option == selected
            val bg by animateColorAsState(
                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                spring(stiffness = Spring.StiffnessMediumLow),
                label = "pill",
            )
            val fg by animateColorAsState(
                if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                spring(stiffness = Spring.StiffnessMediumLow),
                label = "pillText",
            )
            Text(
                stringResource(option.label()),
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .selectable(selected = isSelected, role = Role.RadioButton) {
                        if (!isSelected) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(option)
                        }
                    }
                    .padding(vertical = 10.dp),
            )
        }
    }
}

@Composable
fun Divider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outline),
    )
}

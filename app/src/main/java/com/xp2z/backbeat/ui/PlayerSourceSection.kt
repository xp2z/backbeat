package com.xp2z.backbeat.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.xp2z.backbeat.PlayerSource
import com.xp2z.backbeat.R

/** Spotify only (tested) or any media app (experimental). */
@Composable
fun PlayerSourceSection(selected: PlayerSource, onSelect: (PlayerSource) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .selectableGroup(),
    ) {
        PlayerSource.entries.forEachIndexed { index, source ->
            if (index > 0) Divider()
            SourceRow(source, source == selected) {
                if (source != selected) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(source)
                }
            }
        }
    }
}

@Composable
private fun SourceRow(source: PlayerSource, selected: Boolean, onClick: () -> Unit) {
    val (title, body) = when (source) {
        PlayerSource.SPOTIFY -> R.string.source_spotify to R.string.source_spotify_body
        PlayerSource.ANY -> R.string.source_any to R.string.source_any_body
    }
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                if (source == PlayerSource.ANY) ExperimentalTag()
            }
            Text(
                stringResource(body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RadioDot(selected)
    }
}

@Composable
private fun ExperimentalTag() {
    Text(
        stringResource(R.string.source_experimental).uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

/** Outlined circle whose centre grows in when selected. */
@Composable
private fun RadioDot(selected: Boolean) {
    val inner by animateDpAsState(if (selected) 10.dp else 0.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "radio")
    val ring by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
        label = "radioRing",
    )
    Box(
        Modifier.size(20.dp).border(1.5.dp, ring, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(inner).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface))
    }
}

package com.xp2z.backbeat.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material3.Icon
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xp2z.backbeat.ControlAction
import com.xp2z.backbeat.Gesture
import com.xp2z.backbeat.PlayerSource
import com.xp2z.backbeat.ProgressStyle
import com.xp2z.backbeat.R
import com.xp2z.backbeat.PlayerState

@Composable
fun BackbeatApp(
    player: PlayerState,
    frame: IntArray,
    hasAccess: Boolean,
    actions: Map<Gesture, ControlAction>,
    progressStyle: ProgressStyle,
    onSelectStyle: (ProgressStyle) -> Unit,
    playerSource: PlayerSource,
    onSelectSource: (PlayerSource) -> Unit,
    onGrantAccess: () -> Unit,
    onOpenToys: () -> Unit,
    onChangeAction: (Gesture, ControlAction) -> Unit,
    onTip: () -> Unit,
    onOpenGuide: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(28.dp))
        DotWordmark()
        Spacer(Modifier.height(36.dp))
        MatrixPreview(frame, stringResource(R.string.preview_description))
        Spacer(Modifier.height(20.dp))
        NowPlaying(player, playerSource)
        Spacer(Modifier.height(36.dp))

        SectionLabel(stringResource(R.string.section_progress))
        ProgressSection(progressStyle, onSelectStyle)
        Spacer(Modifier.height(28.dp))

        SectionLabel(stringResource(R.string.section_player))
        PlayerSourceSection(playerSource, onSelectSource)
        Spacer(Modifier.height(28.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SectionLabel(stringResource(R.string.section_setup)) }
            GuideButton(onOpenGuide)
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            SetupRow(
                title = stringResource(R.string.setup_access_title),
                body = stringResource(R.string.setup_access_body),
                done = hasAccess,
                action = if (hasAccess) stringResource(R.string.setup_access_done) else stringResource(R.string.setup_access_action),
                onClick = onGrantAccess.takeUnless { hasAccess },
            )
            Divider()
            SetupRow(
                title = stringResource(R.string.setup_toy_title),
                body = stringResource(R.string.setup_toy_body),
                done = null,
                action = stringResource(R.string.setup_toy_action),
                onClick = onOpenToys,
            )
        }
        Spacer(Modifier.height(28.dp))

        SectionLabel(stringResource(R.string.section_controls))
        ControlsSection(actions, onChangeAction)
        Text(
            stringResource(R.string.controls_tap_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 10.dp),
        )

        Spacer(Modifier.height(40.dp))
        Text(
            stringResource(R.string.privacy_footer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        TipLink(onTip)
        Spacer(Modifier.height(20.dp))
    }
}

/** Small, quiet text button with an info icon next to the Setup heading. */
@Composable
private fun GuideButton(onClick: () -> Unit) {
    Row(
        Modifier
            .padding(bottom = 4.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_info),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Text(
            stringResource(R.string.guide_button),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Small outlined pill: visible, but quieter than everything above it. */
@Composable
private fun TipLink(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "tipScale")
    Row(
        Modifier
            .padding(top = 14.dp)
            .scale(scale)
            .clip(RoundedCornerShape(50))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onClick)
            .padding(start = 12.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_coffee),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp),
        )
        Text(
            stringResource(R.string.tip_action),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NowPlaying(state: PlayerState, source: PlayerSource) {
    val idle = stringResource(
        if (source == PlayerSource.SPOTIFY) R.string.now_playing_idle else R.string.now_playing_idle_any,
    )
    val noAccess = stringResource(R.string.now_playing_no_access)
    val paused = stringResource(R.string.now_playing_paused)
    val (title, subtitle) = when (state) {
        PlayerState.NoAccess -> noAccess to null
        PlayerState.NotRunning -> idle to null
        is PlayerState.Active -> {
            val t = state.track
            if (t?.title == null) {
                idle to null
            } else {
                // Name the app when it isn't Spotify, so it's clear which player is followed.
                val artist = listOfNotNull(
                    state.appName.takeIf { state.packageName != PlayerSource.SPOTIFY_PACKAGE },
                    t.artist,
                ).joinToString(" · ")
                t.title to if (state.isPlaying) artist else listOf(paused, artist).filter { it.isNotEmpty() }.joinToString(" · ")
            }
        }
    }
    // Slide up on song change; the key ignores play/pause so only the subtitle changes then.
    AnimatedContent(
        targetState = title to subtitle,
        contentKey = { it.first },
        transitionSpec = {
            (slideInVertically(tween(380)) { it / 3 } + fadeIn(tween(380))) togetherWith
                (slideOutVertically(tween(260)) { -it / 3 } + fadeOut(tween(200)))
        },
        label = "nowPlaying",
    ) { (t, s) ->
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                t,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (!s.isNullOrEmpty()) {
                AnimatedContent(s, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "sub") {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, bottom = 10.dp),
    )
}

/** [done] null means the step has no status (it can't be checked from the app). */
@Composable
private fun SetupRow(title: String, body: String, done: Boolean?, action: String, onClick: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StatusDot(done)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val actionColor by animateColorAsState(
            if (onClick != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            label = "setupAction",
        )
        Text(action, style = MaterialTheme.typography.labelLarge, color = actionColor)
    }
}

@Composable
private fun StatusDot(done: Boolean?) {
    val fill by animateColorAsState(
        when (done) {
            true -> MaterialTheme.colorScheme.onSurface
            false -> Color.Transparent
            null -> MaterialTheme.colorScheme.outline
        },
        tween(400),
        label = "statusFill",
    )
    val ring by animateColorAsState(
        when (done) {
            false -> Accent
            else -> Color.Transparent
        },
        tween(400),
        label = "statusRing",
    )
    Box(
        Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(fill)
            .border(1.5.dp, ring, CircleShape),
    )
}

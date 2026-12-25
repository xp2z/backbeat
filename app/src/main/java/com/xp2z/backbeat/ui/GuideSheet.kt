package com.xp2z.backbeat.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.xp2z.backbeat.MatrixRenderer
import com.xp2z.backbeat.ProgressArt
import com.xp2z.backbeat.ProgressStyle
import com.xp2z.backbeat.R
import kotlinx.coroutines.launch

private const val PAGES = 3

/** Bottom sheet with three swipeable pages: setup, controls, permissions. */
@Composable
fun GuideSheet(visible: Boolean, onDismiss: () -> Unit) {
    BackHandler(enabled = visible, onBack = onDismiss)
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(tween(250)), exit = fadeOut(tween(200))) {
            val closeLabel = stringResource(R.string.guide_close)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .semantics { contentDescription = closeLabel }
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            )
        }
        AnimatedVisibility(
            visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(220)),
        ) {
            GuideContent(onDismiss)
        }
    }
}

@Composable
private fun GuideContent(onDismiss: () -> Unit) {
    val pager = rememberPagerState { PAGES }
    val scope = rememberCoroutineScope()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(MaterialTheme.colorScheme.surface)
            // Swallow taps so they don't reach the scrim and close the sheet.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(top = 12.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(width = 36.dp, height = 4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outline),
        )
        HorizontalPager(pager, Modifier.fillMaxWidth().height(470.dp), verticalAlignment = Alignment.Top) { page ->
            when (page) {
                0 -> SetupPage()
                1 -> ControlsPage()
                else -> PermissionsPage()
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PageDots(pager.currentPage)
            Spacer(Modifier.weight(1f))
            val last = pager.currentPage == PAGES - 1
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable {
                        if (last) onDismiss() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    }
                    .padding(horizontal = 22.dp, vertical = 11.dp),
            ) {
                AnimatedContent(last, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "guideButton") {
                    Text(
                        stringResource(if (it) R.string.guide_done else R.string.guide_next),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

/** Current page is a short bar, the others dots, in keeping with the matrix look. */
@Composable
private fun PageDots(current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(PAGES) { i ->
            val active = i == current
            val width by animateDpAsState(if (active) 18.dp else 6.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "dot")
            val color by animateColorAsState(
                if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                label = "dotColor",
            )
            Box(Modifier.size(width = width, height = 6.dp).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun PageFrame(title: String, illustration: @Composable () -> Unit, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            illustration()
            Spacer(Modifier.width(16.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(20.dp))
        content()
    }
}

/** A tiny live matrix, so each page feels like the toy. */
@Composable
private fun MiniMatrix(style: ProgressStyle?, still: IntArray? = null) {
    val clock = remember { mutableLongStateOf(0L) }
    if (style != null) {
        LaunchedEffect(style) {
            val start = withFrameMillis { it }
            while (true) withFrameMillis { clock.longValue = it - start }
        }
    }
    val frame = still ?: run {
        val t = clock.longValue
        ProgressArt.songFrame(style ?: ProgressStyle.DEFAULT, (t % 8_000L) / 8_000f, t, paused = false, cover = null)
    }
    DotMatrix(frame, Modifier.size(56.dp))
}

@Composable
private fun Item(number: String?, title: String, body: String) {
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Box(Modifier.width(30.dp)) {
            if (number != null) {
                Text(number, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Box(Modifier.padding(top = 6.dp).size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant))
            }
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Small copy of the Android settings screen showing the minimal setup: switch on, all types off. */
@Composable
private fun NotificationAccessExample() {
    val description = stringResource(R.string.mock_description)
    Column(Modifier.padding(start = 30.dp).semantics(mergeDescendants = true) { contentDescription = description }) {
        Text(stringResource(R.string.guide_perm_minimal_title), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.guide_perm_minimal_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            MockRow(stringResource(R.string.mock_allow), bold = true) { MockSwitch() }
            listOf(R.string.mock_realtime, R.string.mock_conversations, R.string.mock_notifications, R.string.mock_silent)
                .forEach { MockRow(stringResource(it), bold = false) { MockCheckbox() } }
        }
    }
}

@Composable
private fun MockRow(label: String, bold: Boolean, control: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = if (bold) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        control()
    }
}

@Composable
private fun MockSwitch() {
    Box(
        Modifier
            .size(width = 34.dp, height = 20.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurface)
            .padding(3.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Box(Modifier.size(14.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
    }
}

@Composable
private fun MockCheckbox() {
    Box(
        Modifier
            .padding(end = 8.dp)
            .size(16.dp)
            .clip(RoundedCornerShape(3.dp))
            .border(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(3.dp)),
    )
}

@Composable
private fun SetupPage() {
    PageFrame(stringResource(R.string.guide_setup_title), { MiniMatrix(null, remember { MatrixRenderer.renderIdleIcon() }) }) {
        Item("01", stringResource(R.string.guide_setup_1_title), stringResource(R.string.guide_setup_1_body))
        Item("02", stringResource(R.string.guide_setup_2_title), stringResource(R.string.guide_setup_2_body))
        Item("03", stringResource(R.string.guide_setup_3_title), stringResource(R.string.guide_setup_3_body))
    }
}

@Composable
private fun ControlsPage() {
    PageFrame(stringResource(R.string.guide_controls_title), { MiniMatrix(ProgressStyle.COMET) }) {
        Item(null, stringResource(R.string.guide_controls_tap), stringResource(R.string.guide_controls_tap_body))
        Item(null, stringResource(R.string.gesture_press), stringResource(R.string.guide_controls_press_body))
        Item(null, stringResource(R.string.gesture_long_press), stringResource(R.string.guide_controls_long_body))
        Item(null, stringResource(R.string.gesture_shake), stringResource(R.string.guide_controls_shake_body))
        Text(
            stringResource(R.string.guide_controls_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PermissionsPage() {
    PageFrame(stringResource(R.string.guide_permissions_title), { MiniMatrix(ProgressStyle.RIPPLE) }) {
        Item(null, stringResource(R.string.guide_perm_access_title), stringResource(R.string.guide_perm_access_body))
        NotificationAccessExample()
        Text(
            stringResource(R.string.guide_perm_warning_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 30.dp, top = 10.dp, bottom = 18.dp),
        )
        Item(null, stringResource(R.string.guide_perm_glyph_title), stringResource(R.string.guide_perm_glyph_body))
        Item(null, stringResource(R.string.guide_perm_motion_title), stringResource(R.string.guide_perm_motion_body))
        Item(null, stringResource(R.string.guide_perm_none_title), stringResource(R.string.guide_perm_none_body))
    }
}

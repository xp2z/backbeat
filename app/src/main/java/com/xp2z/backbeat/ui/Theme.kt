package com.xp2z.backbeat.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Accent used sparingly: the comet head, things that need attention. */
val Accent = Color(0xFFD71921)

private val Light = lightColorScheme(
    primary = Color(0xFF111111),
    onPrimary = Color(0xFFF4F4F2),
    background = Color(0xFFF4F4F2),
    onBackground = Color(0xFF111111),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFE9E9E6),
    onSurfaceVariant = Color(0xFF6B6B68),
    outline = Color(0xFFDADAD6),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFF2F2F2),
    onPrimary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF111111),
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF1C1C1C),
    onSurfaceVariant = Color(0xFF8E8E8E),
    outline = Color(0xFF2A2A2A),
)

private val Type = Typography(
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontFamily = FontFamily.Monospace,
        letterSpacing = 2.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
)

/** Light/dark follows the system; switching animates instead of snapping. */
@Composable
fun BackbeatTheme(content: @Composable () -> Unit) {
    val target = if (isSystemInDarkTheme()) Dark else Light
    @Composable
    fun Color.animated() = animateColorAsState(this, tween(450), label = "theme").value

    val scheme = target.copy(
        primary = target.primary.animated(),
        onPrimary = target.onPrimary.animated(),
        background = target.background.animated(),
        onBackground = target.onBackground.animated(),
        surface = target.surface.animated(),
        onSurface = target.onSurface.animated(),
        surfaceVariant = target.surfaceVariant.animated(),
        onSurfaceVariant = target.onSurfaceVariant.animated(),
        outline = target.outline.animated(),
    )
    MaterialTheme(colorScheme = scheme, typography = Type) {
        // Surface sets the default content colour, so text without an explicit colour
        // follows the theme (light text in dark mode) instead of defaulting to black.
        Surface(color = scheme.background, contentColor = scheme.onBackground, content = content)
    }
}

package com.auramusic.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auramusic.app.ui.i18n.AppLanguage
import com.auramusic.app.ui.i18n.LocalStrings
import com.auramusic.app.ui.i18n.stringsFor

val LocalAlbumPalette = staticCompositionLocalOf { AlbumPalette.Default }

private val XivixShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private val XivixTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 23.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp
    )
)

@Composable
fun AuraMusicTheme(
    albumPalette: AlbumPalette?,
    dynamicAlbumThemeEnabled: Boolean,
    language: AppLanguage = AppLanguage.INDONESIAN,
    content: @Composable () -> Unit
) {
    val active = if (dynamicAlbumThemeEnabled && albumPalette != null) {
        albumPalette
    } else {
        AlbumPalette.Default
    }

    val animSpec = tween<Color>(durationMillis = 550)
    val primary by animateColorAsState(active.primary, animSpec, label = "primary")
    val onPrimary by animateColorAsState(active.onPrimary, animSpec, label = "onPrimary")
    val primaryContainer by animateColorAsState(active.primaryContainer, animSpec, label = "primaryContainer")
    val onPrimaryContainer by animateColorAsState(active.onPrimaryContainer, animSpec, label = "onPrimaryContainer")
    val secondary by animateColorAsState(active.secondary, animSpec, label = "secondary")
    val surfaceDark by animateColorAsState(active.surfaceDark, animSpec, label = "surfaceDark")
    val surfaceContainer by animateColorAsState(active.surfaceContainer, animSpec, label = "surfaceContainer")
    val surfaceContainerHigh by animateColorAsState(active.surfaceContainerHigh, animSpec, label = "surfaceContainerHigh")
    val gradientTop by animateColorAsState(active.gradientTop, animSpec, label = "gradientTop")
    val gradientMiddle by animateColorAsState(active.gradientMiddle, animSpec, label = "gradientMiddle")

    val animatedPalette = AlbumPalette(
        seed = active.seed,
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        surfaceDark = surfaceDark,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        gradientTop = gradientTop,
        gradientMiddle = gradientMiddle,
        gradientBottom = surfaceDark
    )

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = Color(0xFF06101F),
        secondaryContainer = surfaceContainerHigh,
        onSecondaryContainer = Color(0xFFE5EEFF),
        tertiary = secondary,
        background = surfaceDark,
        onBackground = Color(0xFFF3F7FF),
        surface = surfaceDark,
        onSurface = Color(0xFFF3F7FF),
        surfaceVariant = surfaceContainer,
        onSurfaceVariant = Color(0xFF8C9BB5),
        surfaceContainerLowest = Color(0xFF04060A),
        surfaceContainerLow = surfaceDark,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = Color(0xFF1E293E),
        outline = Color(0xFF253450),
        outlineVariant = Color(0xFF172136)
    )

    CompositionLocalProvider(
        LocalAlbumPalette provides animatedPalette,
        LocalStrings provides stringsFor(language)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = XivixTypography,
            shapes = XivixShapes,
            content = content
        )
    }
}

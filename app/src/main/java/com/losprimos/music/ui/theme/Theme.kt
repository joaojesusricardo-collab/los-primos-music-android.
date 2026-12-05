package com.losprimos.music.ui.theme

import android.graphics.Bitmap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.palette.graphics.Palette
import com.google.material.color.dynamiccolor.DynamicScheme
import com.google.material.color.hct.Hct
import com.google.material.color.scheme.SchemeTonalSpot
import com.google.material.color.score.Score

// Brand sentinel — "Meia-noite & Platina" (midnight blue + cold silver).
// When the theme color equals this value the hand-tuned brand schemes below
// are used verbatim; any other color (e.g. extracted from the playing song's
// artwork when dynamic theme is on) goes through SchemeTonalSpot.
val DefaultThemeColor = Color(0xFFAEB9C9)

val MidnightDarkColorScheme = darkColorScheme(
    primary = Color(0xFFAEB9C9),
    onPrimary = Color(0xFF0A0D14),
    primaryContainer = Color(0xFF2A3C5C),
    onPrimaryContainer = Color(0xFFD7DEE8),
    inversePrimary = Color(0xFF3A4A66),
    secondary = Color(0xFF8FA6C4),
    onSecondary = Color(0xFF0A0D14),
    secondaryContainer = Color(0xFF232C40),
    onSecondaryContainer = Color(0xFFD7DEE8),
    tertiary = Color(0xFFD7DEE8),
    onTertiary = Color(0xFF0A0D14),
    tertiaryContainer = Color(0xFF2A3C5C),
    onTertiaryContainer = Color(0xFFEAEEF4),
    background = Color(0xFF0A0D14),
    onBackground = Color(0xFFEAEEF4),
    surface = Color(0xFF0A0D14),
    onSurface = Color(0xFFEAEEF4),
    surfaceVariant = Color(0xFF1A2130),
    onSurfaceVariant = Color(0xFF8A93A3),
    surfaceTint = Color(0xFFAEB9C9),
    inverseSurface = Color(0xFFEAEEF4),
    inverseOnSurface = Color(0xFF12161F),
    outline = Color(0xFF3A4558),
    outlineVariant = Color(0xFF242C3A),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF232C40),
    surfaceDim = Color(0xFF0A0D14),
    surfaceContainerLowest = Color(0xFF07090E),
    surfaceContainerLow = Color(0xFF0F131B),
    surfaceContainer = Color(0xFF12161F),
    surfaceContainerHigh = Color(0xFF1A2130),
    surfaceContainerHighest = Color(0xFF232C40),
)

val MidnightLightColorScheme = lightColorScheme(
    primary = Color(0xFF3A4A66),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD7DEE8),
    onPrimaryContainer = Color(0xFF0F1A2E),
    inversePrimary = Color(0xFFAEB9C9),
    secondary = Color(0xFF5A6E90),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDFE6F0),
    onSecondaryContainer = Color(0xFF1B2430),
    tertiary = Color(0xFF2A3C5C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD7DEE8),
    onTertiaryContainer = Color(0xFF0F1A2E),
    background = Color(0xFFF2F5FA),
    onBackground = Color(0xFF1B2430),
    surface = Color(0xFFF2F5FA),
    onSurface = Color(0xFF1B2430),
    surfaceVariant = Color(0xFFDFE6F0),
    onSurfaceVariant = Color(0xFF5B6677),
    surfaceTint = Color(0xFF3A4A66),
    inverseSurface = Color(0xFF1B2430),
    inverseOnSurface = Color(0xFFEAEEF4),
    outline = Color(0xFF8A94A6),
    outlineVariant = Color(0xFFCAD4E2),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDCE3EE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF2F8),
    surfaceContainer = Color(0xFFE9EEF6),
    surfaceContainerHigh = Color(0xFFE3E9F2),
    surfaceContainerHighest = Color(0xFFDCE3EE),
)

@Composable
fun LosPrimosTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    themeColor: Color = DefaultThemeColor,
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(darkTheme, pureBlack, themeColor) {
        if (themeColor == DefaultThemeColor) {
            if (darkTheme) MidnightDarkColorScheme.pureBlack(pureBlack)
            else MidnightLightColorScheme
        } else {
            SchemeTonalSpot(Hct.fromInt(themeColor.toArgb()), darkTheme, 0.0)
                .toColorScheme()
                .pureBlack(darkTheme && pureBlack)
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LosPrimosTypography,
        content = content
    )
}

fun Bitmap.extractThemeColor(): Color {
    val colorsToPopulation = Palette.from(this)
        .maximumColorCount(8)
        .generate()
        .swatches
        .associate { it.rgb to it.population }
    val rankedColors = Score.score(colorsToPopulation)
    return Color(rankedColors.first())
}

fun DynamicScheme.toColorScheme() = ColorScheme(
    primary = Color(primary),
    onPrimary = Color(onPrimary),
    primaryContainer = Color(primaryContainer),
    onPrimaryContainer = Color(onPrimaryContainer),
    inversePrimary = Color(inversePrimary),
    secondary = Color(secondary),
    onSecondary = Color(onSecondary),
    secondaryContainer = Color(secondaryContainer),
    onSecondaryContainer = Color(onSecondaryContainer),
    tertiary = Color(tertiary),
    onTertiary = Color(onTertiary),
    tertiaryContainer = Color(tertiaryContainer),
    onTertiaryContainer = Color(onTertiaryContainer),
    background = Color(background),
    onBackground = Color(onBackground),
    surface = Color(surface),
    onSurface = Color(onSurface),
    surfaceVariant = Color(surfaceVariant),
    onSurfaceVariant = Color(onSurfaceVariant),
    surfaceTint = Color(primary),
    inverseSurface = Color(inverseSurface),
    inverseOnSurface = Color(inverseOnSurface),
    error = Color(error),
    onError = Color(onError),
    errorContainer = Color(errorContainer),
    onErrorContainer = Color(onErrorContainer),
    outline = Color(outline),
    outlineVariant = Color(outlineVariant),
    scrim = Color(scrim),
    surfaceBright = Color(surfaceBright),
    surfaceDim = Color(surfaceDim),
    surfaceContainer = Color(surfaceContainer),
    surfaceContainerHigh = Color(surfaceContainerHigh),
    surfaceContainerHighest = Color(surfaceContainerHighest),
    surfaceContainerLow = Color(surfaceContainerLow),
    surfaceContainerLowest = Color(surfaceContainerLowest)
)

fun ColorScheme.pureBlack(apply: Boolean) =
    if (apply) copy(
        surface = Color.Black,
        background = Color.Black
    ) else this

val ColorSaver = object : Saver<Color, Int> {
    override fun restore(value: Int): Color = Color(value)
    override fun SaverScope.save(value: Color): Int = value.toArgb()
}

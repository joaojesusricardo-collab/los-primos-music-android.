package com.zionhuang.music.ui.theme

import android.graphics.Bitmap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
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

val DefaultThemeColor = Color(0xFF4285F4)

// Esquema fixo da identidade Los Primos: preto puro, ouro e vinho.
private val LosPrimosColorScheme = darkColorScheme(
    primary = LpGold,
    onPrimary = LpInk,
    primaryContainer = LpWine,
    onPrimaryContainer = LpGoldBright,
    inversePrimary = LpWine,
    secondary = LpMuted,
    onSecondary = LpInk,
    secondaryContainer = LpWine,
    onSecondaryContainer = LpGoldBright,
    tertiary = LpGoldBright,
    onTertiary = LpInk,
    tertiaryContainer = LpWine,
    onTertiaryContainer = LpGoldBright,
    background = LpBlack,
    onBackground = LpCream,
    surface = LpBlack,
    onSurface = LpCream,
    surfaceVariant = LpSurfaceHigh,
    onSurfaceVariant = LpMuted,
    surfaceTint = LpGold,
    inverseSurface = LpCream,
    inverseOnSurface = LpInk,
    outline = Color(0xFF8F8069),
    outlineVariant = Color(0xFF2B2620),
    surfaceBright = Color(0xFF2B2620),
    surfaceDim = LpBlack,
    surfaceContainerLowest = LpBlack,
    surfaceContainerLow = Color(0xFF0D0B09),
    surfaceContainer = Color(0xFF14110E),
    surfaceContainerHigh = LpSurfaceHigh,
    surfaceContainerHighest = Color(0xFF26211B),
)

@Composable
fun InnerTuneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    themeColor: Color = DefaultThemeColor,
    content: @Composable () -> Unit,
) {
    // Parâmetros mantidos por compatibilidade com as telas existentes; a identidade é fixa.
    MaterialTheme(
        colorScheme = LosPrimosColorScheme,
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

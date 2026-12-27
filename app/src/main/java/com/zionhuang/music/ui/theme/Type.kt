package com.zionhuang.music.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.zionhuang.music.R

// Fontes empacotadas localmente (res/font), sem download em tempo de execução
val Rakkas = FontFamily(Font(R.font.rakkas_regular, FontWeight.Normal))

val AlegreyaSans = FontFamily(
    Font(R.font.alegreya_sans_medium, FontWeight.Normal),
    Font(R.font.alegreya_sans_medium, FontWeight.Medium),
    Font(R.font.alegreya_sans_bold, FontWeight.SemiBold),
    Font(R.font.alegreya_sans_bold, FontWeight.Bold),
)

private val base = Typography()

private fun TextStyle.text() = copy(fontFamily = AlegreyaSans)
private fun TextStyle.title() = copy(fontFamily = Rakkas, fontWeight = FontWeight.Normal)

val LosPrimosTypography = Typography(
    displayLarge = base.displayLarge.title(),
    displayMedium = base.displayMedium.title(),
    displaySmall = base.displaySmall.title(),
    headlineLarge = base.headlineLarge.title(),
    headlineMedium = base.headlineMedium.title(),
    headlineSmall = base.headlineSmall.title(),
    titleLarge = base.titleLarge.title(),
    titleMedium = base.titleMedium.text(),
    titleSmall = base.titleSmall.text(),
    bodyLarge = base.bodyLarge.text(),
    bodyMedium = base.bodyMedium.text(),
    bodySmall = base.bodySmall.text(),
    labelLarge = base.labelLarge.text(),
    labelMedium = base.labelMedium.text(),
    labelSmall = base.labelSmall.text(),
)

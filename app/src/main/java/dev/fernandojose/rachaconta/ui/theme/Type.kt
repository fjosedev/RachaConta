package dev.fernandojose.rachaconta.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.fernandojose.rachaconta.R

// Arquivos em res/font/ (tudo em minúsculas e com underline)
@OptIn(ExperimentalTextApi::class)
val OutfitFontFamily =
    FontFamily(
        Font(
            R.font.outfit,
            FontWeight.Medium,
            variationSettings =
                FontVariation.Settings(FontVariation.weight(FontWeight.Medium.weight)),
        ),
        Font(
            R.font.outfit,
            FontWeight.SemiBold,
            variationSettings =
                FontVariation.Settings(FontVariation.weight(FontWeight.SemiBold.weight)),
        ),
        Font(
            R.font.outfit,
            FontWeight.Bold,
            variationSettings =
                FontVariation.Settings(FontVariation.weight(FontWeight.Bold.weight)),
        ),
    )

val GeistFontFamily =
    FontFamily(
        Font(R.font.geist, FontWeight.Normal),
        Font(R.font.geist, FontWeight.Medium),
        Font(R.font.geist, FontWeight.SemiBold),
    )

val GeistMonoFontFamily =
    FontFamily(
        Font(R.font.geist_mono, FontWeight.Medium),
        Font(R.font.geist_mono, FontWeight.SemiBold),
    )

val RachaContaTypography =
    Typography(
        displayLarge =
            TextStyle(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                lineHeight = 34.sp,
                letterSpacing = (-0.25).sp,
            ),
        headlineLarge =
            TextStyle(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                letterSpacing = (-0.2).sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                letterSpacing = 0.sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                letterSpacing = 0.sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.1.sp,
            ),
        labelLarge =
            TextStyle(
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.2.sp,
            ),
        labelSmall =
            TextStyle(
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                letterSpacing = 0.3.sp,
            ),
    )

// Estilos para valores monetários em R$ com números tabulares
object RachaContaMonoStyles {
    val MonoLarge =
        TextStyle(
            fontFamily = GeistMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.2).sp,
            fontFeatureSettings = "tnum",
        )
    val MonoMedium =
        TextStyle(
            fontFamily = GeistMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp,
            fontFeatureSettings = "tnum",
        )
}

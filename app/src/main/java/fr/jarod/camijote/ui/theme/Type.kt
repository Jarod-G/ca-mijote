package fr.jarod.camijote.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import fr.jarod.camijote.R

/** Rounded display face (Fredoka, SIL OFL) used for titles; body text keeps the readable system face. */
@OptIn(ExperimentalTextApi::class)
val DisplayFontFamily =
    FontFamily(
        listOf(
            FontWeight.Normal,
            FontWeight.Medium,
            FontWeight.SemiBold,
            FontWeight.Bold,
        ).map { weight ->
            Font(
                R.font.fredoka,
                weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
            )
        },
    )

private fun display(
    size: Int,
    lineHeight: Int,
    weight: FontWeight,
) = TextStyle(fontFamily = DisplayFontFamily, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp)

private val Base = Typography()

val CaMijoteTypography =
    Base.copy(
        displayLarge = display(52, 60, FontWeight.Bold),
        displayMedium = display(42, 50, FontWeight.Bold),
        displaySmall = display(34, 42, FontWeight.Bold),
        headlineLarge = display(30, 38, FontWeight.SemiBold),
        headlineMedium = display(26, 34, FontWeight.SemiBold),
        headlineSmall = display(22, 30, FontWeight.SemiBold),
        titleLarge = display(22, 28, FontWeight.SemiBold),
        titleMedium = display(18, 24, FontWeight.Medium),
        titleSmall = display(16, 22, FontWeight.Medium),
        bodyLarge = Base.bodyLarge.copy(fontSize = 17.sp, lineHeight = 25.sp),
        bodyMedium = Base.bodyMedium.copy(fontSize = 15.sp, lineHeight = 22.sp),
        labelLarge = Base.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    )

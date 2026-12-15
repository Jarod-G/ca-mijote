package fr.jarod.camijote.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val WarmLightColorScheme =
    lightColorScheme(
        primary = Tomato40,
        onPrimary = Color.White,
        primaryContainer = TomatoContainerLight,
        onPrimaryContainer = OnTomatoContainerLight,
        secondary = Basil40,
        onSecondary = Color.White,
        secondaryContainer = BasilContainerLight,
        onSecondaryContainer = OnBasilContainerLight,
        tertiary = Honey40,
        onTertiary = Color.White,
        tertiaryContainer = HoneyContainerLight,
        onTertiaryContainer = OnHoneyContainerLight,
        background = Cream,
        onBackground = Espresso,
        surface = Cream,
        onSurface = Espresso,
        surfaceVariant = CreamHigh,
        onSurfaceVariant = EspressoVariant,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = CreamLow,
        surfaceContainer = CreamMid,
        surfaceContainerHigh = CreamHigh,
        surfaceContainerHighest = CreamHighest,
        outline = SandOutline,
        outlineVariant = SandOutlineVariant,
    )

private val WarmDarkColorScheme =
    darkColorScheme(
        primary = Tomato80,
        onPrimary = OnTomato80,
        primaryContainer = TomatoContainerDark,
        onPrimaryContainer = OnTomatoContainerDark,
        secondary = Basil80,
        onSecondary = OnBasil80,
        secondaryContainer = BasilContainerDark,
        onSecondaryContainer = OnBasilContainerDark,
        tertiary = Honey80,
        onTertiary = OnHoney80,
        tertiaryContainer = HoneyContainerDark,
        onTertiaryContainer = OnHoneyContainerDark,
        background = Chocolate,
        onBackground = OnChocolate,
        surface = Chocolate,
        onSurface = OnChocolate,
        surfaceVariant = ChocolateHigh,
        onSurfaceVariant = OnChocolateVariant,
        surfaceContainerLowest = Chocolate,
        surfaceContainerLow = ChocolateLow,
        surfaceContainer = ChocolateMid,
        surfaceContainerHigh = ChocolateHigh,
        surfaceContainerHighest = ChocolateHighest,
        outline = ChocolateOutline,
        outlineVariant = ChocolateOutlineVariant,
    )

private val CaMijoteShapes =
    Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

/** App theme. Dynamic colors are opt-in so the warm kitchen identity is the default. */
@Composable
fun CaMijoteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalMealPalette provides if (darkTheme) DarkMealPalette else LightMealPalette) {
        MaterialTheme(
            colorScheme = colorSchemeFor(darkTheme, dynamicColor),
            typography = CaMijoteTypography,
            shapes = CaMijoteShapes,
            content = content,
        )
    }
}

@Composable
private fun colorSchemeFor(
    darkTheme: Boolean,
    dynamicColor: Boolean,
): ColorScheme {
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    return when {
        dynamicColor && supportsDynamic -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> {
            WarmDarkColorScheme
        }

        else -> {
            WarmLightColorScheme
        }
    }
}

package fr.jarod.camijote.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val WarmLightColorScheme =
    lightColorScheme(
        primary = Orange40,
        onPrimary = Color.White,
        primaryContainer = OrangeContainerLight,
        onPrimaryContainer = OnOrangeContainerLight,
        secondary = Brown40,
        secondaryContainer = BrownContainerLight,
        background = Cream99,
        surface = CreamSurface,
        onBackground = OnCream,
        onSurface = OnCream,
    )

private val WarmDarkColorScheme =
    darkColorScheme(
        primary = Orange80,
        onPrimary = OnOrange80,
        primaryContainer = OrangeContainerDark,
        secondary = Brown80,
        secondaryContainer = BrownContainerDark,
        background = WarmDark,
        surface = WarmDark,
        onBackground = OnWarmDark,
        onSurface = OnWarmDark,
    )

@Composable
fun CaMijoteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = colorSchemeFor(darkTheme, dynamicColor),
        content = content,
    )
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

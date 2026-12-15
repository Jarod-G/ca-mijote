package fr.jarod.camijote.screenshots

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import fr.jarod.camijote.ui.theme.CaMijoteTheme
import org.junit.Rule
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Phone-sized Robolectric configuration shared by every screenshot test. */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
abstract class ScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    /** Renders [content] in light then dark theme and writes `<name>_light.png` and `<name>_dark.png`. */
    protected fun capture(
        name: String,
        content: @Composable () -> Unit,
    ) {
        val dark = mutableStateOf(false)
        composeRule.setContent { CaMijoteTheme(darkTheme = dark.value, dynamicColor = false) { content() } }
        listOf(false to "light", true to "dark").forEach { (isDark, suffix) ->
            dark.value = isDark
            composeRule.waitForIdle()
            composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/${name}_$suffix.png")
        }
    }
}

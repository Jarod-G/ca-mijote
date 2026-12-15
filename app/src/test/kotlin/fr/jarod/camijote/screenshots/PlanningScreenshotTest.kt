package fr.jarod.camijote.screenshots

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlanningScreenshotTest : ScreenshotTest() {
    @Test
    fun smoke() = capture("smoke") { androidx.compose.material3.Text("hello") }
}

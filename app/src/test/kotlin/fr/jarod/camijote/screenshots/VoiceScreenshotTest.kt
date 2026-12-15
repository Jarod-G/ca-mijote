package fr.jarod.camijote.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.ui.voice.ListeningContent
import fr.jarod.camijote.ui.voice.ReviewContent
import fr.jarod.camijote.ui.voice.ReviewRow
import fr.jarod.camijote.ui.voice.VoiceActions
import fr.jarod.camijote.ui.voice.VoicePhase
import fr.jarod.camijote.ui.voice.VoiceUiState
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class VoiceScreenshotTest : ScreenshotTest() {
    private val today = LocalDate.of(2026, 12, 16)

    @Composable
    private fun Sheet(content: @Composable () -> Unit) {
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            ) { content() }
        }
    }

    @Test
    fun listening() =
        capture("voice_listening") {
            Sheet {
                ListeningContent(
                    VoiceUiState(phase = VoicePhase.LISTENING, partialText = "demain midi poulet curry", level = 0.7f),
                    VoiceActions.None,
                )
            }
        }

    @Test
    fun review() =
        capture("voice_review") {
            val state =
                VoiceUiState(
                    phase = VoicePhase.REVIEW,
                    rows =
                        listOf(
                            ReviewRow(
                                0,
                                today.plusDays(1),
                                MealSlot.LUNCH,
                                "Poulet curry",
                                null,
                                "Yaourt",
                                null,
                                false,
                                false,
                            ),
                            ReviewRow(1, today, MealSlot.DINNER, "Salade", null, "", null, true, true),
                        ),
                    dayChoices = (0L..13L).map { today.plusDays(it - 2) },
                )
            Sheet { ReviewContent(state, VoiceActions.None) }
        }
}

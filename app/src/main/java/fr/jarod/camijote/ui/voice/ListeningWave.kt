package fr.jarod.camijote.ui.voice

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

private const val BAR_COUNT = 9
private const val MIN_BAR_RATIO = 0.15f
private const val WAVE_PERIOD_MILLIS = 900

/** Animated bars that swing with the microphone [level]. */
@Composable
fun ListeningWave(
    level: Float,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.primary
    val phase by
        rememberInfiniteTransition(label = "wave").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(WAVE_PERIOD_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            label = "phase",
        )
    Canvas(modifier.width(160.dp).height(64.dp)) {
        val slot = size.width / BAR_COUNT
        repeat(BAR_COUNT) { index ->
            val swing = 0.5f + 0.5f * sin(2 * PI * (phase + index.toFloat() / BAR_COUNT)).toFloat()
            val ratio = (MIN_BAR_RATIO + (1 - MIN_BAR_RATIO) * level * swing).coerceIn(MIN_BAR_RATIO, 1f)
            val barHeight = size.height * ratio
            drawRoundRect(
                color = color,
                topLeft = Offset(index * slot + slot * 0.25f, (size.height - barHeight) / 2),
                size = Size(slot * 0.5f, barHeight),
                cornerRadius = CornerRadius(slot * 0.25f),
            )
        }
    }
}

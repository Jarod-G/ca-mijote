package fr.jarod.camijote.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import fr.jarod.camijote.R

private const val MINUTES_PER_HOUR = 60L
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR

/** "35 min", "2h15", "1j 3h": a short duration for countdowns. */
@Composable
fun durationText(minutes: Long): String {
    val days = minutes / MINUTES_PER_DAY
    val hours = (minutes % MINUTES_PER_DAY) / MINUTES_PER_HOUR
    val rest = (minutes % MINUTES_PER_HOUR).toInt()
    return when {
        days > 0 -> stringResource(R.string.duration_days_hours, days.toInt(), hours.toInt())
        hours > 0 && rest == 0 -> stringResource(R.string.duration_hours, hours.toInt())
        hours > 0 -> stringResource(R.string.duration_hours_minutes, hours.toInt(), rest)
        else -> stringResource(R.string.duration_minutes, rest)
    }
}

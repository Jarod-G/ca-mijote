package fr.jarod.camijote.ui.planning

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.jarod.camijote.R
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.ui.components.EmptyState
import fr.jarod.camijote.ui.components.MealBadge
import fr.jarod.camijote.ui.durationText
import fr.jarod.camijote.ui.labelRes
import fr.jarod.camijote.ui.theme.mealPalette
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DayFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRANCE)
private val ShortDayFormatter = DateTimeFormatter.ofPattern("EEEE d", Locale.FRANCE)
private val TimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE)
private const val PAST_ALPHA = 0.6f

private typealias SlotClick = (LocalDate, MealSlot, PlannedMeal?) -> Unit

@Composable
fun NextMealCard(
    next: NextMealUi?,
    today: LocalDate,
    onSlotClick: SlotClick,
) {
    if (next == null) {
        ElevatedCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
            EmptyState(
                emoji = stringResource(R.string.planning_next_empty_emoji),
                title = stringResource(R.string.planning_next_empty_title),
                body = stringResource(R.string.planning_next_empty_body),
            )
        }
        return
    }
    val meal = next.meal
    val colors = MaterialTheme.mealPalette[meal.slot]
    ElevatedCard(
        onClick = { onSlotClick(meal.date, meal.slot, meal) },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.elevatedCardColors(containerColor = colors.container, contentColor = colors.onContainer),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.planning_next_title),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                CountdownPill(next.minutesUntil, colors.badge, colors.onBadge)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                MealBadge(meal.slot, size = 68.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(
                            R.string.planning_slot_time,
                            stringResource(meal.slot.labelRes()),
                            next.time.format(TimeFormatter),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(dayLabel(meal.date, today), style = MaterialTheme.typography.titleSmall)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                meal.main?.let { Text(it.name, style = MaterialTheme.typography.headlineMedium, maxLines = 2) }
                meal.dessert?.let {
                    Text(
                        stringResource(R.string.planning_dessert_line, it.name),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownPill(
    minutes: Long,
    background: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
) {
    Text(
        stringResource(R.string.planning_next_in, durationText(minutes)),
        style = MaterialTheme.typography.titleSmall,
        color = content,
        modifier =
            Modifier
                .clip(CircleShape)
                .background(background)
                .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

@Composable
fun DayCard(
    day: DayUi,
    today: LocalDate,
    onSlotClick: SlotClick,
) {
    val isToday = day.date == today
    val isPast = day.date < today
    ElevatedCard(
        modifier =
            Modifier
                .fillMaxWidth()
                .alpha(if (isPast) PAST_ALPHA else 1f)
                .then(
                    if (isToday) {
                        Modifier.border(
                            2.dp,
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.shapes.extraLarge,
                        )
                    } else {
                        Modifier
                    },
                ),
        shape = MaterialTheme.shapes.extraLarge,
        colors =
            CardDefaults.elevatedCardColors(
                containerColor =
                    with(MaterialTheme.colorScheme) { if (isToday) surfaceContainerLowest else surfaceContainerLow },
            ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (isPast) 0.dp else 2.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DayHeader(day.date, isToday)
            day.slots.forEach { slot -> SlotPill(day.date, slot, onSlotClick) }
        }
    }
}

@Composable
private fun DayHeader(
    date: LocalDate,
    isToday: Boolean,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            date.format(DayFormatter).replaceFirstChar { it.titlecase(Locale.FRANCE) },
            style = MaterialTheme.typography.titleLarge,
        )
        if (isToday) {
            Text(
                stringResource(R.string.planning_today),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun SlotPill(
    date: LocalDate,
    slot: SlotUi,
    onClick: SlotClick,
) {
    val meal = slot.meal?.takeUnless { it.isBlank }
    val colors = MaterialTheme.mealPalette[slot.slot]
    val shape = MaterialTheme.shapes.medium
    val base =
        if (meal == null) {
            Modifier.border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, shape)
        } else {
            Modifier.background(colors.container, shape)
        }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(base)
            .clickable { onClick(date, slot.slot, slot.meal) }
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MealBadge(slot.slot, size = 40.dp)
        val contentColor = if (meal == null) MaterialTheme.colorScheme.onSurfaceVariant else colors.onContainer
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(
                    R.string.planning_slot_time,
                    stringResource(slot.slot.labelRes()),
                    slot.time.format(TimeFormatter),
                ),
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
            )
            if (meal == null) AddLabel() else MealLines(meal, contentColor)
        }
    }
}

@Composable
private fun AddLabel() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
            Icons.Default.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            stringResource(R.string.planning_add),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun MealLines(
    meal: PlannedMeal,
    color: androidx.compose.ui.graphics.Color,
) {
    meal.main?.let { Text(it.name, style = MaterialTheme.typography.titleMedium, color = color) }
    meal.dessert?.let {
        Text(
            stringResource(R.string.planning_dessert_line, it.name),
            style = MaterialTheme.typography.bodyMedium,
            color = color,
        )
    }
    meal.note?.takeIf { it.isNotBlank() }?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = color.copy(alpha = 0.8f))
    }
}

@Composable
private fun dayLabel(
    date: LocalDate,
    today: LocalDate,
): String =
    when (date) {
        today -> stringResource(R.string.planning_today)
        today.plusDays(1) -> stringResource(R.string.planning_tomorrow)
        else -> date.format(ShortDayFormatter).replaceFirstChar { it.titlecase(Locale.FRANCE) }
    }

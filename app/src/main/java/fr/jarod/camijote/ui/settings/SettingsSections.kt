package fr.jarod.camijote.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.jarod.camijote.R
import fr.jarod.camijote.domain.model.FunTiming
import fr.jarod.camijote.domain.model.FunTone
import fr.jarod.camijote.domain.model.MealSchedule
import fr.jarod.camijote.domain.model.Settings
import fr.jarod.camijote.ui.components.MealBadge
import fr.jarod.camijote.ui.components.SectionHeader
import fr.jarod.camijote.ui.labelRes
import fr.jarod.camijote.ui.theme.mealPalette
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE)

@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    emoji: String? = null,
) {
    SectionHeader(text, modifier, emoji)
}

/** Rounded card grouping the controls of one settings section. */
@Composable
fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    ElevatedCard(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
fun MealSchedulesEditor(
    schedules: List<MealSchedule>,
    onScheduleChange: (MealSchedule) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        schedules.forEach { schedule ->
            ScheduleCard(schedule, onScheduleChange)
        }
    }
}

@Composable
private fun ScheduleCard(
    schedule: MealSchedule,
    onChange: (MealSchedule) -> Unit,
) {
    var editingWeekend by remember { mutableStateOf<Boolean?>(null) }
    val colors = MaterialTheme.mealPalette[schedule.slot]
    ElevatedCard(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors =
            CardDefaults.elevatedCardColors(
                containerColor =
                    if (schedule.enabled) colors.container else MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor =
                    if (schedule.enabled) colors.onContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MealBadge(schedule.slot, size = 40.dp)
                SwitchRow(
                    label = stringResource(schedule.slot.labelRes()),
                    checked = schedule.enabled,
                    onCheckedChange = { onChange(schedule.copy(enabled = it)) },
                    labelStyle = MaterialTheme.typography.titleMedium,
                )
            }
            if (schedule.enabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeChip(R.string.schedule_weekday, schedule.weekdayTime) { editingWeekend = false }
                    TimeChip(R.string.schedule_weekend, schedule.weekendTime) { editingWeekend = true }
                }
            }
        }
    }
    editingWeekend?.let { weekend ->
        TimePickerDialog(
            initial = if (weekend) schedule.weekendTime else schedule.weekdayTime,
            onDismiss = { editingWeekend = null },
            onConfirm = { time ->
                onChange(if (weekend) schedule.copy(weekendTime = time) else schedule.copy(weekdayTime = time))
                editingWeekend = null
            },
        )
    }
}

@Composable
private fun TimeChip(
    labelRes: Int,
    time: LocalTime,
    onClick: () -> Unit,
) {
    AssistChip(
        onClick = onClick,
        shape = CircleShape,
        label = { Text("${stringResource(labelRes)} · ${time.format(TimeFormatter)}") },
        colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LeadTimeSelector(
    selectedMinutes: Int,
    formatLead: (Int) -> String,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Settings.LEAD_MINUTES_CHOICES.forEach { minutes ->
            FilterChip(
                selected = minutes == selectedMinutes,
                onClick = { onSelect(minutes) },
                shape = CircleShape,
                label = { Text(formatLead(minutes)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FunToneSelector(
    selected: FunTone,
    onSelect: (FunTone) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FunTone.entries.forEach { tone ->
            FilterChip(
                selected = tone == selected,
                onClick = { onSelect(tone) },
                shape = CircleShape,
                label = { Text(stringResource(tone.labelRes())) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FunTimingSelector(
    selected: FunTiming,
    onSelect: (FunTiming) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FunTiming.entries.forEach { timing ->
            FilterChip(
                selected = timing == selected,
                onClick = { onSelect(timing) },
                shape = CircleShape,
                label = { Text(stringResource(timing.labelRes())) },
            )
        }
    }
}

@Composable
fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    labelStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge,
) {
    val haptics = LocalHapticFeedback.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = labelStyle, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onCheckedChange(it)
            },
        )
    }
}

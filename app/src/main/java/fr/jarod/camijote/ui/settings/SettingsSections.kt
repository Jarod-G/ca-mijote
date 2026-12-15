package fr.jarod.camijote.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.jarod.camijote.R
import fr.jarod.camijote.domain.model.FunTiming
import fr.jarod.camijote.domain.model.FunTone
import fr.jarod.camijote.domain.model.MealSchedule
import fr.jarod.camijote.domain.model.Settings
import fr.jarod.camijote.ui.labelRes
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE)

@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = modifier)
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
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SwitchRow(
                label = stringResource(schedule.slot.labelRes()),
                checked = schedule.enabled,
                onCheckedChange = { onChange(schedule.copy(enabled = it)) },
            )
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
    AssistChip(onClick = onClick, label = { Text("${stringResource(labelRes)} · ${time.format(TimeFormatter)}") })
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
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

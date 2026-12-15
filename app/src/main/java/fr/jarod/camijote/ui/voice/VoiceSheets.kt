package fr.jarod.camijote.ui.voice

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.jarod.camijote.R
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.ui.components.MealBadge
import fr.jarod.camijote.ui.labelRes
import fr.jarod.camijote.ui.theme.mealPalette
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ChipDayFormatter = DateTimeFormatter.ofPattern("EEE d", Locale.FRANCE)

@Composable
fun VoiceOverlay(
    state: VoiceUiState,
    actions: VoiceActions,
) {
    when (state.phase) {
        VoicePhase.IDLE -> Unit
        VoicePhase.LISTENING -> ListeningSheet(state, actions)
        VoicePhase.REVIEW -> ReviewSheet(state, actions)
    }
    if (state.showRationale) RationaleDialog(actions)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListeningSheet(
    state: VoiceUiState,
    actions: VoiceActions,
) {
    ModalBottomSheet(onDismissRequest = actions.onCancel) { ListeningContent(state, actions) }
}

@Composable
fun ListeningContent(
    state: VoiceUiState,
    actions: VoiceActions,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.voice_listening), style = MaterialTheme.typography.headlineSmall)
        PulsingMic(state.level)
        ListeningWave(state.level)
        Text(
            state.partialText.ifEmpty { stringResource(R.string.voice_example) },
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color =
                if (state.partialText.isEmpty()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
        )
        FilledTonalButton(onClick = actions.onStop, shape = CircleShape) { Text(stringResource(R.string.voice_stop)) }
    }
}

@Composable
private fun PulsingMic(level: Float) {
    val halo by animateFloatAsState(1f + level * 0.5f, label = "halo")
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(88.dp)
                .scale(halo)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
        )
        Box(
            Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Mic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(36.dp),
            )
        }
    }
}

@Composable
private fun RationaleDialog(actions: VoiceActions) {
    AlertDialog(
        onDismissRequest = actions.onRationaleDismiss,
        title = { Text(stringResource(R.string.voice_rationale_title)) },
        text = { Text(stringResource(R.string.voice_rationale_body)) },
        confirmButton = {
            TextButton(onClick = actions.onRationaleConfirm) { Text(stringResource(R.string.voice_rationale_allow)) }
        },
        dismissButton = {
            TextButton(onClick = actions.onRationaleDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewSheet(
    state: VoiceUiState,
    actions: VoiceActions,
) {
    ModalBottomSheet(onDismissRequest = actions.onCancel) { ReviewContent(state, actions) }
}

@Composable
fun ReviewContent(
    state: VoiceUiState,
    actions: VoiceActions,
) {
    Column(
        Modifier
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.voice_review_title), style = MaterialTheme.typography.headlineSmall)
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.rows.forEach { row -> ReviewCard(row, state, actions.rows) }
        }
        ReviewButtons(actions)
    }
}

@Composable
private fun ReviewButtons(actions: VoiceActions) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = actions.onCancel) { Text(stringResource(R.string.action_cancel)) }
        val haptics = LocalHapticFeedback.current
        FilledIconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                actions.onConfirm()
            },
            modifier = Modifier.size(56.dp),
        ) {
            Icon(Icons.Default.Check, contentDescription = stringResource(R.string.voice_confirm))
        }
    }
}

@Composable
private fun ReviewCard(
    row: ReviewRow,
    state: VoiceUiState,
    actions: ReviewRowActions,
) {
    val colors = MaterialTheme.mealPalette[row.slot]
    Card(
        Modifier.fillMaxWidth().animateContentSize(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.container, contentColor = colors.onContainer),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MealBadge(row.slot, size = 36.dp)
                Text(
                    stringResource(row.slot.labelRes()),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { actions.onDelete(row.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete))
                }
            }
            DayChips(row, state, actions)
            SlotChips(row, actions)
            DishInput(R.string.editor_main, row.mainText) { actions.onDishChange(row.id, DishField.MAIN, it) }
            DishInput(R.string.editor_dessert, row.dessertText) { actions.onDishChange(row.id, DishField.DESSERT, it) }
        }
    }
}

@Composable
private fun DayChips(
    row: ReviewRow,
    state: VoiceUiState,
    actions: ReviewRowActions,
) {
    if (row.dateAssumed) HintText(R.string.voice_day_assumed)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        state.dayChoices.forEach { day ->
            FilterChip(
                selected = day == row.date,
                onClick = { actions.onDayChange(row.id, day) },
                label = { Text(day.format(ChipDayFormatter)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SlotChips(
    row: ReviewRow,
    actions: ReviewRowActions,
) {
    if (row.slotAssumed) HintText(R.string.voice_slot_assumed)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MealSlot.entries.forEach { slot ->
            FilterChip(
                selected = slot == row.slot,
                onClick = { actions.onSlotChange(row.id, slot) },
                label = { Text(stringResource(slot.labelRes())) },
            )
        }
    }
}

@Composable
private fun HintText(textRes: Int) {
    Text(
        stringResource(textRes),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.tertiary,
    )
}

@Composable
private fun DishInput(
    labelRes: Int,
    text: String,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = text,
        onValueChange = onChange,
        label = { Text(stringResource(labelRes)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth(),
    )
}

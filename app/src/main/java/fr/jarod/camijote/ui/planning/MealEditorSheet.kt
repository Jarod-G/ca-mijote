package fr.jarod.camijote.ui.planning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import fr.jarod.camijote.R
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.ui.components.MealBadge
import fr.jarod.camijote.ui.labelRes
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DayFormatter = DateTimeFormatter.ofPattern("EEEE d MMM", Locale.FRANCE)

data class MealEditorActions(
    val onMainTextChange: (String) -> Unit,
    val onDessertTextChange: (String) -> Unit,
    val onMainSuggestionClick: (Dish) -> Unit,
    val onDessertSuggestionClick: (Dish) -> Unit,
    val onNoteChange: (String) -> Unit,
    val onSave: () -> Unit,
    val onClear: () -> Unit,
    val onDismiss: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealEditorSheet(
    editor: MealEditor,
    actions: MealEditorActions,
) {
    ModalBottomSheet(onDismissRequest = actions.onDismiss) {
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditorTitle(editor)
            DishField(
                R.string.editor_main,
                editor.mainText,
                editor.mainSuggestions,
                actions.onMainTextChange,
                actions.onMainSuggestionClick,
            )
            DishField(
                R.string.editor_dessert,
                editor.dessertText,
                editor.dessertSuggestions,
                actions.onDessertTextChange,
                actions.onDessertSuggestionClick,
            )
            NoteField(editor.note, actions.onNoteChange)
            EditorButtons(actions)
        }
    }
}

@Composable
private fun EditorTitle(editor: MealEditor) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MealBadge(editor.slot, size = 44.dp)
        Text(
            stringResource(
                R.string.editor_title,
                stringResource(editor.slot.labelRes()),
                editor.date.format(DayFormatter),
            ),
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Composable
private fun NoteField(
    note: String,
    onNoteChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = note,
        onValueChange = onNoteChange,
        label = { Text(stringResource(R.string.editor_note)) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DishField(
    labelRes: Int,
    text: String,
    suggestions: List<Dish>,
    onTextChange: (String) -> Unit,
    onSuggestionClick: (Dish) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            label = { Text(stringResource(labelRes)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            suggestions.forEach { dish ->
                AssistChip(onClick = { onSuggestionClick(dish) }, label = { Text(dish.name) })
            }
        }
    }
}

@Composable
private fun EditorButtons(actions: MealEditorActions) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = actions.onClear) { Text(stringResource(R.string.editor_clear)) }
        val haptics = LocalHapticFeedback.current
        Button(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                actions.onSave()
            },
        ) { Text(stringResource(R.string.action_save)) }
    }
}

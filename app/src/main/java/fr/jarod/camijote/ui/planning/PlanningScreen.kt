package fr.jarod.camijote.ui.planning

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.jarod.camijote.R
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.domain.planning.PlanningWeek
import fr.jarod.camijote.notification.ReminderTexts
import fr.jarod.camijote.ui.labelRes
import fr.jarod.camijote.ui.theme.CaMijoteTheme
import fr.jarod.camijote.ui.voice.VoiceActions
import fr.jarod.camijote.ui.voice.VoiceOverlay
import fr.jarod.camijote.ui.voice.VoiceUiState
import fr.jarod.camijote.ui.voice.VoiceViewModel
import fr.jarod.camijote.ui.voice.rememberVoiceActions
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DayFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRANCE)
private val TimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE)

data class PlanningActions(
    val onWeekSelected: (PlanningWeek) -> Unit,
    val onSlotClick: (LocalDate, MealSlot, PlannedMeal?) -> Unit,
    val onDuplicateClick: () -> Unit,
    val onDuplicateConfirm: () -> Unit,
    val onDuplicateDismiss: () -> Unit,
    val editor: MealEditorActions,
)

@Composable
fun PlanningRoute(
    viewModel: PlanningViewModel = hiltViewModel(),
    voiceViewModel: VoiceViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    ShowPlanningMessages(viewModel, snackbar)
    val voiceState by voiceViewModel.uiState.collectAsStateWithLifecycle()
    PlanningScreen(
        state = state,
        snackbarHostState = snackbar,
        actions = viewModel.toActions(),
        voice = voiceState,
        voiceActions = rememberVoiceActions(voiceViewModel, snackbar),
    )
}

@Composable
private fun ShowPlanningMessages(
    viewModel: PlanningViewModel,
    snackbar: SnackbarHostState,
) {
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { event ->
            val message =
                when (event) {
                    is PlanningEvent.Duplicated -> context.getString(R.string.planning_duplicated, event.count)
                    PlanningEvent.OutsideWindow -> context.getString(R.string.planning_outside_window)
                }
            snackbar.showSnackbar(message)
        }
    }
}

private fun PlanningViewModel.toActions() =
    PlanningActions(
        onWeekSelected = ::onWeekSelected,
        onSlotClick = ::onSlotClick,
        onDuplicateClick = ::onDuplicateClick,
        onDuplicateConfirm = ::onDuplicateConfirm,
        onDuplicateDismiss = ::onDuplicateDismiss,
        editor =
            MealEditorActions(
                onMainTextChange = ::onMainTextChange,
                onDessertTextChange = ::onDessertTextChange,
                onMainSuggestionClick = ::onMainSuggestionClick,
                onDessertSuggestionClick = ::onDessertSuggestionClick,
                onNoteChange = ::onNoteChange,
                onSave = ::onEditorSave,
                onClear = ::onEditorClear,
                onDismiss = ::onEditorDismiss,
            ),
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanningScreen(
    state: PlanningUiState,
    snackbarHostState: SnackbarHostState,
    actions: PlanningActions,
    voice: VoiceUiState,
    voiceActions: VoiceActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = { MicButton(voiceActions.onMicClick) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.planning_title)) },
                actions = {
                    IconButton(onClick = actions.onDuplicateClick) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.planning_duplicate),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            WeekTabs(state.week, actions.onWeekSelected)
            DayList(state, actions.onSlotClick)
        }
    }
    state.editor?.let { MealEditorSheet(it, actions.editor) }
    VoiceOverlay(voice, voiceActions)
    if (state.confirmDuplicate) DuplicateDialog(actions)
}

@Composable
private fun WeekTabs(
    selected: PlanningWeek,
    onSelect: (PlanningWeek) -> Unit,
) {
    PrimaryTabRow(selectedTabIndex = selected.ordinal) {
        Tab(
            selected = selected == PlanningWeek.CURRENT,
            onClick = { onSelect(PlanningWeek.CURRENT) },
            text = { Text(stringResource(R.string.planning_tab_current)) },
        )
        Tab(
            selected = selected == PlanningWeek.NEXT,
            onClick = { onSelect(PlanningWeek.NEXT) },
            text = { Text(stringResource(R.string.planning_tab_next)) },
        )
    }
}

@Composable
private fun DayList(
    state: PlanningUiState,
    onSlotClick: (LocalDate, MealSlot, PlannedMeal?) -> Unit,
) {
    if (!state.hasEnabledSlots) {
        Text(stringResource(R.string.planning_no_slots), Modifier.padding(24.dp))
        return
    }
    LazyColumn(
        contentPadding =
            androidx.compose.foundation.layout
                .PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(state.days, key = { it.date.toString() }) { day ->
            DayCard(day, isToday = day.date == state.today, onSlotClick = onSlotClick)
        }
    }
}

@Composable
private fun DayCard(
    day: DayUi,
    isToday: Boolean,
    onSlotClick: (LocalDate, MealSlot, PlannedMeal?) -> Unit,
) {
    val colors =
        if (isToday) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        } else {
            CardDefaults.cardColors()
        }
    Card(Modifier.fillMaxWidth(), colors = colors) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(
                day.date.format(DayFormatter).replaceFirstChar { it.titlecase(Locale.FRANCE) },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            day.slots.forEach { slot -> SlotRow(day.date, slot, onSlotClick) }
        }
    }
}

@Composable
private fun SlotRow(
    date: LocalDate,
    slot: SlotUi,
    onClick: (LocalDate, MealSlot, PlannedMeal?) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick(date, slot.slot, slot.meal) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(0.35f)) {
            Text(stringResource(slot.slot.labelRes()), style = MaterialTheme.typography.labelLarge)
            Text(slot.time.format(TimeFormatter), style = MaterialTheme.typography.bodySmall)
        }
        Text(mealSummary(slot.meal), Modifier.weight(0.65f), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun mealSummary(meal: PlannedMeal?): String {
    val context = LocalContext.current
    val texts = remember(context) { ReminderTexts(context) }
    return if (meal == null || meal.isBlank) {
        stringResource(R.string.planning_slot_empty)
    } else {
        listOfNotNull(texts.menuText(meal).takeIf { it.isNotEmpty() }, meal.note).joinToString("\n")
    }
}

@Composable
private fun DuplicateDialog(actions: PlanningActions) {
    AlertDialog(
        onDismissRequest = actions.onDuplicateDismiss,
        title = { Text(stringResource(R.string.planning_duplicate_title)) },
        text = { Text(stringResource(R.string.planning_duplicate_body)) },
        confirmButton = {
            TextButton(onClick = actions.onDuplicateConfirm) { Text(stringResource(R.string.action_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = actions.onDuplicateDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun PlanningScreenPreview() {
    val date = LocalDate.of(2026, 12, 16)
    CaMijoteTheme(dynamicColor = false) {
        PlanningScreen(
            state =
                PlanningUiState(
                    days =
                        listOf(
                            DayUi(
                                date,
                                listOf(
                                    SlotUi(MealSlot.LUNCH, LocalTime.of(12, 30), null),
                                    SlotUi(MealSlot.DINNER, LocalTime.of(19, 30), null),
                                ),
                            ),
                        ),
                    today = date,
                ),
            snackbarHostState = remember { SnackbarHostState() },
            actions =
                PlanningActions(
                    {},
                    { _, _, _ -> },
                    {},
                    {},
                    {},
                    MealEditorActions({}, {}, { _: Dish -> }, { _: Dish -> }, {}, {}, {}, {}),
                ),
            voice = VoiceUiState(),
            voiceActions = VoiceActions.None,
        )
    }
}

@Composable
private fun MicButton(onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FloatingActionButton(onClick = onClick) {
            Icon(Icons.Default.Mic, contentDescription = stringResource(R.string.voice_mic))
        }
        Text(
            stringResource(R.string.voice_example),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

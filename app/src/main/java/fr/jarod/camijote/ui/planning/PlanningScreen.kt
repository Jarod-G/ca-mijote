package fr.jarod.camijote.ui.planning

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import fr.jarod.camijote.ui.components.EmptyState
import fr.jarod.camijote.ui.theme.CaMijoteTheme
import fr.jarod.camijote.ui.voice.VoiceActions
import fr.jarod.camijote.ui.voice.VoiceOverlay
import fr.jarod.camijote.ui.voice.VoiceUiState
import fr.jarod.camijote.ui.voice.VoiceViewModel
import fr.jarod.camijote.ui.voice.rememberVoiceActions
import java.time.LocalDate
import java.time.LocalTime

private const val PULSE_MILLIS = 1400
private const val PULSE_SCALE = 1.35f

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
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = { PulsingMicButton(voiceActions.onMicClick) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.planning_title),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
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
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (state.hasEnabledSlots) {
                PlanningList(state, actions)
            } else {
                EmptyState(
                    emoji = stringResource(R.string.planning_no_slots_emoji),
                    title = stringResource(R.string.planning_no_slots_title),
                    body = stringResource(R.string.planning_no_slots),
                )
            }
        }
    }
    state.editor?.let { MealEditorSheet(it, actions.editor) }
    if (state.confirmDuplicate) DuplicateDialog(actions)
    VoiceOverlay(voice, voiceActions)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlanningList(
    state: PlanningUiState,
    actions: PlanningActions,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "next") { NextMealCard(state.nextMeal, state.today, actions.onSlotClick) }
        stickyHeader(key = "tabs") { WeekTabs(state.week, actions.onWeekSelected) }
        items(state.days, key = { it.date.toString() }) { day ->
            DayCard(day, state.today, actions.onSlotClick)
        }
    }
}

@Composable
private fun WeekTabs(
    selected: PlanningWeek,
    onSelect: (PlanningWeek) -> Unit,
) {
    val labels = listOf(R.string.planning_tab_current, R.string.planning_tab_next)
    SingleChoiceSegmentedButtonRow(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(vertical = 6.dp),
    ) {
        PlanningWeek.entries.forEachIndexed { index, week ->
            SegmentedButton(
                selected = week == selected,
                onClick = { onSelect(week) },
                shape = SegmentedButtonDefaults.itemShape(index, PlanningWeek.entries.size),
                label = { Text(stringResource(labels[index])) },
            )
        }
    }
}

@Composable
private fun PulsingMicButton(onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val pulse by
        rememberInfiniteTransition(label = "mic").animateFloat(
            initialValue = 1f,
            targetValue = PULSE_SCALE,
            animationSpec = infiniteRepeatable(tween(PULSE_MILLIS), RepeatMode.Restart),
            label = "pulse",
        )
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(68.dp)
                .scale(pulse)
                .alpha((PULSE_SCALE - pulse) / (PULSE_SCALE - 1f) * 0.35f)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        FloatingActionButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(68.dp),
        ) {
            Icon(
                Icons.Default.Mic,
                contentDescription = stringResource(R.string.voice_mic),
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

@Composable
private fun DuplicateDialog(actions: PlanningActions) {
    val haptics = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = actions.onDuplicateDismiss,
        title = { Text(stringResource(R.string.planning_duplicate_title)) },
        text = { Text(stringResource(R.string.planning_duplicate_body)) },
        confirmButton = {
            TextButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    actions.onDuplicateConfirm()
                },
            ) { Text(stringResource(R.string.action_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = actions.onDuplicateDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun PlanningScreenPreview() {
    CaMijoteTheme {
        PlanningScreen(
            state = PlanningUiState(),
            snackbarHostState = remember { SnackbarHostState() },
            actions = noPlanningActions(),
            voice = VoiceUiState(),
            voiceActions = VoiceActions.None,
        )
    }
}

private fun noPlanningActions() =
    PlanningActions(
        {},
        { _, _, _ -> },
        {},
        {},
        {},
        MealEditorActions({}, {}, { _: Dish -> }, { _: Dish -> }, {}, {}, {}, {}),
    )

package fr.jarod.camijote.ui.planning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.domain.model.Settings
import fr.jarod.camijote.domain.planning.DuplicateCurrentWeek
import fr.jarod.camijote.domain.planning.PlanningWeek
import fr.jarod.camijote.domain.planning.PlanningWindow
import fr.jarod.camijote.domain.planning.ResolveDishRef
import fr.jarod.camijote.domain.planning.SaveMealResult
import fr.jarod.camijote.domain.planning.SavePlannedMeal
import fr.jarod.camijote.domain.repository.DishRepository
import fr.jarod.camijote.domain.repository.PlanningRepository
import fr.jarod.camijote.domain.repository.SettingsRepository
import fr.jarod.camijote.domain.text.normalizedForSearch
import fr.jarod.camijote.domain.voice.FoodLexicon
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/** One-off messages for the screen. */
sealed interface PlanningEvent {
    data class Duplicated(
        val count: Int,
    ) : PlanningEvent

    data object OutsideWindow : PlanningEvent
}

@HiltViewModel
class PlanningViewModel
    @Inject
    constructor(
        settingsRepository: SettingsRepository,
        planningRepository: PlanningRepository,
        dishRepository: DishRepository,
        private val savePlannedMeal: SavePlannedMeal,
        private val duplicateCurrentWeek: DuplicateCurrentWeek,
        private val resolveDishRef: ResolveDishRef,
        private val clock: Clock,
    ) : ViewModel() {
        private val today = LocalDate.now(clock)
        private val window = PlanningWindow.of(today)
        private val local = MutableStateFlow(LocalState())
        private val events = Channel<PlanningEvent>(Channel.BUFFERED)

        val effects = events.receiveAsFlow()

        val uiState: StateFlow<PlanningUiState> =
            combine(
                settingsRepository.settings,
                planningRepository.observe(window.currentWeekStart, window.end),
                dishRepository.observeAll(),
                local,
                ticker(clock),
            ) { settings, meals, dishes, local, now ->
                buildState(settings, meals, dishes, local, now)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PlanningUiState())

        fun onWeekSelected(week: PlanningWeek) = local.update { it.copy(week = week) }

        fun onSlotClick(
            date: LocalDate,
            slot: MealSlot,
            meal: PlannedMeal?,
        ) = local.update { it.copy(editor = mealEditorOf(date, slot, meal)) }

        fun onMainTextChange(text: String) = updateEditor { it.copy(mainText = text) }

        fun onDessertTextChange(text: String) = updateEditor { it.copy(dessertText = text) }

        fun onMainSuggestionClick(dish: Dish) = updateEditor { it.copy(mainText = dish.name, mainRef = dish.toRef()) }

        fun onDessertSuggestionClick(dish: Dish) =
            updateEditor { it.copy(dessertText = dish.name, dessertRef = dish.toRef()) }

        fun onNoteChange(note: String) = updateEditor { it.copy(note = note) }

        fun onEditorDismiss() = local.update { it.copy(editor = null) }

        fun onEditorClear() {
            val editor = local.value.editor ?: return
            viewModelScope.launch {
                handle(savePlannedMeal(PlannedMeal(editor.date, editor.slot, null, null, null)))
            }
        }

        fun onEditorSave() {
            val editor = local.value.editor ?: return
            viewModelScope.launch {
                val main = resolveDishRef(editor.mainText, editor.mainRef, FoodLexicon.categoryOf(editor.mainText))
                val dessert = resolveDishRef(editor.dessertText, editor.dessertRef, DishCategory.DESSERT)
                val note = editor.note.trim().takeIf { it.isNotEmpty() }
                handle(savePlannedMeal(PlannedMeal(editor.date, editor.slot, main, dessert, note)))
            }
        }

        fun onDuplicateClick() = local.update { it.copy(confirmDuplicate = true) }

        fun onDuplicateDismiss() = local.update { it.copy(confirmDuplicate = false) }

        fun onDuplicateConfirm() {
            local.update { it.copy(confirmDuplicate = false) }
            viewModelScope.launch { events.send(PlanningEvent.Duplicated(duplicateCurrentWeek())) }
        }

        private suspend fun handle(result: SaveMealResult) {
            when (result) {
                is SaveMealResult.OutsideWindow -> events.send(PlanningEvent.OutsideWindow)
                SaveMealResult.Saved, SaveMealResult.Cleared -> local.update { it.copy(editor = null) }
            }
        }

        private fun updateEditor(transform: (MealEditor) -> MealEditor) =
            local.update { state -> state.copy(editor = state.editor?.let { transform(it).syncSelection() }) }

        private fun buildState(
            settings: Settings,
            meals: List<PlannedMeal>,
            dishes: List<Dish>,
            local: LocalState,
            now: LocalDateTime,
        ): PlanningUiState {
            val byKey = meals.associateBy { it.date to it.slot }
            val enabled = settings.schedules.filter { it.enabled }
            val days =
                window.daysOf(local.week).map { date ->
                    DayUi(date, enabled.map { SlotUi(it.slot, it.timeOn(date), byKey[date to it.slot]) })
                }
            return PlanningUiState(
                week = local.week,
                days = days,
                hasEnabledSlots = enabled.isNotEmpty(),
                today = now.toLocalDate(),
                nextMeal = nextMealOf(settings, meals, now),
                editor = local.editor?.withSuggestions(dishes),
                confirmDuplicate = local.confirmDuplicate,
            )
        }

        private fun MealEditor.withSuggestions(dishes: List<Dish>): MealEditor =
            copy(
                mainSuggestions = suggestions(dishes, mainText) { it.category != DishCategory.DESSERT },
                dessertSuggestions = suggestions(dishes, dessertText) { it.category == DishCategory.DESSERT },
            )

        private fun suggestions(
            dishes: List<Dish>,
            text: String,
            filter: (Dish) -> Boolean,
        ): List<Dish> {
            val key = text.normalizedForSearch()
            return dishes
                .filter(filter)
                .filter { it.name.normalizedForSearch().contains(key) && it.name.normalizedForSearch() != key }
                .take(MAX_SUGGESTIONS)
        }

        private fun MealEditor.syncSelection(): MealEditor =
            copy(
                mainRef = mainRef?.takeIf { it.name == mainText },
                dessertRef = dessertRef?.takeIf { it.name == dessertText },
            )

        private data class LocalState(
            val week: PlanningWeek = PlanningWeek.CURRENT,
            val editor: MealEditor? = null,
            val confirmDuplicate: Boolean = false,
        )

        private companion object {
            const val STOP_TIMEOUT_MILLIS = 5_000L
            const val MAX_SUGGESTIONS = 5
        }
    }

private fun mealEditorOf(
    date: LocalDate,
    slot: MealSlot,
    meal: PlannedMeal?,
): MealEditor =
    MealEditor(
        date = date,
        slot = slot,
        mainText = meal?.main?.name.orEmpty(),
        mainRef = meal?.main,
        dessertText = meal?.dessert?.name.orEmpty(),
        dessertRef = meal?.dessert,
        note = meal?.note.orEmpty(),
    )

private const val TICK_MILLIS = 30_000L

private fun ticker(clock: Clock): Flow<LocalDateTime> =
    flow {
        while (true) {
            emit(LocalDateTime.now(clock))
            delay(TICK_MILLIS)
        }
    }

private fun nextMealOf(
    settings: Settings,
    meals: List<PlannedMeal>,
    now: LocalDateTime,
): NextMealUi? =
    meals
        .filter { it.hasMenu }
        .mapNotNull { meal ->
            settings.scheduleOf(meal.slot)?.takeIf { it.enabled }?.let { meal to it.timeOn(meal.date) }
        }.map { (meal, time) -> Triple(meal, time, LocalDateTime.of(meal.date, time)) }
        .filter { (_, _, at) -> at > now }
        .minByOrNull { (_, _, at) -> at }
        ?.let { (meal, time, at) -> NextMealUi(meal, time, Duration.between(now, at).toMinutes()) }

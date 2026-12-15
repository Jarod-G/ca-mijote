package fr.jarod.camijote.ui.voice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.domain.planning.PlanningWeek
import fr.jarod.camijote.domain.planning.PlanningWindow
import fr.jarod.camijote.domain.planning.ResolveDishRef
import fr.jarod.camijote.domain.planning.SaveMealResult
import fr.jarod.camijote.domain.planning.SavePlannedMeal
import fr.jarod.camijote.domain.repository.DishRepository
import fr.jarod.camijote.domain.repository.PlanningRepository
import fr.jarod.camijote.domain.repository.SettingsRepository
import fr.jarod.camijote.domain.voice.FoodLexicon
import fr.jarod.camijote.domain.voice.ParsedMeal
import fr.jarod.camijote.domain.voice.VoiceMealParser
import fr.jarod.camijote.domain.voice.VoiceParseError
import fr.jarod.camijote.speech.SpeechEvent
import fr.jarod.camijote.speech.SpeechFailure
import fr.jarod.camijote.speech.SpeechInput
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class VoiceViewModel
    @Inject
    constructor(
        private val speech: SpeechInput,
        private val settingsRepository: SettingsRepository,
        private val dishRepository: DishRepository,
        private val planningRepository: PlanningRepository,
        private val savePlannedMeal: SavePlannedMeal,
        private val resolveDishRef: ResolveDishRef,
        private val clock: Clock,
    ) : ViewModel() {
        private val parser = VoiceMealParser()
        private val mutableState = MutableStateFlow(VoiceUiState())
        private val events = Channel<VoiceEvent>(Channel.BUFFERED)
        private var listenJob: Job? = null

        val uiState: StateFlow<VoiceUiState> = mutableState.asStateFlow()
        val effects = events.receiveAsFlow()

        fun onMicClick(permissionGranted: Boolean) {
            when {
                !speech.isAvailable -> send(VoiceEvent.UseSystemRecognizer)
                permissionGranted -> startListening()
                else -> mutableState.update { it.copy(showRationale = true) }
            }
        }

        fun onRationaleDismiss() = mutableState.update { it.copy(showRationale = false) }

        fun onPermissionResult(granted: Boolean) {
            mutableState.update { it.copy(showRationale = false) }
            if (granted) startListening() else send(VoiceEvent.PermissionDenied)
        }

        fun onStopClick() = speech.stop()

        fun onSystemRecognizerMissing() = send(VoiceEvent.RecognitionFailed)

        fun onCancel() {
            listenJob?.cancel()
            mutableState.update { VoiceUiState() }
        }

        /** Text coming from the system recognizer, used when in-app recognition is not available. */
        fun onSystemTranscript(text: String) {
            viewModelScope.launch { understand(text) }
        }

        fun onRowDayChange(
            id: Int,
            date: LocalDate,
        ) = updateRow(id) { it.copy(date = date, dateAssumed = false) }

        fun onRowSlotChange(
            id: Int,
            slot: MealSlot,
        ) = updateRow(id) { it.copy(slot = slot, slotAssumed = false) }

        fun onRowDishChange(
            id: Int,
            field: DishField,
            text: String,
        ) = updateRow(id) {
            when (field) {
                DishField.MAIN -> it.copy(mainText = text)
                DishField.DESSERT -> it.copy(dessertText = text)
            }
        }

        fun onRowDelete(id: Int) {
            mutableState.update { state ->
                val rows = state.rows.filterNot { it.id == id }
                if (rows.isEmpty()) VoiceUiState() else state.copy(rows = rows)
            }
        }

        fun onConfirm() {
            val rows = mutableState.value.rows
            viewModelScope.launch {
                val saved = rows.count { save(it) }
                mutableState.update { VoiceUiState() }
                send(VoiceEvent.Saved(saved))
            }
        }

        private fun startListening() {
            listenJob?.cancel()
            mutableState.update { it.copy(phase = VoicePhase.LISTENING, partialText = "", level = 0f) }
            listenJob = viewModelScope.launch { speech.listen().collect(::onSpeechEvent) }
        }

        private suspend fun onSpeechEvent(event: SpeechEvent) {
            when (event) {
                is SpeechEvent.Level -> mutableState.update { it.copy(level = event.value) }
                is SpeechEvent.Partial -> mutableState.update { it.copy(partialText = event.text) }
                is SpeechEvent.Final -> understand(event.text)
                is SpeechEvent.Failed -> fail(event.reason)
            }
        }

        private fun fail(reason: SpeechFailure) {
            mutableState.update { VoiceUiState() }
            send(
                when (reason) {
                    SpeechFailure.NOTHING_HEARD -> VoiceEvent.NothingUnderstood
                    SpeechFailure.NETWORK -> VoiceEvent.NetworkFailure
                    SpeechFailure.PERMISSION -> VoiceEvent.PermissionDenied
                    SpeechFailure.OTHER -> VoiceEvent.RecognitionFailed
                },
            )
        }

        private suspend fun understand(text: String) {
            val today = LocalDate.now(clock)
            val result =
                parser.parse(
                    text,
                    today,
                    LocalTime.now(clock),
                    settingsRepository.settings.first(),
                    dishRepository.observeAll().first(),
                )
            if (result.meals.isEmpty()) {
                mutableState.update { VoiceUiState() }
                send(result.errors.firstOrNull().toEvent())
                return
            }
            if (result.errors.isNotEmpty()) send(VoiceEvent.OutsideWindow)
            val window = PlanningWindow.of(today)
            mutableState.value =
                VoiceUiState(
                    phase = VoicePhase.REVIEW,
                    rows = result.meals.mapIndexed { index, meal -> meal.toRow(index) },
                    dayChoices = PlanningWeek.entries.flatMap { window.daysOf(it) },
                )
        }

        private suspend fun save(row: ReviewRow): Boolean {
            val main = resolveDishRef(row.mainText, row.mainRef, FoodLexicon.categoryOf(row.mainText))
            val dessert = resolveDishRef(row.dessertText, row.dessertRef, DishCategory.DESSERT)
            if (main == null && dessert == null) return false
            val note = planningRepository.find(row.date, row.slot)?.note
            return savePlannedMeal(PlannedMeal(row.date, row.slot, main, dessert, note)) == SaveMealResult.Saved
        }

        private fun updateRow(
            id: Int,
            transform: (ReviewRow) -> ReviewRow,
        ) = mutableState.update { state ->
            state.copy(rows = state.rows.map { if (it.id == id) transform(it) else it })
        }

        private fun send(event: VoiceEvent) {
            events.trySend(event)
        }
    }

private fun VoiceParseError?.toEvent(): VoiceEvent =
    when (this) {
        is VoiceParseError.OutsideWindow -> VoiceEvent.OutsideWindow
        VoiceParseError.NothingUnderstood, null -> VoiceEvent.NothingUnderstood
    }

private fun ParsedMeal.toRow(id: Int) =
    ReviewRow(
        id = id,
        date = date,
        slot = slot,
        mainText = main?.name.orEmpty(),
        mainRef = main?.match?.toRef(),
        dessertText = dessert?.name.orEmpty(),
        dessertRef = dessert?.match?.toRef(),
        dateAssumed = dateAssumed,
        slotAssumed = slotAssumed,
    )

package fr.jarod.camijote.ui.dishes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.repository.DishRepository
import fr.jarod.camijote.domain.text.normalizedForSearch
import fr.jarod.camijote.domain.voice.FoodLexicon
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Dish being created or edited in the dialog. */
data class DishDraft(
    val id: DishId = DishId.UNSAVED,
    val name: String = "",
    val category: DishCategory = DishCategory.OTHER,
    val categoryChosen: Boolean = false,
) {
    val isNew: Boolean get() = id == DishId.UNSAVED
    val canSave: Boolean get() = name.isNotBlank()

    /** Renames the dish; until the user picks a category, it follows the guess made from the name. */
    fun withName(newName: String): DishDraft =
        if (categoryChosen) copy(name = newName) else copy(name = newName, category = FoodLexicon.categoryOf(newName))
}

data class DishesUiState(
    val query: String = "",
    val categoryFilter: DishCategory? = null,
    val dishes: List<Dish> = emptyList(),
    val libraryIsEmpty: Boolean = true,
    val draft: DishDraft? = null,
    val deleteTarget: Dish? = null,
)

private data class LocalState(
    val query: String = "",
    val categoryFilter: DishCategory? = null,
    val draft: DishDraft? = null,
    val deleteTarget: Dish? = null,
)

@HiltViewModel
class DishesViewModel
    @Inject
    constructor(
        private val repository: DishRepository,
    ) : ViewModel() {
        private val local = MutableStateFlow(LocalState())

        val uiState: StateFlow<DishesUiState> =
            combine(repository.observeAll(), local) { dishes, state ->
                DishesUiState(
                    query = state.query,
                    categoryFilter = state.categoryFilter,
                    dishes = dishes.filter { it.matches(state.query, state.categoryFilter) },
                    libraryIsEmpty = dishes.isEmpty(),
                    draft = state.draft,
                    deleteTarget = state.deleteTarget,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), DishesUiState())

        fun onQueryChange(query: String) = local.update { it.copy(query = query) }

        fun onCategoryFilterChange(category: DishCategory?) = local.update { it.copy(categoryFilter = category) }

        fun onAddClick() = local.update { it.copy(draft = DishDraft()) }

        fun onDishClick(dish: Dish) =
            local.update {
                it.copy(draft = DishDraft(dish.id, dish.name, dish.category, categoryChosen = true))
            }

        fun onDraftNameChange(name: String) = local.update { state -> state.copy(draft = state.draft?.withName(name)) }

        fun onDraftCategoryChange(category: DishCategory) =
            local.update { state -> state.copy(draft = state.draft?.copy(category = category, categoryChosen = true)) }

        fun onDraftDismiss() = local.update { it.copy(draft = null) }

        fun onDraftSave() {
            val draft = local.value.draft?.takeIf { it.canSave } ?: return
            viewModelScope.launch {
                repository.save(Dish(draft.id, draft.name.trim(), draft.category))
                local.update { it.copy(draft = null) }
            }
        }

        fun onDeleteClick() =
            local.update { state ->
                val dish = state.draft?.takeIf { !it.isNew }?.let { Dish(it.id, it.name, it.category) }
                state.copy(draft = null, deleteTarget = dish)
            }

        fun onDeleteDismiss() = local.update { it.copy(deleteTarget = null) }

        fun onDeleteConfirm() {
            val target = local.value.deleteTarget ?: return
            viewModelScope.launch {
                repository.delete(target.id)
                local.update { it.copy(deleteTarget = null) }
            }
        }

        private fun Dish.matches(
            query: String,
            category: DishCategory?,
        ): Boolean =
            (category == null || this.category == category) &&
                name.normalizedForSearch().contains(query.normalizedForSearch())

        private companion object {
            const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }

package fr.jarod.camijote.ui.dishes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.jarod.camijote.R
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.ui.components.EmptyState
import fr.jarod.camijote.ui.emojiRes
import fr.jarod.camijote.ui.labelRes
import fr.jarod.camijote.ui.theme.CaMijoteTheme
import fr.jarod.camijote.ui.theme.categoryColors

@Composable
fun DishesRoute(viewModel: DishesViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DishesScreen(
        state = state,
        actions =
            DishesActions(
                onQueryChange = viewModel::onQueryChange,
                onCategoryFilterChange = viewModel::onCategoryFilterChange,
                onAddClick = viewModel::onAddClick,
                onDishClick = viewModel::onDishClick,
                onDraftNameChange = viewModel::onDraftNameChange,
                onDraftCategoryChange = viewModel::onDraftCategoryChange,
                onDraftSave = viewModel::onDraftSave,
                onDraftDismiss = viewModel::onDraftDismiss,
                onDeleteClick = viewModel::onDeleteClick,
                onDeleteConfirm = viewModel::onDeleteConfirm,
                onDeleteDismiss = viewModel::onDeleteDismiss,
            ),
    )
}

data class DishesActions(
    val onQueryChange: (String) -> Unit,
    val onCategoryFilterChange: (DishCategory?) -> Unit,
    val onAddClick: () -> Unit,
    val onDishClick: (Dish) -> Unit,
    val onDraftNameChange: (String) -> Unit,
    val onDraftCategoryChange: (DishCategory) -> Unit,
    val onDraftSave: () -> Unit,
    val onDraftDismiss: () -> Unit,
    val onDeleteClick: () -> Unit,
    val onDeleteConfirm: () -> Unit,
    val onDeleteDismiss: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DishesScreen(
    state: DishesUiState,
    actions: DishesActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.dishes_title),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = actions.onAddClick,
                shape = MaterialTheme.shapes.large,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.dishes_add))
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            SearchField(state.query, actions.onQueryChange)
            CategoryFilters(state.categoryFilter, actions.onCategoryFilterChange)
            DishGrid(state, actions.onDishClick)
        }
    }
    state.draft?.let { DishDialog(it, actions) }
    state.deleteTarget?.let { DeleteDialog(it, actions) }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.dishes_search)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        singleLine = true,
        shape = CircleShape,
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun CategoryFilters(
    selected: DishCategory?,
    onSelect: (DishCategory?) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.dishes_filter_all)) },
                shape = CircleShape,
            )
        }
        items(DishCategory.entries) { category ->
            CategoryChip(category, category == selected) { onSelect(category) }
        }
    }
}

@Composable
private fun CategoryChip(
    category: DishCategory,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.categoryColors(category)
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        label = { Text("${stringResource(category.emojiRes())} ${stringResource(category.labelRes())}") },
        colors =
            FilterChipDefaults.filterChipColors(
                containerColor = colors.container.copy(alpha = 0.55f),
                labelColor = colors.onContainer,
                selectedContainerColor = colors.badge,
                selectedLabelColor = colors.onBadge,
            ),
        border = null,
    )
}

@Composable
private fun DishGrid(
    state: DishesUiState,
    onDishClick: (Dish) -> Unit,
) {
    if (state.dishes.isEmpty()) {
        val (title, body) =
            if (state.libraryIsEmpty) {
                R.string.dishes_empty_title to R.string.dishes_empty
            } else {
                R.string.dishes_no_match_title to R.string.dishes_no_match
            }
        EmptyState(
            emoji =
                stringResource(
                    if (state.libraryIsEmpty) R.string.dishes_empty_emoji else R.string.dishes_no_match_emoji,
                ),
            title = stringResource(title),
            body = stringResource(body),
            modifier = Modifier.padding(top = 32.dp),
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(state.dishes, key = { it.id.value }) { dish -> DishCard(dish) { onDishClick(dish) } }
    }
}

@Composable
private fun DishCard(
    dish: Dish,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.categoryColors(dish.category)
    ElevatedCard(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(colors.container),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(dish.category.emojiRes()), style = MaterialTheme.typography.headlineMedium)
            }
            Text(dish.name, style = MaterialTheme.typography.titleMedium, maxLines = 2)
            Text(
                stringResource(dish.category.labelRes()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DishDialog(
    draft: DishDraft,
    actions: DishesActions,
) {
    AlertDialog(
        onDismissRequest = actions.onDraftDismiss,
        title = { Text(stringResource(if (draft.isNew) R.string.dishes_add else R.string.dishes_edit)) },
        text = { DishForm(draft, actions) },
        confirmButton = {
            TextButton(onClick = actions.onDraftSave, enabled = draft.canSave) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            val (label, onClick) =
                if (draft.isNew) {
                    R.string.action_cancel to actions.onDraftDismiss
                } else {
                    R.string.action_delete to actions.onDeleteClick
                }
            TextButton(onClick = onClick) { Text(stringResource(label)) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DishForm(
    draft: DishDraft,
    actions: DishesActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = draft.name,
            onValueChange = actions.onDraftNameChange,
            label = { Text(stringResource(R.string.dish_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        Text(stringResource(R.string.dish_category), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DishCategory.entries.forEach { category ->
                FilterChip(
                    selected = category == draft.category,
                    onClick = { actions.onDraftCategoryChange(category) },
                    label = { Text("${stringResource(category.emojiRes())} ${stringResource(category.labelRes())}") },
                )
            }
        }
    }
}

@Composable
private fun DeleteDialog(
    dish: Dish,
    actions: DishesActions,
) {
    AlertDialog(
        onDismissRequest = actions.onDeleteDismiss,
        title = { Text(stringResource(R.string.dish_delete_title, dish.name)) },
        text = { Text(stringResource(R.string.dish_delete_body)) },
        confirmButton = {
            TextButton(onClick = actions.onDeleteConfirm) { Text(stringResource(R.string.action_delete)) }
        },
        dismissButton = {
            TextButton(onClick = actions.onDeleteDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun DishesScreenPreview() {
    CaMijoteTheme(dynamicColor = false) {
        DishesScreen(
            state =
                DishesUiState(
                    dishes =
                        listOf(
                            Dish(DishId(1), "Lasagnes", DishCategory.PASTA),
                            Dish(DishId(2), "Tiramisu", DishCategory.DESSERT),
                        ),
                    libraryIsEmpty = false,
                ),
            actions = DishesActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}),
        )
    }
}

package com.example.cyberpunktcg.ui.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.data.model.CardColor
import com.example.cyberpunktcg.data.model.CardType
import com.example.cyberpunktcg.ui.components.labelResId

// Collection and deck screens use the same grid and filters. Each screen supplies its own card
// tiles and actions.
@Composable
internal fun <T> CardBrowser(
    cards: List<T>,
    itemKey: (T) -> String,
    state: CardBrowserState,
    onQueryChange: (String) -> Unit,
    onTypesChange: (Set<CardType>) -> Unit,
    onColorsChange: (Set<CardColor>) -> Unit,
    onSortFieldChange: (CardSortField) -> Unit,
    onSortDirectionChange: (SortDirection) -> Unit,
    availableTypes: List<CardType> = CardType.entries,
    header: (@Composable () -> Unit)? = null,
    cardContent: @Composable (T) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val filterCount = state.selectedTypes.size + state.selectedColors.size
    var showFilters by remember { mutableStateOf(false) }

    // Start with the current filters when the grid returns. That keeps the saved scroll
    // position.
    var previousState by remember { mutableStateOf(state) }
    LaunchedEffect(state) {
        // Scroll to the top after a change to the search, filters or sort.
        if (state != previousState) {
            previousState = state
            gridState.scrollToItem(0)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(top = 8.dp),
    ) {
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            label = { Text(stringResource(R.string.search_by_name)) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    TextButton(onClick = { onQueryChange("") }) {
                        Text(stringResource(R.string.clear_search))
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                keyboardController?.hide()
                focusManager.clearFocus()
            }),
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = filterCount > 0,
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    showFilters = true
                },
                label = {
                    Text(
                        if (filterCount == 0) stringResource(R.string.browser_filters)
                        else stringResource(R.string.browser_filters_count, filterCount),
                    )
                },
            )
            CardSortMenu(
                field = state.sortField,
                direction = state.sortDirection,
                onFieldChange = onSortFieldChange,
                onDirectionChange = onSortDirectionChange,
            )
        }
        LazyVerticalGrid(
            // Leave more room for each tile when the user has chosen larger text.
            columns = GridCells.Adaptive(132.dp * fontScale),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = gridState,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (header != null) {
                item(span = { GridItemSpan(maxLineSpan) }) { header() }
            }
            if (cards.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            stringResource(R.string.no_cards_found),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        if (state.query.isNotEmpty() || filterCount > 0) {
                            TextButton(onClick = {
                                onQueryChange("")
                                onTypesChange(emptySet())
                                onColorsChange(emptySet())
                            }) { Text(stringResource(R.string.browser_reset_search)) }
                        }
                    }
                }
            }
            // Use card IDs as keys so Compose can track the same tiles when they move.
            items(cards, key = itemKey) { card -> cardContent(card) }
        }
    }
    if (showFilters) {
        BrowserFilters(
            state = state,
            availableTypes = availableTypes,
            onTypesChange = onTypesChange,
            onColorsChange = onColorsChange,
            onDismiss = { showFilters = false },
        )
    }
}

// Apply each filter as soon as the user taps it in the sheet.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrowserFilters(
    state: CardBrowserState,
    availableTypes: List<CardType>,
    onTypesChange: (Set<CardType>) -> Unit,
    onColorsChange: (Set<CardColor>) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.browser_filters),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            FilterOptions(
                title = stringResource(R.string.browser_card_types),
                options = availableTypes,
                selection = state.selectedTypes,
                onSelectionChange = onTypesChange,
                label = { stringResource(it.labelResId) },
            )
            FilterOptions(
                title = stringResource(R.string.browser_card_colors),
                options = CardColor.entries,
                selection = state.selectedColors,
                onSelectionChange = onColorsChange,
                label = { stringResource(it.labelResId) },
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End),
            ) { Text(stringResource(R.string.browser_filters_done)) }
        }
    }
}

@Composable
private fun <T> FilterOptions(
    title: String,
    options: List<T>,
    selection: Set<T>,
    onSelectionChange: (Set<T>) -> Unit,
    label: @Composable (T) -> String,
) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = selection.isEmpty(),
                onClick = { onSelectionChange(emptySet()) },
                label = { Text(stringResource(R.string.all_filter_options)) },
            )
            options.forEach { option ->
                val selected = option in selection
                FilterChip(
                    selected = selected,
                    label = { Text(label(option)) },
                    onClick = {
                        onSelectionChange(if (selected) selection - option else selection + option)
                    },
                )
            }
        }
    }
}

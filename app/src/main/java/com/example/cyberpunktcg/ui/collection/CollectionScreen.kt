package com.example.cyberpunktcg.ui.collection

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.ui.browser.CardBrowser
import com.example.cyberpunktcg.ui.browser.CardBrowserViewModel

// Both tabs share the filters. Each has its own scroll position.
@Composable
internal fun CollectionScreen(
    state: CollectionUiState,
    browser: CardBrowserViewModel,
    ownedOnly: Boolean,
    onOwnedOnlyChange: (Boolean) -> Unit,
    onOpenPrinting: (String) -> Unit,
    onChangeQuantity: (String, Int) -> Unit,
    onRetry: () -> Unit,
) {
    val grids = rememberSaveableStateHolder()
    val segmentColors = SegmentedButtonDefaults.colors(
        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        activeBorderColor = MaterialTheme.colorScheme.outlineVariant,
        inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
    )
    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
            SegmentedButton(
                selected = !ownedOnly,
                onClick = { onOwnedOnlyChange(false) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                colors = segmentColors,
            ) { Text(stringResource(R.string.collection_all_cards)) }
            SegmentedButton(
                selected = ownedOnly,
                onClick = { onOwnedOnlyChange(true) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                colors = segmentColors,
            ) { Text(stringResource(R.string.collection_owned)) }
        }
        Box(Modifier.weight(1f)) {
            // Save each grid by tab so switching tabs keeps their scroll positions apart.
            grids.SaveableStateProvider(ownedOnly) {
                if (ownedOnly) {
                    OwnedCards(state, browser, onOpenPrinting, onChangeQuantity, onRetry)
                } else {
                    CatalogBrowser(state, browser, onRetry) { printing, _ ->
                        OwnedQuantityControls(printing, onChangeQuantity)
                    }
                }
            }
        }
    }
}

// Read Owned from Room. This includes editions no longer in the catalog file.
@Composable
private fun OwnedCards(
    state: CollectionUiState,
    browser: CardBrowserViewModel,
    onOpenPrinting: (String) -> Unit,
    onChangeQuantity: (String, Int) -> Unit,
    onRetry: () -> Unit,
) {
    val printings = state.printings
    if (state.readFailed) {
        CollectionReadError(onRetry)
        return
    }
    if (printings == null) {
        CollectionLoading()
        return
    }
    val owned = remember(printings) { printings.filter { it.quantity > 0 }.groupBy { it.card.id } }
    if (owned.isEmpty()) {
        CollectionMessage(stringResource(R.string.stash_empty)) {
            if (state.saveFailed) QuantitySaveError()
        }
        return
    }

    // Search and sort by card, then show its owned editions one by one.
    val browserState = browser.uiState
    // Update the list when counts change, even if the filters stay the same.
    val visible = remember(owned, browser, browserState) {
        browser.visibleCards(owned.values.map { it.first().card })
            .flatMap { owned.getValue(it.id) }
    }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    Column(modifier = Modifier.fillMaxSize()) {
        if (state.saveFailed) {
            QuantitySaveError(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp))
        }
        CardBrowser(
            cards = visible,
            itemKey = { it.printing.id },
            state = browserState,
            onQueryChange = browser::setQuery,
            onTypesChange = browser::setSelectedTypes,
            onColorsChange = browser::setSelectedColors,
            onSortFieldChange = browser::setSortField,
            onSortDirectionChange = browser::setSortDirection,
        ) { printing ->
            CollectionCardPreview(
                printing = printing,
                onClick = {
                    keyboard?.hide()
                    focusManager.clearFocus()
                    onOpenPrinting(printing.printing.id)
                },
                footer = {
                    PrintingLabel(printing)
                    OwnedQuantityControls(printing, onChangeQuantity)
                },
            )
        }
    }
}

@Composable
internal fun CollectionLoading() {
    CollectionMessage(stringResource(R.string.collection_loading)) { CircularProgressIndicator() }
}

@Composable
internal fun CollectionReadError(onRetry: () -> Unit) {
    CollectionMessage(stringResource(R.string.collection_read_failed)) {
        Button(onClick = onRetry) { Text(stringResource(R.string.collection_retry)) }
    }
}

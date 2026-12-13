package com.example.cyberpunktcg.ui.collection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.data.local.collection.CardEntity
import com.example.cyberpunktcg.data.local.collection.CollectionPrinting
import com.example.cyberpunktcg.ui.browser.CardBrowser
import com.example.cyberpunktcg.ui.browser.CardBrowserViewModel

// Show one tile per card. Collection and Scanner share the same edition picker.
@Composable
internal fun CatalogBrowser(
    state: CollectionUiState,
    browser: CardBrowserViewModel,
    onRetry: () -> Unit,
    editionContent: @Composable (printing: CollectionPrinting, dismiss: () -> Unit) -> Unit,
) {
    if (state.readFailed) {
        CollectionReadError(onRetry)
        return
    }
    when (state.catalog) {
        CatalogStatus.Loading -> {
            CollectionLoading()
            return
        }
        CatalogStatus.Missing -> {
            CollectionMessage(stringResource(R.string.collection_catalog_missing))
            return
        }
        CatalogStatus.Failed -> {
            CollectionMessage(stringResource(R.string.collection_catalog_failed)) {
                Button(onClick = onRetry) { Text(stringResource(R.string.collection_retry)) }
            }
            return
        }
        is CatalogStatus.Ready -> Unit
    }
    val printings = remember(state.printings, state.catalog) { state.activeCatalogPrintings() }
    if (printings == null) {
        CollectionLoading()
        return
    }

    // Search by card name, then show all its editions when the user opens the picker.
    val byCard = remember(printings) { printings.groupBy { it.card.id } }
    val browserState = browser.uiState
    val visible = remember(byCard, browser, browserState) {
        browser.visibleCards(byCard.values.map { it.first().card })
    }
    // Save the card ID so rotation can reopen the picker with the current data from Room.
    var selectedCardId by rememberSaveable { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    CardBrowser(
        cards = visible,
        itemKey = CardEntity::id,
        state = browserState,
        onQueryChange = browser::setQuery,
        onTypesChange = browser::setSelectedTypes,
        onColorsChange = browser::setSelectedColors,
        onSortFieldChange = browser::setSortField,
        onSortDirectionChange = browser::setSortDirection,
    ) { card ->
        CollectionCardPreview(
            printing = byCard.getValue(card.id).first(),
            actionLabel = stringResource(R.string.collection_choose_edition),
            onClick = {
                keyboard?.hide()
                focusManager.clearFocus()
                selectedCardId = card.id
            },
        )
    }

    byCard[selectedCardId]?.let { editions ->
        EditionPicker(
            editions = editions,
            saveFailed = state.saveFailed,
            onDismiss = { selectedCardId = null },
            editionContent = editionContent,
        )
    }
}

// Show each edition with either count buttons or a Select button.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditionPicker(
    editions: List<CollectionPrinting>,
    saveFailed: Boolean,
    onDismiss: () -> Unit,
    editionContent: @Composable (printing: CollectionPrinting, dismiss: () -> Unit) -> Unit,
) {
    val card = editions.first().card
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.collection_choose_edition),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(card.name, style = MaterialTheme.typography.bodyLarge)
                    if (card.subtitle.isNotBlank()) {
                        Text(
                            card.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (saveFailed) QuantitySaveError()
                }
            }
            items(editions, key = { it.printing.id }) { printing ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PrintingLabel(printing, includeVariantAndFinish = true)
                        editionContent(printing, onDismiss)
                    }
                }
            }
        }
    }
}

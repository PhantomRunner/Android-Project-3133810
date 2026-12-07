package com.example.cyberpunktcg.ui.decks

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.data.model.Card
import com.example.cyberpunktcg.data.model.Deck
import com.example.cyberpunktcg.domain.DeckValidation

// Displays the current deck and sends edits, navigation and save actions back through callbacks.
@Composable
internal fun DeckEditorScreen(
    deck: Deck?,
    validation: DeckValidation?,
    onBack: () -> Unit,
    legends: List<Card>,
    ownedLegends: List<Card>,
    ownedQuantity: (String) -> Int,
    mainCards: List<Card>,
    isSaving: Boolean,
    onAddCards: () -> Unit,
    onPreview: () -> Unit,
    onOpenCard: (String) -> Unit,
    hasUnsavedChanges: Boolean,
    onNameChange: (String) -> Unit,
    canAddLegend: (String) -> Boolean,
    onAddLegend: (String) -> Unit,
    onRemoveLegend: (String) -> Unit,
    onSaveDraft: () -> Unit,
    onBackToDecks: () -> Unit,
) {
    // Use the same unsaved-changes check for Android Back and the top bar's back button.
    BackHandler(onBack = onBack)
    if (deck == null) {
        DeckNotFoundScreen(onBackToDecks)
        return
    }
    val focusManager = LocalFocusManager.current
    // Keep these display choices across rotation and reset them if the editor switches decks.
    var showLegendPicker by rememberSaveable(deck.id) { mutableStateOf(false) }
    var showChecks by rememberSaveable(deck.id) { mutableStateOf(false) }
    val gridState = rememberLazyGridState()
    // A deck stores IDs and counts. Look up the card details needed to draw the tiles.
    val selectedMain = deck.items.mapNotNull { item ->
        mainCards.firstOrNull { it.id == item.cardId }?.let { card -> card to item.quantity }
    }
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val draftActions: @Composable () -> Unit = {
        DeckDraftActions(
            hasUnsavedChanges = hasUnsavedChanges,
            canSave = deck.name.isNotBlank() && hasUnsavedChanges && !isSaving,
            onPreview = {
                focusManager.clearFocus()
                onPreview()
            },
            onSave = {
                focusManager.clearFocus()
                onSaveDraft()
            },
        )
    }
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val contentWidth = maxWidth.coerceAtMost(820.dp)
        val pinActions = maxHeight >= 360.dp * fontScale
        val spacing = 12.dp
        Column(modifier = Modifier.widthIn(max = contentWidth).fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(236.dp * fontScale),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = gridState,
                contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalArrangement = Arrangement.spacedBy(spacing),
            ) {
                item(key = "editor_header", span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = deck.name,
                            onValueChange = onNameChange,
                            label = { Text(stringResource(R.string.deck_name)) },
                            singleLine = true,
                            isError = deck.name.isBlank(),
                            supportingText = if (deck.name.isBlank()) {
                                { Text(stringResource(R.string.deck_name_required)) }
                            } else null,
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        )
                        if (!pinActions) draftActions()
                    }
                }
                if (validation != null) {
                    item(key = "checks_toggle", span = { GridItemSpan(maxLineSpan) }) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
                        ) {
                            Text(
                                stringResource(if (validation.hasWarnings) R.string.deck_checks_attention else R.string.deck_no_basic_warnings),
                                modifier = Modifier.align(Alignment.CenterVertically),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (validation.hasWarnings) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { showChecks = !showChecks }) {
                                Text(stringResource(if (showChecks) R.string.hide_deck_checks else R.string.show_deck_checks))
                            }
                        }
                    }
                    if (showChecks) {
                        item(key = "checks_details", span = { GridItemSpan(maxLineSpan) }) {
                            DeckValidationSummary(validation)
                        }
                    }
                }
                item(key = "legends_heading", span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            stringResource(R.string.deck_legend_count, deck.legendIds.size),
                            modifier = Modifier.semantics { heading() },
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
                item(key = "legend_slots", span = { GridItemSpan(maxLineSpan) }) {
                    DeckEditorLegends(
                        legendIds = deck.legendIds,
                        legends = legends,
                        onChooseLegend = {
                            focusManager.clearFocus()
                            showLegendPicker = true
                        },
                        onRemoveLegend = onRemoveLegend,
                        onOpenCard = onOpenCard,
                    )
                }
                item(key = "main_heading", span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                stringResource(R.string.deck_main_count, deck.mainCardCount),
                                modifier = Modifier.align(Alignment.CenterVertically).semantics { heading() },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            FilledTonalButton(onClick = {
                                focusManager.clearFocus()
                                onAddCards()
                            }) { Text(stringResource(R.string.add_cards)) }
                        }
                    }
                }
                if (selectedMain.isEmpty()) {
                    item(key = "no_main", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            stringResource(R.string.no_main_cards),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(selectedMain, key = { (card, _) -> "main_${card.id}" }) { (card, quantity) ->
                    DeckEditorMainCard(
                        card = card,
                        quantity = quantity,
                        validation = validation,
                        onClick = { onOpenCard(card.id) },
                    )
                }
            }
            if (pinActions) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Box(Modifier.padding(start = 20.dp, top = 8.dp, end = 20.dp)) { draftActions() }
                }
            }
        }
    }
    if (showLegendPicker) {
        DeckEditorLegendPicker(
            ownedLegends = ownedLegends,
            ownedQuantity = ownedQuantity,
            canAddLegend = canAddLegend,
            onSelectLegend = { id ->
                onAddLegend(id)
                showLegendPicker = false
            },
            onDismiss = { showLegendPicker = false },
        )
    }
}

@Composable
private fun DeckDraftActions(
    hasUnsavedChanges: Boolean,
    canSave: Boolean,
    onPreview: () -> Unit,
    onSave: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(if (hasUnsavedChanges) R.string.unsaved_changes else R.string.draft_saved),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            TextButton(onClick = onPreview) { Text(stringResource(R.string.preview_deck_action)) }
            Button(onClick = onSave, enabled = canSave) { Text(stringResource(R.string.save_draft)) }
        }
    }
}

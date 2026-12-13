package com.example.cyberpunktcg.ui.decks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.data.model.Card
import com.example.cyberpunktcg.data.model.Deck
import com.example.cyberpunktcg.sensors.ShakeEffect
import com.example.cyberpunktcg.ui.components.DeckSummaryCard
import kotlinx.coroutines.flow.Flow

// Open saved decks from this list. It also shows the create and delete dialogs.
@Composable
internal fun MyDecksScreen(
    decks: List<Deck>,
    legends: List<Card>,
    onCreateDeck: (String) -> Unit,
    onOpenDeck: (String) -> Unit,
    onDeleteDeck: (String) -> Unit,
    onShareDeck: (String) -> Unit,
    shakeEvents: Flow<Unit>,
    accelerometerAvailable: Boolean,
    onRandomDeck: () -> Unit,
) {
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var newDeckName by rememberSaveable { mutableStateOf("") }
    var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }

    // Use the latest list to find the deck by ID. If it is gone, close the delete prompt.
    val deckToDelete = decks.firstOrNull { it.id == pendingDeleteId }
    // Pause the shake shortcut while a dialog is open.
    ShakeEffect(
        events = shakeEvents,
        enabled = accelerometerAvailable && decks.isNotEmpty() && !showCreateDialog && deckToDelete == null,
        onShake = onRandomDeck,
    )

    val startNewDeck = {
        newDeckName = ""
        showCreateDialog = true
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (decks.isEmpty()) {
                item(key = "empty_decks") { EmptyDeckList(onCreateDeck = startNewDeck) }
            } else {
                item(key = "decks_toolbar") {
                    Column(
                        modifier = Modifier.padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NewDeckButton(onClick = startNewDeck)
                        Text(
                            stringResource(if (accelerometerAvailable) R.string.shake_random_deck else R.string.deck_storage_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(decks, key = { "saved_deck_${it.id}" }) { deck ->
                    DeckSummaryCard(
                        deck = deck,
                        legends = deck.legendIds.mapNotNull { id -> legends.firstOrNull { it.id == id } },
                        onClick = { onOpenDeck(deck.id) },
                        onDelete = { pendingDeleteId = deck.id },
                        onShare = { onShareDeck(deck.id) },
                    )
                }
            }
        }
    }

    if (deckToDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text(stringResource(R.string.delete_deck_title)) },
            text = {
                Text(
                    stringResource(R.string.delete_deck_message, deckToDelete.name),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteId = null
                        onDeleteDeck(deckToDelete.id)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.delete_deck)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (showCreateDialog) {
        // Close the name dialog when the name is filled in. Open the editor after the new deck
        // is saved.
        val submitDeck = {
            if (newDeckName.isNotBlank()) {
                val name = newDeckName
                showCreateDialog = false
                newDeckName = ""
                onCreateDeck(name)
            }
        }
        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                newDeckName = ""
            },
            title = { Text(stringResource(R.string.new_deck)) },
            text = {
                OutlinedTextField(
                    value = newDeckName,
                    onValueChange = { newDeckName = it },
                    label = { Text(stringResource(R.string.deck_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitDeck() }),
                )
            },
            confirmButton = {
                TextButton(onClick = submitDeck, enabled = newDeckName.isNotBlank()) {
                    Text(stringResource(R.string.create_deck))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateDialog = false
                    newDeckName = ""
                }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun EmptyDeckList(onCreateDeck: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            color = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer,
            shape = MaterialTheme.shapes.medium,
        ) {
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_decks), contentDescription = null)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.no_decks_yet), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(R.string.deck_storage_notice),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        NewDeckButton(onClick = onCreateDeck)
    }
}

@Composable
private fun NewDeckButton(onClick: () -> Unit) {
    Button(onClick = onClick) {
        Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.new_deck))
    }
}

package com.example.cyberpunktcg.ui.decks

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.data.model.Card
import com.example.cyberpunktcg.ui.components.CardArtworkFrame
import com.example.cyberpunktcg.ui.components.LegendArtworkPreview
import com.example.cyberpunktcg.ui.components.cardStat
import com.example.cyberpunktcg.ui.theme.LegacyNavigationBarScrim

// Show the selected Legends in order. Tap to open one or use the button to remove it.
@Composable
internal fun DeckEditorLegends(
    legendIds: List<String>,
    legends: List<Card>,
    onChooseLegend: () -> Unit,
    onRemoveLegend: (String) -> Unit,
    onOpenCard: (String) -> Unit,
) {
    val selectedLegends = legendIds.mapNotNull { id -> legends.firstOrNull { it.id == id } }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        selectedLegends.forEach { legend ->
            key(legend.id) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(role = Role.Button, onClick = { onOpenCard(legend.id) })
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CardArtworkFrame(legend.imagePath, legend.color, Modifier.width(40.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(legend.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    stringResource(R.string.card_ram, legend.ram.cardStat()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            onClick = { onRemoveLegend(legend.id) },
                            modifier = Modifier.padding(end = 4.dp),
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_remove),
                                contentDescription = stringResource(R.string.remove_named_legend, legend.name),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (selectedLegends.size < 3) {
            FilledTonalButton(onClick = onChooseLegend) {
                Icon(
                    painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp).padding(end = 2.dp),
                )
                Text(stringResource(R.string.choose_legend), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

// List only owned Legends. The editor checks for a free slot and a name not already used.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DeckEditorLegendPicker(
    ownedLegends: List<Card>,
    ownedQuantity: (String) -> Int,
    canAddLegend: (String) -> Boolean,
    onSelectLegend: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        // On older Android versions, set a dark navigation bar for the sheet.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            val view = LocalView.current
            SideEffect {
                @Suppress("DEPRECATION")
                (view.parent as? DialogWindowProvider)?.window?.navigationBarColor = LegacyNavigationBarScrim.toArgb()
            }
        }
        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(136.dp * fontScale),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "heading", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.choose_legend), style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(R.string.legend_selection_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (ownedLegends.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    Text(stringResource(R.string.deck_no_owned_legends))
                }
            }
            items(ownedLegends, key = { "legend_${it.id}" }) { legend ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LegendArtworkPreview(legend)
                    Text(stringResource(R.string.card_ram, legend.ram.cardStat()), style = MaterialTheme.typography.labelMedium)
                    Text(stringResource(R.string.collection_owned_count, ownedQuantity(legend.id)), style = MaterialTheme.typography.labelMedium)
                    val selectLabel = stringResource(R.string.select_named_legend, legend.name)
                    Button(
                        onClick = { onSelectLegend(legend.id) },
                        enabled = canAddLegend(legend.id),
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = selectLabel },
                    ) { Text(stringResource(R.string.select_legend)) }
                }
            }
            item(key = "cancel", span = { GridItemSpan(maxLineSpan) }) {
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    }
}

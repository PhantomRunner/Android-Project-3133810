package com.example.cyberpunktcg.ui.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.ui.collection.PrintingLabel
import com.example.cyberpunktcg.ui.collection.QuantitySaveError
import com.example.cyberpunktcg.ui.components.CardArtworkFrame

// Show the chosen edition before saving. Turn off both buttons while the save runs.
@Composable
internal fun ConfirmManualCard(
    state: ManualAddState.Confirming,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val card = state.printing.card
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.scanner_confirm_printing),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CardArtworkFrame(state.printing.printing.imagePath, card.color, Modifier.width(72.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(card.name, style = MaterialTheme.typography.titleMedium)
                        if (card.subtitle.isNotBlank()) {
                            Text(
                                card.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        PrintingLabel(state.printing, includeVariantAndFinish = true)
                    }
                }
            }
            // Keep the edition on screen for both errors. Say whether the count is full or the
            // save failed.
            when (state.error) {
                ManualAddError.SAVE_FAILED -> QuantitySaveError()
                ManualAddError.QUANTITY_LIMIT -> Text(
                    stringResource(R.string.scanner_quantity_limit),
                    color = MaterialTheme.colorScheme.error,
                )
                null -> Unit
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onConfirm, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (state.isSaving) R.string.scanner_adding_copy else R.string.scanner_add_copy))
                }
                TextButton(onClick = onCancel, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    }
}

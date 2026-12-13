package com.example.cyberpunktcg.ui.decks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.data.model.Card
import com.example.cyberpunktcg.data.model.CardColor
import com.example.cyberpunktcg.domain.CardRamWarning
import com.example.cyberpunktcg.domain.DeckValidation
import com.example.cyberpunktcg.ui.components.labelResId
import com.example.cyberpunktcg.ui.components.cardStat

// Show what the player can fix. These warnings do not stop them saving a draft.
@Composable
internal fun DeckValidationSummary(validation: DeckValidation) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.deck_ram_limits),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleSmall,
            )
            DeckAllowedColorsText(validation)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CardColor.entries.forEach { color ->
                    Text(
                        stringResource(
                            R.string.deck_color_ram_limit,
                            stringResource(color.labelResId),
                            validation.ramLimits.getValue(color).cardStat(),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Text(
                stringResource(R.string.deck_ram_explanation),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            HorizontalDivider(color = colors.outlineVariant)
            Text(
                stringResource(R.string.deck_basic_checks),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleSmall,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.deck_legend_count, validation.legendCount), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.deck_main_count_range, validation.mainCount), style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                stringResource(R.string.deck_validation_scope),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            if (validation.hasLegendCountWarning) {
                ValidationWarning(stringResource(R.string.deck_legend_count_warning, validation.legendCount))
            }
            if (validation.hasMainCountWarning) {
                ValidationWarning(stringResource(R.string.deck_main_count_warning, validation.mainCount))
            }
            validation.duplicateLegendNames.forEach { name ->
                ValidationWarning(stringResource(R.string.deck_duplicate_legend_warning, name))
            }
            validation.copyWarnings.forEach { warning ->
                ValidationWarning(stringResource(R.string.deck_copy_limit_warning, warning.name, warning.subtitle, warning.quantity))
            }
            validation.legendsInMain.forEach { card ->
                ValidationWarning(stringResource(R.string.deck_legend_in_main_warning, card.name))
            }
            validation.colorWarnings.forEach { card -> CardColorWarningText(card) }
            validation.ramWarnings.forEach { warning -> CardRamWarningText(warning) }
            if (validation.hasUnknownRam) ValidationWarning(stringResource(R.string.deck_unknown_ram))
            validation.ownershipWarnings.forEach { warning ->
                ValidationWarning(stringResource(R.string.deck_missing_copies, warning.cardName, warning.required, warning.owned))
            }
            if (!validation.hasWarnings) {
                Text(stringResource(R.string.deck_no_basic_warnings))
            }
        }
    }
}

// Keep the colour list in the usual app order.
@Composable
internal fun DeckAllowedColorsText(validation: DeckValidation) {
    val text = if (validation.allowedColors.isEmpty()) {
        stringResource(R.string.deck_select_legend_colors)
    } else {
        val labels = CardColor.entries.filter { it in validation.allowedColors }
            .map { stringResource(it.labelResId) }.joinToString(", ")
        stringResource(R.string.deck_allowed_colors, labels)
    }
    Text(text, style = MaterialTheme.typography.bodyMedium)
}

@Composable
internal fun CardColorWarningText(card: Card) {
    ValidationWarning(stringResource(R.string.deck_card_color_warning, card.name, stringResource(card.color.labelResId)))
}

@Composable
internal fun CardRamWarningText(warning: CardRamWarning) {
    ValidationWarning(stringResource(
        R.string.deck_card_ram_warning,
        warning.cardName,
        stringResource(warning.color.labelResId),
        warning.requiredRam,
        warning.availableRam,
    ))
}

@Composable
private fun ValidationWarning(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

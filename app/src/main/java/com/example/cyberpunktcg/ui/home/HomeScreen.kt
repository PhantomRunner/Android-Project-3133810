package com.example.cyberpunktcg.ui.home

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.data.model.Card
import com.example.cyberpunktcg.data.model.Deck

// Show collection counts and recent decks, with a way to open either list.
@Composable
internal fun HomeScreen(
    deckCount: Int,
    recentDecks: List<Deck>,
    legendsByDeck: Map<String, List<Card>>,
    statistics: HomeStatisticsState,
    onRetryStatistics: () -> Unit,
    onBrowseCollection: () -> Unit,
    onViewAllDecks: () -> Unit,
    onOpenDeck: (String) -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            CollectionOverview(statistics, onRetryStatistics, onBrowseCollection)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.home_your_decks, deckCount),
                        modifier = Modifier.align(Alignment.CenterVertically).semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                    )
                    if (recentDecks.isNotEmpty()) {
                        TextButton(onClick = onViewAllDecks) {
                            Text(stringResource(R.string.home_view_all_decks))
                        }
                    }
                }
                if (recentDecks.isEmpty()) {
                    EmptyDecks(onViewAllDecks)
                } else {
                    recentDecks.forEach { deck ->
                        // Use the deck ID as a key so each row stays with the right deck when
                        // the list changes.
                        key(deck.id) {
                            HomeDeckCard(
                                deck = deck,
                                legends = legendsByDeck[deck.id].orEmpty(),
                                onClick = { onOpenDeck(deck.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionOverview(
    state: HomeStatisticsState,
    onRetry: () -> Unit,
    onBrowseCollection: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(colors.primaryContainer, colors.surfaceContainerLow),
                        endY = with(LocalDensity.current) { 168.dp.toPx() },
                    ),
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val showDecoration = maxWidth >= 260.dp && LocalDensity.current.fontScale <= 1.3f
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.home_collection_summary),
                        modifier = Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onPrimaryContainer,
                    )
                    if (showDecoration) {
                        CollectionIllustration(Modifier.size(width = 88.dp, height = 68.dp))
                    }
                }
            }
            HomeStatistics(state, onRetry)
            Button(
                onClick = onBrowseCollection,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Icon(
                    painterResource(R.drawable.ic_collection),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    stringResource(R.string.home_browse_collection),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

// Put Retry next to the counts if loading fails.
@Composable
private fun HomeStatistics(state: HomeStatisticsState, onRetry: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val statistics = (state as? HomeStatisticsState.Ready)?.statistics
    val metrics = listOf(
        R.string.home_total_cards to statistics?.totalCards?.toString(),
        R.string.home_unique_cards to statistics?.uniqueCards?.toString(),
        R.string.home_owned_editions to statistics?.ownedEditions?.toString(),
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Stack the counts on narrow screens or when the text is large.
        val inlineMetrics = maxWidth >= 280.dp && LocalDensity.current.fontScale <= 1.3f
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = colors.surfaceContainerLowest,
        ) {
            if (inlineMetrics) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = 12.dp),
                ) {
                    metrics.forEachIndexed { index, (label, value) ->
                        if (index > 0) {
                            VerticalDivider(Modifier.fillMaxHeight())
                        }
                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            StatisticValue(value)
                            StatisticLabel(label)
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    metrics.forEachIndexed { index, (label, value) ->
                        if (index > 0) HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatisticLabel(label, Modifier.weight(1f))
                            StatisticValue(value)
                        }
                    }
                }
            }
        }
    }
    when (state) {
        HomeStatisticsState.Loading -> Text(
            stringResource(R.string.home_statistics_loading),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        HomeStatisticsState.Error -> Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.home_statistics_error),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = colors.error,
            )
            TextButton(onClick = onRetry) { Text(stringResource(R.string.collection_retry)) }
        }
        is HomeStatisticsState.Ready -> Unit
    }
}

@Composable
private fun StatisticValue(value: String?) {
    Text(
        value ?: stringResource(R.string.home_statistic_placeholder),
        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
    )
}

@Composable
private fun StatisticLabel(@StringRes label: Int, modifier: Modifier = Modifier) {
    Text(
        stringResource(label),
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun EmptyDecks(onOpenDecks: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(colors.secondaryContainer, MaterialTheme.shapes.small),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_decks),
                    contentDescription = null,
                    tint = colors.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.no_decks_yet), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.home_decks_empty_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                TextButton(onClick = onOpenDecks) {
                    Text(stringResource(R.string.home_go_to_my_decks))
                }
            }
        }
    }
}

// Draw the card shapes in the current theme's colours.
@Composable
private fun CollectionIllustration(modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier) {
        val cardSize = Size(37.dp.toPx(), 50.dp.toPx())
        val radius = CornerRadius(5.dp.toPx())
        val stroke = Stroke(width = 1.25.dp.toPx())
        val cardTop = (size.height - cardSize.height) / 2f
        val rear = Offset(size.width * 0.44f, cardTop - 1.dp.toPx())
        val front = Offset(size.width * 0.20f, cardTop + 1.dp.toPx())

        rotate(15f, rear + Offset(cardSize.width / 2f, cardSize.height / 2f)) {
            drawRoundRect(colors.secondaryContainer, rear, cardSize, radius)
            drawRoundRect(colors.primary.copy(alpha = 0.5f), rear, cardSize, radius, style = stroke)
        }
        rotate(-12f, front + Offset(cardSize.width / 2f, cardSize.height / 2f)) {
            drawRoundRect(colors.primaryContainer, front, cardSize, radius)
            drawRoundRect(colors.primary, front, cardSize, radius, style = stroke)
            drawRoundRect(
                color = colors.primary.copy(alpha = 0.20f),
                topLeft = front + Offset(5.dp.toPx(), 6.dp.toPx()),
                size = Size(27.dp.toPx(), 23.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
            for (line in 0..1) {
                val lineTop = front.y + (35 + line * 6).dp.toPx()
                drawLine(
                    color = colors.primary.copy(alpha = 0.65f),
                    start = Offset(front.x + 6.dp.toPx(), lineTop),
                    end = Offset(front.x + (29 - line * 7).dp.toPx(), lineTop),
                    strokeWidth = stroke.width,
                )
            }
        }
    }
}

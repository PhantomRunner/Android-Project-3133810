package com.example.cyberpunktcg.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cyberpunktcg.R

// Give each bottom bar item an icon and, if needed, a short label.
private data class NavigationTab(
    val destination: AppDestination,
    @get:DrawableRes val iconResId: Int,
    @get:StringRes val shortLabelResId: Int = destination.titleResId,
)

private val navigationTabs = listOf(
    NavigationTab(AppDestination.Home, R.drawable.ic_home),
    NavigationTab(AppDestination.Collection, R.drawable.ic_collection, R.string.nav_cards),
    NavigationTab(AppDestination.Scanner, R.drawable.ic_scanner, R.string.nav_scan),
    NavigationTab(AppDestination.Decks, R.drawable.ic_decks, R.string.nav_decks),
    NavigationTab(AppDestination.Settings, R.drawable.ic_settings),
)

// Use the screen title and keep it clear of the status bar and camera cutout.
@Composable
internal fun AppTopBar(
    @StringRes titleResId: Int,
    showBackButton: Boolean,
    onBackClick: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                )
                .heightIn(min = 56.dp)
                .padding(start = if (showBackButton) 4.dp else 20.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBackButton) {
                IconButton(onClick = onBackClick, modifier = Modifier.padding(end = 4.dp)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_back),
                        contentDescription = stringResource(R.string.back),
                    )
                }
            }
            Text(
                text = stringResource(titleResId),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// Give each item the same room and keep the bar from getting too wide.
@Composable
internal fun AppBottomBar(
    selectedTab: AppDestination,
    onTabSelected: (AppDestination) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceContainerLow) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalDivider()
            BoxWithConstraints(
                modifier = Modifier
                    .windowInsetsPadding(
                        WindowInsets.systemBars.union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                    )
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            ) {
                // Use short labels when larger text needs more room.
                val compactLabels = maxWidth < 340.dp * LocalDensity.current.fontScale
                Row(Modifier.fillMaxWidth().selectableGroup()) {
                    navigationTabs.forEach { tab ->
                        BottomBarItem(
                            tab = tab,
                            selected = selectedTab == tab.destination,
                            compactLabel = compactLabels,
                            onClick = { onTabSelected(tab.destination) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    tab: NavigationTab,
    selected: Boolean,
    compactLabel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val scanner = tab.destination == AppDestination.Scanner
    // Scanner opens another Activity. Treat it as a button and the other items as tabs.
    val interaction = if (scanner) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier.selectable(selected = selected, role = Role.Tab, onClick = onClick)
    }
    val iconContainer = when {
        scanner -> colors.primary
        selected -> colors.primaryContainer
        else -> colors.surfaceContainerLow
    }
    val iconTint = when {
        scanner -> colors.onPrimary
        selected -> colors.onPrimaryContainer
        else -> colors.onSurfaceVariant
    }
    Column(
        modifier = modifier.then(interaction)
            .heightIn(min = 64.dp)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier.size(width = 44.dp, height = 32.dp)
                .background(iconContainer, MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(tab.iconResId),
                contentDescription = null,
                modifier = Modifier.size(21.dp),
                tint = iconTint,
            )
        }
        Text(
            text = stringResource(if (compactLabel) tab.shortLabelResId else tab.destination.titleResId),
            style = if (compactLabel) {
                MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.sp)
            } else {
                MaterialTheme.typography.labelMedium
            },
            color = if (selected) colors.primary else colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

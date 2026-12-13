package com.example.cyberpunktcg.ui.scanner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cyberpunktcg.R
import com.example.cyberpunktcg.navigation.AppTopBar
import com.example.cyberpunktcg.sensors.LightSensorState
import com.example.cyberpunktcg.ui.browser.CardBrowserViewModel
import com.example.cyberpunktcg.ui.collection.CatalogBrowser
import com.example.cyberpunktcg.ui.collection.CollectionMessage
import com.example.cyberpunktcg.ui.collection.CollectionViewModel
import com.example.cyberpunktcg.ui.collection.EditionPicker
import kotlinx.coroutines.flow.StateFlow

// Manual search and photo results both ask the user to confirm an edition.
@Composable
internal fun ScannerFlow(
    scanner: ScannerViewModel,
    collection: CollectionViewModel,
    light: StateFlow<LightSensorState>,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val state = scanner.manualAddState
    // Keep the camera and catalog screen state when the user switches between them.
    val savedViews = rememberSaveableStateHolder()
    // Back returns to the right step. Keep the confirmation open while a save runs.
    BackHandler(
        enabled = state == ManualAddState.Browsing || state is ManualAddState.Confirming,
        onBack = scanner::backFromManualAdd,
    )
    Scaffold(topBar = {
        AppTopBar(
            titleResId = R.string.scanner,
            showBackButton = (state as? ManualAddState.Confirming)?.isSaving != true,
            onBackClick = onBack,
        )
    }) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding()) {
            when (state) {
                ManualAddState.Inactive -> savedViews.SaveableStateProvider("camera") {
                    ScannerScreen(viewModel = scanner, light = light, onFindManually = scanner::findCardManually)
                    scanner.uiState.selectedSuggestion?.let { suggestion ->
                        EditionPicker(
                            editions = suggestion.editions,
                            saveFailed = false,
                            onDismiss = scanner::dismissSuggestedEditions,
                        ) { printing, _ ->
                            SelectScannerEdition { scanner.selectSuggestedEdition(printing.printing.id) }
                        }
                    }
                }
                // Use the Collection browser with a Select button instead of count buttons.
                ManualAddState.Browsing -> savedViews.SaveableStateProvider("catalog") {
                    val browser: CardBrowserViewModel = viewModel()
                    val catalog by collection.state.collectAsStateWithLifecycle()
                    CatalogBrowser(catalog, browser, collection::retry) { printing, dismiss ->
                        SelectScannerEdition {
                            dismiss()
                            scanner.selectPrinting(printing)
                        }
                    }
                }
                is ManualAddState.Confirming -> ConfirmManualCard(
                    state = state,
                    onConfirm = scanner::confirmPrinting,
                    onCancel = scanner::backFromManualAdd,
                )
                is ManualAddState.Added -> CollectionMessage(
                    stringResource(R.string.scanner_added_card, state.printing.card.name),
                ) {
                    Button(onClick = onDone) { Text(stringResource(R.string.scanner_done)) }
                    TextButton(onClick = scanner::scanAnother) { Text(stringResource(R.string.scanner_scan_another)) }
                }
            }
        }
    }
}

@Composable
private fun SelectScannerEdition(onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.scanner_select_printing))
    }
}

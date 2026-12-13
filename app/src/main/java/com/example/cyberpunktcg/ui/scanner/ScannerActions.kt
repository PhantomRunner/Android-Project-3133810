package com.example.cyberpunktcg.ui.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.cyberpunktcg.R

// Share the buttons across scanner screens so manual search is always easy to find.
@Composable
internal fun ScannerActions(
    primaryLabel: String,
    onPrimaryAction: () -> Unit,
    onFindManually: () -> Unit,
    enabled: Boolean = true,
    inProgress: Boolean = false,
    status: @Composable (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
            // Put the buttons one below the other when there is not enough room side by side.
            val fitSideBySide = maxWidth >= 408.dp * LocalDensity.current.fontScale
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (status != null) status()
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    maxItemsInEachRow = if (fitSideBySide) 2 else 1,
                ) {
                    Button(
                        onClick = onPrimaryAction,
                        modifier = Modifier.weight(1f),
                        enabled = enabled,
                    ) {
                        if (inProgress) {
                            CircularProgressIndicator(
                                modifier = Modifier.padding(end = 8.dp).size(20.dp),
                                color = LocalContentColor.current,
                                strokeWidth = 2.dp,
                            )
                        }
                        Text(primaryLabel)
                    }
                    TextButton(onClick = onFindManually, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.scanner_find_manually))
                    }
                }
            }
        }
    }
}

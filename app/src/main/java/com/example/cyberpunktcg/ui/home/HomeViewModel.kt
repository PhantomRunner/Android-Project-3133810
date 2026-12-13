package com.example.cyberpunktcg.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cyberpunktcg.data.local.collection.CollectionStatistics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

// Tell Home whether to show loading, card counts or Retry.
internal sealed interface HomeStatisticsState {
    // Show dashes until the first counts are ready.
    data object Loading : HomeStatisticsState
    // All three counts come from the same list of editions.
    data class Ready(val statistics: CollectionStatistics) : HomeStatisticsState
    // Give Home a way to retry after an error.
    data object Error : HomeStatisticsState
}

// The ViewModel reads the counts and handles Retry for Home.
@OptIn(ExperimentalCoroutinesApi::class)
internal class HomeViewModel(statisticsSource: Flow<CollectionStatistics>) : ViewModel() {
    // Give each retry a new number so a failed load can start again.
    private val retryRequests = MutableStateFlow(0L)
    // Start reading the counts on each retry. Keep listening for five seconds after Home stops
    // watching.
    val state = retryRequests.flatMapLatest {
        statisticsSource.map<CollectionStatistics, HomeStatisticsState> { HomeStatisticsState.Ready(it) }
            .onStart { emit(HomeStatisticsState.Loading) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(HomeStatisticsState.Error)
            }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000, replayExpirationMillis = 0),
        HomeStatisticsState.Loading,
    )

    // Change the retry number so flatMapLatest starts a new read.
    fun retry() {
        retryRequests.update { it + 1 }
    }
}

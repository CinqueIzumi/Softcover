package nl.rhaydus.softcover.feature.library.presentation.collector

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
internal fun <I, O> Flow<Map<String, I>>.flatMapLatestPerTab(observe: (I) -> Flow<O>): Flow<Map<String, O>> = flatMapLatest { inputs ->
    if (inputs.isEmpty()) {
        flowOf(emptyMap())
    } else {
        combine(
            inputs.map { (tabId, input) -> observe(input).map { output -> tabId to output } },
        ) { pairs -> pairs.toMap() }
    }
}

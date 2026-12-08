package nl.rhaydus.softcover.feature.profile.presentation.collector

import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.Collector

internal sealed interface RecommenderCollector : Collector<
    RecommenderUiState,
    RecommenderEvent,
    RecommenderDependencies,
    RecommenderLocalVariables,
>

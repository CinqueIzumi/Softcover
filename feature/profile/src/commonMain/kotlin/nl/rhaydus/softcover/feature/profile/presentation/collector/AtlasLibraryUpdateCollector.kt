package nl.rhaydus.softcover.feature.profile.presentation.collector

import nl.rhaydus.softcover.feature.profile.presentation.event.StatsAtlasEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.StatsAtlasDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasUiState
import nl.rhaydus.toad.ActionScope

internal class AtlasLibraryUpdateCollector : StatsAtlasCollector {
    override suspend fun onLaunch(
        scope: ActionScope<StatsAtlasUiState, StatsAtlasEvent, StatsAtlasLocalVariables>,
        dependencies: StatsAtlasDependencies,
    ) {
        runLibraryUpdate(
            observeUnfetchedUserBookCountUseCase = dependencies.observeUnfetchedUserBookCountUseCase,
            fillUnfetchedUserBooksUseCase = dependencies.fillUnfetchedUserBooksUseCase,
            onCallout = { callout -> scope.setState { it.copy(libraryUpdate = callout) } },
        )
    }
}

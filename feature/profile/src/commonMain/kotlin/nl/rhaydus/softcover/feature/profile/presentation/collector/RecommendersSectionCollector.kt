package nl.rhaydus.softcover.feature.profile.presentation.collector

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.domain.model.StatsScope
import nl.rhaydus.softcover.core.domain.model.resolve
import nl.rhaydus.softcover.core.profile.domain.model.RecommendersInRange
import nl.rhaydus.softcover.feature.profile.presentation.event.StatsAtlasEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.recommendersFinding
import nl.rhaydus.softcover.feature.profile.presentation.mapper.recommendersSectionUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.updating
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.StatsAtlasDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasUiState
import nl.rhaydus.toad.ActionScope

/**
 * Holds the people back until the library is fetched, so an unfilled one never reads as a reader nobody
 * recommended to.
 */
internal class RecommendersSectionCollector : StatsAtlasCollector {
    override suspend fun onLaunch(
        scope: ActionScope<StatsAtlasUiState, StatsAtlasEvent, StatsAtlasLocalVariables>,
        dependencies: StatsAtlasDependencies,
    ) {
        scope.state
            .map { state ->
                ScopeSnapshot(
                    scope = state.selectedScope,
                    isHistoryLoaded = state.readingHistory != null,
                )
            }
            .distinctUntilChanged()
            .flatMapLatest { snapshot ->
                if (snapshot.isHistoryLoaded) {
                    dependencies.observeRecommenders(snapshot.scope).map { snapshot.scope to it }
                } else {
                    emptyFlow()
                }
            }
            .collect { (statsScope, recommenders) ->
                scope.setState {
                    it.copy(
                        recommendersSection = recommendersSectionUiModel(
                            recommenders = recommenders,
                            scope = statsScope,
                        ),
                        contentsRows = recommenders?.let { landed ->
                            it.contentsRows.updating(AtlasChapter.RECOMMENDERS_AND_SPENDING) { row ->
                                row.copy(
                                    finding = recommendersFinding(landed),
                                    isLoading = false,
                                )
                            }
                        } ?: it.contentsRows,
                    )
                }
            }
    }

    private fun StatsAtlasDependencies.observeRecommenders(scope: StatsScope): Flow<RecommendersInRange?> =
        observeCurrentDateUseCase().flatMapLatest { today ->
            observeRecommendersInRangeUseCase(scope.resolve(today))
                .untilLibraryFetched(observeUnfetchedUserBookCountUseCase.isLibraryFetched())
        }

    private data class ScopeSnapshot(
        val scope: StatsScope,
        val isHistoryLoaded: Boolean,
    )
}

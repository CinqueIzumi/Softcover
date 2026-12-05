package nl.rhaydus.softcover.feature.profile.presentation.collector

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.domain.model.Currency
import nl.rhaydus.softcover.core.domain.model.StatsScope
import nl.rhaydus.softcover.core.domain.model.resolve
import nl.rhaydus.softcover.core.profile.domain.model.SpendStats
import nl.rhaydus.softcover.feature.profile.presentation.event.StatsAtlasEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.spendingMark
import nl.rhaydus.softcover.feature.profile.presentation.mapper.spendingSectionUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.updating
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.StatsAtlasDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasUiState
import nl.rhaydus.toad.ActionScope

/**
 * Holds the stats back until the library is fetched, so an unfilled one never reads as a reader who paid
 * nothing.
 */
internal class SpendingSectionCollector : StatsAtlasCollector {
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
                    dependencies.observeSpending(snapshot.scope)
                } else {
                    emptyFlow()
                }
            }
            .collect { (stats, usual) ->
                val section = spendingSectionUiModel(
                    stats = stats,
                    currencies = dependencies.getCurrenciesUseCase(),
                    usual = usual,
                )

                scope.setState {
                    it.copy(
                        spendingSection = section,
                        contentsRows = it.contentsRows.updating(AtlasChapter.RECOMMENDERS_AND_SPENDING) { row ->
                            row.copy(mark = spendingMark(section))
                        },
                    )
                }
            }
    }

    private fun StatsAtlasDependencies.observeSpending(scope: StatsScope): Flow<Pair<SpendStats?, Currency>> =
        observeCurrentDateUseCase().flatMapLatest { today ->
            combine(
                observeSpendStatsUseCase(scope.resolve(today))
                    .untilLibraryFetched(observeUnfetchedUserBookCountUseCase.isLibraryFetched()),
                getUsualCurrencyAsFlowUseCase(),
            ) { stats, usual -> stats to usual }
        }

    private data class ScopeSnapshot(
        val scope: StatsScope,
        val isHistoryLoaded: Boolean,
    )
}

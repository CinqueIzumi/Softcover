package nl.rhaydus.softcover.feature.profile.presentation.collector

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.component.bookcard.BookCardSet
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderPage
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.recommenderBookSet
import nl.rhaydus.softcover.feature.profile.presentation.mapper.recommenderContentUiModel
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderGroup
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope

internal class RecommenderContentCollector : RecommenderCollector {
    override suspend fun onLaunch(
        scope: ActionScope<RecommenderUiState, RecommenderEvent, RecommenderLocalVariables>,
        dependencies: RecommenderDependencies,
    ) {
        scope.state
            .map { state ->
                ContentSnapshot(
                    page = state.page,
                    expanded = state.expandedGroups,
                )
            }
            .distinctUntilChanged()
            .collectLatest { (page, expanded) ->
                val content = page?.let {
                    recommenderContentUiModel(
                        page = it,
                        expanded = expanded,
                    )
                }

                val books = page?.let(::recommenderBookSet) ?: BookCardSet.empty()

                scope.setState {
                    it.copy(
                        content = content,
                        books = books,
                    )
                }
            }
    }

    private data class ContentSnapshot(
        val page: RecommenderPage?,
        val expanded: Set<RecommenderGroup>,
    )
}

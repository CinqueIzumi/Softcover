package nl.rhaydus.softcover.feature.profile.presentation.action

import nl.rhaydus.softcover.feature.profile.presentation.event.StatsAtlasEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.StatsAtlasDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasUiState
import nl.rhaydus.toad.ActionScope

internal class OnRecommenderTappedAction(
    private val recommenderId: Long,
) : StatsAtlasAction {
    override suspend fun execute(
        dependencies: StatsAtlasDependencies,
        scope: ActionScope<StatsAtlasUiState, StatsAtlasEvent, StatsAtlasLocalVariables>,
    ) {
        val row = scope.currentState.recommendersSection.rows.firstOrNull { it.key == recommenderId } ?: return

        if (row.isLoading) return

        scope.sendEvent(event = StatsAtlasEvent.OpenRecommender(recommenderId = recommenderId))
    }
}

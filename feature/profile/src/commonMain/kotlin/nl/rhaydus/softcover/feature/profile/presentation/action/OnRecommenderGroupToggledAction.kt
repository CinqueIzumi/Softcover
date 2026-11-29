package nl.rhaydus.softcover.feature.profile.presentation.action

import kotlinx.collections.immutable.toImmutableSet
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderGroup
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope

internal class OnRecommenderGroupToggledAction(private val group: RecommenderGroup) : RecommenderAction {
    override suspend fun execute(
        dependencies: RecommenderDependencies,
        scope: ActionScope<RecommenderUiState, RecommenderEvent, RecommenderLocalVariables>,
    ) {
        scope.setState { state ->
            val expanded = if (group in state.expandedGroups) {
                state.expandedGroups - group
            } else {
                state.expandedGroups + group
            }

            state.copy(expandedGroups = expanded.toImmutableSet())
        }
    }
}

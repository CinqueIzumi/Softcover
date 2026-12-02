package nl.rhaydus.softcover.feature.profile.presentation.collector

import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.component.sheet.withModel
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toPersonSheet
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonDraft
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope

internal class PersonSheetCollector : RecommenderCollector {
    override suspend fun onLaunch(
        scope: ActionScope<RecommenderUiState, RecommenderEvent, RecommenderLocalVariables>,
        dependencies: RecommenderDependencies,
    ) {
        scope.state
            .map { state ->
                SheetSnapshot(
                    draft = state.personDraft,
                    recommended = state.page?.record?.recommended ?: 0,
                    people = state.people,
                )
            }
            .distinctUntilChanged()
            .collectLatest { (draft, recommended, people) ->
                if (draft == null) return@collectLatest

                scope.setState {
                    it.copy(
                        personSheet = it.personSheet.withModel {
                            draft.toPersonSheet(
                                recommended = recommended,
                                people = people,
                                recommenderId = dependencies.recommenderId,
                            )
                        },
                    )
                }
            }
    }

    private data class SheetSnapshot(
        val draft: PersonDraft?,
        val recommended: Int,
        val people: ImmutableList<Recommender>,
    )
}

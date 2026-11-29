package nl.rhaydus.softcover.feature.profile.presentation.collector

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.component.sheet.withModel
import nl.rhaydus.softcover.feature.profile.presentation.event.PeopleEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toAddPersonSheet
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.PeopleDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState
import nl.rhaydus.toad.ActionScope

internal class AddPersonSheetCollector : PeopleCollector {
    override suspend fun onLaunch(
        scope: ActionScope<PeopleUiState, PeopleEvent, PeopleLocalVariables>,
        dependencies: PeopleDependencies,
    ) {
        scope.state
            .map { it.addDraft to it.people }
            .distinctUntilChanged()
            .collectLatest { (draft, people) ->
                if (draft == null) return@collectLatest

                scope.setState {
                    it.copy(addSheet = it.addSheet.withModel { draft.toAddPersonSheet(people = people) })
                }
            }
    }
}

package nl.rhaydus.softcover.feature.profile.presentation.state

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.component.topbar.TopBarUiModel
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.feature.profile.presentation.mapper.peopleContentUiModel
import nl.rhaydus.toad.UiState

internal data class PeopleUiState(
    val content: PeopleContentUiModel = peopleContentUiModel(standings = null),
    val topBar: TopBarUiModel = TopBarUiModel(),
    val people: ImmutableList<Recommender> = persistentListOf(),
    val addDraft: PersonDraft? = null,
    val addSheet: SheetSession<PersonSheetUiModel, PersonSheetResult> = SheetSession.Closed,
) : UiState

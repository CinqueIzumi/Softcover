package nl.rhaydus.softcover.feature.profile.presentation.state

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import nl.rhaydus.softcover.core.component.bookcard.BookCardSet
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.component.topbar.TopBarUiModel
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderPage
import nl.rhaydus.toad.UiState

internal data class RecommenderUiState(
    val page: RecommenderPage? = null,
    val expandedGroups: ImmutableSet<RecommenderGroup> = persistentSetOf(),
    val content: RecommenderContentUiModel? = null,
    val books: BookCardSet<RecommenderBookEntry> = BookCardSet.empty(),
    val topBar: TopBarUiModel = TopBarUiModel(),
    val people: ImmutableList<Recommender> = persistentListOf(),
    val personDraft: PersonDraft? = null,
    val personSheet: SheetSession<PersonSheetUiModel, PersonSheetResult> = SheetSession.Closed,
) : UiState

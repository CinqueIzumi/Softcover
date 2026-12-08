package nl.rhaydus.softcover.feature.profile.presentation.mapper

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.core.component.header.PageMastheadSubtitle
import nl.rhaydus.softcover.core.component.header.PageMastheadUiModel
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderStanding
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleContentUiModel

private const val EYEBROW = "Your private data"
private const val TITLE = "People"
private const val ADD_LABEL = "Add someone"
private const val LISTED_SUBTITLE =
    "Everyone who's recommended you a book, most books first. Tap someone to see their books or edit them."
private const val EMPTY_SUBTITLE =
    "No one yet. Add someone here, or note who recommended a book from its Your copy panel."

/** A null [standings] yields the masked stand-in. */
internal fun peopleContentUiModel(standings: List<RecommenderStanding>?): PeopleContentUiModel {
    if (standings == null) {
        return PeopleContentUiModel(
            masthead = masthead(subtitle = LISTED_SUBTITLE).copy(isLoading = true),
            addLabel = ADD_LABEL,
            rows = loadingPersonRows(),
            footnote = null,
        )
    }

    if (standings.isEmpty()) {
        return PeopleContentUiModel(
            masthead = masthead(subtitle = EMPTY_SUBTITLE),
            addLabel = ADD_LABEL,
            rows = persistentListOf(),
            footnote = null,
        )
    }

    return PeopleContentUiModel(
        masthead = masthead(subtitle = LISTED_SUBTITLE),
        addLabel = ADD_LABEL,
        rows = standings.map { it.toRow() }.toImmutableList(),
        footnote = RECOMMENDERS_FOOTNOTE,
    )
}

private fun masthead(subtitle: String) = PageMastheadUiModel(
    title = TITLE,
    eyebrow = EYEBROW,
    subtitle = PageMastheadSubtitle.Text(text = subtitle),
)

package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.person.PersonRowUiModel

/**
 * The people who passed books along in scope, most suggestions first.
 *
 * @property header carries the sentence or the empty line as its description; the loading stand-in masks it.
 * @property rows empty when nobody in scope recommended a book; keyed by recommender id.
 * @property footnote null while [rows] is empty and on the loading stand-in.
 */
@Immutable
internal data class RecommendersSectionUiModel(
    val header: SectionHeaderUiModel.Section,
    val rows: ImmutableList<PersonRowUiModel.Link<Long>>,
    val footnote: String?,
)

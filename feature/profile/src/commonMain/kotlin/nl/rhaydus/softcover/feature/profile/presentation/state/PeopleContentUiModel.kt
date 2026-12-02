package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.softcover.core.component.header.PageMastheadUiModel
import nl.rhaydus.softcover.core.component.person.PersonRowUiModel

/**
 * @property rows keyed by recommender id; the masked stand-ins while loading, empty when there is nobody yet.
 * @property footnote null while [rows] is empty or loading.
 */
@Immutable
internal data class PeopleContentUiModel(
    val masthead: PageMastheadUiModel,
    val addLabel: String,
    val rows: ImmutableList<PersonRowUiModel.Link<Long>>,
    val footnote: String?,
)

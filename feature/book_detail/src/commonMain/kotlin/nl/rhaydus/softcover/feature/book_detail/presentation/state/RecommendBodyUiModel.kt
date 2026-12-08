package nl.rhaydus.softcover.feature.book_detail.presentation.state

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.softcover.core.component.field.TextFieldUiModel
import nl.rhaydus.softcover.core.component.person.PersonFormUiModel

@Immutable
internal sealed interface RecommendBodyUiModel {
    data class Pick(
        val search: TextFieldUiModel,
        val people: ImmutableList<RecommendPersonRowUiModel>,
        val addLabel: String,
    ) : RecommendBodyUiModel

    data class AddPerson(val form: PersonFormUiModel) : RecommendBodyUiModel
}

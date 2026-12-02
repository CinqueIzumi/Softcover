package nl.rhaydus.softcover.feature.book_detail.presentation.state

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.field.TextFieldUiModel
import nl.rhaydus.softcover.core.component.person.PersonRowUiModel

@Immutable
internal data class RecommendPersonRowUiModel(
    val row: PersonRowUiModel.Pick<String>,
    val note: TextFieldUiModel,
)

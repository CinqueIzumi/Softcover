package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.person.PersonFormUiModel

@Immutable
internal sealed interface PersonSheetBodyUiModel {
    data class Edit(
        val form: PersonFormUiModel,
        val removeLabel: String,
    ) : PersonSheetBodyUiModel

    data class Add(val form: PersonFormUiModel) : PersonSheetBodyUiModel

    data object Confirm : PersonSheetBodyUiModel
}

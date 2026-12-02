package nl.rhaydus.softcover.core.component.person

import androidx.compose.runtime.Immutable
import nl.rhaydus.softcover.core.component.field.TextFieldUiModel

@Immutable
data class PersonFormGroup(
    val label: String,
    val field: TextFieldUiModel,
    val helper: String? = null,
)

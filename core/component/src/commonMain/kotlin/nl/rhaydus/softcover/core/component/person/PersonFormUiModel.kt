package nl.rhaydus.softcover.core.component.person

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import nl.rhaydus.softcover.core.component.field.TextFieldUiModel
import nl.rhaydus.softcover.core.component.field.TextFieldVariant
import nl.rhaydus.softcover.core.component.gallery.UiModelPreviews

/**
 * The body of an add or edit person sheet.
 *
 * @property initial The avatar's initial; empty draws the account glyph.
 * @property note Present only when the person is being attached to a book.
 */
@Immutable
data class PersonFormUiModel(
    val initial: String,
    val name: PersonFormGroup,
    val relation: PersonFormGroup,
    val note: PersonFormGroup? = null,
) {
    companion object : UiModelPreviews<PersonFormUiModel> {
        private val nameGroup = PersonFormGroup(
            label = "Name",
            field = TextFieldUiModel(
                key = "person-name",
                text = "Sam",
                placeholder = "Name",
                variant = TextFieldVariant.Filled(),
            ),
        )

        private val relationGroup = PersonFormGroup(
            label = "How you know them",
            field = TextFieldUiModel(
                key = "person-relation",
                text = "",
                placeholder = "A friend, a colleague, a podcast",
                variant = TextFieldVariant.Filled(),
            ),
            helper = "Optional. Shown on their page.",
        )

        override val previews: ImmutableMap<String, PersonFormUiModel> = persistentMapOf(
            "Person" to PersonFormUiModel(
                initial = "S",
                name = nameGroup,
                relation = relationGroup,
            ),
            "With a note" to PersonFormUiModel(
                initial = "S",
                name = nameGroup,
                relation = relationGroup,
                note = PersonFormGroup(
                    label = "What they said about Piranesi",
                    field = TextFieldUiModel(
                        key = "person-note",
                        text = "",
                        placeholder = "The last 100 pages are worth it.",
                        variant = TextFieldVariant.Filled(multiline = true),
                    ),
                    helper = "Optional. Kept with this book only.",
                ),
            ),
        )
    }
}

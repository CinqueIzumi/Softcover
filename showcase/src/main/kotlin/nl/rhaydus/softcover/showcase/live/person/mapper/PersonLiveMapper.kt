package nl.rhaydus.softcover.showcase.live.person.mapper

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.core.component.control.ToggleUiModel
import nl.rhaydus.softcover.core.component.control.ToggleVariant
import nl.rhaydus.softcover.core.component.field.TextFieldUiModel
import nl.rhaydus.softcover.core.component.field.TextFieldVariant
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.person.PersonFormEvent
import nl.rhaydus.softcover.core.component.person.PersonFormGroup
import nl.rhaydus.softcover.core.component.person.PersonFormUiModel
import nl.rhaydus.softcover.core.component.person.PersonRowUiModel
import nl.rhaydus.softcover.core.component.topbar.TopBarUiModel
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.uibinding.person.personInitial

private val people = persistentListOf(
    "Sam" to "Recommended 5 · Read 4, average 4.2",
    "Book club" to "Recommended 12 · Read 9, average 3.8",
    "Mum" to "Recommended 3 · Read 3, average 4.5",
    "Jun from work" to "Recommended 2 · Read 1, average 3.0",
)

internal fun personLiveTopBar(): TopBarUiModel = TopBarUiModel(title = "People")

internal fun personPickHeader(): SectionHeaderUiModel = SectionHeaderUiModel.Section(
    eyebrow = "Pick",
    description = "Rows in a sheet; tap to select.",
)

internal fun personLinkHeader(): SectionHeaderUiModel = SectionHeaderUiModel.Section(
    eyebrow = "Link",
    description = "Rows on a stats page.",
)

internal fun personFormHeader(): SectionHeaderUiModel = SectionHeaderUiModel.Section(
    eyebrow = "Form",
    description = "The avatar follows the name as you type.",
)

internal fun personPickRows(): ImmutableList<PersonRowUiModel.Pick<String>> = people
    .map { (name, _) ->
        PersonRowUiModel.Pick(
            key = name,
            name = name,
            initial = personInitial(name = name),
            selected = false,
        )
    }
    .toImmutableList()

internal fun personLinkRows(): ImmutableList<PersonRowUiModel.Link<String>> = people
    .map { (name, caption) ->
        PersonRowUiModel.Link(
            key = name,
            name = name,
            initial = personInitial(name = name),
            caption = caption,
        )
    }
    .toImmutableList()

internal fun personLoadingToggle(loading: Boolean): ToggleUiModel = ToggleUiModel(
    checked = loading,
    description = "Show the loading state",
    variant = ToggleVariant.Filled,
    on = SoftcoverIcon.VisibilityOff,
    off = SoftcoverIcon.Visibility,
)

internal fun personForm(): PersonFormUiModel = PersonFormUiModel(
    initial = "",
    name = PersonFormGroup(
        label = "Name",
        field = TextFieldUiModel(
            key = "person-name",
            text = "",
            placeholder = "Name",
            variant = TextFieldVariant.Filled(),
        ),
    ),
    relation = PersonFormGroup(
        label = "How you know them",
        field = TextFieldUiModel(
            key = "person-relation",
            text = "",
            placeholder = "A friend, a colleague, a podcast",
            variant = TextFieldVariant.Filled(),
        ),
        helper = "Optional. Shown on their page.",
    ),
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
)

internal fun PersonFormUiModel.applying(event: PersonFormEvent): PersonFormUiModel = when (event) {
    is PersonFormEvent.NameChanged -> copy(
        initial = personInitial(name = event.text),
        name = name.copy(field = name.field.copy(text = event.text)),
    )

    is PersonFormEvent.RelationChanged -> copy(relation = relation.copy(field = relation.field.copy(text = event.text)))

    is PersonFormEvent.NoteChanged -> copy(note = note?.let { it.copy(field = it.field.copy(text = event.text)) })
}

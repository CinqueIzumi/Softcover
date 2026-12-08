package nl.rhaydus.softcover.feature.profile.presentation.mapper

import nl.rhaydus.softcover.core.component.field.TextFieldError
import nl.rhaydus.softcover.core.component.field.TextFieldUiModel
import nl.rhaydus.softcover.core.component.field.TextFieldVariant
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.person.PersonFormEvent
import nl.rhaydus.softcover.core.component.person.PersonFormGroup
import nl.rhaydus.softcover.core.component.person.PersonFormUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetFooterButton
import nl.rhaydus.softcover.core.component.sheet.SheetFooterEmphasis
import nl.rhaydus.softcover.core.component.sheet.SheetFooterUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetLayout
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldUiModel
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.domain.model.recommenderNameKey
import nl.rhaydus.softcover.core.uibinding.person.personInitial
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonDraft
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonSheetBodyUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonSheetUiModel

private const val PERSON_NAME_KEY = "recommender-name"
private const val PERSON_RELATION_KEY = "recommender-relation"
private const val SHEET_EYEBROW = "Recommended by"
private const val ADD_SHEET_EYEBROW = "People"

internal fun Recommender.toPersonDraft(): PersonDraft = PersonDraft(
    savedName = name,
    name = name,
    relation = note.orEmpty(),
).asOpened()

internal fun PersonDraft.withFormEvent(event: PersonFormEvent): PersonDraft = when (event) {
    is PersonFormEvent.NameChanged -> copy(name = event.text)

    is PersonFormEvent.RelationChanged -> copy(relation = event.text)

    is PersonFormEvent.NoteChanged -> this
}

internal fun PersonDraft.clashesWith(
    people: List<Recommender>,
    exceptId: Long? = null,
): Boolean {
    val key = recommenderNameKey(name)

    return people.any { person ->
        val sameName = recommenderNameKey(person.name) == key

        person.id != exceptId && sameName
    }
}

internal fun PersonDraft.toPersonSheet(
    recommended: Int,
    people: List<Recommender>,
    recommenderId: Long,
): PersonSheetUiModel = if (confirmingRemove) {
    toConfirmSheet(recommended = recommended)
} else {
    toEditSheet(
        nameTaken = clashesWith(
            people = people,
            exceptId = recommenderId,
        ),
    )
}

internal fun PersonDraft.toAddPersonSheet(people: List<Recommender>): PersonSheetUiModel {
    val trimmed = name.trim()
    val nameTaken = clashesWith(people = people)

    return PersonSheetUiModel(
        scaffold = SheetScaffoldUiModel(
            header = SheetHeaderUiModel(
                section = SectionHeaderUiModel.Section(
                    eyebrow = ADD_SHEET_EYEBROW,
                    headline = "Add someone",
                    description = "You can pick them the next time you note who recommended a book.",
                ),
            ),
            footer = SheetFooterUiModel.Inline(
                primary = SheetFooterButton(
                    label = if (trimmed.isEmpty()) "Add" else "Add $trimmed",
                    enabled = trimmed.isNotEmpty() && nameTaken.not(),
                    running = saving,
                ),
                secondary = SheetFooterButton(
                    label = "Cancel",
                    emphasis = SheetFooterEmphasis.Outlined,
                    dismissesSheet = true,
                ),
            ),
            layout = SheetLayout.Pinned,
            dismissible = changed.not(),
        ),
        body = PersonSheetBodyUiModel.Add(form = toForm(nameTaken = nameTaken)),
    )
}

private fun PersonDraft.toForm(nameTaken: Boolean) = PersonFormUiModel(
    initial = personInitial(name = name),
    name = PersonFormGroup(
        label = "Name",
        field = TextFieldUiModel(
            key = PERSON_NAME_KEY,
            text = name,
            placeholder = "Name",
            variant = TextFieldVariant.Filled(),
            error = if (nameTaken) {
                TextFieldError(
                    message = "You already have someone called ${name.trim()}. " +
                        "Use another name so you can tell them apart.",
                )
            } else {
                null
            },
        ),
    ),
    relation = PersonFormGroup(
        label = "How you know them",
        field = TextFieldUiModel(
            key = PERSON_RELATION_KEY,
            text = relation,
            placeholder = "A friend, a colleague, a podcast",
            variant = TextFieldVariant.Filled(),
        ),
        helper = "Optional. Shown on their page.",
    ),
)

private fun PersonDraft.toEditSheet(nameTaken: Boolean) = PersonSheetUiModel(
    scaffold = SheetScaffoldUiModel(
        header = SheetHeaderUiModel(
            section = SectionHeaderUiModel.Section(
                eyebrow = SHEET_EYEBROW,
                headline = "Edit $savedName",
            ),
        ),
        footer = SheetFooterUiModel.Inline(
            primary = SheetFooterButton(
                label = "Save",
                enabled = name.isNotBlank() && nameTaken.not(),
                running = saving,
            ),
            secondary = SheetFooterButton(
                label = "Cancel",
                emphasis = SheetFooterEmphasis.Outlined,
                dismissesSheet = true,
            ),
        ),
        layout = SheetLayout.Pinned,
        dismissible = changed.not(),
    ),
    body = PersonSheetBodyUiModel.Edit(
        form = toForm(nameTaken = nameTaken),
        removeLabel = "Remove $savedName",
    ),
)

private fun PersonDraft.toConfirmSheet(recommended: Int) = PersonSheetUiModel(
    scaffold = SheetScaffoldUiModel(
        header = SheetHeaderUiModel(
            section = SectionHeaderUiModel.Section(
                eyebrow = SHEET_EYEBROW,
                headline = "Remove $savedName?",
                description = "$savedName comes off the $recommended ${if (recommended == 1) "book" else "books"} " +
                    "they recommended, notes and all. The books stay in your library.",
            ),
        ),
        footer = SheetFooterUiModel.Stacked(
            primary = SheetFooterButton(
                label = "Remove",
                dismissesSheet = true,
            ),
            secondary = SheetFooterButton(label = "Keep $savedName"),
        ),
        dismissible = false,
    ),
    body = PersonSheetBodyUiModel.Confirm,
)

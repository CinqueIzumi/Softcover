package nl.rhaydus.softcover.feature.book_detail.presentation.mapper

import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.softcover.core.component.field.TextFieldError
import nl.rhaydus.softcover.core.component.field.TextFieldUiModel
import nl.rhaydus.softcover.core.component.field.TextFieldVariant
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.person.PersonFormGroup
import nl.rhaydus.softcover.core.component.person.PersonFormUiModel
import nl.rhaydus.softcover.core.component.person.PersonRowUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetFooterButton
import nl.rhaydus.softcover.core.component.sheet.SheetFooterEmphasis
import nl.rhaydus.softcover.core.component.sheet.SheetFooterUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetLayout
import nl.rhaydus.softcover.core.component.sheet.SheetScaffoldUiModel
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.domain.model.recommenderNameKey
import nl.rhaydus.softcover.core.uibinding.person.personInitial
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendBody
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendBodyUiModel
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendDraft
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendPersonRowUiModel
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendSheetUiModel

private const val RECOMMEND_NAME_KEY = "recommend-person-name"
private const val RECOMMEND_RELATION_KEY = "recommend-person-relation"
private const val RECOMMEND_ADD_NOTE_KEY = "recommend-person-note"
private const val RECOMMEND_NOTE_PLACEHOLDER = "What did they say? Optional."

private data class RecommendPerson(
    val key: String,
    val name: String,
)

internal fun RecommendDraft.toRecommendSheet(
    bookTitle: String,
    recommenders: List<Recommender>,
    counts: Map<Long, Int>,
): RecommendSheetUiModel = when (val current = body) {
    is RecommendBody.Pick -> RecommendSheetUiModel(
        scaffold = toPickScaffold(bookTitle = bookTitle),
        body = toPickBody(
            query = current.query,
            recommenders = recommenders,
            counts = counts,
        ),
    )

    is RecommendBody.AddPerson -> {
        val nameTaken = hasPersonNamed(
            name = current.name,
            recommenders = recommenders,
        )

        RecommendSheetUiModel(
            scaffold = current.toAddPersonScaffold(nameTaken = nameTaken),
            body = RecommendBodyUiModel.AddPerson(
                form = current.toForm(
                    bookTitle = bookTitle,
                    nameTaken = nameTaken,
                ),
            ),
        )
    }
}

private fun RecommendDraft.toPickScaffold(bookTitle: String) = SheetScaffoldUiModel(
    header = SheetHeaderUiModel(
        section = SectionHeaderUiModel.Section(
            eyebrow = bookTitle,
            headline = "Who recommended it?",
            description = "Pick one or more people. Only you see this.",
        ),
    ),
    footer = SheetFooterUiModel.Inline(
        primary = SheetFooterButton(
            label = "Save",
            dismissesSheet = true,
        ),
        secondary = SheetFooterButton(
            label = "Cancel",
            emphasis = SheetFooterEmphasis.Outlined,
            dismissesSheet = true,
        ),
    ),
    layout = SheetLayout.Pinned,
    dismissible = changed.not(),
)

private fun RecommendBody.AddPerson.toAddPersonScaffold(nameTaken: Boolean): SheetScaffoldUiModel {
    val trimmed = name.trim()

    return SheetScaffoldUiModel(
        header = SheetHeaderUiModel(
            section = SectionHeaderUiModel.Section(
                eyebrow = "Who recommended it?",
                headline = "Add someone",
                description = "They'll be in your list next time a book comes recommended.",
            ),
        ),
        footer = SheetFooterUiModel.Inline(
            primary = SheetFooterButton(
                label = if (trimmed.isEmpty()) "Add" else "Add $trimmed",
                enabled = trimmed.isNotEmpty() && nameTaken.not(),
            ),
            secondary = SheetFooterButton(label = "Back"),
        ),
        layout = SheetLayout.Pinned,
        dismissible = false,
    )
}

private fun RecommendDraft.toPickBody(
    query: String,
    recommenders: List<Recommender>,
    counts: Map<Long, Int>,
): RecommendBodyUiModel.Pick {
    val trimmed = query.trim()

    val added = addedPeople.map {
        RecommendPerson(
            key = it.key,
            name = it.name,
        )
    }

    val existing = recommenders.orderedByCount(counts = counts).map {
        RecommendPerson(
            key = recommenderKey(it.id),
            name = it.name,
        )
    }

    val everyone = added + existing

    val queryKey = recommenderNameKey(trimmed)

    val hasExactMatch = everyone.any { recommenderNameKey(it.name) == queryKey }

    return RecommendBodyUiModel.Pick(
        search = TextFieldUiModel(
            key = RECOMMEND_SEARCH_KEY,
            text = query,
            placeholder = "Find or add a person",
            variant = TextFieldVariant.Filled(leadingIcon = SoftcoverIcon.Search),
        ),
        people = everyone
            .filter {
                it.name.contains(
                    trimmed,
                    ignoreCase = true,
                )
            }
            .map { person ->
                RecommendPersonRowUiModel(
                    row = PersonRowUiModel.Pick(
                        key = person.key,
                        name = person.name,
                        initial = personInitial(name = person.name),
                        selected = person.key in selectedKeys,
                    ),
                    note = TextFieldUiModel(
                        key = recommendNoteFieldKey(personKey = person.key),
                        text = notes[person.key].orEmpty(),
                        placeholder = RECOMMEND_NOTE_PLACEHOLDER,
                        variant = TextFieldVariant.Filled(multiline = true),
                    ),
                )
            }
            .toImmutableList(),
        addLabel = if (trimmed.isNotEmpty() && hasExactMatch.not()) "Add “$trimmed”" else "Add someone new",
    )
}

private fun RecommendBody.AddPerson.toForm(
    bookTitle: String,
    nameTaken: Boolean,
) = PersonFormUiModel(
    initial = personInitial(name = name),
    name = PersonFormGroup(
        label = "Name",
        field = TextFieldUiModel(
            key = RECOMMEND_NAME_KEY,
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
            key = RECOMMEND_RELATION_KEY,
            text = relation,
            placeholder = "A friend, a colleague, a podcast",
            variant = TextFieldVariant.Filled(),
        ),
        helper = "Optional. Shown on their page.",
    ),
    note = PersonFormGroup(
        label = "What they said about $bookTitle",
        field = TextFieldUiModel(
            key = RECOMMEND_ADD_NOTE_KEY,
            text = note,
            placeholder = RECOMMEND_NOTE_PLACEHOLDER,
            variant = TextFieldVariant.Filled(multiline = true),
        ),
        helper = "Optional. Kept with this book only.",
    ),
)

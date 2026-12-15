package nl.rhaydus.softcover.feature.profile.presentation.mapper

import kotlinx.collections.immutable.toImmutableList
import nl.rhaydus.common.formatDecimalNumber
import nl.rhaydus.softcover.core.component.bookcard.BookCardContent
import nl.rhaydus.softcover.core.component.bookcard.BookCardCover
import nl.rhaydus.softcover.core.component.bookcard.BookCardKey
import nl.rhaydus.softcover.core.component.bookcard.BookCardLead
import nl.rhaydus.softcover.core.component.bookcard.BookCardSet
import nl.rhaydus.softcover.core.component.bookcard.BookCardTrailing
import nl.rhaydus.softcover.core.component.bookcard.BookCardUiModel
import nl.rhaydus.softcover.core.component.bookcard.BookCardVariant
import nl.rhaydus.softcover.core.component.bookcard.toBookCardSet
import nl.rhaydus.softcover.core.component.button.PillButtonContent
import nl.rhaydus.softcover.core.component.button.PillButtonTone
import nl.rhaydus.softcover.core.component.button.PillButtonUiModel
import nl.rhaydus.softcover.core.component.cover.CoverVariant
import nl.rhaydus.softcover.core.component.header.PageMastheadUiModel
import nl.rhaydus.softcover.core.profile.domain.model.RecommendedBook
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderPage
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord
import nl.rhaydus.softcover.core.uibinding.book.byline
import nl.rhaydus.softcover.core.uibinding.cover.toCoverUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderBookEntry
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderContentUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderGroup
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderGroupUiModel

private const val COLLAPSED_ROW_COUNT = 5
private const val RECOMMENDER_TRANSITION_SURFACE = "recommender"
private const val NO_PICKS_LINE = "None of their picks are in your library now."

internal fun recommenderContentUiModel(
    page: RecommenderPage,
    expanded: Set<RecommenderGroup>,
): RecommenderContentUiModel {
    val groups = page.nonEmptyGroups().map { (group, books) -> group to books.map { it.toRow(group = group).first } }

    return RecommenderContentUiModel(
        masthead = PageMastheadUiModel(
            title = page.recommender.name,
            eyebrow = "Recommended by",
        ),
        note = page.recommender.note?.trim()?.takeIf { it.isNotEmpty() },
        recordLine = page.record.toRecordLine(),
        editDescription = "Edit ${page.recommender.name}",
        groups = groups
            .map { (group, cards) ->
                val isExpanded = group in expanded

                RecommenderGroupUiModel(
                    group = group,
                    title = group.title(),
                    cards = cards
                        .let { if (isExpanded) it else it.take(COLLAPSED_ROW_COUNT) }
                        .toImmutableList(),
                    toggle = toggleFor(
                        group = group,
                        count = cards.size,
                        expanded = isExpanded,
                    ),
                )
            }
            .toImmutableList(),
    )
}

internal fun recommenderBookSet(page: RecommenderPage): BookCardSet<RecommenderBookEntry> =
    page.nonEmptyGroups()
        .flatMap { (group, books) -> books.map { it.toRow(group = group) } }
        .toBookCardSet()

private fun RecommenderPage.nonEmptyGroups(): List<Pair<RecommenderGroup, List<RecommendedBook>>> = listOf(
    RecommenderGroup.STILL_ON_YOUR_LIST to stillOnYourList,
    RecommenderGroup.READ to read,
    RecommenderGroup.DID_NOT_FINISH to didNotFinish,
).filter { (_, books) -> books.isNotEmpty() }

internal fun RecommenderRecord.toRecordLine(): String {
    if (recommended == 0) return NO_PICKS_LINE

    val average = averageRating

    return buildString {
        append("Recommended $recommended.")

        if (read > 0) {
            if (average != null) {
                val formatted = formatDecimalNumber(
                    value = average,
                    fractionDigits = 1,
                )

                append(" Read $read, average $formatted.")
            } else {
                append(" Read $read.")
            }
        }

        if (stillOnYourList > 0) append(" $stillOnYourList still on your list.")
    }
}

private fun RecommenderGroup.title(): String = when (this) {
    RecommenderGroup.STILL_ON_YOUR_LIST -> "Still on your list"
    RecommenderGroup.READ -> "Read"
    RecommenderGroup.DID_NOT_FINISH -> "Didn't finish"
}

private fun toggleFor(
    group: RecommenderGroup,
    count: Int,
    expanded: Boolean,
): PillButtonUiModel? {
    if (count <= COLLAPSED_ROW_COUNT) return null

    return PillButtonUiModel(
        key = "recommender-toggle-${group.name}",
        content = PillButtonContent.Label(text = if (expanded) "Show less" else "Show more"),
        tone = PillButtonTone.Outlined,
    )
}

private fun RecommendedBook.toRow(group: RecommenderGroup): Pair<BookCardUiModel, RecommenderBookEntry> {
    val card = BookCardUiModel(
        key = BookCardKey.Book(bookId = book.id),
        variant = BookCardVariant.Row(
            size = BookCardVariant.Row.Size.Compact,
            lead = BookCardLead.Cover(
                cover = BookCardCover(
                    model = book.toCoverUiModel(
                        variant = CoverVariant.Shelf,
                        shareTransition = true,
                        transitionSurface = RECOMMENDER_TRANSITION_SURFACE,
                    ),
                ),
            ),
            text = BookCardContent(
                title = book.displayTitle,
                byline = byline(author = book.authorString),
            ),
            note = note?.trim()?.takeIf { it.isNotEmpty() }?.let { "“$it”" },
            trailing = trailing(group = group),
        ),
    )

    return card to RecommenderBookEntry(
        book = book,
        surface = RECOMMENDER_TRANSITION_SURFACE,
    )
}

private fun RecommendedBook.trailing(group: RecommenderGroup): BookCardTrailing {
    val stars = rating

    if (group != RecommenderGroup.READ || stars == null) return BookCardTrailing.Chevron

    val label = formatDecimalNumber(
        value = stars,
        fractionDigits = 1,
    )

    return BookCardTrailing.Rating(
        label = label,
        contentDescription = "Your rating, $label",
    )
}

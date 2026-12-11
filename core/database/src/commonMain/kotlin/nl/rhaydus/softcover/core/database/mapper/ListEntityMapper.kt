package nl.rhaydus.softcover.core.database.mapper

import nl.rhaydus.softcover.core.database.model.BookEditionWithAuthors
import nl.rhaydus.softcover.core.database.model.BookListEntity
import nl.rhaydus.softcover.core.database.model.ListBookEntity
import nl.rhaydus.softcover.core.database.model.ListBookFull
import nl.rhaydus.softcover.core.database.model.ListEntryRow
import nl.rhaydus.softcover.core.database.model.ListSummaryRow
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.domain.model.BookList
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.ListBook
import nl.rhaydus.softcover.core.domain.model.ListEntry

private const val OWNED_LIST_SLUG: String = "owned"

internal fun BookList.toEntity(): BookListEntity = BookListEntity(
    id = id,
    name = name,
    slug = slug,
    ranked = ranked,
    privacySettingId = privacy.code,
    signature = signature,
)

internal fun ListBook.toEntity(): ListBookEntity = ListBookEntity(
    listId = listId,
    bookId = bookId,
    editionId = editionId,
    listBookId = listBookId,
    position = position,
    addedAt = addedAt,
)

private fun BookEditionWithAuthors.toDomainEdition(): BookEdition = edition.edition.toModel(
    authors = authors,
    owned = edition.isOwned,
)

fun ListBookFull.toModel(isOwnedList: Boolean): ListBook {
    val cachedBook = book

    val userBookEdition = if (isOwnedList) {
        null
    } else {
        cachedBook?.userBookWithJournals?.userBook?.editionId?.let { id ->
            cachedBook.editions.firstOrNull { it.edition.edition.id == id }
        }
    }

    val rowEdition = edition?.toDomainEdition()

    return ListBook(
        listBookId = listBook.listBookId,
        listId = listBook.listId,
        bookId = listBook.bookId,
        editionId = listBook.editionId,
        position = listBook.position,
        addedAt = listBook.addedAt,
        book = book?.toModel(),
        edition = rowEdition,
        shownEdition = userBookEdition?.toDomainEdition() ?: rowEdition,
        userTags = userTags.toSortedModels(),
    )
}

fun ListBookFull.toModel(listSlug: String): ListBook = toModel(isOwnedList = listSlug == OWNED_LIST_SLUG)

fun ListSummaryRow.toModel(): BookListSummary = BookListSummary(
    id = id,
    name = name,
    slug = slug,
    ranked = ranked,
    bookCount = bookCount,
)

fun ListEntryRow.toModel(): ListEntry = ListEntry(
    listId = listId,
    bookId = bookId,
    editionId = editionId,
    addedAt = addedAt,
)

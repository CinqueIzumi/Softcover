package nl.rhaydus.softcover.core.database.mapper

import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.database.model.AuthorEntity
import nl.rhaydus.softcover.core.database.model.BookAuthorCrossRef
import nl.rhaydus.softcover.core.database.model.BookAuthorRow
import nl.rhaydus.softcover.core.database.model.BookEditionEntity
import nl.rhaydus.softcover.core.database.model.BookEntity
import nl.rhaydus.softcover.core.database.model.BookFullEntity
import nl.rhaydus.softcover.core.database.model.BookSeriesEntity
import nl.rhaydus.softcover.core.database.model.BookSeriesMembershipEntity
import nl.rhaydus.softcover.core.database.model.BookSeriesMembershipFull
import nl.rhaydus.softcover.core.database.model.BookTagFull
import nl.rhaydus.softcover.core.database.model.BookTagRow
import nl.rhaydus.softcover.core.database.model.EditionAuthorCrossRef
import nl.rhaydus.softcover.core.database.model.ReadHistoryRow
import nl.rhaydus.softcover.core.database.model.ReadingJournalEntity
import nl.rhaydus.softcover.core.database.model.StatsBookRow
import nl.rhaydus.softcover.core.database.model.UserBookEntity
import nl.rhaydus.softcover.core.database.model.UserBookReadEntity
import nl.rhaydus.softcover.core.database.model.UserBookReviewRow
import nl.rhaydus.softcover.core.domain.model.Author
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.domain.model.BookSeries
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.DatePrecision
import nl.rhaydus.softcover.core.domain.model.Gender
import nl.rhaydus.softcover.core.domain.model.ReadHistory
import nl.rhaydus.softcover.core.domain.model.ReadingFormat
import nl.rhaydus.softcover.core.domain.model.ReadingJournal
import nl.rhaydus.softcover.core.domain.model.SeriesMembership
import nl.rhaydus.softcover.core.domain.model.StatsBook
import nl.rhaydus.softcover.core.domain.model.Tag
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.UserBook
import nl.rhaydus.softcover.core.domain.model.UserBookRead
import nl.rhaydus.softcover.core.domain.model.UserBookReview

private fun String?.toLocalDateOrNull(): LocalDate? {
    val raw = this?.trim().orEmpty()

    if (raw.isEmpty()) return null

    return try {
        LocalDate.parse(raw)
    } catch (_: IllegalArgumentException) {
        null
    }
}

// region UI -> Entity mappers
internal fun BookSeries.toEntity(): BookSeriesEntity = BookSeriesEntity(
    id = id,
    name = name,
    amountOfBooks = amountOfBooks,
)

internal fun Book.toEntity(): BookEntity = BookEntity(
    id = id,
    title = bookTitle,
    rating = rating,
    headline = headline,
    description = description,
    releaseYear = releaseYear,
    releaseDate = releaseDate?.toString(),
    pages = pages,
    coverUrl = coverUrl,
    defaultEditionId = defaultEdition?.id,
    usersCount = usersCount,
    ratingsCount = ratingsCount,
    positionsInSeries = positionsInSeries.toPositionsColumn(),
    isCompilation = isCompilation,
    seriesId = bookSeries?.id,
)

internal fun Book.toSeriesMembershipEntities(): List<BookSeriesMembershipEntity> = seriesMemberships.map {
    BookSeriesMembershipEntity(
        bookId = id,
        seriesId = it.series.id,
        positions = it.positions.toPositionsColumn(),
    )
}

private fun List<Double>.toPositionsColumn(): String = joinToString(separator = ",")

private fun String.toPositions(): List<Double> = split(",")
    .filter { it.isNotBlank() }
    .mapNotNull { it.toDoubleOrNull() }

internal fun UserBookRead.toEntity(userBookId: Int): UserBookReadEntity = UserBookReadEntity(
    id = id,
    currentPage = currentPage,
    currentSeconds = currentSeconds,
    progress = progress,
    startedAt = startedAt,
    finishedAt = finishedAt,
    finishedAtPrecision = finishedAtPrecision?.code,
    editionPages = editionPages,
    userBookId = userBookId,
)

internal fun UserBook.toEntity(bookId: Int): UserBookEntity = UserBookEntity(
    id = id,
    statusCode = status.code,
    dateAdded = dateAdded,
    createdAt = createdAt,
    privacySettingId = privacySettingId,
    reviewHasSpoilers = reviewHasSpoilers,
    editionId = editionId,
    lastReadDate = lastReadDate,
    rating = rating,
    referrerUserId = referrerUserId,
    reviewSlateJson = reviewDocument?.toJson(),
    reviewedAt = reviewedAt,
    updatedAt = updatedAt,
    bookId = bookId,
    fullyFetched = isFullyFetched,
)

internal fun ReadingJournal.toEntity(userBookId: Int): ReadingJournalEntity = ReadingJournalEntity(
    event = event.orEmpty(),
    actionAt = actionAt,
    userBookId = userBookId,
)

internal fun BookEdition.toEntity(): BookEditionEntity = BookEditionEntity(
    id = id,
    canonicalId = canonicalId,
    bookId = bookId,
    publisher = publisher,
    title = title,
    url = url,
    localImagePath = localImagePath,
    isbn10 = isbn10,
    isbn13 = isbn13,
    pages = pages,
    audioSeconds = audioSeconds,
    releaseYear = releaseYear,
    releaseDate = releaseDate?.toString(),
    format = format,
    readingFormatId = readingFormat?.id,
    language = language,
    languageFetched = isLanguageFetched,
)

internal fun Author.toEntity(): AuthorEntity = AuthorEntity(
    name = name,
    id = id,
    isBipoc = isBipoc,
    isLgbtq = isLgbtq,
    genderId = gender.id,
)

internal fun Book.toBookAuthorRefs(): List<BookAuthorCrossRef> = authors.map {
    BookAuthorCrossRef(
        bookId = id,
        authorId = it.id,
        isPrimaryAuthor = it.id !in nonPrimaryAuthorIds,
    )
}

internal fun Book.toEditionAuthorRefs(): List<EditionAuthorCrossRef> =
    editions.flatMap { it.toEditionAuthorRefs() }

internal fun BookEdition.toEditionAuthorRefs(): List<EditionAuthorCrossRef> = authors.map {
    EditionAuthorCrossRef(
        editionId = id,
        authorId = it.id,
    )
}
// endregion
// region Entity -> UI mappers
fun AuthorEntity.toModel(): Author = Author(
    name = name,
    id = id,
    isBipoc = isBipoc,
    isLgbtq = isLgbtq,
    gender = Gender.fromId(genderId),
)

fun BookTagFull.toModel(): Tag = Tag(
    id = tag.id,
    name = tag.name,
    category = TagCategory.fromName(tag.category),
    count = crossRef.count,
)

fun BookEditionEntity.toModel(
    authors: List<AuthorEntity>,
    owned: Boolean,
): BookEdition = BookEdition(
    id = id,
    canonicalId = canonicalId,
    publisher = publisher,
    title = title,
    url = url,
    localImagePath = localImagePath,
    isbn10 = isbn10,
    isbn13 = isbn13,
    pages = pages,
    audioSeconds = audioSeconds,
    releaseYear = releaseYear,
    releaseDate = releaseDate.toLocalDateOrNull(),
    authors = authors.map { it.toModel() },
    format = format,
    readingFormat = ReadingFormat.fromId(readingFormatId),
    bookId = bookId,
    owned = owned,
    language = language,
    isLanguageFetched = languageFetched,
)

fun UserBookReadEntity.toModel(): UserBookRead = UserBookRead(
    id = id,
    currentPage = currentPage,
    currentSeconds = currentSeconds,
    progress = progress ?: 0f,
    startedAt = startedAt,
    finishedAt = finishedAt,
    finishedAtPrecision = DatePrecision.fromCode(finishedAtPrecision),
    editionPages = editionPages,
)

fun UserBookEntity.toModel(
    journals: List<ReadingJournal>,
    reads: List<UserBookRead>,
): UserBook = UserBook(
    id = id,
    status = BookStatus.getFromCode(statusCode),
    dateAdded = dateAdded,
    createdAt = createdAt,
    privacySettingId = privacySettingId,
    reviewHasSpoilers = reviewHasSpoilers,
    editionId = editionId,
    lastReadDate = lastReadDate,
    rating = rating,
    referrerUserId = referrerUserId,
    reviewDocument = reviewDocumentFromJson(json = reviewSlateJson),
    reviewedAt = reviewedAt,
    updatedAt = updatedAt,
    journals = journals,
    reads = reads,
    isFullyFetched = fullyFetched,
)

fun ReadingJournalEntity.toModel(): ReadingJournal = ReadingJournal(
    actionAt = actionAt,
    event = event,
)

fun BookFullEntity.toModel(): Book {
    val bookAuthorEntities = bookAuthors.mapNotNull { it.author }

    val uiEditions = editions.map { editionWithAuthors ->
        val editionAuthors = editionWithAuthors.authors.ifEmpty { bookAuthorEntities }

        editionWithAuthors.edition.edition.toModel(
            authors = editionAuthors,
            owned = editionWithAuthors.edition.isOwned,
        )
    }

    val defaultEdition = book.defaultEditionId?.let { id ->
        uiEditions.firstOrNull { it.id == id }
    }

    val journals = userBookWithJournals?.journals?.map { it.toModel() }.orEmpty()

    val reads = userBookWithJournals?.userBookReads
        ?.sortedBy { it.id }
        ?.map { it.toModel() }
        .orEmpty()

    return Book(
        id = book.id,
        bookTitle = book.title,
        editions = uiEditions,
        defaultEdition = defaultEdition,
        rating = book.rating,
        headline = book.headline,
        description = book.description,
        releaseYear = book.releaseYear,
        releaseDate = book.releaseDate.toLocalDateOrNull(),
        pages = book.pages,
        coverUrl = book.coverUrl,
        authors = bookAuthorEntities.map { it.toModel() },
        nonPrimaryAuthorIds = bookAuthors
            .filterNot { it.crossRef.isPrimaryAuthor }
            .map { it.crossRef.authorId }
            .toSet(),
        usersCount = book.usersCount,
        ratingsCount = book.ratingsCount,
        userBook = userBookWithJournals?.userBook?.toModel(
            journals = journals,
            reads = reads,
        ),
        positionsInSeries = book.positionsInSeries.toPositions(),
        seriesMemberships = seriesMemberships.mapNotNull { it.toModel() },
        isCompilation = book.isCompilation,
        tags = tags.map { it.toModel() },
        bookSeries = series?.toModel(),
    )
}

fun BookSeriesEntity.toModel(): BookSeries = BookSeries(
    id = id,
    name = name,
    amountOfBooks = amountOfBooks,
)

fun BookSeriesMembershipFull.toModel(): SeriesMembership? {
    val series = series ?: return null

    return SeriesMembership(
        series = series.toModel(),
        positions = membership.positions.toPositions(),
    )
}

fun ReadHistoryRow.toModel(): ReadHistory = ReadHistory(
    bookId = bookId,
    status = BookStatus.getFromCode(code = statusCode),
    dateAdded = dateAdded,
    pages = pages,
    rating = rating,
    lastReadDate = lastReadDate,
    stoppedAt = stoppedAt,
    reads = reads
        .sortedBy { it.id }
        .map { it.toModel() },
)

/** Joins each history with its book's row, primary authors and tags; a history without a row is left out. */
fun statsBooksOf(
    histories: List<ReadHistory>,
    rows: List<StatsBookRow>,
    authors: List<BookAuthorRow>,
    tags: List<BookTagRow>,
): List<StatsBook> {
    val rowsByBookId = rows.associateBy { it.bookId }

    val authorsByBookId = authors.groupBy(
        { it.bookId },
        { it.author.toModel() },
    )

    val tagsByBookId = tags.groupBy(
        { it.bookId },
        {
            Tag(
                id = it.tagId,
                name = it.name,
                category = TagCategory.fromName(it.category),
                count = it.count,
            )
        },
    )

    return histories.mapNotNull { history ->
        val row = rowsByBookId[history.bookId] ?: return@mapNotNull null

        StatsBook(
            history = history,
            title = row.title,
            releaseYear = row.releaseYear,
            primaryAuthors = authorsByBookId[history.bookId].orEmpty(),
            genres = tagsByBookId[history.bookId].orEmpty(),
            readingFormat = ReadingFormat.fromId(row.readingFormatId),
            language = row.language,
        )
    }
}

fun UserBookReviewRow.toModelOrNull(): UserBookReview? = reviewDocumentFromJson(json = reviewSlateJson)?.let { review ->
    UserBookReview(
        bookId = bookId,
        review = review,
        reviewedAt = reviewedAt,
    )
}
// endregion

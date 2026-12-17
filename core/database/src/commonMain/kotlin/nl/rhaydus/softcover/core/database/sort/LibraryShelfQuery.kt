package nl.rhaydus.softcover.core.database.sort

import androidx.room.RoomRawQuery
import nl.rhaydus.softcover.core.domain.model.BookDeadline
import nl.rhaydus.softcover.core.domain.model.BookShelf
import nl.rhaydus.softcover.core.domain.model.LibrarySortMode
import nl.rhaydus.softcover.core.domain.model.ShelfFilters
import nl.rhaydus.softcover.core.domain.model.ShelfQuery
import nl.rhaydus.softcover.core.domain.model.SortDirection
import nl.rhaydus.softcover.core.domain.model.UserBookStatus

private val PROGRESS_FLAGS =
    " COALESCE(MAX(ub.statusCode IN (${UserBookStatus.CURRENTLY_READING.code}, ${UserBookStatus.PAUSED.code})), 0)" +
        " AS hasInProgress, COALESCE(MAX(ub.statusCode = ${UserBookStatus.READ.code}), 0) AS hasFinished,"

private const val DATE_PATTERN = "'[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'"

private const val NEWEST_FINISHED_AT = "(SELECT MAX(finishedAt) FROM user_book_reads WHERE userBookId = ub.id)"

private const val FINISHED_READ_DATE = "(CASE WHEN $NEWEST_FINISHED_AT GLOB $DATE_PATTERN THEN $NEWEST_FINISHED_AT END)"

private const val LAST_READ_DATE = "(CASE WHEN ub.lastReadDate GLOB $DATE_PATTERN THEN ub.lastReadDate END)"

internal const val FINISH_DATE =
    "MAX(COALESCE($FINISHED_READ_DATE, $LAST_READ_DATE), COALESCE($LAST_READ_DATE, $FINISHED_READ_DATE))"

private const val FINISH_YEAR = "CAST(substr($FINISH_DATE, 1, 4) AS INTEGER)"

private const val OWN_EDITION_ID = """
    COALESCE(
        (SELECT id FROM book_editions WHERE id = ub.editionId AND bookId = b.id),
        (SELECT id FROM book_edition_view WHERE bookId = b.id AND isOwned ORDER BY id LIMIT 1)
    )
"""

private const val TITLE_WHITESPACE =
    "char(9, 10, 11, 12, 13, 28, 29, 30, 31, 32, 160, 5760, 8192, 8193, 8194, 8195, 8196, 8197, 8198, 8199, 8200, 8201, 8202, " +
        "8232, 8233, 8239, 8287, 12288)"

internal const val BOOK_DISPLAY_TITLE = """
    COALESCE(
        NULLIF(TRIM((SELECT title FROM book_editions WHERE id = $OWN_EDITION_ID), $TITLE_WHITESPACE), ''),
        b.title
    )
"""

private const val CURRENT_EDITION_ID = """
    COALESCE(
        $OWN_EDITION_ID,
        (SELECT id FROM book_editions WHERE id = b.defaultEditionId AND bookId = b.id),
        (SELECT id FROM book_editions WHERE bookId = b.id ORDER BY id LIMIT 1)
    )
"""

private const val BOOK_PAGES = """
    COALESCE(
        (SELECT pages FROM book_editions WHERE id = $CURRENT_EDITION_ID),
        (SELECT pages FROM book_editions WHERE id = b.defaultEditionId AND bookId = b.id),
        0
    )
"""

private const val SHOWN_EDITION_ID = """
    CASE
        WHEN bl.slug = 'owned' THEN lb.editionId
        ELSE COALESCE((SELECT id FROM book_editions WHERE id = ub.editionId AND bookId = b.id), lb.editionId)
    END
"""

private const val EDITION_FIRST_AUTHOR = """
    (SELECT a.name FROM edition_author_cross_ref x
        INNER JOIN authors a ON a.id = x.authorId
        WHERE x.editionId = se.id
        ORDER BY x.authorId
        LIMIT 1)
"""

internal object LibraryShelfQuery {
    fun bookPage(
        shelf: BookShelf,
        query: ShelfQuery,
        deadlines: Map<Int, BookDeadline>,
    ): RoomRawQuery = orderedBooks(
        columns = "b.*",
        shelf = shelf,
        query = query,
        deadlines = deadlines,
    ).build()

    fun bookIdPrefix(
        shelf: BookShelf,
        query: ShelfQuery,
        deadlines: Map<Int, BookDeadline>,
        limit: Int,
    ): RoomRawQuery = orderedBooks(
        columns = "b.id",
        shelf = shelf,
        query = query,
        deadlines = deadlines,
    )
        .sql(" LIMIT ")
        .arg(value = limit)
        .build()

    private fun orderedBooks(
        columns: String,
        shelf: BookShelf,
        query: ShelfQuery,
        deadlines: Map<Int, BookDeadline>,
    ): SqlStatement {
        val mode = query.sort.mode.takeUnless { it.isUnsupportedOn(shelf = shelf) } ?: LibrarySortMode.Default
        val direction = if (mode == query.sort.mode) query.sort.direction else mode.defaultDirection
        val statement = SqlStatement().sql("SELECT $columns FROM books b LEFT JOIN user_books ub ON ub.bookId = b.id")

        if (mode == LibrarySortMode.MANUAL && shelf is BookShelf.Status) {
            statement
                .sql(" LEFT JOIN shelf_manual_order smo ON smo.bookId = b.id AND smo.statusCode = ")
                .arg(value = shelf.status.code)
        }

        if (mode == LibrarySortMode.DEADLINE_URGENCY) statement.deadlineJoin(deadlines = deadlines)

        statement.bookWhere(
            shelf = shelf,
            query = query,
        )

        when {
            mode == LibrarySortMode.MANUAL -> statement.sql(
                " ORDER BY (smo.position IS NULL) ASC, smo.position ASC, ub.id DESC",
            )

            shelf is BookShelf.All -> statement.sql(" ORDER BY ${mode.toOrderByFragment(direction = direction)}, b.id DESC")

            else -> statement.sql(" ORDER BY ${mode.toOrderByFragment(direction = direction)}, ub.id DESC")
        }

        return statement
    }

    fun bookStats(
        shelf: BookShelf,
        query: ShelfQuery,
    ): RoomRawQuery = SqlStatement()
        .sql("SELECT COUNT(*) AS itemCount, COALESCE(SUM($BOOK_PAGES), 0) AS totalPages")
        .sql(" FROM books b LEFT JOIN user_books ub ON ub.bookId = b.id")
        .bookWhere(
            shelf = shelf,
            query = query,
        )
        .build()

    fun bookTagCounts(shelf: BookShelf): RoomRawQuery = tagCounts { bookIdsOf(shelf = shelf) }

    fun bookUserTagCounts(shelf: BookShelf): RoomRawQuery = userTagCounts { bookIdsOf(shelf = shelf) }

    fun bookFormats(shelf: BookShelf): RoomRawQuery = SqlStatement()
        .sql("SELECT DISTINCT format FROM book_editions WHERE TRIM(format) != '' AND bookId IN (")
        .bookIdsOf(shelf = shelf)
        .sql(") ORDER BY format")
        .build()

    fun bookReleaseYears(shelf: BookShelf): RoomRawQuery = SqlStatement()
        .sql("SELECT DISTINCT b.releaseYear FROM books b LEFT JOIN user_books ub ON ub.bookId = b.id WHERE ")
        .bookMembership(shelf = shelf)
        .sql(" AND b.releaseYear > 0 ORDER BY b.releaseYear DESC")
        .build()

    fun bookReadYears(shelf: BookShelf): RoomRawQuery = SqlStatement()
        .sql("SELECT DISTINCT $FINISH_YEAR AS year FROM books b LEFT JOIN user_books ub ON ub.bookId = b.id WHERE ")
        .bookMembership(shelf = shelf)
        .sql(" AND year IS NOT NULL ORDER BY year DESC")
        .build()

    fun bookSummary(
        shelf: BookShelf,
        deadlineBookIds: Set<Int>,
    ): RoomRawQuery = SqlStatement()
        .sql("SELECT COALESCE(MAX(b.rating), 0.0) AS maxRating,")
        .sql(" COALESCE(MAX(EXISTS (SELECT 1 FROM book_edition_view WHERE bookId = b.id AND isOwned)), 0) AS hasOwned,")
        .sql(PROGRESS_FLAGS)
        .sql(" COALESCE(MAX(b.id IN ")
        .intArgs(values = deadlineBookIds)
        .sql("), 0) AS hasDeadline")
        .sql(" FROM books b LEFT JOIN user_books ub ON ub.bookId = b.id WHERE ")
        .bookMembership(shelf = shelf)
        .build()

    fun listPage(
        listId: Int,
        query: ShelfQuery,
    ): RoomRawQuery {
        val statement = SqlStatement()
            .sql("SELECT lb.*")
            .listFrom(listId = listId)
            .listSearchAndFilters(query = query)

        val ascending = query.sort.direction == SortDirection.ASCENDING
        val key = query.sort.mode.listSortKey()

        if (key == null) {
            statement.sql(" ORDER BY ${listOrder(reversed = false)}")
        } else {
            val dir = if (ascending) "ASC" else "DESC"

            statement.sql(
                " ORDER BY ${key.replace(
                    oldValue = "{dir}",
                    newValue = dir,
                )}, ${listOrder(reversed = ascending.not())}",
            )
        }

        return statement.build()
    }

    fun listStats(
        listId: Int,
        query: ShelfQuery,
    ): RoomRawQuery = SqlStatement()
        .sql("SELECT COUNT(*) AS itemCount, 0 AS totalPages")
        .listFrom(listId = listId)
        .listSearchAndFilters(query = query)
        .build()

    fun listTagCounts(listId: Int): RoomRawQuery = tagCounts { listBookIds(listId = listId) }

    fun listUserTagCounts(listId: Int): RoomRawQuery = userTagCounts { listBookIds(listId = listId) }

    fun listFormats(listId: Int): RoomRawQuery = SqlStatement()
        .sql("SELECT DISTINCT se.format")
        .listFrom(listId = listId)
        .sql(" AND TRIM(se.format) != '' ORDER BY se.format")
        .build()

    fun listReleaseYears(listId: Int): RoomRawQuery = SqlStatement()
        .sql("SELECT DISTINCT b.releaseYear")
        .listFrom(listId = listId)
        .sql(" AND b.releaseYear > 0 ORDER BY b.releaseYear DESC")
        .build()

    fun listSummary(listId: Int): RoomRawQuery = SqlStatement()
        .sql("SELECT COALESCE(MAX(b.rating), 0.0) AS maxRating, COALESCE(MAX(se.isOwned), 0) AS hasOwned,")
        .sql(PROGRESS_FLAGS)
        // Custom lists offer no deadline sort.
        .sql(" 0 AS hasDeadline")
        .listFrom(listId = listId)
        .build()

    private fun LibrarySortMode.isUnsupportedOn(shelf: BookShelf): Boolean = when (this) {
        LibrarySortMode.ORDER -> true
        LibrarySortMode.MANUAL -> shelf is BookShelf.All
        else -> false
    }

    private fun SqlStatement.deadlineJoin(deadlines: Map<Int, BookDeadline>): SqlStatement {
        // The NULL row matches no book; it keeps VALUES valid when there are no deadlines.
        sql(" LEFT JOIN (SELECT column1 AS bookId, column2 AS deadlineDate FROM (VALUES (NULL, NULL)")

        deadlines.forEach { (bookId, deadline) ->
            sql(", (")
                .arg(value = bookId)
                .sql(", ")
                .arg(value = deadline.deadlineDate.toString())
                .sql(")")
        }

        return sql(")) dl ON dl.bookId = b.id")
    }

    private fun SqlStatement.bookWhere(
        shelf: BookShelf,
        query: ShelfQuery,
    ): SqlStatement = sql(" WHERE ")
        .bookMembership(shelf = shelf)
        .search(
            query = query,
            titleColumns = listOf(BOOK_DISPLAY_TITLE, "b.title"),
            authorMatch = "SELECT 1 FROM book_author_cross_ref x INNER JOIN authors a ON a.id = x.authorId WHERE x.bookId = b.id",
        )
        .bookFilters(filters = query.filters)
        .editionFilters(
            filters = query.filters,
            formatMatch = { formats ->
                sql(" AND EXISTS (SELECT 1 FROM book_editions WHERE bookId = b.id AND format IN ").textArgs(values = formats).sql(")")
            },
            ownedMatch = "EXISTS (SELECT 1 FROM book_edition_view WHERE bookId = b.id AND isOwned)",
        )

    private fun SqlStatement.bookMembership(shelf: BookShelf): SqlStatement = when (shelf) {
        is BookShelf.Status -> sql("ub.statusCode = ").arg(value = shelf.status.code)

        is BookShelf.All -> sql("(ub.statusCode IN ")
            .intArgs(values = shelf.statuses.map { it.code })
            .sql(" OR b.id IN (SELECT bookId FROM list_books WHERE listId IN ")
            .intArgs(values = shelf.listIds)
            .sql("))")
    }

    private fun SqlStatement.bookIdsOf(shelf: BookShelf): SqlStatement = sql("SELECT b.id")
        .sql(" FROM books b LEFT JOIN user_books ub ON ub.bookId = b.id WHERE ")
        .bookMembership(shelf = shelf)

    private fun SqlStatement.listFrom(listId: Int): SqlStatement = sql(" FROM list_books lb")
        .sql(" INNER JOIN book_lists bl ON bl.id = lb.listId")
        .sql(" INNER JOIN books b ON b.id = lb.bookId")
        .sql(" LEFT JOIN user_books ub ON ub.bookId = b.id")
        .sql(" INNER JOIN book_edition_view se ON se.id = $SHOWN_EDITION_ID")
        .sql(" WHERE EXISTS (SELECT 1 FROM book_editions WHERE id = lb.editionId) AND lb.listId = ")
        .arg(value = listId)

    private fun SqlStatement.listBookIds(listId: Int): SqlStatement = sql("SELECT lb.bookId").listFrom(listId = listId)

    private fun SqlStatement.listSearchAndFilters(query: ShelfQuery): SqlStatement = search(
        query = query,
        titleColumns = listOf("se.title", "b.title"),
        authorMatch = "SELECT 1 FROM edition_author_cross_ref x INNER JOIN authors a ON a.id = x.authorId WHERE x.editionId = se.id",
    )
        .bookFilters(filters = query.filters)
        .editionFilters(
            filters = query.filters,
            formatMatch = { formats -> sql(" AND se.format IN ").textArgs(values = formats) },
            ownedMatch = "se.isOwned",
        )

    private fun SqlStatement.search(
        query: ShelfQuery,
        titleColumns: List<String>,
        authorMatch: String,
    ): SqlStatement {
        val term = query.search.trim()

        if (term.isEmpty()) return this

        val pattern = "%${term.escapeLike()}%"

        return titleColumns
            .fold(sql(" AND (")) { statement, column ->
                statement.sql("$column LIKE ").arg(value = pattern).sql(" ESCAPE '\\' OR ")
            }
            .sql("EXISTS ($authorMatch AND a.name LIKE ")
            .arg(value = pattern)
            .sql(" ESCAPE '\\'))")
    }

    private fun SqlStatement.bookFilters(filters: ShelfFilters): SqlStatement {
        filters.includedTagIds.forEach { tagId ->
            sql(" AND EXISTS (SELECT 1 FROM book_tag_cross_ref WHERE bookId = b.id AND tagId = ").arg(value = tagId).sql(")")
        }

        if (filters.excludedTagIds.isNotEmpty()) {
            sql(" AND NOT EXISTS (SELECT 1 FROM book_tag_cross_ref WHERE bookId = b.id AND tagId IN ")
                .intArgs(values = filters.excludedTagIds)
                .sql(")")
        }

        filters.includedUserTags.forEach { tag ->
            sql(" AND EXISTS (SELECT 1 FROM book_user_tags WHERE bookId = b.id AND category = ")
                .arg(value = tag.category.name)
                .sql(" AND name = ")
                .arg(value = tag.name)
                .sql(")")
        }

        filters.excludedUserTags.forEach { tag ->
            sql(" AND NOT EXISTS (SELECT 1 FROM book_user_tags WHERE bookId = b.id AND category = ")
                .arg(value = tag.category.name)
                .sql(" AND name = ")
                .arg(value = tag.name)
                .sql(")")
        }

        if (filters.releaseYears.isNotEmpty()) {
            sql(" AND b.releaseYear IN ").intArgs(values = filters.releaseYears)
        }

        filters.readYear?.let { year -> sql(" AND $FINISH_YEAR = ").arg(value = year) }

        filters.ratingMin?.let { rating -> sql(" AND b.rating >= ").arg(value = rating) }

        return this
    }

    private fun SqlStatement.editionFilters(
        filters: ShelfFilters,
        formatMatch: SqlStatement.(Set<String>) -> SqlStatement,
        ownedMatch: String,
    ): SqlStatement {
        if (filters.formats.isNotEmpty()) formatMatch(filters.formats)

        when (filters.owned) {
            true -> sql(" AND $ownedMatch")
            false -> sql(" AND NOT $ownedMatch")
            null -> Unit
        }

        return this
    }

    private fun tagCounts(bookIds: SqlStatement.() -> SqlStatement): RoomRawQuery = SqlStatement()
        .sql("SELECT t.id AS id, t.name AS name, t.category AS category, COUNT(DISTINCT x.bookId) AS count")
        .sql(" FROM book_tag_cross_ref x INNER JOIN tags t ON t.id = x.tagId WHERE x.bookId IN (")
        .bookIds()
        .sql(") GROUP BY t.id ORDER BY count DESC, LOWER(t.name) ASC")
        .build()

    private fun userTagCounts(bookIds: SqlStatement.() -> SqlStatement): RoomRawQuery = SqlStatement()
        .sql("SELECT category, name, COUNT(DISTINCT bookId) AS count FROM book_user_tags WHERE bookId IN (")
        .bookIds()
        .sql(") GROUP BY category, name ORDER BY count DESC, LOWER(name) ASC")
        .build()

    /** Null for the modes that keep the list's own order. */
    private fun LibrarySortMode.listSortKey(): String? = when (this) {
        LibrarySortMode.TITLE -> "LOWER(COALESCE(se.title, '')) {dir}"
        LibrarySortMode.AUTHOR -> "LOWER(COALESCE($EDITION_FIRST_AUTHOR, '')) {dir}"
        LibrarySortMode.PAGE_COUNT -> "COALESCE(se.pages, 0) {dir}"
        LibrarySortMode.RELEASE_DATE -> "COALESCE(se.releaseDate, '9999-12-31') {dir}"
        LibrarySortMode.DATE_ADDED -> "(lb.addedAt IS NULL) {dir}, lb.addedAt {dir}"

        LibrarySortMode.DATE_FINISHED,
        LibrarySortMode.RATING,
        LibrarySortMode.PROGRESS,
        LibrarySortMode.DEADLINE_URGENCY,
        LibrarySortMode.MANUAL,
        LibrarySortMode.ORDER,
        -> null
    }

    private fun listOrder(reversed: Boolean): String {
        val asc = if (reversed) "DESC" else "ASC"
        val desc = if (reversed) "ASC" else "DESC"

        return "(lb.position IS NULL) $asc, lb.position $asc, (lb.addedAt IS NULL) $asc, lb.addedAt $desc, lb.listBookId $desc"
    }

    private fun String.escapeLike(): String = replace(
        oldValue = "\\",
        newValue = "\\\\",
    )
        .replace(
            oldValue = "%",
            newValue = "\\%",
        )
        .replace(
            oldValue = "_",
            newValue = "\\_",
        )
}

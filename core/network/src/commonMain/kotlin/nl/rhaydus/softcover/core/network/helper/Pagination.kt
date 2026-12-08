package nl.rhaydus.softcover.core.network.helper

import nl.rhaydus.softcover.core.domain.exception.UnexpectedApiException

/**
 * Pages through [fetchPage] until it returns an empty page. A short page does not end paging, because the
 * server may cap a page below [pageSize]. The offset advances by the rows actually returned, and the
 * returned rows are deduped by [key].
 *
 * Throws [UnexpectedApiException] when a page adds no new key (a server ignoring the offset), so the loop
 * always terminates and never returns a list it could not confirm.
 */
suspend fun <T> fetchAllPagesOrThrow(
    pageSize: Int,
    key: (T) -> Any,
    fetchPage: suspend (limit: Int, offset: Int) -> List<T>,
): List<T> {
    val unique = LinkedHashMap<Any, T>()
    var offset = 0

    while (true) {
        val page = fetchPage(
            pageSize,
            offset,
        )

        if (page.isEmpty()) break

        addPage(
            unique = unique,
            rows = page,
            key = key,
        )

        offset += page.size
    }

    return unique.values.toList()
}

/**
 * Pages through [fetchPage] until as many rows have arrived as the server reports in [CountedPage.total],
 * so the bound comes from the data rather than a fixed page ceiling. The count must come from the same
 * request as the page (an aggregate under the same root), which keeps it one billed request.
 *
 * The latest reported total wins: a row added mid-fetch raises it and one more page is fetched, a row
 * removed lowers it and paging ends sooner. Each page advances the offset by its actual row count, and a
 * short page does not end paging while the rows are under the total.
 *
 * Rows are counted by unique [key], and the deduped rows are returned. Throws [UnexpectedApiException] when
 * an empty page arrives with fewer unique rows than the total, or when a page adds no new key (a server
 * ignoring the offset), so a caller feeding a prune or replace-all never sees an incomplete list.
 */
suspend fun <T> fetchAllPagesCounted(
    pageSize: Int,
    key: (T) -> Any,
    fetchPage: suspend (limit: Int, offset: Int) -> CountedPage<T>,
): List<T> {
    val unique = LinkedHashMap<Any, T>()
    var offset = 0
    var total = Int.MAX_VALUE

    while (unique.size < total) {
        val page = fetchPage(
            pageSize,
            offset,
        )

        total = page.total

        if (page.rows.isEmpty()) {
            if (unique.size >= total) break

            throw UnexpectedApiException(
                message = "Paging ended at ${unique.size} of $total rows",
            )
        }

        addPage(
            unique = unique,
            rows = page.rows,
            key = key,
        )

        offset += page.rows.size
    }

    return unique.values.toList()
}

/**
 * Keyset-pages through [fetchPage] until it returns an empty page. [fetchPage] must return only rows after
 * the cursor it is given, starting from [start]; the cursor then moves to [cursorOf] the last row of each
 * page, so [cursorOf] has to match the query's sort order.
 *
 * Rows are deduped by [key]. Throws [UnexpectedApiException] when a page adds no new key (a cursor the
 * server did not honour), so the loop always terminates.
 */
suspend fun <T, C> fetchAllPagesAfter(
    start: C,
    key: (T) -> Any,
    cursorOf: (T) -> C,
    fetchPage: suspend (after: C) -> List<T>,
): List<T> {
    val unique = LinkedHashMap<Any, T>()
    var after = start

    while (true) {
        val page = fetchPage(after)

        if (page.isEmpty()) break

        addPage(
            unique = unique,
            rows = page,
            key = key,
        )

        after = cursorOf(page.last())
    }

    return unique.values.toList()
}

private fun <T> addPage(
    unique: LinkedHashMap<Any, T>,
    rows: List<T>,
    key: (T) -> Any,
) {
    val uniqueBefore = unique.size

    for (row in rows) {
        unique.getOrPut(key(row)) { row }
    }

    if (unique.size == uniqueBefore) {
        throw UnexpectedApiException(
            message = "Paging made no progress at ${unique.size} rows",
        )
    }
}

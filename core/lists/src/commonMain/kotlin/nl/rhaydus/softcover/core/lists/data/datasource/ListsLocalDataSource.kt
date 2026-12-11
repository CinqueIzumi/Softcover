package nl.rhaydus.softcover.core.lists.data.datasource

import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.paging.map
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.database.dao.BookDao
import nl.rhaydus.softcover.core.database.mapper.toModel
import nl.rhaydus.softcover.core.database.model.ListBookPositionRow
import nl.rhaydus.softcover.core.database.paging.libraryPagingConfig
import nl.rhaydus.softcover.core.domain.model.BookList
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.ListBook
import nl.rhaydus.softcover.core.domain.model.ListEntry
import nl.rhaydus.softcover.core.domain.model.PoolSummary
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.core.domain.model.ShelfQuery
import nl.rhaydus.softcover.core.domain.model.ShelfStats
import nl.rhaydus.softcover.core.lists.data.model.ListMetadata

interface ListsLocalDataSource {
    fun observeListSummaries(): Flow<List<BookListSummary>>

    fun observeListPage(
        listId: Int,
        query: ShelfQuery,
    ): Flow<PagingData<ListBook>>

    fun observeListStats(
        listId: Int,
        query: ShelfQuery,
    ): Flow<ShelfStats>

    fun observeListFacets(listId: Int): Flow<ShelfFacets>

    fun observeListEntriesForBooks(bookIds: Set<Int>): Flow<List<ListEntry>>

    fun observeListPoolSummaries(statuses: Set<BookStatus>): Flow<Map<Int, PoolSummary>>

    suspend fun isInListPool(
        listId: Int,
        bookId: Int,
        statuses: Set<BookStatus>,
    ): Boolean

    suspend fun getListPoolBookIdAt(
        listId: Int,
        statuses: Set<BookStatus>,
        offset: Int,
        excludedBookId: Int?,
    ): Int?

    fun observeListEntries(listId: Int): Flow<List<ListEntry>>

    fun observeListBook(
        listId: Int,
        bookId: Int,
    ): Flow<ListBook?>

    /**
     * The cached freshness signature per list id, keyed by list id. A missing id (or a `null`
     * value) means the list has never been deep-fetched and must be treated as stale.
     */
    suspend fun getCachedListSignatures(): Map<Int, String?>

    suspend fun cacheUserBookLists(lists: List<BookList>)

    suspend fun cacheListBook(book: ListBook)

    suspend fun findOwnedListBookByEditionId(editionId: Int): ListBook?

    suspend fun findListBookByListAndBook(
        listId: Int,
        bookId: Int,
    ): ListBook?

    suspend fun getOwnedListId(): Int?

    suspend fun removeOwnedListBookByEditionId(editionId: Int)

    suspend fun removeListBookById(listBookId: Int)

    suspend fun removeOptimisticListBook(
        listId: Int,
        bookId: Int,
    )

    suspend fun syncBookListMetadata(serverListIds: Set<Int>)

    /**
     * Rewrites a contiguous slice of [listId]'s local `list_books.position` column to match
     * [orderedListBookIds] starting at [startPosition]. Mirrors the server mutation so the local
     * cache reflects the reorder before the next list refresh round-trips.
     */
    suspend fun applyListBookPositions(
        listId: Int,
        startPosition: Int,
        orderedListBookIds: List<Int>,
    )

    /**
     * The manual-order position (`null` when unset) of every row [applyListBookPositions] would
     * rewrite for the same arguments, keyed by `listBookId`. Pass it to [restoreListBookPositions]
     * to undo the reorder.
     */
    suspend fun getAffectedListBookPositions(
        listId: Int,
        startPosition: Int,
        orderedListBookIds: List<Int>,
    ): Map<Int, Int?>

    suspend fun restoreListBookPositions(positions: Map<Int, Int?>)

    suspend fun setListRanked(
        listId: Int,
        ranked: Boolean,
    )

    suspend fun updateListMetadata(metadata: ListMetadata)
}

private const val OPTIMISTIC_LIST_BOOK_ID: Int = 0

internal class ListsLocalDataSourceImpl(
    private val dao: BookDao,
) : ListsLocalDataSource {
    override fun observeListSummaries(): Flow<List<BookListSummary>> = dao
        .observeListSummaries()
        .map { rows -> rows.map { it.toModel() } }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeListPage(
        listId: Int,
        query: ShelfQuery,
    ): Flow<PagingData<ListBook>> = dao
        .observeListSlug(listId = listId)
        .filterNotNull()
        .distinctUntilChanged()
        .flatMapLatest { slug ->
            Pager(config = libraryPagingConfig) {
                dao.listBooksPagingSource(
                    listId = listId,
                    query = query,
                )
            }.flow.map { page -> page.map { it.toModel(listSlug = slug) } }
        }

    override fun observeListStats(
        listId: Int,
        query: ShelfQuery,
    ): Flow<ShelfStats> = dao.observeListStats(
        listId = listId,
        query = query,
    ).distinctUntilChanged()

    override fun observeListFacets(listId: Int): Flow<ShelfFacets> = dao.observeListFacets(listId = listId)
        .distinctUntilChanged()

    override fun observeListEntriesForBooks(bookIds: Set<Int>): Flow<List<ListEntry>> = dao
        .observeListEntriesForBooks(bookIds = bookIds)
        .map { rows -> rows.map { it.toModel() } }
        .distinctUntilChanged()

    override fun observeListPoolSummaries(statuses: Set<BookStatus>): Flow<Map<Int, PoolSummary>> = dao
        .observeListPoolSummaries(
            statusCodes = statuses.map { it.code },
            noStatusCode = BookStatus.None.code,
        )
        .map { rows ->
            rows.associate { row ->
                row.listId to PoolSummary(
                    size = row.size,
                    idSum = row.idSum,
                )
            }
        }
        .distinctUntilChanged()

    override suspend fun isInListPool(
        listId: Int,
        bookId: Int,
        statuses: Set<BookStatus>,
    ): Boolean = dao.isInListPool(
        listId = listId,
        bookId = bookId,
        statusCodes = statuses.map { it.code },
        noStatusCode = BookStatus.None.code,
    )

    override suspend fun getListPoolBookIdAt(
        listId: Int,
        statuses: Set<BookStatus>,
        offset: Int,
        excludedBookId: Int?,
    ): Int? = dao.getListPoolBookIdAt(
        listId = listId,
        statusCodes = statuses.map { it.code },
        noStatusCode = BookStatus.None.code,
        offset = offset,
        excludedBookId = excludedBookId,
    )

    override fun observeListEntries(listId: Int): Flow<List<ListEntry>> = dao
        .observeListEntries(listId = listId)
        .map { rows -> rows.map { it.toModel() } }
        .distinctUntilChanged()

    override fun observeListBook(
        listId: Int,
        bookId: Int,
    ): Flow<ListBook?> = combine(
        dao.observeListBook(
            listId = listId,
            bookId = bookId,
        ),
        dao.observeListSlug(listId = listId),
    ) { row, slug ->
        slug?.let { row?.toModel(listSlug = it) }
    }.distinctUntilChanged()

    override suspend fun getCachedListSignatures(): Map<Int, String?> =
        dao.getCachedListSignatures().associate { it.id to it.signature }

    override suspend fun cacheUserBookLists(lists: List<BookList>) {
        dao.cacheBookLists(lists = lists)
    }

    override suspend fun cacheListBook(book: ListBook) {
        dao.cacheListBook(listBook = book)
    }

    override suspend fun findOwnedListBookByEditionId(editionId: Int): ListBook? {
        return dao.getOwnedListBookByEditionId(editionId = editionId)?.toModel(isOwnedList = true)
    }

    override suspend fun findListBookByListAndBook(
        listId: Int,
        bookId: Int,
    ): ListBook? {
        return dao
            .getListBookByListAndBook(
                listId = listId,
                bookId = bookId,
            )
            ?.toModel(isOwnedList = false)
    }

    override suspend fun getOwnedListId(): Int? {
        return dao.getOwnedListId()
    }

    override suspend fun removeOwnedListBookByEditionId(editionId: Int) {
        dao.deleteOwnedListBookByEditionId(editionId = editionId)
    }

    override suspend fun removeListBookById(listBookId: Int) {
        dao.deleteListBookById(listBookId = listBookId)
    }

    override suspend fun removeOptimisticListBook(
        listId: Int,
        bookId: Int,
    ) {
        dao.deleteListBookByComposite(
            listId = listId,
            bookId = bookId,
            listBookId = OPTIMISTIC_LIST_BOOK_ID,
        )
    }

    override suspend fun syncBookListMetadata(serverListIds: Set<Int>) {
        dao.syncBookListMetadata(serverListIds = serverListIds)
    }

    override suspend fun applyListBookPositions(
        listId: Int,
        startPosition: Int,
        orderedListBookIds: List<Int>,
    ) {
        dao.applyListBookPositionRange(
            listId = listId,
            startPosition = startPosition,
            listBookIds = orderedListBookIds,
        )
    }

    override suspend fun getAffectedListBookPositions(
        listId: Int,
        startPosition: Int,
        orderedListBookIds: List<Int>,
    ): Map<Int, Int?> = dao
        .getListBookPositions(
            listId = listId,
            listBookIds = orderedListBookIds,
            positions = (startPosition until startPosition + orderedListBookIds.size).toList(),
        )
        .associate { it.listBookId to it.position }

    override suspend fun restoreListBookPositions(positions: Map<Int, Int?>) {
        dao.restoreListBookPositions(
            rows = positions.map { (listBookId, position) ->
                ListBookPositionRow(
                    listBookId = listBookId,
                    position = position,
                )
            },
        )
    }

    override suspend fun setListRanked(
        listId: Int,
        ranked: Boolean,
    ) {
        dao.setBookListRanked(
            listId = listId,
            ranked = ranked,
        )
    }

    override suspend fun updateListMetadata(metadata: ListMetadata) {
        dao.updateBookListMetadata(
            id = metadata.id,
            name = metadata.name,
            slug = metadata.slug,
            ranked = metadata.ranked,
            privacySettingId = metadata.privacy.code,
            signature = metadata.signature,
        )
    }
}

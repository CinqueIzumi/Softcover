package nl.rhaydus.softcover.core.lists.data.repository

import androidx.paging.PagingData
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import nl.rhaydus.common.AppLog
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.connectivity.ListWriteDrainer
import nl.rhaydus.softcover.core.domain.connectivity.ListWriteQueue
import nl.rhaydus.softcover.core.domain.connectivity.PendingListWrite
import nl.rhaydus.softcover.core.domain.connectivity.PendingListWriteKind
import nl.rhaydus.softcover.core.domain.exception.RetryableSyncException
import nl.rhaydus.softcover.core.domain.model.ApplicationScope
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.domain.model.BookList
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.ListBook
import nl.rhaydus.softcover.core.domain.model.ListEntry
import nl.rhaydus.softcover.core.domain.model.PoolSummary
import nl.rhaydus.softcover.core.domain.model.PrivacySetting
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.core.domain.model.ShelfQuery
import nl.rhaydus.softcover.core.domain.model.ShelfStats
import nl.rhaydus.softcover.core.lists.data.datasource.ListsLocalDataSource
import nl.rhaydus.softcover.core.lists.data.datasource.ListsRemoteDataSource
import nl.rhaydus.softcover.core.lists.data.model.ListMetadata
import nl.rhaydus.softcover.core.lists.domain.model.ListSignature
import nl.rhaydus.softcover.core.lists.domain.model.ListsRefreshResult
import nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock

internal class ListsRepositoryImpl(
    private val listsRemoteDataSource: ListsRemoteDataSource,
    private val listsLocalDataSource: ListsLocalDataSource,
    private val booksRepository: BooksRepository,
    private val applicationScope: ApplicationScope,
    private val listWriteQueue: ListWriteQueue,
    private val listWriteDrainer: ListWriteDrainer,
) : ListsRepository {
    override fun observeListSummaries(): Flow<List<BookListSummary>> = listsLocalDataSource.observeListSummaries()

    override fun observeListPage(
        listId: Int,
        query: ShelfQuery,
    ): Flow<PagingData<ListBook>> = listsLocalDataSource.observeListPage(
        listId = listId,
        query = query,
    )

    override fun observeListStats(
        listId: Int,
        query: ShelfQuery,
    ): Flow<ShelfStats> = listsLocalDataSource.observeListStats(
        listId = listId,
        query = query,
    )

    override fun observeListFacets(listId: Int): Flow<ShelfFacets> = listsLocalDataSource.observeListFacets(
        listId = listId,
    )

    override fun observeListEntriesForBooks(bookIds: Set<Int>): Flow<List<ListEntry>> =
        listsLocalDataSource.observeListEntriesForBooks(bookIds = bookIds)

    override fun observeListPoolSummaries(statuses: Set<BookStatus>): Flow<Map<Int, PoolSummary>> =
        listsLocalDataSource.observeListPoolSummaries(statuses = statuses)

    override suspend fun isInListPool(
        listId: Int,
        bookId: Int,
        statuses: Set<BookStatus>,
    ): Boolean = listsLocalDataSource.isInListPool(
        listId = listId,
        bookId = bookId,
        statuses = statuses,
    )

    override suspend fun getListPoolBookIdAt(
        listId: Int,
        statuses: Set<BookStatus>,
        offset: Int,
        excludedBookId: Int?,
    ): Int? = listsLocalDataSource.getListPoolBookIdAt(
        listId = listId,
        statuses = statuses,
        offset = offset,
        excludedBookId = excludedBookId,
    )

    override fun observeListEntries(listId: Int): Flow<List<ListEntry>> =
        listsLocalDataSource.observeListEntries(listId = listId)

    override fun observeListBook(
        listId: Int,
        bookId: Int,
    ): Flow<ListBook?> = listsLocalDataSource.observeListBook(
        listId = listId,
        bookId = bookId,
    )

    private val inflightMutex = Mutex()
    private val inflightFetches = mutableMapOf<Set<Int>?, Deferred<List<BookList>>>()

    override suspend fun createList(
        name: String,
        privacy: PrivacySetting,
    ): BookList {
        val created: BookList = listsRemoteDataSource.createList(
            name = name,
            privacy = privacy,
        )

        listsLocalDataSource.cacheUserBookLists(lists = listOf(created))

        return created
    }

    override suspend fun drainPendingListWrites() {
        listWriteDrainer.drain()
    }

    override suspend fun refreshUserLists(userId: Int): ListsRefreshResult {
        listWriteDrainer.drain()

        val signatures: List<ListSignature> = listsRemoteDataSource.fetchListSignatures()
        val serverListIds: Set<Int> = signatures.map { it.listId }.toSet()

        val cachedSignatures: Map<Int, String?> = listsLocalDataSource.getCachedListSignatures()

        val staleIds: Set<Int> = signatures
            .filter { cachedSignatures[it.listId] != it.signature }
            .map { it.listId }
            .toSet()

        val changedLists: List<BookList> = if (staleIds.isEmpty()) {
            emptyList()
        } else {
            listsRemoteDataSource.fetchUserLists(
                userId = userId,
                listIds = staleIds,
            )
        }

        return ListsRefreshResult(
            serverListIds = serverListIds,
            changedLists = changedLists,
        )
    }

    override suspend fun fetchUserLists(
        userId: Int,
        listIds: Set<Int>?,
    ): List<BookList> {
        listWriteDrainer.drain()

        val deferred: Deferred<List<BookList>> = inflightMutex.withLock {
            inflightFetches[listIds]?.let { return@withLock it }

            val started: Deferred<List<BookList>> = applicationScope.scope.async {
                try {
                    listsRemoteDataSource.fetchUserLists(
                        userId = userId,
                        listIds = listIds,
                    )
                } finally {
                    inflightMutex.withLock { inflightFetches.remove(listIds) }
                }
            }

            inflightFetches[listIds] = started

            started
        }

        return deferred.await()
    }

    override suspend fun cacheUserBookLists(lists: List<BookList>) {
        listsLocalDataSource.cacheUserBookLists(lists = lists)
    }

    override suspend fun syncBookListMetadata(serverListIds: Set<Int>) {
        listsLocalDataSource.syncBookListMetadata(serverListIds = serverListIds)
    }

    override suspend fun markEditionAsOwned(edition: BookEdition) {
        val snapshot: ListBook? = listsLocalDataSource.findOwnedListBookByEditionId(
            editionId = edition.id,
        )

        val ownedListId: Int? = listsLocalDataSource.getOwnedListId()

        if (ownedListId != null) {
            listsLocalDataSource.cacheListBook(
                book = ListBook(
                    listBookId = OPTIMISTIC_LIST_BOOK_ID,
                    listId = ownedListId,
                    bookId = edition.bookId,
                    editionId = edition.id,
                ),
            )
        }

        hydrateReferencedBook(
            bookId = edition.bookId,
            editionId = edition.id,
        )

        val real: ListBook = runCatching {
            listsRemoteDataSource.markEditionAsOwned(edition = edition)
        }.getOrElse { error ->
            if (error is CancellationException) throw error

            restoreOwnedListBook(
                editionId = edition.id,
                snapshot = snapshot,
            )

            throw error
        }

        listsLocalDataSource.removeOwnedListBookByEditionId(editionId = edition.id)
        listsLocalDataSource.cacheListBook(book = real)
    }

    override suspend fun addBookToList(
        listId: Int,
        bookId: Int,
        edition: BookEdition,
    ) {
        listsLocalDataSource.cacheListBook(
            book = ListBook(
                listBookId = OPTIMISTIC_LIST_BOOK_ID,
                listId = listId,
                bookId = bookId,
                editionId = edition.id,
            ),
        )

        hydrateReferencedBook(
            bookId = bookId,
            editionId = edition.id,
        )

        val real: ListBook = runCatching {
            listsRemoteDataSource.addBookToList(
                listId = listId,
                bookId = bookId,
                editionId = edition.id,
            )
        }.getOrElse { error ->
            settleFailedWrite(
                error = error,
                description = "Add to list",
                rollback = {
                    listsLocalDataSource.removeOptimisticListBook(
                        listId = listId,
                        bookId = bookId,
                    )
                },
                enqueue = {
                    enqueueAddListBook(
                        listId = listId,
                        bookId = bookId,
                        editionId = edition.id,
                    )
                },
            )

            return
        }

        listsLocalDataSource.removeOptimisticListBook(
            listId = listId,
            bookId = bookId,
        )

        listsLocalDataSource.cacheListBook(book = real)
    }

    override suspend fun removeBookFromList(
        listId: Int,
        bookId: Int,
    ) {
        val snapshot: ListBook = listsLocalDataSource.findListBookByListAndBook(
            listId = listId,
            bookId = bookId,
        ) ?: return

        listsLocalDataSource.removeListBookById(listBookId = snapshot.listBookId)

        pushListBookRemoval(snapshot = snapshot)
    }

    override suspend fun removeOwnedEdition(editionId: Int) {
        val snapshot: ListBook = listsLocalDataSource.findOwnedListBookByEditionId(
            editionId = editionId,
        ) ?: return

        listsLocalDataSource.removeOwnedListBookByEditionId(editionId = editionId)

        pushListBookRemoval(snapshot = snapshot)
    }

    private suspend fun pushListBookRemoval(snapshot: ListBook) {
        runCatching {
            listsRemoteDataSource.removeListBook(book = snapshot)
        }.onSuccess { updatedList ->
            listsLocalDataSource.updateListMetadata(metadata = updatedList)
        }.onFailure { error ->
            settleFailedWrite(
                error = error,
                description = "Remove from list",
                rollback = { listsLocalDataSource.cacheListBook(book = snapshot) },
                enqueue = { enqueueRemoveListBook(snapshot = snapshot) },
            )
        }
    }

    private suspend fun restoreOwnedListBook(
        editionId: Int,
        snapshot: ListBook?,
    ) {
        listsLocalDataSource.removeOwnedListBookByEditionId(editionId = editionId)

        if (snapshot != null && snapshot.listBookId != OPTIMISTIC_LIST_BOOK_ID) {
            listsLocalDataSource.cacheListBook(book = snapshot)
        }
    }

    /**
     * Ensures the book + edition a freshly-written `list_book` references are cached locally. The
     * list queries skip list-books whose book/edition aren't cached, so without this an
     * off-shelf reference (e.g. a scanned edition just marked owned) would only surface after a
     * library refresh re-hydrates it. Best-effort: hydration failure (e.g. offline) is non-fatal —
     * the next refresh fills the gap — so it never blocks the optimistic list write.
     */
    private suspend fun hydrateReferencedBook(
        bookId: Int,
        editionId: Int,
    ) {
        runCatching {
            booksRepository.hydrateReferencedBooks(
                bookIds = listOf(bookId),
                editionIds = listOf(editionId),
                forceNetwork = false,
            )
        }.onFailure { error ->
            if (error is CancellationException) throw error
        }
    }

    override suspend fun reorderListBooks(
        listId: Int,
        startPosition: Int,
        orderedListBookIds: List<Int>,
    ) {
        if (orderedListBookIds.isEmpty()) return

        val previousPositions: Map<Int, Int?> = listsLocalDataSource.getAffectedListBookPositions(
            listId = listId,
            startPosition = startPosition,
            orderedListBookIds = orderedListBookIds,
        )

        listsLocalDataSource.applyListBookPositions(
            listId = listId,
            startPosition = startPosition,
            orderedListBookIds = orderedListBookIds,
        )

        runCatching {
            listsRemoteDataSource.updateListBookPositions(
                listId = listId,
                startPosition = startPosition,
                orderedListBookIds = orderedListBookIds,
            )
        }.onFailure { error ->
            settleFailedWrite(
                error = error,
                description = "Reorder",
                rollback = { listsLocalDataSource.restoreListBookPositions(positions = previousPositions) },
                enqueue = {
                    enqueueReorderListBooks(
                        listId = listId,
                        startPosition = startPosition,
                        orderedListBookIds = orderedListBookIds,
                    )
                },
            )
        }
    }

    override suspend fun setListRanked(
        listId: Int,
        ranked: Boolean,
    ) {
        listsLocalDataSource.setListRanked(
            listId = listId,
            ranked = ranked,
        )

        val refreshed: ListMetadata = runCatching {
            listsRemoteDataSource.setListRanked(
                listId = listId,
                ranked = ranked,
            )
        }.getOrElse { error ->
            if (error is CancellationException) throw error

            listsLocalDataSource.setListRanked(
                listId = listId,
                ranked = ranked.not(),
            )

            throw error
        }

        listsLocalDataSource.updateListMetadata(metadata = refreshed)
    }

    /**
     * Applies the offline rule to a failed remote write: a [RetryableSyncException] keeps the local
     * change and queues the write, then returns; anything else (the server rejected it, so a replay
     * would fail identically) runs [rollback] and rethrows. A failed queue write also rolls back and
     * rethrows, so returning always means saved or queued.
     */
    private suspend fun settleFailedWrite(
        error: Throwable,
        description: String,
        rollback: suspend () -> Unit,
        enqueue: suspend () -> Unit,
    ) {
        if (error is CancellationException) throw error

        if (error is RetryableSyncException) {
            AppLog.w(
                error,
                "$description hit a transient error; queued for retry",
            )

            runCatching { enqueue() }.onFailure { queueError ->
                rollbackUninterrupted(rollback)

                throw queueError
            }

            return
        }

        rollbackUninterrupted(rollback)

        throw error
    }

    private suspend fun rollbackUninterrupted(rollback: suspend () -> Unit) {
        withContext(NonCancellable) { rollback() }
    }

    private suspend fun enqueueAddListBook(
        listId: Int,
        bookId: Int,
        editionId: Int,
    ) {
        listWriteQueue.enqueue(
            PendingListWrite(
                kind = PendingListWriteKind.ADD_LIST_BOOK,
                listId = listId,
                listName = null,
                bookId = bookId,
                editionId = editionId,
                listBookId = null,
                startPosition = null,
                orderedListBookIds = null,
                enqueuedAt = Clock.System.now().toString(),
            ),
        )
    }

    private suspend fun enqueueRemoveListBook(snapshot: ListBook) {
        listWriteQueue.enqueue(
            PendingListWrite(
                kind = PendingListWriteKind.REMOVE_LIST_BOOK,
                listId = snapshot.listId,
                listName = null,
                bookId = snapshot.bookId,
                editionId = snapshot.editionId,
                listBookId = snapshot.listBookId,
                startPosition = null,
                orderedListBookIds = null,
                enqueuedAt = Clock.System.now().toString(),
            ),
        )
    }

    private suspend fun enqueueReorderListBooks(
        listId: Int,
        startPosition: Int,
        orderedListBookIds: List<Int>,
    ) {
        listWriteQueue.enqueue(
            PendingListWrite(
                kind = PendingListWriteKind.REORDER_LIST_BOOKS,
                listId = listId,
                listName = null,
                bookId = null,
                editionId = null,
                listBookId = null,
                startPosition = startPosition,
                orderedListBookIds = orderedListBookIds,
                enqueuedAt = Clock.System.now().toString(),
            ),
        )
    }

    private companion object {
        const val OPTIMISTIC_LIST_BOOK_ID = 0
    }
}

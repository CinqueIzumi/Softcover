package nl.rhaydus.softcover.core.book.domain.repository

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.book.domain.model.BookImport
import nl.rhaydus.softcover.core.book.domain.model.IsbnEditionMatch
import nl.rhaydus.softcover.core.book.domain.model.StagedBookRemoval
import nl.rhaydus.softcover.core.domain.exception.OfflineException
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.domain.model.BookShelf
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.InProgressSummary
import nl.rhaydus.softcover.core.domain.model.PoolSummary
import nl.rhaydus.softcover.core.domain.model.ReadHistory
import nl.rhaydus.softcover.core.domain.model.RecentWindow
import nl.rhaydus.softcover.core.domain.model.ReviewDocument
import nl.rhaydus.softcover.core.domain.model.ShelfBook
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.core.domain.model.ShelfQuery
import nl.rhaydus.softcover.core.domain.model.ShelfSpot
import nl.rhaydus.softcover.core.domain.model.ShelfStats
import nl.rhaydus.softcover.core.domain.model.StatsBook
import nl.rhaydus.softcover.core.domain.model.SystemVibe
import nl.rhaydus.softcover.core.domain.model.SystemVibeDetails
import nl.rhaydus.softcover.core.domain.model.TrendingPeriod
import nl.rhaydus.softcover.core.domain.model.UpcomingWindow
import nl.rhaydus.softcover.core.domain.model.UserBook
import nl.rhaydus.softcover.core.domain.model.UserBookReview
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import kotlin.time.Duration
import kotlin.time.Instant

interface BooksRepository {
    /** Emits the cached book with [id], or null while it is not cached. Re-emits only when that book changes. */
    fun observeUserBook(id: Int): Flow<Book?>

    /** Emits the cached books among [ids], in no particular order; uncached ids are absent. */
    fun observeBooksByIds(ids: List<Int>): Flow<List<Book>>

    fun observeInProgressPage(
        status: UserBookStatus,
        skip: Int,
    ): Flow<PagingData<ShelfBook>>

    fun observeInProgressBooks(
        status: UserBookStatus,
        limit: Int,
    ): Flow<List<ShelfBook>>

    fun observeInProgressSummary(status: UserBookStatus): Flow<InProgressSummary>

    fun observeCurrentlyReadingSpot(preferredBookId: Int?): Flow<ShelfSpot?>

    suspend fun getCurrentlyReadingBookIdAt(position: Int): Int?

    fun observeNewestWantToReadBooks(limit: Int): Flow<List<Book>>

    fun observeShelfPage(
        shelf: BookShelf,
        query: ShelfQuery,
    ): Flow<PagingData<ShelfBook>>

    fun observeShelfStats(
        shelf: BookShelf,
        query: ShelfQuery,
    ): Flow<ShelfStats>

    fun observeShelfFacets(shelf: BookShelf): Flow<ShelfFacets>

    /**
     * Rewrite the **prefix** of the manual ordering for [status] with [prefixBookIds]
     * (position = list index). Positions beyond `prefixBookIds.size` are intentionally left
     * intact so that a shallow drag at the top of the shelf doesn't pin books the user never
     * touched. Local-only — Hardcover does not model server-side per-shelf positions.
     */
    suspend fun applyShelfManualOrderRange(
        shelf: BookShelf.Status,
        query: ShelfQuery,
        startPosition: Int,
        orderedBookIds: List<Int>,
    )

    /**
     * The statuses a successful [refreshUserBooks] has covered since the app started or since
     * [removeAllBooks]; a null filter covers every status. A caller that only needs some statuses skips
     * its own fetch when they are all in here.
     */
    val syncedStatusesThisSession: Set<UserBookStatus>

    /**
     * Re-fetches the user's books from the remote and reconciles them with the local cache.
     * When [statusFilter] is null, refreshes every status; otherwise refreshes only the books under
     * those statuses. This is a books-only operation — list refresh is owned by
     * [nl.rhaydus.softcover.core.lists.domain.repository.ListsRepository].
     */
    suspend fun refreshUserBooks(
        userId: Int,
        statusFilter: Set<UserBookStatus>? = null,
    )

    /**
     * Deletes locally-cached books that have no user-book row and no list-book references.
     * Callers should invoke this after lists have been re-cached so list_book references are
     * accounted for when determining orphans.
     */
    suspend fun deleteOrphanBooks()

    fun observeUnfetchedUserBookCount(): Flow<Int>

    fun observeLibraryBookIdsAmong(ids: Collection<Int>): Flow<Set<Int>>

    fun observeStatusPoolSummary(status: BookStatus): Flow<PoolSummary>

    suspend fun hasBookWithStatus(
        bookId: Int,
        status: BookStatus,
    ): Boolean

    suspend fun getStatusPoolBookIdAt(
        status: BookStatus,
        offset: Int,
        excludedBookId: Int?,
    ): Int?

    fun observeBookIdsWithStatusAmong(
        ids: Collection<Int>,
        statuses: Set<BookStatus>,
    ): Flow<Set<Int>>

    fun observeTopGenres(limit: Int): Flow<List<String>>

    suspend fun getShelvedBookIdInSeries(seriesId: Int): Int?

    fun observeLibraryStatusCounts(): Flow<Map<BookStatus, Int>>

    fun observeShelvedBookIds(): Flow<Set<Int>>

    fun observeReadHistories(): Flow<List<ReadHistory>>

    /** Emits a [StatsBook] for every book shelved under [statuses]. */
    fun observeStatsBooks(statuses: Set<BookStatus>): Flow<List<StatsBook>>

    fun observeUserBookReviews(): Flow<List<UserBookReview>>

    suspend fun fetchUnfetchedUserBooks(userId: Int)

    suspend fun cacheBook(book: Book)

    suspend fun removeBook(book: Book)

    suspend fun removeAllBooks()

    suspend fun fetchBookById(id: Int): Book

    /**
     * Resolves a batch of scanned/typed ISBNs (ISBN-10 or ISBN-13) to the Hardcover book + edition
     * that carry each one, keyed by the requested ISBN string. A requested ISBN with no matching
     * edition is simply absent from the returned map. Carries the edition id (not just the book id)
     * so the detail screen can preview the exact scanned edition. Throws
     * [OfflineException] when offline so callers can tell
     * a genuine "not in Hardcover" miss apart from a network outage. An empty [isbns] list returns
     * an empty map immediately, without checking connectivity.
     */
    suspend fun fetchEditionMatchesForIsbns(isbns: List<String>): Map<String, IsbnEditionMatch>

    /**
     * Creates a not-yet-catalogued book in Hardcover from its ISBN via `upsert_book`, returning the
     * new book id (and edition id when Hardcover supplies one). Throws
     * [OfflineException] when offline, mirroring
     * [fetchEditionMatchesForIsbns].
     */
    suspend fun addBookByIsbn(isbn: String): BookImport

    suspend fun fetchBooksByIds(ids: List<Int>): List<Book>

    /** The books trending on Hardcover over [period], in rank order. */
    fun observeTrendingBooks(period: TrendingPeriod): Flow<List<Book>>

    /** When [period]'s trending was last fetched, or `null` if a fetch has never completed. */
    fun observeTrendingFetchedAt(period: TrendingPeriod): Flow<Instant?>

    /**
     * Fetches [period]'s trending only when its last completed fetch is older than [maxAge]. Only an
     * explicit user refresh passes [Duration.ZERO]; a fetch on screen mount is not user intent.
     * Refreshes of the same period are serialized; different periods refresh concurrently.
     */
    suspend fun refreshTrendingBooks(
        period: TrendingPeriod,
        maxAge: Duration,
    )

    /** The most-shelved books released within the past [window], in rank order. */
    fun observeRecentBooks(window: RecentWindow): Flow<List<Book>>

    /** When [window]'s recent releases were last fetched, or `null` if a fetch has never completed. */
    fun observeRecentFetchedAt(window: RecentWindow): Flow<Instant?>

    /**
     * Fetches [window]'s recent releases only when its last completed fetch is older than
     * [maxAge]. Refreshes of the same window are serialized; different windows refresh concurrently.
     */
    suspend fun refreshRecentBooks(
        window: RecentWindow,
        maxAge: Duration,
    )

    /** The books on Hardcover's [vibe] for the reader, best match first. */
    fun observeSystemVibeBooks(vibe: SystemVibe): Flow<List<Book>>

    /** When [vibe] was last fetched, or `null` if a fetch has never completed. */
    fun observeSystemVibeFetchedAt(vibe: SystemVibe): Flow<Instant?>

    fun observeSystemVibeAwaitingGeneration(vibe: SystemVibe): Flow<Boolean>

    /** Emits `null` until a refresh has stored Hardcover's details for [vibe]. */
    fun observeSystemVibeDetails(vibe: SystemVibe): Flow<SystemVibeDetails?>

    /**
     * Checks the ranked ids only when the last completed fetch is older than [maxAge]. The books are
     * re-fetched only when the ranking changed, or when [maxAge] is [Duration.ZERO].
     */
    suspend fun refreshSystemVibeBooks(
        vibe: SystemVibe,
        maxAge: Duration,
    )

    /** The most-shelved books releasing within [window], in rank order. */
    fun observeUpcomingBooks(window: UpcomingWindow): Flow<List<Book>>

    /** When [window]'s upcoming releases were last fetched, or `null` if a fetch has never completed. */
    fun observeUpcomingFetchedAt(window: UpcomingWindow): Flow<Instant?>

    /**
     * Fetches [window]'s upcoming releases only when its last completed fetch is older than
     * [maxAge]. Refreshes of the same window are serialized; different windows refresh concurrently.
     */
    suspend fun refreshUpcomingBooks(
        window: UpcomingWindow,
        maxAge: Duration,
    )

    /**
     * [forceNetwork] bypasses the Apollo cache. Pass it only on explicit user action that can have just
     * created an edition on Hardcover (the ISBN lookup returning), never on a screen mount.
     */
    suspend fun getEditionsByBookId(
        bookId: Int,
        forceNetwork: Boolean = false,
    ): List<BookEdition>

    suspend fun fetchEditionsByIds(ids: List<Int>): List<BookEdition>

    /**
     * Ensures the given books and editions exist in the local cache, fetching any missing ones
     * (or all of them when [forceNetwork] is true) from the remote in batches.
     *
     * This is the cross-feature hydration entry point: other features (e.g. lists) call it to
     * pre-populate the local books cache for the items they reference, so their own cache writes
     * resolve cleanly against the books table.
     */
    suspend fun hydrateReferencedBooks(
        bookIds: List<Int>,
        editionIds: List<Int>,
        forceNetwork: Boolean,
    )

    /**
     * Fetches and caches the editions among [editionIds] whose language was never fetched.
     * Editions already marked as fetched cost no request.
     */
    suspend fun fillEditionLanguages(editionIds: Set<Int>)

    /**
     * The ids of the editions the reader picked for the books shelved under [statuses] whose language was
     * never fetched.
     */
    suspend fun getUnfetchedReaderEditionIds(statuses: Set<BookStatus>): Set<Int>

    suspend fun markBookAsWantToRead(
        book: Book,
        editionId: Int? = null,
    ): Book

    suspend fun markBookAsReading(
        book: Book,
        editionId: Int? = null,
    ): Book

    suspend fun markBookAsPaused(
        book: Book,
        editionId: Int? = null,
    ): Book

    suspend fun markBookAsDidNotFinish(
        book: Book,
        editionId: Int? = null,
    ): Book

    suspend fun updateBookRating(
        book: Book,
        rating: Double,
    ): Book

    /**
     * Publishes the user's personal review for [book] to Hardcover (structured review document +
     * spoiler flag, stamped with today's `reviewed_at`). The review is carried as a
     * [nl.rhaydus.softcover.core.domain.model.ReviewDocument] and Hardcover
     * owns it, so an optimistic copy is cached first; when online the remote call returns the
     * canonical server book, on a hard error the prior snapshot is restored and the error rethrown,
     * and when offline (or on [OfflineException]) the
     * write is queued for replay and the optimistic book is returned.
     */
    suspend fun updateBookReview(
        book: Book,
        review: ReviewDocument,
        hasSpoilers: Boolean,
    ): Book

    /**
     * Removes [books] from the local cache only. Until the removal is undone or committed, fetched
     * copies of these books are dropped instead of cached, so a sync cannot bring them back.
     */
    suspend fun stageBookRemoval(books: List<Book>): StagedBookRemoval

    suspend fun undoBookRemoval(staged: StagedBookRemoval)

    suspend fun commitBookRemoval(staged: StagedBookRemoval): List<Book>

    suspend fun updateBookProgress(
        book: Book,
        newPage: Int? = null,
        newSeconds: Int? = null,
        actionAt: String? = null,
    ): Book

    suspend fun markBookAsRead(
        book: Book,
        editionId: Int? = null,
        actionAt: String? = null,
    ): Book

    suspend fun updateBookEdition(
        userBook: UserBook,
        newEditionId: Int,
    ): Book

    suspend fun persistEditionImage(
        editionId: Int,
        url: String?,
        bytes: ByteArray,
    )
}

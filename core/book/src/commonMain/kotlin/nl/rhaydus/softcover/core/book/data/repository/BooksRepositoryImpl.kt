package nl.rhaydus.softcover.core.book.data.repository

import androidx.paging.PagingData
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.common.AppLog
import nl.rhaydus.common.runCatchingCancellable
import nl.rhaydus.common.runCatchingLogged
import nl.rhaydus.platform.NetworkAvailabilityProvider
import nl.rhaydus.softcover.core.book.data.datasource.BookNotFoundException
import nl.rhaydus.softcover.core.book.data.datasource.BooksLocalDataSource
import nl.rhaydus.softcover.core.book.data.datasource.BooksRemoteDataSource
import nl.rhaydus.softcover.core.book.data.datasource.ProgressHistoryLocalDataSource
import nl.rhaydus.softcover.core.book.data.datasource.SystemVibeRanking
import nl.rhaydus.softcover.core.book.data.mapper.toDatePeriod
import nl.rhaydus.softcover.core.book.data.sync.UserBookCacheGate
import nl.rhaydus.softcover.core.book.domain.model.BookImport
import nl.rhaydus.softcover.core.book.domain.model.IsbnEditionMatch
import nl.rhaydus.softcover.core.book.domain.model.StagedBookRemoval
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.book.domain.sync.OfflineUserBookSync
import nl.rhaydus.softcover.core.book.domain.sync.QueuedWrite
import nl.rhaydus.softcover.core.deadlines.domain.repository.BookDeadlineRepository
import nl.rhaydus.softcover.core.domain.connectivity.PendingUserBookWriteKind
import nl.rhaydus.softcover.core.domain.exception.OfflineException
import nl.rhaydus.softcover.core.domain.exception.RetryableSyncException
import nl.rhaydus.softcover.core.domain.model.ApplicationScope
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookDeadline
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
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

private const val RECENT_BOOKS_LIMIT = 10
private const val UPCOMING_BOOKS_LIMIT = 10
private const val RECOMMENDED_BOOKS_LIMIT = 50
private const val UNFETCHED_USER_BOOKS_CHUNK_SIZE = 200

internal class BooksRepositoryImpl(
    private val booksRemoteDataSource: BooksRemoteDataSource,
    private val booksLocalDataSource: BooksLocalDataSource,
    private val userBookCacheGate: UserBookCacheGate,
    private val networkAvailability: NetworkAvailabilityProvider,
    private val offlineSync: OfflineUserBookSync,
    private val applicationScope: ApplicationScope,
    private val appDispatchers: AppDispatchers,
    private val progressHistoryLocalDataSource: ProgressHistoryLocalDataSource,
    bookDeadlineRepository: BookDeadlineRepository,
) : BooksRepository {
    private val deadlinesByBookId: Flow<Map<Int, BookDeadline>> = bookDeadlineRepository
        .observeAll()
        .map { deadlines -> deadlines.associateBy { it.bookId } }
        .distinctUntilChanged()

    override fun observeUserBook(id: Int): Flow<Book?> = booksLocalDataSource.observeUserBook(id = id)

    override fun observeBooksByIds(ids: List<Int>): Flow<List<Book>> = booksLocalDataSource.observeBooksByIds(ids = ids)

    private val inflightMutex = Mutex()

    private val unfetchedFillMutex = Mutex()

    private val trendingRefreshMutexes = TrendingPeriod.entries.associateWith { Mutex() }

    private val recentRefreshMutexes = RecentWindow.entries.associateWith { Mutex() }

    private val systemVibeRefreshMutexes = SystemVibe.entries.associateWith { Mutex() }

    private val ensureSystemVibesMutex = Mutex()

    private val upcomingRefreshMutexes = UpcomingWindow.entries.associateWith { Mutex() }

    private val stagedRemovalMutex = Mutex()
    private val stagedRemovalBookIds = mutableSetOf<Int>()
    private val inflightRefreshes = mutableMapOf<Set<UserBookStatus>?, Deferred<Unit>>()

    private val syncedStatuses = MutableStateFlow<Set<UserBookStatus>>(emptySet())

    override val syncedStatusesThisSession: Set<UserBookStatus>
        get() = syncedStatuses.value

    override fun observeInProgressPage(
        status: UserBookStatus,
        skip: Int,
    ): Flow<PagingData<ShelfBook>> = booksLocalDataSource.observeInProgressPage(
        status = status,
        skip = skip,
        deadlines = deadlinesByBookId,
    )

    override fun observeInProgressBooks(
        status: UserBookStatus,
        limit: Int,
    ): Flow<List<ShelfBook>> = booksLocalDataSource.observeInProgressBooks(
        status = status,
        limit = limit,
        deadlines = deadlinesByBookId,
    )

    override fun observeInProgressSummary(status: UserBookStatus): Flow<InProgressSummary> =
        booksLocalDataSource.observeInProgressSummary(status = status)

    override fun observeCurrentlyReadingSpot(preferredBookId: Int?): Flow<ShelfSpot?> =
        booksLocalDataSource.observeCurrentlyReadingSpot(preferredBookId = preferredBookId)

    override suspend fun getCurrentlyReadingBookIdAt(position: Int): Int? =
        booksLocalDataSource.getCurrentlyReadingBookIdAt(position = position)

    override fun observeNewestWantToReadBooks(limit: Int): Flow<List<Book>> =
        booksLocalDataSource.observeNewestWantToReadBooks(limit = limit)

    override fun observeShelfPage(
        shelf: BookShelf,
        query: ShelfQuery,
    ): Flow<PagingData<ShelfBook>> = booksLocalDataSource.observeShelfPage(
        shelf = shelf,
        query = query,
        deadlines = deadlinesByBookId,
    )

    override fun observeShelfStats(
        shelf: BookShelf,
        query: ShelfQuery,
    ): Flow<ShelfStats> = booksLocalDataSource.observeShelfStats(
        shelf = shelf,
        query = query,
    )

    override fun observeShelfFacets(shelf: BookShelf): Flow<ShelfFacets> = booksLocalDataSource.observeShelfFacets(
        shelf = shelf,
        deadlines = deadlinesByBookId,
    )

    override suspend fun applyShelfManualOrderRange(
        shelf: BookShelf.Status,
        query: ShelfQuery,
        startPosition: Int,
        orderedBookIds: List<Int>,
    ) {
        booksLocalDataSource.applyShelfManualOrderRange(
            shelf = shelf,
            query = query,
            deadlines = deadlinesByBookId.firstOrNull().orEmpty(),
            startPosition = startPosition,
            orderedBookIds = orderedBookIds,
        )
    }

    override suspend fun refreshUserBooks(
        userId: Int,
        statusFilter: Set<UserBookStatus>?,
    ) {
        runOrJoin(statusFilter = statusFilter) {
            withContext(appDispatchers.io) {
                refreshUserBooksInternal(
                    userId = userId,
                    statusFilter = statusFilter,
                )
            }
        }

        val synced = statusFilter ?: UserBookStatus.entries.toSet()
        syncedStatuses.update { it + synced }
    }

    private suspend fun runOrJoin(
        statusFilter: Set<UserBookStatus>?,
        work: suspend () -> Unit,
    ) {
        val deferred: Deferred<Unit> = inflightMutex.withLock {
            inflightRefreshes[statusFilter]?.let { return@withLock it }

            val started: Deferred<Unit> = applicationScope.scope.async {
                try {
                    work()
                } finally {
                    inflightMutex.withLock { inflightRefreshes.remove(statusFilter) }
                }
            }

            inflightRefreshes[statusFilter] = started

            started
        }

        deferred.await()
    }

    private suspend fun refreshUserBooksInternal(
        userId: Int,
        statusFilter: Set<UserBookStatus>?,
    ) {
        val statusIds: Set<Int> = statusFilter
            ?.map { it.code }
            ?.toSet()
            ?: UserBookStatus.entries.map { it.code }.toSet()

        // Taken before the fetch, for the scoped and the full refresh alike: a user book created while the
        // fetch is in flight is missing from the response and must not be pruned as an orphan. A
        // status-scoped query also omits books that moved to another status on the server, whose local rows
        // still hold one of these statuses; ask for them by id so the diff below picks up the new status
        // instead of deleting them.
        val locallyStoredUserBookIds: List<Int> = statusFilter?.let {
            booksLocalDataSource.getUserBookIdsByStatuses(statuses = it)
        } ?: booksLocalDataSource.getAllUserBookIds()

        fetchReconcileAndPrune(
            userId = userId,
            statusIds = statusIds,
            userBookIds = statusFilter?.let { locallyStoredUserBookIds.toSet() }.orEmpty(),
            pruneCandidates = locallyStoredUserBookIds,
        )
    }

    override fun observeUnfetchedUserBookCount(): Flow<Int> = booksLocalDataSource.observeUnfetchedUserBookCount()

    override fun observeLibraryBookIdsAmong(ids: Collection<Int>): Flow<Set<Int>> =
        booksLocalDataSource.observeLibraryBookIdsAmong(ids = ids)

    override fun observeStatusPoolSummary(status: BookStatus): Flow<PoolSummary> =
        booksLocalDataSource.observeStatusPoolSummary(status = status)

    override suspend fun hasBookWithStatus(
        bookId: Int,
        status: BookStatus,
    ): Boolean = booksLocalDataSource.hasBookWithStatus(
        bookId = bookId,
        status = status,
    )

    override suspend fun getStatusPoolBookIdAt(
        status: BookStatus,
        offset: Int,
        excludedBookId: Int?,
    ): Int? = booksLocalDataSource.getStatusPoolBookIdAt(
        status = status,
        offset = offset,
        excludedBookId = excludedBookId,
    )

    override fun observeBookIdsWithStatusAmong(
        ids: Collection<Int>,
        statuses: Set<BookStatus>,
    ): Flow<Set<Int>> = booksLocalDataSource.observeBookIdsWithStatusAmong(
        ids = ids,
        statuses = statuses,
    )

    override fun observeTopGenres(limit: Int): Flow<List<String>> = booksLocalDataSource.observeTopGenres(limit = limit)

    override suspend fun getShelvedBookIdInSeries(seriesId: Int): Int? =
        booksLocalDataSource.getShelvedBookIdInSeries(seriesId = seriesId)

    override fun observeLibraryStatusCounts(): Flow<Map<BookStatus, Int>> =
        booksLocalDataSource.observeLibraryStatusCounts()

    override fun observeShelvedBookIds(): Flow<Set<Int>> = booksLocalDataSource.observeShelvedBookIds()

    override fun observeReadHistories(): Flow<List<ReadHistory>> = booksLocalDataSource.observeReadHistories()

    override fun observeStatsBooks(statuses: Set<BookStatus>): Flow<List<StatsBook>> =
        booksLocalDataSource.observeStatsBooks(statuses = statuses)

    override fun observeUserBookReviews(): Flow<List<UserBookReview>> = booksLocalDataSource.observeUserBookReviews()

    override suspend fun fetchUnfetchedUserBooks(userId: Int) {
        unfetchedFillMutex.withLock {
            withContext(appDispatchers.io) {
                booksLocalDataSource.getUnfetchedUserBookIds()
                    .chunked(UNFETCHED_USER_BOOKS_CHUNK_SIZE)
                    .forEach { chunk ->
                        fetchReconcileAndPrune(
                            userId = userId,
                            statusIds = emptySet(),
                            userBookIds = chunk.toSet(),
                            pruneCandidates = chunk,
                        )
                    }
            }
        }
    }

    private suspend fun fetchReconcileAndPrune(
        userId: Int,
        statusIds: Set<Int>,
        userBookIds: Set<Int>,
        pruneCandidates: List<Int>,
    ) {
        // Drain the offline write queue, fetch fresh server data, reconcile owned fields and cache the
        // result in one step; the reconcile only drops books removed during the fetch, so orphan removal
        // below can key off the reconciled result.
        val booksToCache: List<Book> = offlineSync.drainReconcileAndCache(
            fetchFromServer = {
                booksRemoteDataSource.initializeBooks(
                    userId = userId,
                    statusIds = statusIds,
                    userBookIds = userBookIds,
                )
            },
            selectBooksToCache = { it.withoutStagedRemovals() },
        )

        val fetchedBookUserBookIds: Set<Int> = booksToCache.mapNotNull { it.userBook?.id }.toSet()

        val missingUserBookIds: List<Int> = pruneCandidates
            .filterNot { it in fetchedBookUserBookIds }

        // Absence from the fetch is not proof of removal, so each candidate is confirmed gone with a
        // targeted lookup; when the lookup fails the rows stay and the next refresh retries the prune.
        val stillOnServer: Set<Int> = runCatching {
            if (missingUserBookIds.isEmpty()) {
                emptySet()
            } else {
                booksRemoteDataSource.fetchExistingUserBookIds(ids = missingUserBookIds)
            }
        }.getOrElse { error ->
            if (error is CancellationException) throw error

            AppLog.w("Skipping the prune of ${missingUserBookIds.size} user book(s): ${error.message}")
            return
        }

        userBookCacheGate.removeUserBooks(ids = missingUserBookIds.filterNot { it in stillOnServer })
    }

    override suspend fun deleteOrphanBooks() {
        booksLocalDataSource.deleteOrphanBooks()
    }

    override suspend fun hydrateReferencedBooks(
        bookIds: List<Int>,
        editionIds: List<Int>,
        forceNetwork: Boolean,
    ) {
        if (bookIds.isEmpty() && editionIds.isEmpty()) return

        val distinctBookIds = bookIds.distinct()

        val bookIdsToFetch: List<Int> = if (forceNetwork) {
            distinctBookIds
        } else {
            val cachedBookIds = booksLocalDataSource.getExistingBookIds(ids = distinctBookIds).toSet()
            distinctBookIds.filterNot { it in cachedBookIds }
        }

        if (bookIdsToFetch.isNotEmpty()) {
            val fetchedBooks = booksRemoteDataSource.fetchBooksByIds(
                ids = bookIdsToFetch,
                forceNetwork = forceNetwork,
            )

            if (fetchedBooks.isNotEmpty()) {
                booksLocalDataSource.cacheBooks(books = fetchedBooks.withoutStagedRemovals())
            }
        }

        val distinctEditionIds = editionIds.distinct()

        val editionIdsToFetch: List<Int> = if (forceNetwork) {
            distinctEditionIds
        } else {
            val cachedEditionIds = booksLocalDataSource.getExistingEditionIds(ids = distinctEditionIds).toSet()
            distinctEditionIds.filterNot { it in cachedEditionIds }
        }

        if (editionIdsToFetch.isNotEmpty()) {
            val fetchedEditions = booksRemoteDataSource.fetchEditionsByIds(
                ids = editionIdsToFetch,
                forceNetwork = forceNetwork,
            )

            if (fetchedEditions.isNotEmpty()) {
                booksLocalDataSource.cacheEditions(editions = fetchedEditions)
            }
        }
    }

    override suspend fun cacheBook(book: Book) {
        if (book.isStagedForRemoval()) return

        userBookCacheGate.cacheBook(book = book)
    }

    override suspend fun removeBook(book: Book) {
        val userId: Int = book.userBook?.id ?: throw Exception("Book has no user book id")

        userBookCacheGate.removeUserBooks(ids = listOf(userId))
    }

    override suspend fun removeAllBooks() {
        booksLocalDataSource.removeAllBooks()
        syncedStatuses.value = emptySet()
    }

    override suspend fun fetchBookById(id: Int): Book {
        if (networkAvailability.isOnline.value.not()) {
            return booksLocalDataSource.getBookById(id = id)
                ?: throw OfflineException()
        }

        return try {
            booksRemoteDataSource.fetchBookById(id = id)
        } catch (notFound: BookNotFoundException) {
            recoverBookByEdition(missingBookId = id) ?: throw notFound
        }
    }

    private suspend fun recoverBookByEdition(missingBookId: Int): Book? {
        val localBook: Book = booksLocalDataSource.getBookById(id = missingBookId) ?: return null

        val editionId: Int = localBook.userBook?.editionId
            ?: localBook.currentEdition?.id
            ?: localBook.editions.firstOrNull()?.id
            ?: return null

        val canonicalBookId: Int = booksRemoteDataSource.fetchBookIdForEdition(editionId = editionId)
            ?: return null

        if (canonicalBookId == missingBookId) return null

        AppLog.w("Book $missingBookId missing remotely; recovered canonical $canonicalBookId via edition $editionId")

        val canonical: Book = try {
            booksRemoteDataSource.fetchBookById(id = canonicalBookId)
        } catch (canonicalMissing: BookNotFoundException) {
            AppLog.e(
                canonicalMissing,
                "Canonical $canonicalBookId also missing while recovering $missingBookId",
            )

            throw BookNotFoundException(bookId = missingBookId)
        }

        persistCanonicalRedirect(
            oldId = missingBookId,
            canonical = canonical,
        )

        return canonical
    }

    private suspend fun persistCanonicalRedirect(
        oldId: Int,
        canonical: Book,
    ) {
        if (canonical.isStagedForRemoval().not()) {
            userBookCacheGate.cacheBook(book = canonical)
        }

        booksLocalDataSource.redirectBookId(
            oldId = oldId,
            newId = canonical.id,
        )

        booksLocalDataSource.deleteOrphanBooks()
    }

    override suspend fun fetchEditionMatchesForIsbns(isbns: List<String>): Map<String, IsbnEditionMatch> {
        if (isbns.isEmpty()) return emptyMap()

        if (networkAvailability.isOnline.value.not()) throw OfflineException()

        return booksRemoteDataSource.fetchEditionMatchesForIsbns(isbns = isbns)
    }

    override suspend fun addBookByIsbn(isbn: String): BookImport {
        if (networkAvailability.isOnline.value.not()) throw OfflineException()

        return booksRemoteDataSource.addBookByIsbn(isbn = isbn)
    }

    override suspend fun fetchBooksByIds(ids: List<Int>): List<Book> {
        return booksRemoteDataSource.fetchBooksByIds(ids = ids)
    }

    override fun observeTrendingBooks(period: TrendingPeriod): Flow<List<Book>> =
        booksLocalDataSource.observeTrendingBooks(period = period)

    override fun observeTrendingFetchedAt(period: TrendingPeriod): Flow<Instant?> =
        booksLocalDataSource.observeTrendingFetchedAt(period = period)

    override suspend fun refreshTrendingBooks(
        period: TrendingPeriod,
        maxAge: Duration,
    ) = trendingRefreshMutexes.getValue(period).withLock {
        refreshRankedBooks(
            maxAge = maxAge,
            getFetchedAt = { booksLocalDataSource.getTrendingFetchedAt(period = period) },
            fetchIds = { booksRemoteDataSource.fetchTrendingBookIds(period = period) },
            replace = { rankedIds, books, now ->
                booksLocalDataSource.replaceTrendingBooks(
                    period = period,
                    requestedIds = rankedIds,
                    books = books,
                    fetchedAt = now,
                )
            },
        )
    }

    override fun observeRecentBooks(window: RecentWindow): Flow<List<Book>> =
        booksLocalDataSource.observeRecentBooks(window = window)

    override fun observeRecentFetchedAt(window: RecentWindow): Flow<Instant?> =
        booksLocalDataSource.observeRecentFetchedAt(window = window)

    override suspend fun refreshRecentBooks(
        window: RecentWindow,
        maxAge: Duration,
    ) = recentRefreshMutexes.getValue(window).withLock {
        refreshRankedBooks(
            maxAge = maxAge,
            getFetchedAt = { booksLocalDataSource.getRecentFetchedAt(window = window) },
            fetchIds = {
                booksRemoteDataSource.fetchRecentBookIds(
                    window = window,
                    limit = RECENT_BOOKS_LIMIT,
                )
            },
            idsToKeepOnEmptyResponse = {
                val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
                val minDate = today.minus(window.toDatePeriod())

                booksLocalDataSource
                    .getRecentBooks(window = window)
                    .filterNot { book -> book.releaseDate?.let { it <= minDate } == true }
                    .map { it.id }
            },
            replace = { rankedIds, books, now ->
                booksLocalDataSource.replaceRecentBooks(
                    window = window,
                    requestedIds = rankedIds,
                    books = books,
                    fetchedAt = now,
                )
            },
        )
    }

    override fun observeSystemVibeBooks(vibe: SystemVibe): Flow<List<Book>> =
        booksLocalDataSource.observeSystemVibeBooks(vibe = vibe)

    override fun observeSystemVibeFetchedAt(vibe: SystemVibe): Flow<Instant?> =
        booksLocalDataSource.observeSystemVibeFetchedAt(vibe = vibe)

    override fun observeSystemVibeAwaitingGeneration(vibe: SystemVibe): Flow<Boolean> =
        booksLocalDataSource.observeSystemVibeAwaitingGeneration(vibe = vibe)

    override fun observeSystemVibeDetails(vibe: SystemVibe): Flow<SystemVibeDetails?> =
        booksLocalDataSource.observeSystemVibeDetails(vibe = vibe)

    override suspend fun refreshSystemVibeBooks(
        vibe: SystemVibe,
        maxAge: Duration,
    ) = systemVibeRefreshMutexes.getValue(vibe).withLock {
        refreshRankedBooks(
            maxAge = maxAge,
            getFetchedAt = {
                booksLocalDataSource
                    .getSystemVibeFetchedAt(vibe = vibe)
                    .takeUnless { booksLocalDataSource.isSystemVibeAwaitingGeneration(vibe = vibe) }
            },
            fetchIds = { fetchSystemVibeBookIds(vibe = vibe) },
            onNotReady = { now ->
                booksLocalDataSource.markSystemVibeAwaitingGeneration(
                    vibe = vibe,
                    checkedAt = now,
                )
            },
            idsToKeepOnEmptyResponse = { booksLocalDataSource.getSystemVibeBookIds(vibe = vibe) },
            cachedRankedIds = { booksLocalDataSource.getSystemVibeBookIds(vibe = vibe) },
            replace = { rankedIds, books, now ->
                booksLocalDataSource.replaceSystemVibeBooks(
                    vibe = vibe,
                    requestedIds = rankedIds,
                    books = books,
                    fetchedAt = now,
                )
            },
        )
    }

    private suspend fun fetchSystemVibeBookIds(vibe: SystemVibe): List<Int>? {
        val ranking = fetchSystemVibeRanking(vibe = vibe)

        if (ranking != SystemVibeRanking.Missing) return ranking.readyBookIds()

        return ensureSystemVibesMutex.withLock {
            val recheckedRanking = fetchSystemVibeRanking(vibe = vibe)

            if (recheckedRanking != SystemVibeRanking.Missing) return@withLock recheckedRanking.readyBookIds()

            booksRemoteDataSource.ensureSystemVibes()

            fetchSystemVibeRanking(vibe = vibe).readyBookIds()
        }
    }

    private suspend fun fetchSystemVibeRanking(vibe: SystemVibe): SystemVibeRanking {
        val ranking = booksRemoteDataSource.fetchSystemVibeRanking(
            vibe = vibe,
            limit = RECOMMENDED_BOOKS_LIMIT,
        )

        ranking.details()?.let { details ->
            booksLocalDataSource.saveSystemVibeDetails(
                vibe = vibe,
                details = details,
            )
        }

        return ranking
    }

    private fun SystemVibeRanking.readyBookIds(): List<Int>? = (this as? SystemVibeRanking.Ready)?.bookIds

    private fun SystemVibeRanking.details(): SystemVibeDetails? = when (this) {
        SystemVibeRanking.Missing -> null
        is SystemVibeRanking.Generating -> details
        is SystemVibeRanking.Ready -> details
    }

    override fun observeUpcomingBooks(window: UpcomingWindow): Flow<List<Book>> =
        booksLocalDataSource.observeUpcomingBooks(window = window)

    override fun observeUpcomingFetchedAt(window: UpcomingWindow): Flow<Instant?> =
        booksLocalDataSource.observeUpcomingFetchedAt(window = window)

    override suspend fun refreshUpcomingBooks(
        window: UpcomingWindow,
        maxAge: Duration,
    ) = upcomingRefreshMutexes.getValue(window).withLock {
        refreshRankedBooks(
            maxAge = maxAge,
            getFetchedAt = { booksLocalDataSource.getUpcomingFetchedAt(window = window) },
            fetchIds = {
                booksRemoteDataSource.fetchUpcomingBookIds(
                    window = window,
                    limit = UPCOMING_BOOKS_LIMIT,
                )
            },
            idsToKeepOnEmptyResponse = {
                val today = Clock.System.todayIn(TimeZone.currentSystemDefault())

                booksLocalDataSource
                    .getUpcomingBooks(window = window)
                    .filterNot { book -> book.releaseDate?.let { it <= today } == true }
                    .map { it.id }
            },
            replace = { rankedIds, books, now ->
                booksLocalDataSource.replaceUpcomingBooks(
                    window = window,
                    requestedIds = rankedIds,
                    books = books,
                    fetchedAt = now,
                )
            },
        )
    }

    private suspend fun refreshRankedBooks(
        maxAge: Duration,
        getFetchedAt: suspend () -> Instant?,
        fetchIds: suspend () -> List<Int>?,
        onNotReady: (suspend (now: Instant) -> Unit)? = null,
        idsToKeepOnEmptyResponse: (suspend () -> List<Int>)? = null,
        cachedRankedIds: (suspend () -> List<Int>)? = null,
        replace: suspend (rankedIds: List<Int>, books: List<Book>, now: Instant) -> Unit,
    ) {
        val now = Clock.System.now()
        val lastFetchedAt = getFetchedAt()

        val age = lastFetchedAt?.let { now - it }
        val isFresh = age != null && age >= Duration.ZERO && age < maxAge

        if (maxAge > Duration.ZERO && isFresh) {
            return
        }

        val fetchedIds = fetchIds()

        if (fetchedIds == null) {
            onNotReady?.invoke(now)

            return
        }

        val rankedIds = fetchedIds.distinct()

        // A cached ranking outlives an empty response, which is more likely transient than a feed that emptied.
        // A feed whose entries expire passes the ids still worth keeping.
        if (rankedIds.isEmpty() && lastFetchedAt != null) {
            idsToKeepOnEmptyResponse?.let { idsToKeep ->
                replace(
                    idsToKeep(),
                    emptyList(),
                    now,
                )
            }

            return
        }

        if (maxAge != Duration.ZERO && cachedRankedIds?.invoke() == rankedIds) {
            replace(
                rankedIds,
                emptyList(),
                now,
            )

            return
        }

        // Only books with a user_books row are skipped: re-caching those would re-insert their
        // journals and could clobber pending offline state.
        val userBookIds = booksLocalDataSource.getExistingUserBookBookIds(ids = rankedIds).toSet()
        val idsToFetch = rankedIds.filterNot { it in userBookIds }

        val fetchedBooks = if (idsToFetch.isEmpty()) {
            emptyList()
        } else {
            booksRemoteDataSource.fetchBooksByIds(ids = idsToFetch).withoutStagedRemovals()
        }

        replace(
            rankedIds,
            fetchedBooks,
            now,
        )
    }

    override suspend fun getEditionsByBookId(
        bookId: Int,
        forceNetwork: Boolean,
    ): List<BookEdition> {
        if (networkAvailability.isOnline.value.not()) {
            return booksLocalDataSource.getBookById(id = bookId)?.editions.orEmpty()
        }

        return booksRemoteDataSource.getEditionsByBookId(
            bookId = bookId,
            forceNetwork = forceNetwork,
        )
    }

    override suspend fun fetchEditionsByIds(ids: List<Int>): List<BookEdition> {
        return booksRemoteDataSource.fetchEditionsByIds(ids = ids)
    }

    override suspend fun getUnfetchedReaderEditionIds(statuses: Set<BookStatus>): Set<Int> =
        booksLocalDataSource.getUnfetchedReaderEditionIds(statuses = statuses)

    override suspend fun fillEditionLanguages(editionIds: Set<Int>) {
        if (editionIds.isEmpty()) return

        val unfetchedIds = booksLocalDataSource.getEditionIdsWithoutFetchedLanguage(ids = editionIds.toList())

        if (unfetchedIds.isEmpty()) return

        val fetchedEditions = booksRemoteDataSource.fetchEditionsByIds(
            ids = unfetchedIds,
            forceNetwork = true,
        )

        val languagesById = unfetchedIds.associateWith<Int, String?> { null } +
            fetchedEditions.associate { it.id to it.language }

        booksLocalDataSource.fillEditionLanguages(languagesById = languagesById)
    }

    override suspend fun markBookAsWantToRead(
        book: Book,
        editionId: Int?,
    ): Book {
        val optimistic = book.withMarkedAsWantToRead()

        return writeShelfChange(
            book = book,
            optimistic = optimistic,
            kind = PendingUserBookWriteKind.SET_STATUS,
            enqueue = {
                offlineSync.enqueueStatusUpdate(
                    book = optimistic,
                    status = UserBookStatus.WANT_TO_READ,
                )
            },
            remoteWrite = {
                booksRemoteDataSource.markBookAsWantToRead(
                    bookId = book.id,
                    editionId = editionId,
                )
            },
        )
    }

    override suspend fun markBookAsReading(
        book: Book,
        editionId: Int?,
    ): Book {
        val optimistic = book.withMarkedAsReading()

        return writeShelfChange(
            book = book,
            optimistic = optimistic,
            kind = PendingUserBookWriteKind.SET_STATUS,
            enqueue = {
                offlineSync.enqueueStatusUpdate(
                    book = optimistic,
                    status = UserBookStatus.CURRENTLY_READING,
                )
            },
            remoteWrite = {
                booksRemoteDataSource.markBookAsReading(
                    book = book,
                    editionId = editionId,
                )
            },
        )
    }

    override suspend fun markBookAsPaused(
        book: Book,
        editionId: Int?,
    ): Book {
        val optimistic = book.withMarkedAsPaused()

        return writeShelfChange(
            book = book,
            optimistic = optimistic,
            kind = PendingUserBookWriteKind.SET_STATUS,
            enqueue = {
                offlineSync.enqueueStatusUpdate(
                    book = optimistic,
                    status = UserBookStatus.PAUSED,
                )
            },
            remoteWrite = {
                booksRemoteDataSource.markBookAsPaused(
                    book = book,
                    editionId = editionId,
                )
            },
        )
    }

    override suspend fun markBookAsDidNotFinish(
        book: Book,
        editionId: Int?,
    ): Book {
        val optimistic = book.withMarkedAsDidNotFinish()

        return writeShelfChange(
            book = book,
            optimistic = optimistic,
            kind = PendingUserBookWriteKind.SET_STATUS,
            enqueue = {
                offlineSync.enqueueStatusUpdate(
                    book = optimistic,
                    status = UserBookStatus.DID_NOT_FINISH,
                )
            },
            remoteWrite = {
                booksRemoteDataSource.markBookAsDidNotFinish(
                    book = book,
                    editionId = editionId,
                )
            },
        )
    }

    /**
     * Writes ahead: the optimistic value and its queue row are durable before anything is sent, inside
     * [OfflineUserBookSync.runSerialized] so a cancelled caller never abandons the write. A book without a
     * user book has no server id to queue against, so [enqueue] is null and any failure rolls back.
     *
     * Replay order relies on a queued write being unique per `(userBookId, kind)` (a newer write
     * REPLACEs the older) and on replay reading the queue `ORDER BY enqueuedAt`.
     */
    @Suppress("LongParameterList")
    private suspend fun writeUserBook(
        book: Book,
        kind: PendingUserBookWriteKind,
        optimisticFrom: (snapshot: Book?) -> Book,
        enqueue: (suspend (optimistic: Book) -> QueuedWrite)?,
        remoteWrite: suspend (optimistic: Book) -> Book,
        queueOnly: Boolean = false,
        onOptimisticWritten: suspend () -> Unit = {},
        onConfirmed: suspend () -> Unit = {},
        onRolledBack: suspend () -> Unit = {},
    ): Book = offlineSync.runSerialized(book.id) {
        val snapshot: Book? = booksLocalDataSource.getBookById(id = book.id)
        val optimistic: Book = optimisticFrom(snapshot)

        if (optimistic !== book) {
            userBookCacheGate.cacheBook(
                book = optimistic,
                kind = kind,
            )
        }

        onOptimisticWritten()

        val queued: QueuedWrite? = runCatchingCancellable {
            enqueue?.invoke(optimistic)
        }.getOrElse { error ->
            rollBack(
                snapshot = snapshot,
                onRolledBack = onRolledBack,
            )

            throw error
        }

        val staysQueued: Boolean = queued != null &&
            (queueOnly || networkAvailability.isOnline.value.not() || offlineSync.hasOlderPending(queued))

        if (staysQueued) {
            offlineSync.retryLater()

            return@runSerialized optimistic
        }

        val confirmed: Book = runCatching {
            remoteWrite(optimistic)
        }.getOrElse { error ->
            when {
                error is CancellationException -> throw error

                error is RetryableSyncException && queued != null -> {
                    AppLog.w(
                        error,
                        "User book write ($kind) hit a transient error; kept queued for retry",
                    )

                    offlineSync.retryLater()

                    return@runSerialized optimistic
                }

                else -> {
                    queued?.let { offlineSync.settle(it) }

                    rollBack(
                        snapshot = snapshot,
                        onRolledBack = onRolledBack,
                    )

                    throw error
                }
            }
        }

        runCatchingLogged(context = "Confirming user book write ($kind) failed locally") {
            queued?.let { offlineSync.settle(it) }

            userBookCacheGate.recordWrite(
                book = confirmed,
                kind = kind,
            )

            onConfirmed()

            if (confirmed !== optimistic) cacheBook(book = confirmed)
        }

        confirmed
    }

    private suspend fun rollBack(
        snapshot: Book?,
        onRolledBack: suspend () -> Unit,
    ) {
        restoreOptimisticWrite(snapshot = snapshot)
        onRolledBack()
    }

    private suspend fun writeShelfChange(
        book: Book,
        optimistic: Book,
        kind: PendingUserBookWriteKind,
        enqueue: suspend () -> QueuedWrite,
        remoteWrite: suspend () -> Book,
    ): Book = writeUserBook(
        book = book,
        kind = kind,
        optimisticFrom = { optimistic },
        enqueue = if (book.userBook != null) {
            { enqueue() }
        } else {
            null
        },
        remoteWrite = { remoteWrite() },
    )

    override suspend fun updateBookRating(
        book: Book,
        rating: Double,
    ): Book {
        val userBook = book.userBook ?: throw Exception("User did not have a user book")

        return writeUserBook(
            book = book,
            kind = PendingUserBookWriteKind.UPDATE_RATING,
            // Patch the rating onto the CURRENTLY cached book, not the caller-supplied [book]: a verdict
            // saved right after finishing (Reading screen's finish → verdict prompt) hands us a pre-finish
            // snapshot still marked Reading, and re-caching that would resurrect the book in the
            // currently-reading list until the next refresh. Falling back to [book] only when uncached.
            optimisticFrom = { snapshot -> (snapshot ?: book).withRating(rating = rating) },
            enqueue = { optimistic ->
                offlineSync.enqueueRatingUpdate(
                    book = optimistic,
                    rating = rating,
                )
            },
            remoteWrite = {
                booksRemoteDataSource.updateBookRating(
                    userBook = userBook,
                    rating = rating,
                )
            },
        )
    }

    override suspend fun updateBookReview(
        book: Book,
        review: ReviewDocument,
        hasSpoilers: Boolean,
    ): Book {
        val userBook = book.userBook ?: throw Exception("User did not have a user book")

        val reviewedAt: String = Clock.System.todayIn(TimeZone.currentSystemDefault()).toString()

        return writeUserBook(
            book = book,
            kind = PendingUserBookWriteKind.UPDATE_REVIEW,
            // Patched onto the cached book for the same reason as in [updateBookRating].
            optimisticFrom = { snapshot ->
                (snapshot ?: book).withReview(
                    review = review,
                    hasSpoilers = hasSpoilers,
                    reviewedAt = reviewedAt,
                )
            },
            enqueue = { optimistic ->
                offlineSync.enqueueReviewUpdate(
                    book = optimistic,
                    review = review,
                    hasSpoilers = hasSpoilers,
                )
            },
            remoteWrite = {
                booksRemoteDataSource.updateBookReview(
                    userBook = userBook,
                    review = review,
                    hasSpoilers = hasSpoilers,
                    reviewedAt = reviewedAt,
                )
            },
        )
    }

    override suspend fun stageBookRemoval(books: List<Book>): StagedBookRemoval {
        val stageable: List<Book> = stagedRemovalMutex.withLock {
            books.filter { stagedRemovalBookIds.add(it.id) }
        }

        val snapshots: List<Book> = runCatching {
            stageable.map { booksLocalDataSource.getBookById(id = it.id) ?: it }
        }.getOrElse { error ->
            unstage(books = stageable)
            throw error
        }

        val staged = StagedBookRemoval(
            books = stageable,
            snapshots = snapshots,
        )

        val userBookIds: List<Int> = stageable.mapNotNull { it.userBook?.id }

        if (userBookIds.isNotEmpty()) {
            runCatching {
                userBookCacheGate.removeUserBooks(ids = userBookIds)
            }.onFailure { error ->
                unstage(books = stageable)
                throw error
            }
        }

        return staged
    }

    override suspend fun undoBookRemoval(staged: StagedBookRemoval) {
        try {
            staged.snapshots.forEach { restoreIfNotReAdded(snapshot = it) }
        } finally {
            unstage(books = staged.books)
        }
    }

    override suspend fun commitBookRemoval(staged: StagedBookRemoval): List<Book> {
        val failed = mutableListOf<Book>()

        try {
            for (book in staged.books) {
                if (book.isBackInCacheUnderSameUserBook()) continue

                runCatching {
                    booksRemoteDataSource.removeBookFromLibrary(book = book)
                }.onSuccess {
                    book.userBook?.id?.let { userBookId -> userBookCacheGate.removeUserBooks(ids = listOf(userBookId)) }
                }.onFailure { error ->
                    if (error is CancellationException) throw error

                    AppLog.e(
                        error,
                        "Remote removal failed for book ${book.id}",
                    )

                    staged.snapshots.firstOrNull { it.id == book.id }?.let { restoreIfNotReAdded(snapshot = it) }
                    failed += book
                }
            }
        } finally {
            unstage(books = staged.books)
        }

        return failed
    }

    private suspend fun Book.isBackInCacheUnderSameUserBook(): Boolean {
        val stagedUserBookId: Int = userBook?.id ?: return false

        return booksLocalDataSource.getBookById(id = id)?.userBook?.id == stagedUserBookId
    }

    private suspend fun restoreIfNotReAdded(snapshot: Book) {
        if (booksLocalDataSource.getBookById(id = snapshot.id)?.userBook != null) return

        userBookCacheGate.cacheBook(book = snapshot)
    }

    private suspend fun unstage(books: List<Book>) {
        stagedRemovalMutex.withLock {
            stagedRemovalBookIds.removeAll(books.map { it.id }.toSet())
        }
    }

    private suspend fun Book.isStagedForRemoval(): Boolean = stagedRemovalMutex.withLock {
        id in stagedRemovalBookIds
    }

    private suspend fun List<Book>.withoutStagedRemovals(): List<Book> = stagedRemovalMutex.withLock {
        filterNot { it.id in stagedRemovalBookIds }
    }

    override suspend fun updateBookProgress(
        book: Book,
        newPage: Int?,
        newSeconds: Int?,
        actionAt: String?,
    ): Book {
        if (book.userBook == null || book.currentRead == null) {
            throw Exception("Book did not contain a user book read")
        }

        val readAt: Instant = actionAt?.let { Instant.parse(it) } ?: Clock.System.now()
        val readAtIso = readAt.toString()
        var historyId: Long? = null

        return writeUserBook(
            book = book,
            kind = PendingUserBookWriteKind.UPDATE_PROGRESS,
            optimisticFrom = {
                book.withProgress(
                    newPage = newPage,
                    newSeconds = newSeconds,
                )
            },
            // A placeholder read has no server id yet, so the write can only wait for replay to resolve one.
            queueOnly = book.currentRead?.isPlaceholder == true,
            onOptimisticWritten = {
                historyId = progressHistoryLocalDataSource.insertPending(
                    bookId = book.id,
                    actionAtEpochMillis = readAt.toEpochMilliseconds(),
                    pages = newPage,
                    seconds = newSeconds,
                    pagesRead = pagesReadBy(
                        before = book.currentRead?.currentPage,
                        after = newPage,
                    ),
                )
            },
            enqueue = { optimistic ->
                offlineSync.enqueueProgressUpdate(
                    book = optimistic,
                    newPage = newPage,
                    newSeconds = newSeconds,
                    actionAt = readAtIso,
                    progressHistoryId = historyId,
                )
            },
            remoteWrite = {
                booksRemoteDataSource.updateBookProgress(
                    book = book,
                    newPage = newPage,
                    newSeconds = newSeconds,
                    actionAt = readAtIso,
                )
            },
            onConfirmed = {
                historyId?.let { progressHistoryLocalDataSource.markSynced(localId = it) }
            },
            onRolledBack = {
                historyId?.let { progressHistoryLocalDataSource.delete(localId = it) }
            },
        )
    }

    override suspend fun markBookAsRead(
        book: Book,
        editionId: Int?,
        actionAt: String?,
    ): Book {
        val optimistic = book.withMarkedAsRead(actionAt = actionAt)

        return writeShelfChange(
            book = book,
            optimistic = optimistic,
            kind = PendingUserBookWriteKind.MARK_AS_READ,
            enqueue = {
                offlineSync.enqueueMarkAsRead(
                    book = optimistic,
                    actionAt = actionAt,
                )
            },
            remoteWrite = {
                booksRemoteDataSource.markBookAsRead(
                    book = book,
                    editionId = editionId,
                    actionAt = actionAt,
                )
            },
        )
    }

    private suspend fun restoreOptimisticWrite(snapshot: Book?) {
        if (snapshot == null) {
            AppLog.w("Optimistic rollback skipped: no prior snapshot in cache")
            return
        }

        userBookCacheGate.cacheBook(book = snapshot)
    }

    override suspend fun updateBookEdition(
        userBook: UserBook,
        newEditionId: Int,
    ): Book {
        return booksRemoteDataSource.updateBookEdition(
            userBook = userBook,
            newEditionId = newEditionId,
        )
    }

    override suspend fun persistEditionImage(
        editionId: Int,
        url: String?,
        bytes: ByteArray,
    ) {
        booksLocalDataSource.persistEditionImage(
            editionId = editionId,
            url = url,
            bytes = bytes,
        )
    }
}

private fun pagesReadBy(
    before: Int?,
    after: Int?,
): Int = if (after == null) 0 else (after - (before ?: 0)).coerceAtLeast(0)

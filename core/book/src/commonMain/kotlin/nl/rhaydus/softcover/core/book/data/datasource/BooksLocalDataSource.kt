package nl.rhaydus.softcover.core.book.data.datasource

import androidx.paging.InvalidatingPagingSourceFactory
import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.map
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.data.mapper.toStorageKey
import nl.rhaydus.softcover.core.book.data.storage.EditionImageStorage
import nl.rhaydus.softcover.core.database.dao.BookDao
import nl.rhaydus.softcover.core.database.mapper.statsBooksOf
import nl.rhaydus.softcover.core.database.mapper.toModel
import nl.rhaydus.softcover.core.database.mapper.toModelOrNull
import nl.rhaydus.softcover.core.database.model.BookFullEntity
import nl.rhaydus.softcover.core.database.model.RankedListMetaEntity
import nl.rhaydus.softcover.core.database.model.ShelfBookFull
import nl.rhaydus.softcover.core.database.model.SystemVibeEntity
import nl.rhaydus.softcover.core.database.paging.libraryPagingConfig
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookDeadline
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.domain.model.BookShelf
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.InProgressSummary
import nl.rhaydus.softcover.core.domain.model.JournalEventType
import nl.rhaydus.softcover.core.domain.model.PoolSummary
import nl.rhaydus.softcover.core.domain.model.ReadHistory
import nl.rhaydus.softcover.core.domain.model.RecentWindow
import nl.rhaydus.softcover.core.domain.model.ShelfBook
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.core.domain.model.ShelfQuery
import nl.rhaydus.softcover.core.domain.model.ShelfSpot
import nl.rhaydus.softcover.core.domain.model.ShelfStats
import nl.rhaydus.softcover.core.domain.model.StatsBook
import nl.rhaydus.softcover.core.domain.model.SystemVibe
import nl.rhaydus.softcover.core.domain.model.SystemVibeDetails
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.TrendingPeriod
import nl.rhaydus.softcover.core.domain.model.UpcomingWindow
import nl.rhaydus.softcover.core.domain.model.UserBookReview
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import kotlin.time.Instant

interface BooksLocalDataSource {
    fun observeUserBook(id: Int): Flow<Book?>

    fun observeTrendingBooks(period: TrendingPeriod): Flow<List<Book>>

    fun observeTrendingFetchedAt(period: TrendingPeriod): Flow<Instant?>

    suspend fun getTrendingFetchedAt(period: TrendingPeriod): Instant?

    fun observeUpcomingBooks(window: UpcomingWindow): Flow<List<Book>>

    suspend fun getUpcomingBooks(window: UpcomingWindow): List<Book>

    fun observeUpcomingFetchedAt(window: UpcomingWindow): Flow<Instant?>

    suspend fun getUpcomingFetchedAt(window: UpcomingWindow): Instant?

    suspend fun replaceUpcomingBooks(
        window: UpcomingWindow,
        requestedIds: List<Int>,
        books: List<Book>,
        fetchedAt: Instant,
    )

    fun observeRecentBooks(window: RecentWindow): Flow<List<Book>>

    suspend fun getRecentBooks(window: RecentWindow): List<Book>

    fun observeRecentFetchedAt(window: RecentWindow): Flow<Instant?>

    suspend fun getRecentFetchedAt(window: RecentWindow): Instant?

    suspend fun replaceRecentBooks(
        window: RecentWindow,
        requestedIds: List<Int>,
        books: List<Book>,
        fetchedAt: Instant,
    )

    fun observeSystemVibeBooks(vibe: SystemVibe): Flow<List<Book>>

    suspend fun getSystemVibeBookIds(vibe: SystemVibe): List<Int>

    fun observeSystemVibeFetchedAt(vibe: SystemVibe): Flow<Instant?>

    suspend fun getSystemVibeFetchedAt(vibe: SystemVibe): Instant?

    fun observeSystemVibeAwaitingGeneration(vibe: SystemVibe): Flow<Boolean>

    suspend fun isSystemVibeAwaitingGeneration(vibe: SystemVibe): Boolean

    suspend fun markSystemVibeAwaitingGeneration(
        vibe: SystemVibe,
        checkedAt: Instant,
    )

    fun observeSystemVibeDetails(vibe: SystemVibe): Flow<SystemVibeDetails?>

    suspend fun saveSystemVibeDetails(
        vibe: SystemVibe,
        details: SystemVibeDetails,
    )

    suspend fun replaceSystemVibeBooks(
        vibe: SystemVibe,
        requestedIds: List<Int>,
        books: List<Book>,
        fetchedAt: Instant,
    )

    suspend fun getExistingUserBookBookIds(ids: List<Int>): List<Int>

    fun observeShelvedBookIds(ids: List<Int>): Flow<List<Int>>

    suspend fun replaceTrendingBooks(
        period: TrendingPeriod,
        requestedIds: List<Int>,
        books: List<Book>,
        fetchedAt: Instant,
    )

    fun observeBooksByIds(ids: List<Int>): Flow<List<Book>>

    /**
     * Pins the manual ordering of [shelf] from the top down to the end of [orderedBookIds], which starts at the
     * zero-based [startPosition]. The books above it are pinned in the order [query] and [deadlines] currently give
     * them. Later positions are not written, so a drag near the top doesn't pin books the user never touched.
     */
    suspend fun applyShelfManualOrderRange(
        shelf: BookShelf.Status,
        query: ShelfQuery,
        deadlines: Map<Int, BookDeadline>,
        startPosition: Int,
        orderedBookIds: List<Int>,
    )

    fun observeShelfPage(
        shelf: BookShelf,
        query: ShelfQuery,
        deadlines: Flow<Map<Int, BookDeadline>>,
    ): Flow<PagingData<ShelfBook>>

    fun observeShelfStats(
        shelf: BookShelf,
        query: ShelfQuery,
    ): Flow<ShelfStats>

    fun observeShelfFacets(
        shelf: BookShelf,
        deadlines: Flow<Map<Int, BookDeadline>>,
    ): Flow<ShelfFacets>

    suspend fun getAllUserBookIds(): List<Int>

    suspend fun getUnfetchedUserBookIds(): List<Int>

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

    fun observeStatsBooks(statuses: Set<BookStatus>): Flow<List<StatsBook>>

    fun observeUserBookReviews(): Flow<List<UserBookReview>>

    suspend fun getUserBookIdsByStatuses(statuses: Set<UserBookStatus>): List<Int>

    suspend fun getExistingBookIds(ids: List<Int>): List<Int>

    suspend fun getExistingEditionIds(ids: List<Int>): List<Int>

    suspend fun getEditionIdsWithoutFetchedLanguage(ids: List<Int>): List<Int>

    suspend fun getUnfetchedReaderEditionIds(statuses: Set<BookStatus>): Set<Int>

    suspend fun cacheEditions(editions: List<BookEdition>)

    suspend fun fillEditionLanguages(languagesById: Map<Int, String?>)

    suspend fun updateEditionLocalImage(
        editionId: Int,
        path: String?,
        url: String?,
    )

    suspend fun persistEditionImage(
        editionId: Int,
        url: String?,
        bytes: ByteArray,
    )

    fun observeInProgressPage(
        status: UserBookStatus,
        skip: Int,
        deadlines: Flow<Map<Int, BookDeadline>>,
    ): Flow<PagingData<ShelfBook>>

    fun observeInProgressBooks(
        status: UserBookStatus,
        limit: Int,
        deadlines: Flow<Map<Int, BookDeadline>>,
    ): Flow<List<ShelfBook>>

    fun observeInProgressSummary(status: UserBookStatus): Flow<InProgressSummary>

    fun observeCurrentlyReadingSpot(preferredBookId: Int?): Flow<ShelfSpot?>

    suspend fun getCurrentlyReadingBookIdAt(position: Int): Int?

    fun observeNewestWantToReadBooks(limit: Int): Flow<List<Book>>

    suspend fun cacheBook(book: Book)

    suspend fun cacheBooks(books: List<Book>)

    suspend fun removeUserBooksById(ids: List<Int>)

    suspend fun removeAllBooks()

    suspend fun deleteOrphanBooks()

    suspend fun getBookById(id: Int): Book?

    suspend fun getBooksByUserBookIds(ids: Collection<Int>): List<Book>

    suspend fun redirectBookId(
        oldId: Int,
        newId: Int,
    )
}

internal class BooksLocalDataSourceImpl(
    private val dao: BookDao,
    private val editionImageStorage: EditionImageStorage,
    private val appDispatchers: AppDispatchers,
) : BooksLocalDataSource {
    override fun observeTrendingBooks(period: TrendingPeriod): Flow<List<Book>> = dao
        .observeRankedBooks(listKey = period.toStorageKey())
        .distinctUntilChanged()
        .toModelsReusingUnchanged()

    override fun observeTrendingFetchedAt(period: TrendingPeriod): Flow<Instant?> = dao
        .observeRankedListFetchedAt(listKey = period.toStorageKey())
        .map { millis -> millis?.let(Instant::fromEpochMilliseconds) }
        .distinctUntilChanged()

    override suspend fun getTrendingFetchedAt(period: TrendingPeriod): Instant? = dao
        .getRankedListFetchedAt(listKey = period.toStorageKey())
        ?.let(Instant::fromEpochMilliseconds)

    override fun observeUpcomingBooks(window: UpcomingWindow): Flow<List<Book>> = dao
        .observeRankedBooks(listKey = window.toStorageKey())
        .distinctUntilChanged()
        .toModelsReusingUnchanged()

    override suspend fun getUpcomingBooks(window: UpcomingWindow): List<Book> = dao
        .getRankedBooks(listKey = window.toStorageKey())
        .map { entity -> entity.toModel() }

    override fun observeUpcomingFetchedAt(window: UpcomingWindow): Flow<Instant?> = dao
        .observeRankedListFetchedAt(listKey = window.toStorageKey())
        .map { millis -> millis?.let(Instant::fromEpochMilliseconds) }
        .distinctUntilChanged()

    override suspend fun getUpcomingFetchedAt(window: UpcomingWindow): Instant? = dao
        .getRankedListFetchedAt(listKey = window.toStorageKey())
        ?.let(Instant::fromEpochMilliseconds)

    override suspend fun replaceUpcomingBooks(
        window: UpcomingWindow,
        requestedIds: List<Int>,
        books: List<Book>,
        fetchedAt: Instant,
    ) {
        deleteStaleCovers(
            dao.replaceRankedBooks(
                listKey = window.toStorageKey(),
                requestedIds = requestedIds,
                books = books,
                fetchedAtEpochMillis = fetchedAt.toEpochMilliseconds(),
            ),
        )
    }

    override fun observeRecentBooks(window: RecentWindow): Flow<List<Book>> = dao
        .observeRankedBooks(listKey = window.toStorageKey())
        .distinctUntilChanged()
        .toModelsReusingUnchanged()

    override suspend fun getRecentBooks(window: RecentWindow): List<Book> = dao
        .getRankedBooks(listKey = window.toStorageKey())
        .map { entity -> entity.toModel() }

    override fun observeRecentFetchedAt(window: RecentWindow): Flow<Instant?> = dao
        .observeRankedListFetchedAt(listKey = window.toStorageKey())
        .map { millis -> millis?.let(Instant::fromEpochMilliseconds) }
        .distinctUntilChanged()

    override suspend fun getRecentFetchedAt(window: RecentWindow): Instant? = dao
        .getRankedListFetchedAt(listKey = window.toStorageKey())
        ?.let(Instant::fromEpochMilliseconds)

    override suspend fun replaceRecentBooks(
        window: RecentWindow,
        requestedIds: List<Int>,
        books: List<Book>,
        fetchedAt: Instant,
    ) {
        deleteStaleCovers(
            dao.replaceRankedBooks(
                listKey = window.toStorageKey(),
                requestedIds = requestedIds,
                books = books,
                fetchedAtEpochMillis = fetchedAt.toEpochMilliseconds(),
            ),
        )
    }

    override fun observeSystemVibeBooks(vibe: SystemVibe): Flow<List<Book>> = dao
        .observeRankedBooks(listKey = vibe.toStorageKey())
        .distinctUntilChanged()
        .toModelsReusingUnchanged()

    override suspend fun getSystemVibeBookIds(vibe: SystemVibe): List<Int> = dao
        .getRankedBookIds(listKey = vibe.toStorageKey())

    override fun observeSystemVibeFetchedAt(vibe: SystemVibe): Flow<Instant?> = dao
        .observeRankedListFetchedAt(listKey = vibe.toStorageKey())
        .map { millis -> millis?.let(Instant::fromEpochMilliseconds) }
        .distinctUntilChanged()

    override suspend fun getSystemVibeFetchedAt(vibe: SystemVibe): Instant? = dao
        .getRankedListFetchedAt(listKey = vibe.toStorageKey())
        ?.let(Instant::fromEpochMilliseconds)

    override fun observeSystemVibeAwaitingGeneration(vibe: SystemVibe): Flow<Boolean> = dao
        .observeRankedListAwaitingGeneration(listKey = vibe.toStorageKey())
        .map { awaiting -> awaiting == true }
        .distinctUntilChanged()

    override suspend fun isSystemVibeAwaitingGeneration(vibe: SystemVibe): Boolean = dao
        .getRankedListAwaitingGeneration(listKey = vibe.toStorageKey()) == true

    override suspend fun markSystemVibeAwaitingGeneration(
        vibe: SystemVibe,
        checkedAt: Instant,
    ) {
        dao.upsertRankedListMeta(
            meta = RankedListMetaEntity(
                listKey = vibe.toStorageKey(),
                fetchedAtEpochMillis = checkedAt.toEpochMilliseconds(),
                awaitingGeneration = true,
            ),
        )
    }

    override fun observeSystemVibeDetails(vibe: SystemVibe): Flow<SystemVibeDetails?> = dao
        .observeSystemVibe(listKey = vibe.toStorageKey())
        .map { entity ->
            entity?.let {
                SystemVibeDetails(
                    title = it.title,
                    description = it.description,
                )
            }
        }
        .distinctUntilChanged()

    override suspend fun saveSystemVibeDetails(
        vibe: SystemVibe,
        details: SystemVibeDetails,
    ) {
        dao.upsertSystemVibe(
            vibe = SystemVibeEntity(
                listKey = vibe.toStorageKey(),
                title = details.title,
                description = details.description,
            ),
        )
    }

    override suspend fun replaceSystemVibeBooks(
        vibe: SystemVibe,
        requestedIds: List<Int>,
        books: List<Book>,
        fetchedAt: Instant,
    ) {
        deleteStaleCovers(
            dao.replaceRankedBooks(
                listKey = vibe.toStorageKey(),
                requestedIds = requestedIds,
                books = books,
                fetchedAtEpochMillis = fetchedAt.toEpochMilliseconds(),
            ),
        )
    }

    override fun observeShelvedBookIds(ids: List<Int>): Flow<List<Int>> {
        if (ids.isEmpty()) return flowOf(emptyList())

        return dao.observeBookIdsWithUserBook(bookIds = ids)
    }

    override suspend fun getExistingUserBookBookIds(ids: List<Int>): List<Int> {
        if (ids.isEmpty()) return emptyList()

        return dao.getBookIdsWithUserBook(bookIds = ids)
    }

    override suspend fun replaceTrendingBooks(
        period: TrendingPeriod,
        requestedIds: List<Int>,
        books: List<Book>,
        fetchedAt: Instant,
    ) {
        deleteStaleCovers(
            dao.replaceRankedBooks(
                listKey = period.toStorageKey(),
                requestedIds = requestedIds,
                books = books,
                fetchedAtEpochMillis = fetchedAt.toEpochMilliseconds(),
            ),
        )
    }

    override fun observeUserBook(id: Int): Flow<Book?> = dao
        .observeBookById(id = id)
        .distinctUntilChanged()
        .map { entity -> entity?.toModel() }
        .distinctUntilChanged()
        .flowOn(appDispatchers.default)

    override fun observeBooksByIds(ids: List<Int>): Flow<List<Book>> = dao
        .observeBooksByIds(ids = ids)
        .distinctUntilChanged()
        .toModelsReusingUnchanged()
        .distinctUntilChanged()

    override suspend fun getAllUserBookIds(): List<Int> {
        return dao.getAllUserBookIds()
    }

    override suspend fun getUnfetchedUserBookIds(): List<Int> {
        return dao.getUnfetchedUserBookIds()
    }

    override fun observeUnfetchedUserBookCount(): Flow<Int> {
        return dao.observeUnfetchedUserBookCount()
    }

    override fun observeLibraryBookIdsAmong(ids: Collection<Int>): Flow<Set<Int>> = dao
        .observeLibraryBookIdsAmong(bookIds = ids.distinct())
        .map { libraryIds -> libraryIds.toSet() }
        .distinctUntilChanged()

    override fun observeStatusPoolSummary(status: BookStatus): Flow<PoolSummary> = dao
        .observeStatusPoolSummary(statusCode = status.code)
        .map { row ->
            PoolSummary(
                size = row.size,
                idSum = row.idSum,
            )
        }
        .distinctUntilChanged()

    override suspend fun hasBookWithStatus(
        bookId: Int,
        status: BookStatus,
    ): Boolean = dao.hasBookWithStatus(
        bookId = bookId,
        statusCode = status.code,
    )

    override suspend fun getStatusPoolBookIdAt(
        status: BookStatus,
        offset: Int,
        excludedBookId: Int?,
    ): Int? = dao.getStatusPoolBookIdAt(
        statusCode = status.code,
        offset = offset,
        excludedBookId = excludedBookId,
    )

    override fun observeBookIdsWithStatusAmong(
        ids: Collection<Int>,
        statuses: Set<BookStatus>,
    ): Flow<Set<Int>> = dao
        .observeBookIdsByStatusesAmong(
            bookIds = ids.distinct(),
            statusCodes = statuses.map { it.code },
        )
        .map { matchingIds -> matchingIds.toSet() }
        .distinctUntilChanged()

    override fun observeTopGenres(limit: Int): Flow<List<String>> = dao
        .observeTopTagNames(
            category = TagCategory.GENRE.name,
            limit = limit,
        )
        .distinctUntilChanged()

    override suspend fun getShelvedBookIdInSeries(seriesId: Int): Int? = dao.getShelvedBookIdInSeries(seriesId = seriesId)

    override fun observeShelvedBookIds(): Flow<Set<Int>> = dao
        .observeShelvedBookIds()
        .map { ids -> ids.toSet() }
        .distinctUntilChanged()

    override fun observeReadHistories(): Flow<List<ReadHistory>> = observeReadHistories(
        statusCodes = BookStatus.entries.map { it.code },
    )

    override fun observeStatsBooks(statuses: Set<BookStatus>): Flow<List<StatsBook>> {
        val statusCodes = statuses.map { it.code }

        return combine(
            observeReadHistories(statusCodes = statusCodes),
            dao.observeStatsBookRows(statusCodes = statusCodes),
            dao.observeShelvedPrimaryAuthorRows(statusCodes = statusCodes),
            dao.observeShelvedTagRows(
                statusCodes = statusCodes,
                category = TagCategory.GENRE.name,
            ),
            ::statsBooksOf,
        ).distinctUntilChanged()
    }

    private fun observeReadHistories(statusCodes: List<Int>): Flow<List<ReadHistory>> = dao
        .observeReadHistoryRows(
            statusCodes = statusCodes,
            stoppedEvent = JournalEventType.StatusDidNotFinish.eventName,
        )
        .distinctUntilChanged()
        .map { rows -> rows.map { it.toModel() } }

    override fun observeUserBookReviews(): Flow<List<UserBookReview>> = dao
        .observeUserBookReviewRows()
        .distinctUntilChanged()
        .map { rows -> rows.mapNotNull { it.toModelOrNull() } }

    override fun observeLibraryStatusCounts(): Flow<Map<BookStatus, Int>> = dao
        .observeLibraryStatusCounts()
        .map { rows ->
            rows
                .groupBy { row -> row.statusCode?.let(BookStatus::getFromCode) ?: BookStatus.None }
                .mapValues { (_, statusRows) -> statusRows.sumOf { it.bookCount } }
        }
        .distinctUntilChanged()

    override suspend fun getUserBookIdsByStatuses(statuses: Set<UserBookStatus>): List<Int> {
        return dao.getUserBookIdsByStatuses(statusCodes = statuses.map { it.code })
    }

    override suspend fun getExistingBookIds(ids: List<Int>): List<Int> {
        return dao.getExistingBookIds(bookIds = ids)
    }

    override suspend fun getExistingEditionIds(ids: List<Int>): List<Int> {
        return dao.getExistingEditionIds(editionIds = ids)
    }

    override suspend fun getEditionIdsWithoutFetchedLanguage(ids: List<Int>): List<Int> {
        return dao.getEditionIdsWithoutFetchedLanguage(editionIds = ids)
    }

    override suspend fun cacheEditions(editions: List<BookEdition>) {
        deleteStaleCovers(dao.cacheEditions(editions = editions))
    }

    override suspend fun getUnfetchedReaderEditionIds(statuses: Set<BookStatus>): Set<Int> = dao
        .getUnfetchedReaderEditionIds(statusCodes = statuses.map { it.code })
        .toSet()

    override suspend fun fillEditionLanguages(languagesById: Map<Int, String?>) {
        dao.fillEditionLanguages(languagesById = languagesById)
    }

    override suspend fun updateEditionLocalImage(
        editionId: Int,
        path: String?,
        url: String?,
    ) {
        dao.updateEditionLocalImage(
            editionId = editionId,
            path = path,
            url = url,
        )
    }

    override suspend fun persistEditionImage(
        editionId: Int,
        url: String?,
        bytes: ByteArray,
    ) {
        // Always (over)write: the resolver only loads from the URL when no valid local cover exists
        // (a stale file is evicted by the cache transaction first), so reaching here means the file
        // is missing or out of date — and recording [url] is what lets a later URL change be detected.
        val storedPath = editionImageStorage.write(
            editionId = editionId,
            bytes = bytes,
        )

        dao.updateEditionLocalImage(
            editionId = editionId,
            path = storedPath,
            url = url,
        )
    }

    override fun observeNewestWantToReadBooks(limit: Int): Flow<List<Book>> = dao
        .observeNewestBooksWithStatus(
            statusCode = UserBookStatus.WANT_TO_READ.code,
            limit = limit,
        )
        .distinctUntilChanged()
        .toModelsReusingUnchanged()

    override fun observeInProgressPage(
        status: UserBookStatus,
        skip: Int,
        deadlines: Flow<Map<Int, BookDeadline>>,
    ): Flow<PagingData<ShelfBook>> = pagedShelfBooks(deadlines = deadlines) {
        dao.inProgressPagingSource(
            statusCode = status.code,
            skip = skip,
        )
    }

    override fun observeInProgressBooks(
        status: UserBookStatus,
        limit: Int,
        deadlines: Flow<Map<Int, BookDeadline>>,
    ): Flow<List<ShelfBook>> = dao
        .observeInProgressBooks(
            statusCode = status.code,
            limit = limit,
        )
        .distinctUntilChanged()
        .combine(deadlines) { rows, deadlinesByBookId ->
            rows.map { row -> row.toModel(deadline = deadlinesByBookId[row.book.book.id]) }
        }
        .flowOn(appDispatchers.default)

    override fun observeInProgressSummary(status: UserBookStatus): Flow<InProgressSummary> = dao
        .observeInProgressSummary(statusCode = status.code)
        .map { row ->
            InProgressSummary(
                bookCount = row.bookCount,
                averageProgress = row.averageProgress,
            )
        }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeCurrentlyReadingSpot(preferredBookId: Int?): Flow<ShelfSpot?> = dao
        .observeInProgressSpot(
            statusCode = UserBookStatus.CURRENTLY_READING.code,
            preferredBookId = preferredBookId,
        )
        .distinctUntilChanged()
        .flatMapLatest { row ->
            if (row == null) {
                flowOf(null)
            } else {
                observeUserBook(id = row.bookId).map { book ->
                    book?.let {
                        ShelfSpot(
                            book = it,
                            position = row.position,
                            count = row.total,
                        )
                    }
                }
            }
        }
        .distinctUntilChanged()

    override suspend fun getCurrentlyReadingBookIdAt(position: Int): Int? = dao.getInProgressBookIdAt(
        statusCode = UserBookStatus.CURRENTLY_READING.code,
        position = position,
    )

    override fun observeShelfPage(
        shelf: BookShelf,
        query: ShelfQuery,
        deadlines: Flow<Map<Int, BookDeadline>>,
    ): Flow<PagingData<ShelfBook>> = pagedShelfBooks(deadlines = deadlines) { deadlinesByBookId ->
        dao.shelfBooksPagingSource(
            shelf = shelf,
            query = query,
            deadlines = deadlinesByBookId,
        )
    }

    private fun pagedShelfBooks(
        deadlines: Flow<Map<Int, BookDeadline>>,
        pagingSource: (Map<Int, BookDeadline>) -> PagingSource<Int, ShelfBookFull>,
    ): Flow<PagingData<ShelfBook>> = channelFlow {
        val currentDeadlines = deadlines.stateIn(scope = this)
        val initialDeadlines = currentDeadlines.value
        // Invalidate on a deadline change instead of creating a new Pager, so the shelf keeps its scroll position.
        val pagingSources = InvalidatingPagingSourceFactory { pagingSource(currentDeadlines.value) }

        launch {
            currentDeadlines
                .dropWhile { it == initialDeadlines }
                .collect { pagingSources.invalidate() }
        }

        Pager(
            config = libraryPagingConfig,
            pagingSourceFactory = pagingSources,
        ).flow.collect { page ->
            send(page.map { row -> row.toModel(deadline = currentDeadlines.value[row.book.book.id]) })
        }
    }

    override fun observeShelfStats(
        shelf: BookShelf,
        query: ShelfQuery,
    ): Flow<ShelfStats> = dao.observeShelfStats(
        shelf = shelf,
        query = query,
    ).distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeShelfFacets(
        shelf: BookShelf,
        deadlines: Flow<Map<Int, BookDeadline>>,
    ): Flow<ShelfFacets> = deadlines
        .map { it.keys }
        .distinctUntilChanged()
        .flatMapLatest { deadlineBookIds ->
            dao.observeShelfFacets(
                shelf = shelf,
                deadlineBookIds = deadlineBookIds,
            )
        }
        .distinctUntilChanged()

    override suspend fun applyShelfManualOrderRange(
        shelf: BookShelf.Status,
        query: ShelfQuery,
        deadlines: Map<Int, BookDeadline>,
        startPosition: Int,
        orderedBookIds: List<Int>,
    ) {
        dao.applyShelfManualOrderRange(
            status = shelf,
            query = query,
            deadlines = deadlines,
            startPosition = startPosition,
            orderedBookIds = orderedBookIds,
        )
    }

    override suspend fun cacheBook(book: Book) {
        deleteStaleCovers(dao.cacheBook(book = book))
    }

    override suspend fun getBookById(id: Int): Book? {
        return dao.getBookById(id = id)?.toModel()
    }

    override suspend fun getBooksByUserBookIds(ids: Collection<Int>): List<Book> {
        return dao.getBooksByUserBookIds(userBookIds = ids).map { it.toModel() }
    }

    override suspend fun cacheBooks(books: List<Book>) {
        deleteStaleCovers(dao.cacheBooks(books = books))
    }

    override suspend fun removeUserBooksById(ids: List<Int>) {
        val bookIds = ids.mapNotNull { dao.getBookIdByUserBookId(userBookId = it) }

        val pathsToDelete = bookIds.flatMap { bookId ->
            dao.getEditionImageRefsByBookId(bookId = bookId).mapNotNull { it.localImagePath }
        }

        dao.deleteUserBooksByIds(ids)

        if (bookIds.isNotEmpty()) {
            dao.deleteShelfManualOrderForBookIds(bookIds = bookIds)
        }

        pathsToDelete.forEach { editionImageStorage.delete(path = it) }
    }

    override suspend fun removeAllBooks() {
        val pathsToDelete = dao.getAllEditionImageRefs().mapNotNull { it.localImagePath }

        dao.deleteAllLocalData()

        pathsToDelete.forEach { editionImageStorage.delete(path = it) }
    }

    private fun deleteStaleCovers(stalePaths: List<String>) {
        stalePaths.forEach { editionImageStorage.delete(path = it) }
    }

    override suspend fun deleteOrphanBooks() {
        dao.deleteOrphanBooks()
    }

    override suspend fun redirectBookId(
        oldId: Int,
        newId: Int,
    ) {
        dao.redirectBookId(
            oldId = oldId,
            newId = newId,
        )
    }

    /**
     * Maps each emission to models, reusing the previous [Book] instance for every row whose
     * entity is unchanged. Downstream `distinctUntilChanged` comparisons then short-circuit on
     * identity instead of walking every field of every book. The previous-emission state is
     * created per collection, so subscribers never share it.
     */
    private fun Flow<List<BookFullEntity>>.toModelsReusingUnchanged(): Flow<List<Book>> {
        val upstream = this

        return flow {
            var previous: Map<Int, Pair<BookFullEntity, Book>> = emptyMap()

            upstream.collect { entities ->
                val next = HashMap<Int, Pair<BookFullEntity, Book>>(entities.size)

                val models = entities.map { entity ->
                    val id = entity.book.id
                    val prior = previous[id]

                    val model = if (prior != null && prior.first == entity) {
                        prior.second
                    } else {
                        entity.toModel()
                    }

                    next[id] = entity to model
                    model
                }

                previous = next
                emit(models)
            }
        }.flowOn(appDispatchers.default)
    }
}

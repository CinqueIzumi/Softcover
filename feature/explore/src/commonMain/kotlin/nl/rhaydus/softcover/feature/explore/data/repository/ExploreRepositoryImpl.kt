package nl.rhaydus.softcover.feature.explore.data.repository

import androidx.paging.PagingData
import androidx.paging.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.util.SessionValueCache
import nl.rhaydus.softcover.core.domain.util.getOrPut
import nl.rhaydus.softcover.feature.explore.data.datasource.DismissedContinueSeriesLocalDataSource
import nl.rhaydus.softcover.feature.explore.data.datasource.SearchLocalDataSource
import nl.rhaydus.softcover.feature.explore.data.datasource.SearchRemoteDataSource
import nl.rhaydus.softcover.feature.explore.data.mapper.toDomain
import nl.rhaydus.softcover.feature.explore.data.mapper.toEntity
import nl.rhaydus.softcover.feature.explore.data.model.GenrePage
import nl.rhaydus.softcover.feature.explore.domain.model.DismissedSeries
import nl.rhaydus.softcover.feature.explore.domain.model.DismissedSeriesBook
import nl.rhaydus.softcover.feature.explore.domain.model.ExploreSortMode
import nl.rhaydus.softcover.feature.explore.domain.model.MoodTag
import nl.rhaydus.softcover.feature.explore.domain.model.SeriesContinuationSeed
import nl.rhaydus.softcover.feature.explore.domain.model.SeriesSuggestion
import nl.rhaydus.softcover.feature.explore.domain.repository.ExploreRepository

// Matches the mood grid's fixed 2x2 tile layout (explore-3a spec).
private const val MOOD_TAGS_LIMIT = 4

internal class ExploreRepositoryImpl(
    private val searchRemoteDataSource: SearchRemoteDataSource,
    private val searchLocalDataSource: SearchLocalDataSource,
    private val dismissedContinueSeriesLocalDataSource: DismissedContinueSeriesLocalDataSource,
) : ExploreRepository {
    // Owned here, not injected: which source answers a read is this class's decision, and the
    // primitive has no dependencies of its own, so a Koin binding plus a qualifier would only route a
    // singleton into the singleton that already owns it. Three separate instances rather than one
    // shared cache because the values are unrelated and only the genre one is keyed.
    private val featuredUpcomingReleaseCache = SessionValueCache<Unit, Book?>()
    private val moodTagsCache = SessionValueCache<Unit, List<MoodTag>>()
    private val booksByGenreCache = SessionValueCache<GenrePage, List<Book>>()

    override val previousSearchQueries: Flow<List<String>> =
        searchLocalDataSource.previousSearchQueries

    override val queriedBooks: Flow<List<Book>> = searchRemoteDataSource.queriedBooks

    override val queriedBooksHasMore: Flow<Boolean> = searchRemoteDataSource.queriedBooksHasMore

    override val dismissedContinueSeriesBooks: Flow<PagingData<DismissedSeriesBook>> =
        dismissedContinueSeriesLocalDataSource.dismissedBooks.map { page -> page.map { it.toDomain() } }

    override val dismissedContinueSeries: Flow<PagingData<DismissedSeries>> =
        dismissedContinueSeriesLocalDataSource.dismissedSeries.map { page -> page.map { it.toDomain() } }

    override val dismissedContinueSeriesBooksCount: Flow<Int> =
        dismissedContinueSeriesLocalDataSource.dismissedBooksCount

    override val dismissedContinueSeriesCount: Flow<Int> =
        dismissedContinueSeriesLocalDataSource.dismissedSeriesCount

    override fun observeContinueSeriesSeeds(limit: Int): Flow<List<SeriesContinuationSeed>> =
        dismissedContinueSeriesLocalDataSource.observeContinueSeriesSeeds(limit = limit).map { rows ->
            rows.map { it.toDomain() }
        }

    override fun observeDismissedContinueSeriesBookIdsAmong(bookIds: Collection<Int>): Flow<Set<Int>> =
        dismissedContinueSeriesLocalDataSource.observeDismissedBookIdsAmong(bookIds = bookIds)

    override fun observeDismissedContinueSeriesIdsAmong(seriesIds: Collection<Int>): Flow<Set<Int>> =
        dismissedContinueSeriesLocalDataSource.observeDismissedSeriesIdsAmong(seriesIds = seriesIds)

    override suspend fun getDismissedContinueSeriesBooksMissingMetadata(limit: Int): List<DismissedSeriesBook> =
        dismissedContinueSeriesLocalDataSource.getBooksMissingMetadata(limit = limit).map { it.toDomain() }

    override suspend fun getDismissedContinueSeriesMissingMetadata(limit: Int): List<DismissedSeries> =
        dismissedContinueSeriesLocalDataSource.getSeriesMissingMetadata(limit = limit).map { it.toDomain() }

    override suspend fun fetchNextInSeries(
        seriesId: Int,
        afterPosition: Double,
    ): Book? = searchRemoteDataSource.fetchNextInSeries(
        seriesId = seriesId,
        afterPosition = afterPosition,
    )

    override suspend fun fetchNextBooksInSeries(seeds: List<SeriesContinuationSeed>): List<SeriesSuggestion> =
        searchRemoteDataSource.fetchNextBooksInSeries(seeds = seeds)

    override suspend fun searchForName(
        name: String,
        userId: Int,
        sortMode: ExploreSortMode,
        page: Int,
    ) {
        searchRemoteDataSource.searchForName(
            name = name,
            userId = userId,
            sortMode = sortMode,
            page = page,
        )
    }

    override suspend fun fetchFeaturedUpcomingRelease(): Book? = featuredUpcomingReleaseCache.getOrPut {
        searchRemoteDataSource.fetchFeaturedUpcomingRelease()
    }

    override suspend fun fetchBooksByGenre(
        genre: String,
        limit: Int,
        offset: Int,
    ): List<Book> = booksByGenreCache.getOrPut(
        key = GenrePage(
            genre = genre,
            offset = offset,
        ),
    ) {
        searchRemoteDataSource.fetchBooksByGenre(
            genre = genre,
            limit = limit,
            offset = offset,
        )
    }

    override suspend fun peekBooksByGenre(genre: String): List<Book>? = booksByGenreCache.peek(
        key = GenrePage(
            genre = genre,
            offset = 0,
        ),
    )

    override suspend fun fetchMoodTags(): List<MoodTag> = moodTagsCache.getOrPut {
        searchRemoteDataSource.fetchMoodTags(limit = MOOD_TAGS_LIMIT)
    }

    override suspend fun searchByMood(
        mood: MoodTag,
        page: Int,
    ) {
        searchRemoteDataSource.searchByMood(
            mood = mood,
            page = page,
        )
    }

    override suspend fun clearSearchResults() {
        searchRemoteDataSource.clearSearchResults()
    }

    override suspend fun saveSearchQuery(name: String) {
        searchLocalDataSource.saveSearchQuery(name = name)
    }

    override suspend fun removeSearchQuery(name: String) {
        searchLocalDataSource.removeSearchQuery(name = name)
    }

    override suspend fun removeAllSearchQueries() {
        searchLocalDataSource.removeAllSearchQueries()
    }

    override suspend fun dismissContinueSeriesBook(book: DismissedSeriesBook) {
        dismissedContinueSeriesLocalDataSource.dismissBook(entity = book.toEntity())
    }

    override suspend fun dismissContinueSeries(
        seriesId: Int,
        seriesName: String?,
        coverUrl: String?,
        authorText: String?,
        bookCount: Int?,
    ) {
        dismissedContinueSeriesLocalDataSource.dismissSeries(
            seriesId = seriesId,
            seriesName = seriesName,
            coverUrl = coverUrl,
            authorText = authorText,
            bookCount = bookCount,
        )
    }

    override suspend fun undoContinueSeriesBookDismissal(bookId: Int) {
        dismissedContinueSeriesLocalDataSource.undoBookDismissal(bookId = bookId)
    }

    override suspend fun undoContinueSeriesDismissal(seriesId: Int) {
        dismissedContinueSeriesLocalDataSource.undoSeriesDismissal(seriesId = seriesId)
    }
}

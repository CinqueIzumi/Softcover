package nl.rhaydus.softcover.feature.explore.data.datasource

import androidx.paging.Pager
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.database.dao.DismissedContinueSeriesDao
import nl.rhaydus.softcover.core.database.model.ContinueSeriesSeedRow
import nl.rhaydus.softcover.core.database.model.DismissedContinueSeriesBookEntity
import nl.rhaydus.softcover.core.database.model.DismissedContinueSeriesEntity
import nl.rhaydus.softcover.core.database.paging.libraryPagingConfig
import nl.rhaydus.softcover.core.domain.model.BookStatus

internal interface DismissedContinueSeriesLocalDataSource {
    val dismissedBooks: Flow<PagingData<DismissedContinueSeriesBookEntity>>
    val dismissedSeries: Flow<PagingData<DismissedContinueSeriesEntity>>
    val dismissedBooksCount: Flow<Int>
    val dismissedSeriesCount: Flow<Int>

    fun observeContinueSeriesSeeds(limit: Int): Flow<List<ContinueSeriesSeedRow>>

    fun observeDismissedBookIdsAmong(bookIds: Collection<Int>): Flow<Set<Int>>

    fun observeDismissedSeriesIdsAmong(seriesIds: Collection<Int>): Flow<Set<Int>>

    suspend fun getBooksMissingMetadata(limit: Int): List<DismissedContinueSeriesBookEntity>

    suspend fun getSeriesMissingMetadata(limit: Int): List<DismissedContinueSeriesEntity>

    suspend fun dismissBook(entity: DismissedContinueSeriesBookEntity)

    suspend fun dismissSeries(
        seriesId: Int,
        seriesName: String?,
        coverUrl: String?,
        authorText: String?,
        bookCount: Int?,
    )

    suspend fun undoBookDismissal(bookId: Int)

    suspend fun undoSeriesDismissal(seriesId: Int)
}

internal class DismissedContinueSeriesLocalDataSourceImpl(
    private val dao: DismissedContinueSeriesDao,
) : DismissedContinueSeriesLocalDataSource {
    override val dismissedBooks: Flow<PagingData<DismissedContinueSeriesBookEntity>> =
        Pager(config = libraryPagingConfig) { dao.dismissedBooksPagingSource() }.flow

    override val dismissedSeries: Flow<PagingData<DismissedContinueSeriesEntity>> =
        Pager(config = libraryPagingConfig) { dao.dismissedSeriesPagingSource() }.flow

    override val dismissedBooksCount: Flow<Int> = dao.observeDismissedBooksCount().distinctUntilChanged()

    override val dismissedSeriesCount: Flow<Int> = dao.observeDismissedSeriesCount().distinctUntilChanged()

    override fun observeContinueSeriesSeeds(limit: Int): Flow<List<ContinueSeriesSeedRow>> = dao
        .observeContinueSeriesSeeds(
            progressedStatusCodes = PROGRESSED_STATUSES.map { it.code },
            didNotFinishStatusCode = BookStatus.DidNotFinish.code,
            limit = limit,
        )
        .distinctUntilChanged()

    override fun observeDismissedBookIdsAmong(bookIds: Collection<Int>): Flow<Set<Int>> = dao
        .observeDismissedBookIdsAmong(bookIds = bookIds.distinct())
        .map { ids -> ids.toSet() }
        .distinctUntilChanged()

    override fun observeDismissedSeriesIdsAmong(seriesIds: Collection<Int>): Flow<Set<Int>> = dao
        .observeDismissedSeriesIdsAmong(seriesIds = seriesIds.distinct())
        .map { ids -> ids.toSet() }
        .distinctUntilChanged()

    override suspend fun getBooksMissingMetadata(limit: Int): List<DismissedContinueSeriesBookEntity> =
        dao.getBooksMissingMetadata(limit = limit)

    override suspend fun getSeriesMissingMetadata(limit: Int): List<DismissedContinueSeriesEntity> =
        dao.getSeriesMissingMetadata(limit = limit)

    override suspend fun dismissBook(entity: DismissedContinueSeriesBookEntity) {
        dao.dismissBook(entity = entity)
    }

    override suspend fun dismissSeries(
        seriesId: Int,
        seriesName: String?,
        coverUrl: String?,
        authorText: String?,
        bookCount: Int?,
    ) {
        dao.dismissSeries(
            DismissedContinueSeriesEntity(
                seriesId = seriesId,
                seriesName = seriesName,
                coverUrl = coverUrl,
                authorText = authorText,
                bookCount = bookCount,
            ),
        )
    }

    override suspend fun undoBookDismissal(bookId: Int) {
        dao.undoBookDismissal(bookId = bookId)
    }

    override suspend fun undoSeriesDismissal(seriesId: Int) {
        dao.undoSeriesDismissal(seriesId = seriesId)
    }
}

private val PROGRESSED_STATUSES = listOf(
    BookStatus.Reading,
    BookStatus.Paused,
    BookStatus.Read,
)

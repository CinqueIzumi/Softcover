package nl.rhaydus.softcover.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.model.ContinueSeriesSeedRow
import nl.rhaydus.softcover.core.database.model.DismissedContinueSeriesBookEntity
import nl.rhaydus.softcover.core.database.model.DismissedContinueSeriesEntity

@Dao
interface DismissedContinueSeriesDao {
    @Query(
        """
            SELECT seriesId, MAX(maxReadPosition, COALESCE(dismissedFloor, maxReadPosition)) AS afterPosition
            FROM (
                SELECT
                    s.id AS seriesId,
                    s.amountOfBooks AS amountOfBooks,
                    MAX(
                        CAST(
                            SUBSTR(m.positions, LENGTH(RTRIM(m.positions, REPLACE(m.positions, ',', ''))) + 1)
                            AS REAL
                        )
                    ) AS maxReadPosition,
                    MAX(ub.lastReadDate) AS lastReadDate,
                    (
                        SELECT MAX(d.seriesPosition)
                        FROM dismissed_continue_series_books d
                        WHERE d.seriesId = s.id
                    ) AS dismissedFloor
                FROM user_books ub
                INNER JOIN book_series_membership m ON m.bookId = ub.bookId
                INNER JOIN book_series s ON s.id = m.seriesId
                WHERE ub.statusCode IN (:progressedStatusCodes)
                  AND m.positions != ''
                  AND s.id NOT IN (SELECT seriesId FROM dismissed_continue_series)
                  AND NOT EXISTS (
                      SELECT 1
                      FROM user_books dnf
                      INNER JOIN book_series_membership dm ON dm.bookId = dnf.bookId
                      WHERE dm.seriesId = s.id AND dnf.statusCode = :didNotFinishStatusCode
                  )
                GROUP BY s.id
            )
            WHERE MAX(maxReadPosition, COALESCE(dismissedFloor, maxReadPosition)) < amountOfBooks
            ORDER BY COALESCE(lastReadDate, '') DESC, seriesId ASC
            LIMIT :limit
            """,
    )
    fun observeContinueSeriesSeeds(
        progressedStatusCodes: List<Int>,
        didNotFinishStatusCode: Int,
        limit: Int,
    ): Flow<List<ContinueSeriesSeedRow>>

    @Query("SELECT bookId FROM dismissed_continue_series_books WHERE bookId IN (:bookIds)")
    fun observeDismissedBookIdsAmong(bookIds: List<Int>): Flow<List<Int>>

    @Query("SELECT seriesId FROM dismissed_continue_series WHERE seriesId IN (:seriesIds)")
    fun observeDismissedSeriesIdsAmong(seriesIds: List<Int>): Flow<List<Int>>

    @Query(
        """
            SELECT * FROM dismissed_continue_series_books
            WHERE bookTitle IS NULL OR seriesPosition IS NULL
            LIMIT :limit
            """,
    )
    suspend fun getBooksMissingMetadata(limit: Int): List<DismissedContinueSeriesBookEntity>

    @Query(
        """
            SELECT * FROM dismissed_continue_series
            WHERE seriesName IS NULL OR authorText IS NULL OR bookCount IS NULL
            LIMIT :limit
            """,
    )
    suspend fun getSeriesMissingMetadata(limit: Int): List<DismissedContinueSeriesEntity>

    @Query("SELECT * FROM dismissed_continue_series_books ORDER BY bookId")
    fun dismissedBooksPagingSource(): PagingSource<Int, DismissedContinueSeriesBookEntity>

    @Query("SELECT * FROM dismissed_continue_series ORDER BY seriesId")
    fun dismissedSeriesPagingSource(): PagingSource<Int, DismissedContinueSeriesEntity>

    @Query("SELECT COUNT(*) FROM dismissed_continue_series_books")
    fun observeDismissedBooksCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM dismissed_continue_series")
    fun observeDismissedSeriesCount(): Flow<Int>

    @Upsert
    suspend fun dismissBook(entity: DismissedContinueSeriesBookEntity)

    @Upsert
    suspend fun dismissSeries(entity: DismissedContinueSeriesEntity)

    @Query("DELETE FROM dismissed_continue_series_books WHERE bookId = :bookId")
    suspend fun undoBookDismissal(bookId: Int)

    @Query("DELETE FROM dismissed_continue_series WHERE seriesId = :seriesId")
    suspend fun undoSeriesDismissal(seriesId: Int)
}

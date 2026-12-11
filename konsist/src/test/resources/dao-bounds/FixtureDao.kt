package fixture

@Dao
interface FixtureDao {
    @Query("SELECT * FROM books")
    fun unbounded(): Flow<List<BookEntity>>

    @RawQuery
    fun unboundedRaw(query: RoomRawQuery): Flow<List<Int>>

    @Query(
        """
        SELECT b.id FROM books b
        WHERE b.editionId = (SELECT id FROM book_editions LIMIT 1)
        """,
    )
    fun innerLimitOnly(): List<Int>

    @Query("SELECT id FROM user_books WHERE statusCode IN (:statusCodes)")
    fun byStatuses(statusCodes: List<Int>): List<Int>

    @Query("SELECT * FROM books")
    fun allowlisted(): List<BookEntity>

    @Query(
        """
        SELECT * FROM books
        ORDER BY title
        LIMIT :limit
        """,
    )
    fun limited(limit: Int): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id IN (:ids)")
    fun byIds(ids: List<Int>): List<BookEntity>

    @Query("SELECT * FROM books")
    fun paged(): PagingSource<Int, BookEntity>

    @Query("SELECT COUNT(*) FROM books")
    fun count(): Flow<Int>

    @Insert
    suspend fun insertAll(books: List<BookEntity>)
}

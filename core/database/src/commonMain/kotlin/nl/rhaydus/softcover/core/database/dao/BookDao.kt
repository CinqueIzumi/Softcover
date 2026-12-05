package nl.rhaydus.softcover.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomRawQuery
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.common.AppLog
import nl.rhaydus.softcover.core.database.mapper.planEditionCaching
import nl.rhaydus.softcover.core.database.mapper.toBookAuthorRefs
import nl.rhaydus.softcover.core.database.mapper.toEditionAuthorRefs
import nl.rhaydus.softcover.core.database.mapper.toEntity
import nl.rhaydus.softcover.core.database.mapper.toSeriesMembershipEntities
import nl.rhaydus.softcover.core.database.model.AuthorEntity
import nl.rhaydus.softcover.core.database.model.BookAuthorCrossRef
import nl.rhaydus.softcover.core.database.model.BookDeadlineEntity
import nl.rhaydus.softcover.core.database.model.BookEditionEntity
import nl.rhaydus.softcover.core.database.model.BookEntity
import nl.rhaydus.softcover.core.database.model.BookFullEntity
import nl.rhaydus.softcover.core.database.model.BookListEntity
import nl.rhaydus.softcover.core.database.model.BookListWithBooks
import nl.rhaydus.softcover.core.database.model.BookSeriesEntity
import nl.rhaydus.softcover.core.database.model.BookSeriesMembershipEntity
import nl.rhaydus.softcover.core.database.model.BookTagCrossRef
import nl.rhaydus.softcover.core.database.model.EditionAuthorCrossRef
import nl.rhaydus.softcover.core.database.model.EditionImageRef
import nl.rhaydus.softcover.core.database.model.ListBookEntity
import nl.rhaydus.softcover.core.database.model.ListBookFull
import nl.rhaydus.softcover.core.database.model.ListBookPositionRow
import nl.rhaydus.softcover.core.database.model.ListSignatureRow
import nl.rhaydus.softcover.core.database.model.RankedBookEntity
import nl.rhaydus.softcover.core.database.model.RankedListMetaEntity
import nl.rhaydus.softcover.core.database.model.ReadingJournalEntity
import nl.rhaydus.softcover.core.database.model.ShelfManualOrderEntity
import nl.rhaydus.softcover.core.database.model.TagEntity
import nl.rhaydus.softcover.core.database.model.UserBookEntity
import nl.rhaydus.softcover.core.database.model.UserBookReadEntity
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.domain.model.BookList
import nl.rhaydus.softcover.core.domain.model.ListBook

// Room aggregates every book/edition/list/journal query onto one DAO, so the function count is
// inherently high and keeps growing. Suppressed rather than gated — but this is a signal the DAO
// should eventually be split into smaller, area-scoped DAOs.
@Suppress("TooManyFunctions")
@Dao
interface BookDao {
    // region Data fetchers
    @Transaction
    @Query(
        """
            SELECT b.*
            FROM books b
            LEFT JOIN user_books ub ON ub.bookId = b.id
            LEFT JOIN (
                SELECT userBookId, MAX(actionAt) AS latestActivity
                FROM reading_journals
                GROUP BY userBookId
            ) rj ON ub.id = rj.userBookId
            WHERE ub.id IS NOT NULL OR b.id IN (SELECT bookId FROM list_books)
            ORDER BY
                (rj.latestActivity IS NULL) ASC,
                rj.latestActivity DESC,
                (ub.createdAt IS NULL) ASC,
                ub.createdAt DESC,
                ub.id DESC
            """,
    )
    fun observeBooks(): Flow<List<BookFullEntity>>

    @Transaction
    @Query("SELECT * FROM books WHERE id = :id LIMIT 1")
    fun observeBookById(id: Int): Flow<BookFullEntity?>

    @Transaction
    @Query("SELECT * FROM books WHERE id IN (:ids)")
    fun observeBooksByIds(ids: List<Int>): Flow<List<BookFullEntity>>

    /**
     * Dynamic-sort variant used by the library screen. The caller composes a SELECT against
     * `books` (and joins `user_books`) and supplies the ORDER BY fragment — see
     * `nl.rhaydus.softcover.core.book.data.sort.toOrderByFragment`. The observedEntities
     * list covers every table the supported ORDER BY fragments reach into via subquery so
     * Room re-emits whenever any of them changes.
     */
    @Transaction
    @RawQuery(
        observedEntities = [
            BookEntity::class,
            UserBookEntity::class,
            UserBookReadEntity::class,
            ReadingJournalEntity::class,
            BookEditionEntity::class,
            AuthorEntity::class,
            BookAuthorCrossRef::class,
            EditionAuthorCrossRef::class,
            BookSeriesEntity::class,
            BookSeriesMembershipEntity::class,
            BookDeadlineEntity::class,
            TagEntity::class,
            BookTagCrossRef::class,
            ShelfManualOrderEntity::class,
            ListBookEntity::class,
        ],
    )
    fun observeBooksRaw(query: RoomRawQuery): Flow<List<BookFullEntity>>

    @Transaction
    @Query("SELECT * FROM books WHERE id = :id LIMIT 1")
    suspend fun getBookById(id: Int): BookFullEntity?

    @Transaction
    @Query("SELECT * FROM book_lists")
    fun observeBookLists(): Flow<List<BookListWithBooks>>

    @Query("SELECT id, signature FROM book_lists")
    suspend fun getCachedListSignatures(): List<ListSignatureRow>

    /**
     * Sorts user_books matching [statusCode] by the most recent
     * reading_journals.actionAt whose event is in [events], descending.
     *
     * Books without any matching journal event fall to the bottom, ordered by
     * ub.id DESC as a stable tiebreaker. This can happen when the server
     * never emitted the expected status event for a record.
     */
    @Transaction
    @Query(
        """
                SELECT b.*
                FROM books b

                INNER JOIN user_books ub
                    ON ub.bookId = b.id

                LEFT JOIN (
                    SELECT userBookId, MAX(actionAt) AS latestEvent
                    FROM reading_journals
                    WHERE event IN (:events)
                    GROUP BY userBookId
                ) rj
                    ON ub.id = rj.userBookId

                WHERE ub.statusCode = :statusCode

                ORDER BY
                    (rj.latestEvent IS NULL) ASC,
                    rj.latestEvent DESC,
                    ub.id DESC
            """,
    )
    fun getBooksByStatusAndEvents(
        statusCode: Int,
        events: List<String>,
    ): Flow<List<BookFullEntity>>

    @Transaction
    @Query(
        """
                SELECT b.*
                FROM books b

                INNER JOIN user_books ub
                    ON ub.bookId = b.id

                WHERE ub.statusCode = :statusCode

                ORDER BY
                    (ub.createdAt IS NULL) ASC,
                    ub.createdAt DESC,
                    ub.id DESC
            """,
    )
    fun getBooksByStatusSortedByCreatedAt(statusCode: Int): Flow<List<BookFullEntity>>

    @Transaction
    @Query(
        """
                SELECT b.*
                FROM books b

                INNER JOIN user_books ub
                    ON ub.bookId = b.id

                LEFT JOIN (
                    SELECT userBookId, MAX(finishedAt) AS latestFinishedAt
                    FROM user_book_reads
                    WHERE finishedAt IS NOT NULL
                    GROUP BY userBookId
                ) ubr
                    ON ub.id = ubr.userBookId

                LEFT JOIN (
                    SELECT userBookId, MAX(actionAt) AS latestReadFinished
                    FROM reading_journals
                    WHERE event = 'user_book_read_finished'
                    GROUP BY userBookId
                ) rj
                    ON ub.id = rj.userBookId

                WHERE ub.statusCode = :statusCode

                ORDER BY
                    (ubr.latestFinishedAt IS NULL) ASC,
                    ubr.latestFinishedAt DESC,
                    (rj.latestReadFinished IS NULL) ASC,
                    rj.latestReadFinished DESC,
                    ub.id DESC
            """,
    )
    fun getReadBooks(statusCode: Int): Flow<List<BookFullEntity>>

    @Query("SELECT id FROM user_books")
    suspend fun getAllUserBookIds(): List<Int>

    @Query("SELECT id FROM user_books WHERE fullyFetched = 0")
    suspend fun getUnfetchedUserBookIds(): List<Int>

    @Query("SELECT COUNT(*) FROM user_books WHERE fullyFetched = 0")
    fun observeUnfetchedUserBookCount(): Flow<Int>

    @Query("SELECT id FROM user_books WHERE statusCode IN (:statusCodes)")
    suspend fun getUserBookIdsByStatuses(statusCodes: List<Int>): List<Int>

    @Query("SELECT id FROM books WHERE id IN (:bookIds)")
    suspend fun getExistingBookIdsChunk(bookIds: List<Int>): List<Int>

    @Transaction
    suspend fun getExistingBookIds(bookIds: List<Int>): List<Int> = bookIds
        .chunkedForSqlite()
        .flatMap { getExistingBookIdsChunk(bookIds = it) }

    @Query("SELECT id FROM book_editions WHERE id IN (:editionIds)")
    suspend fun getExistingEditionIdsChunk(editionIds: List<Int>): List<Int>

    @Transaction
    suspend fun getExistingEditionIds(editionIds: List<Int>): List<Int> = editionIds
        .chunkedForSqlite()
        .flatMap { getExistingEditionIdsChunk(editionIds = it) }

    @Query("SELECT id FROM book_editions WHERE id IN (:editionIds) AND languageFetched = 0")
    suspend fun getEditionIdsWithoutFetchedLanguageChunk(editionIds: List<Int>): List<Int>

    @Transaction
    suspend fun getEditionIdsWithoutFetchedLanguage(editionIds: List<Int>): List<Int> = editionIds
        .chunkedForSqlite()
        .flatMap { getEditionIdsWithoutFetchedLanguageChunk(editionIds = it) }

    @Transaction
    suspend fun fillEditionLanguages(languagesById: Map<Int, String?>) {
        languagesById.forEach { (id, language) ->
            setEditionLanguage(
                id = id,
                language = language,
            )
        }
    }

    @Query("UPDATE book_editions SET language = :language, languageFetched = 1 WHERE id = :id")
    suspend fun setEditionLanguage(
        id: Int,
        language: String?,
    )

    @Query("SELECT id, localImagePath, localImageUrl FROM book_editions WHERE id IN (:editionIds)")
    suspend fun getEditionImageRefsByEditionIdsChunk(editionIds: List<Int>): List<EditionImageRef>

    @Transaction
    suspend fun getEditionImageRefsByEditionIds(editionIds: List<Int>): List<EditionImageRef> = editionIds
        .chunkedForSqlite()
        .flatMap { getEditionImageRefsByEditionIdsChunk(editionIds = it) }

    @Query("SELECT id, localImagePath, localImageUrl FROM book_editions WHERE bookId = :bookId")
    suspend fun getEditionImageRefsByBookId(bookId: Int): List<EditionImageRef>

    @Query("SELECT id, localImagePath, localImageUrl FROM book_editions")
    suspend fun getAllEditionImageRefs(): List<EditionImageRef>

    @Query("UPDATE book_editions SET localImagePath = :path, localImageUrl = :url WHERE id = :editionId")
    suspend fun updateEditionLocalImage(
        editionId: Int,
        path: String?,
        url: String?,
    )

    @Query("SELECT bookId FROM user_books WHERE id = :userBookId")
    suspend fun getBookIdByUserBookId(userBookId: Int): Int?

    @Query(
        """
            SELECT a.* 
            FROM authors a
            INNER JOIN edition_author_cross_ref ea 
            ON a.id = ea.authorId
            WHERE ea.editionId = :editionId
        """,
    )
    suspend fun getAuthorsForEdition(editionId: Int): List<AuthorEntity>

    @Transaction
    @Query(
        """
        SELECT lb.* 
        FROM list_books lb
        INNER JOIN book_lists bl ON lb.listId = bl.id
        WHERE lb.editionId = :editionId AND bl.slug = 'owned'
    """,
    )
    suspend fun getOwnedListBookByEditionId(editionId: Int): ListBookFull?

    @Query("SELECT id FROM book_lists WHERE slug = 'owned' LIMIT 1")
    suspend fun getOwnedListId(): Int?

    @Transaction
    @Query(
        """
        SELECT lb.*
        FROM list_books lb
        WHERE lb.listId = :listId AND lb.bookId = :bookId
        LIMIT 1
    """,
    )
    suspend fun getListBookByListAndBook(
        listId: Int,
        bookId: Int,
    ): ListBookFull?
    // endregion
    // region Data insertions
    /**
     * Returns the on-disk cover paths that were evicted because their edition's URL changed; the
     * caller deletes those files after the transaction. See `EditionCachePlanner.kt`.
     */
    @Transaction
    suspend fun cacheBooks(books: List<Book>): List<String> = books.flatMap { cacheBook(it) }

    /**
     * Returns the on-disk cover paths that were evicted because their edition's URL changed; the
     * caller deletes those files after the transaction. See `EditionCachePlanner.kt`.
     */
    @Transaction
    suspend fun cacheBook(book: Book): List<String> {
        val allSeries = (listOfNotNull(book.bookSeries) + book.seriesMemberships.map { it.series })
            .distinctBy { it.id }

        insertBookSeries(allSeries.map { it.toEntity() })

        insertBook(book.toEntity())

        val userBook = book.userBook

        userBook?.id?.let { userBookId ->
            insertUserBook(userBook = userBook.toEntity(bookId = book.id))

            // Manually update all journals
            deleteJournals(userBookId = userBookId)

            insertJournals(journals = userBook.journals.map { it.toEntity(userBookId = userBookId) })

            // Replace-all rather than upsert: `userBook.reads` must be the complete set, since any read missing from it is deleted.
            deleteUserBookRead(userBookId = userBookId)

            insertUserBookReads(userBookReads = userBook.reads.map { it.toEntity(userBookId = userBookId) })
        }

        // Insert editions, evicting locally-cached covers whose URL changed
        val editionPlan = planEditionCaching(
            editions = book.editions,
            existingRefs = getEditionImageRefsByEditionIds(editionIds = book.editions.map { it.id }),
        )

        insertEditions(editionPlan.entities)

        // Insert authors (deduplicated by Hardcover id; book-level authors win over edition-level ones)
        val allAuthors = (book.authors + book.editions.flatMap { it.authors })
            .distinctBy { it.id }

        insertAuthors(allAuthors.map { it.toEntity() })

        // Cross references
        clearBookAuthors(book.id)
        insertBookAuthors(book.toBookAuthorRefs())

        clearEditionAuthorsByEditionIds(editionIds = book.editions.map { it.id })
        insertEditionAuthors(book.toEditionAuthorRefs())

        if (book.tags.isNotEmpty()) {
            insertTags(
                book.tags.map {
                    TagEntity(
                        id = it.id,
                        name = it.name,
                        category = it.category.name,
                    )
                },
            )
        }

        clearBookTags(bookId = book.id)

        if (book.tags.isNotEmpty()) {
            insertBookTags(
                book.tags.map {
                    BookTagCrossRef(
                        bookId = book.id,
                        tagId = it.id,
                        count = it.count,
                    )
                },
            )
        }

        clearBookSeriesMemberships(bookId = book.id)
        insertBookSeriesMemberships(book.toSeriesMembershipEntities())

        return editionPlan.stalePaths
    }

    @Transaction
    suspend fun cacheBookLists(lists: List<BookList>) {
        lists.forEach { cacheBookList(it) }
    }

    @Transaction
    suspend fun cacheBookList(bookList: BookList) {
        clearBookList(bookListId = bookList.id)

        insertBookList(bookList.toEntity())

        val safeBooks = filterCacheableListBooks(books = bookList.books)

        val skipped = bookList.books.size - safeBooks.size

        if (skipped > 0) {
            AppLog.w(
                "cacheBookList: skipped $skipped of ${bookList.books.size} list_books " +
                    "for listId=${bookList.id} due to missing book/edition rows",
            )
        }

        safeBooks.forEach { listBook ->
            insertListBook(listBook.toEntity())
        }
    }

    @Transaction
    suspend fun cacheListBook(listBook: ListBook) {
        if (canCacheListBook(listBook = listBook).not()) {
            AppLog.w(
                "cacheListBook: skipped insert for listBookId=${listBook.listBookId} " +
                    "(bookId=${listBook.bookId}, editionId=${listBook.editionId}) — missing book/edition rows",
            )

            return
        }

        insertListBook(listBook.toEntity())
    }

    private suspend fun canCacheListBook(listBook: ListBook): Boolean {
        val hasBook = getExistingBookIds(bookIds = listOf(listBook.bookId)).isNotEmpty()
        val hasEdition = getExistingEditionIds(editionIds = listOf(listBook.editionId)).isNotEmpty()

        return hasBook && hasEdition
    }

    private suspend fun filterCacheableListBooks(books: List<ListBook>): List<ListBook> {
        if (books.isEmpty()) return books

        val cachedBookIds = getExistingBookIds(bookIds = books.map { it.bookId }.distinct()).toSet()
        val cachedEditionIds = getExistingEditionIds(editionIds = books.map { it.editionId }.distinct()).toSet()

        return books.filter { it.bookId in cachedBookIds && it.editionId in cachedEditionIds }
    }

    /**
     * Returns the on-disk cover paths that were evicted because their edition's URL changed; the
     * caller deletes those files after the transaction. See `EditionCachePlanner.kt`.
     */
    @Transaction
    suspend fun cacheEditions(editions: List<BookEdition>): List<String> {
        if (editions.isEmpty()) return emptyList()

        val plan = planEditionCaching(
            editions = editions,
            existingRefs = getEditionImageRefsByEditionIds(editionIds = editions.map { it.id }),
        )

        insertEditions(plan.entities)

        val allAuthors = editions.flatMap { it.authors }.distinctBy { it.id }

        if (allAuthors.isEmpty()) return plan.stalePaths

        insertAuthors(allAuthors.map { it.toEntity() })

        val crossRefs = editions.flatMap { edition -> edition.toEditionAuthorRefs() }
        insertEditionAuthors(crossRefs)

        return plan.stalePaths
    }

    @Upsert
    suspend fun insertBook(book: BookEntity)

    @Upsert
    suspend fun insertBookList(bookList: BookListEntity)

    @Upsert
    suspend fun insertBookSeries(series: List<BookSeriesEntity>)

    @Upsert
    suspend fun insertUserBook(userBook: UserBookEntity)

    @Upsert
    suspend fun insertUserBookRead(userBookRead: UserBookReadEntity)

    @Upsert
    suspend fun insertUserBookReads(userBookReads: List<UserBookReadEntity>)

    @Upsert
    suspend fun insertEditions(editions: List<BookEditionEntity>)

    @Upsert
    suspend fun insertListBook(listBook: ListBookEntity)

    @Upsert
    suspend fun insertAuthors(authors: List<AuthorEntity>)

    @Upsert
    suspend fun insertJournals(journals: List<ReadingJournalEntity>)

    @Upsert
    suspend fun insertBookAuthors(refs: List<BookAuthorCrossRef>)

    @Upsert
    suspend fun insertEditionAuthors(refs: List<EditionAuthorCrossRef>)

    @Upsert
    suspend fun insertTags(tags: List<TagEntity>)

    @Upsert
    suspend fun insertBookTags(refs: List<BookTagCrossRef>)

    @Upsert
    suspend fun insertBookSeriesMemberships(memberships: List<BookSeriesMembershipEntity>)
    // endregion
    // region Data removers
    @Query("DELETE FROM books")
    suspend fun deleteAllBooks()

    @Query("DELETE FROM book_lists")
    suspend fun deleteAllBookLists()

    @Query("DELETE FROM user_books")
    suspend fun deleteAllUserBooks()

    @Query("DELETE FROM user_book_reads")
    suspend fun deleteAllUserBookReads()

    @Query("DELETE FROM book_editions")
    suspend fun deleteAllBookEditions()

    @Query("DELETE FROM list_books")
    suspend fun deleteAllListBooks()

    @Query("DELETE FROM authors")
    suspend fun deleteAllAuthors()

    @Query("DELETE FROM reading_journals")
    suspend fun deleteAllReadingJournals()

    @Query("DELETE FROM book_author_cross_ref")
    suspend fun deleteAllBookAuthorCrossRefs()

    @Query("DELETE FROM edition_author_cross_ref")
    suspend fun deleteAllEditionAuthorCrossRefs()

    @Query("DELETE FROM book_series")
    suspend fun deleteAllBookSeries()

    @Query("DELETE FROM book_deadlines")
    suspend fun deleteAllBookDeadlines()

    @Query("DELETE FROM book_traits")
    suspend fun deleteAllBookTraits()

    @Query("DELETE FROM book_copies")
    suspend fun deleteAllBookCopies()

    @Query("DELETE FROM did_not_finish_reasons")
    suspend fun deleteAllDidNotFinishReasons()

    @Query("DELETE FROM book_moods")
    suspend fun deleteAllBookMoods()

    @Query("DELETE FROM mood_moments")
    suspend fun deleteAllMoodMoments()

    @Query("DELETE FROM book_recommendations")
    suspend fun deleteAllBookRecommendations()

    @Query("DELETE FROM recommenders")
    suspend fun deleteAllRecommenders()

    @Query("DELETE FROM pending_user_book_writes")
    suspend fun deleteAllPendingUserBookWrites()

    @Query("DELETE FROM pending_list_writes")
    suspend fun deleteAllPendingListWrites()

    @Query("DELETE FROM dismissed_continue_series_books")
    suspend fun deleteAllDismissedContinueSeriesBooks()

    @Query("DELETE FROM dismissed_continue_series")
    suspend fun deleteAllDismissedContinueSeries()

    @Query("DELETE FROM hidden_recommendations")
    suspend fun deleteAllHiddenRecommendations()

    @Query("DELETE FROM book_quotes")
    suspend fun deleteAllQuotes()

    @Query("DELETE FROM pending_quote_writes")
    suspend fun deleteAllPendingQuoteWrites()

    @Query("DELETE FROM reading_sessions")
    suspend fun deleteAllReadingSessions()

    @Query("DELETE FROM progress_history")
    suspend fun deleteAllProgressHistory()

    @Query("DELETE FROM book_editions WHERE bookId = :bookId")
    suspend fun deleteEditions(bookId: Int)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBook(bookId: Int)

    @Query("DELETE FROM reading_journals WHERE userBookId = :userBookId")
    suspend fun deleteJournals(userBookId: Int)

    @Query("DELETE FROM user_books WHERE bookId = :bookId")
    suspend fun deleteUserBook(bookId: Int)

    @Query("DELETE FROM user_books WHERE id = :userBookId")
    suspend fun deleteUserBookByUserBookId(userBookId: Int)

    @Query("SELECT COUNT(*) FROM list_books WHERE bookId = :bookId")
    suspend fun countListBooksForBook(bookId: Int): Int

    @Query("SELECT COUNT(*) FROM ranked_books WHERE bookId = :bookId")
    suspend fun countRankedForBook(bookId: Int): Int

    @Query("DELETE FROM ranked_books")
    suspend fun deleteAllRankedBooks()

    @Query("DELETE FROM book_user_tags")
    suspend fun deleteAllBookUserTags()

    @Query(
        """
            INSERT OR IGNORE INTO book_user_tags (bookId, category, name, spoiler)
            SELECT :newId, category, name, spoiler
            FROM book_user_tags
            WHERE bookId = :oldId
        """,
    )
    suspend fun copyBookUserTags(
        oldId: Int,
        newId: Int,
    )

    @Query("DELETE FROM book_user_tags WHERE bookId = :bookId")
    suspend fun deleteBookUserTagsForBook(bookId: Int)

    @Query("DELETE FROM ranked_books WHERE listKey = :listKey")
    suspend fun deleteRankedBooks(listKey: String)

    @Query("DELETE FROM ranked_books WHERE bookId = :bookId")
    suspend fun deleteRankedForBook(bookId: Int)

    @Query("DELETE FROM ranked_list_meta")
    suspend fun deleteAllRankedListMeta()

    @Upsert
    suspend fun upsertRankedBooks(rows: List<RankedBookEntity>)

    @Upsert
    suspend fun upsertRankedListMeta(meta: RankedListMetaEntity)

    @Query("SELECT fetchedAtEpochMillis FROM ranked_list_meta WHERE listKey = :listKey")
    fun observeRankedListFetchedAt(listKey: String): Flow<Long?>

    @Query("SELECT fetchedAtEpochMillis FROM ranked_list_meta WHERE listKey = :listKey")
    suspend fun getRankedListFetchedAt(listKey: String): Long?

    @Transaction
    @Query(
        """
        SELECT b.*
        FROM books b
        INNER JOIN ranked_books tb ON tb.bookId = b.id
        WHERE tb.listKey = :listKey
        ORDER BY tb.rank ASC
        """,
    )
    fun observeRankedBooks(listKey: String): Flow<List<BookFullEntity>>

    @Transaction
    @Query(
        """
        SELECT b.*
        FROM books b
        INNER JOIN ranked_books tb ON tb.bookId = b.id
        WHERE tb.listKey = :listKey
        ORDER BY tb.rank ASC
        """,
    )
    suspend fun getRankedBooks(listKey: String): List<BookFullEntity>

    @Query("SELECT bookId FROM ranked_books WHERE listKey = :listKey ORDER BY rank ASC")
    suspend fun getRankedBookIds(listKey: String): List<Int>

    @Query("SELECT bookId FROM user_books WHERE bookId IN (:bookIds)")
    suspend fun getBookIdsWithUserBook(bookIds: List<Int>): List<Int>

    @Query("SELECT bookId FROM user_books WHERE bookId IN (:bookIds)")
    fun observeBookIdsWithUserBook(bookIds: List<Int>): Flow<List<Int>>

    @Query(
        """
        SELECT b.id FROM books b
        WHERE b.id IN (:bookIds)
          AND b.id NOT IN (SELECT bookId FROM user_books)
          AND b.id NOT IN (SELECT bookId FROM list_books)
          AND b.id NOT IN (SELECT bookId FROM ranked_books)
        """,
    )
    suspend fun getUnreferencedBookIds(bookIds: List<Int>): List<Int>

    /**
     * Replaces only [listKey]'s list; other lists keep their rows. Ranks follow [requestedIds];
     * books returned under an id that was not requested are appended after them in [books] order.
     * Returns the evicted cover paths, as [cacheBooks] does.
     */
    @Transaction
    suspend fun replaceRankedBooks(
        listKey: String,
        requestedIds: List<Int>,
        books: List<Book>,
        fetchedAtEpochMillis: Long,
    ): List<String> {
        val previousIds = getRankedBookIds(listKey = listKey)
        val evictedPaths = cacheBooks(books = books)

        val requested = requestedIds.toSet()
        val redirectedIds = books.map { it.id }.filterNot { it in requested }.distinct()
        val candidateIds = requestedIds + redirectedIds
        val storedIds = getExistingBookIds(bookIds = candidateIds).toSet()
        val rankedIds = candidateIds.filter { it in storedIds }
        val rankedIdSet = rankedIds.toSet()

        deleteRankedBooks(listKey = listKey)

        upsertRankedBooks(
            rows = rankedIds.mapIndexed { rank, bookId ->
                RankedBookEntity(
                    listKey = listKey,
                    bookId = bookId,
                    rank = rank,
                )
            },
        )

        upsertRankedListMeta(
            meta = RankedListMetaEntity(
                listKey = listKey,
                fetchedAtEpochMillis = fetchedAtEpochMillis,
            ),
        )

        val leftRanked = previousIds.filterNot { it in rankedIdSet }

        if (leftRanked.isNotEmpty()) {
            deleteBooksWithChildren(bookIds = getUnreferencedBookIds(bookIds = leftRanked))
        }

        return evictedPaths
    }

    @Query("SELECT id FROM book_lists")
    suspend fun getAllBookListIds(): List<Int>

    @Query("DELETE FROM list_books WHERE listId IN (:listIds)")
    suspend fun deleteListBooksByListIds(listIds: List<Int>)

    @Query(
        """
        DELETE FROM list_books
        WHERE editionId = :editionId
          AND listId IN (SELECT id FROM book_lists WHERE slug = 'owned')
        """,
    )
    suspend fun deleteOwnedListBookByEditionId(editionId: Int)

    @Query("DELETE FROM list_books WHERE listBookId = :listBookId")
    suspend fun deleteListBookById(listBookId: Int)

    @Query(
        """
        DELETE FROM list_books
        WHERE listId = :listId AND bookId = :bookId AND listBookId = :listBookId
        """,
    )
    suspend fun deleteListBookByComposite(
        listId: Int,
        bookId: Int,
        listBookId: Int,
    )

    @Query("DELETE FROM book_lists WHERE id IN (:ids)")
    suspend fun deleteBookListsByIds(ids: List<Int>)

    @Query(
        """
        SELECT b.id FROM books b
        WHERE b.id NOT IN (SELECT bookId FROM user_books)
          AND b.id NOT IN (SELECT bookId FROM list_books)
          AND b.id NOT IN (SELECT bookId FROM ranked_books)
        """,
    )
    suspend fun getOrphanBookIds(): List<Int>

    @Transaction
    suspend fun syncBookListMetadata(serverListIds: Set<Int>) {
        val allIds = getAllBookListIds()
        val toRemove = allIds.filterNot { it in serverListIds }

        if (toRemove.isEmpty()) return

        deleteListBooksByListIds(listIds = toRemove)
        deleteBookListsByIds(ids = toRemove)
    }

    @Query("UPDATE user_books SET bookId = :newId WHERE bookId = :oldId")
    suspend fun redirectUserBooksBookId(
        oldId: Int,
        newId: Int,
    )

    @Query("UPDATE OR REPLACE list_books SET bookId = :newId WHERE bookId = :oldId")
    suspend fun redirectListBooksBookId(
        oldId: Int,
        newId: Int,
    )

    @Query("UPDATE OR REPLACE ranked_books SET bookId = :newId WHERE bookId = :oldId")
    suspend fun redirectRankedBooksBookId(
        oldId: Int,
        newId: Int,
    )

    @Transaction
    suspend fun redirectBookId(
        oldId: Int,
        newId: Int,
    ) {
        if (oldId == newId) return

        val newIdHasBook = getExistingBookIds(bookIds = listOf(newId)).isNotEmpty()

        // user_books, book_user_tags and ranked_books reference books(id); re-pointing at a missing row violates
        // the foreign key. A user book stays on its old id; cached ranked rows are only a cache.
        if (newIdHasBook) {
            redirectUserBooksBookId(
                oldId = oldId,
                newId = newId,
            )

            copyBookUserTags(
                oldId = oldId,
                newId = newId,
            )

            deleteBookUserTagsForBook(bookId = oldId)
        }

        redirectListBooksBookId(
            oldId = oldId,
            newId = newId,
        )

        if (newIdHasBook) {
            redirectRankedBooksBookId(
                oldId = oldId,
                newId = newId,
            )
        } else {
            deleteRankedForBook(bookId = oldId)
        }
    }

    @Transaction
    suspend fun deleteOrphanBooks() {
        deleteBooksWithChildren(bookIds = getOrphanBookIds())
    }

    @Transaction
    suspend fun deleteBooksWithChildren(bookIds: List<Int>) {
        bookIds.forEach { bookId ->
            clearBookAuthors(bookId)
            clearEditionAuthors(bookId)
            clearBookTags(bookId = bookId)
            clearBookSeriesMemberships(bookId = bookId)
            deleteEditions(bookId)
            deleteBook(bookId)
        }
    }

    @Query("DELETE FROM user_book_reads WHERE userBookId = :userBookId")
    suspend fun deleteUserBookRead(userBookId: Int)

    @Query("DELETE FROM list_books WHERE listId = :bookListId")
    suspend fun clearBookList(bookListId: Int)

    @Transaction
    suspend fun deleteUserBooksByIds(ids: List<Int>) {
        ids.forEach { id ->
            deleteAllForUserBookId(id)
        }
    }

    @Transaction
    suspend fun deleteAllForUserBookId(userBookId: Int) {
        val bookId = getBookIdByUserBookId(userBookId) ?: return

        deleteUserBookRead(userBookId)
        deleteJournals(userBookId = userBookId)
        deleteUserBookByUserBookId(userBookId)

        if (countListBooksForBook(bookId = bookId) > 0) return

        if (countRankedForBook(bookId = bookId) > 0) return

        clearBookAuthors(bookId)
        clearEditionAuthors(bookId)
        clearBookTags(bookId = bookId)
        clearBookSeriesMemberships(bookId = bookId)
        deleteEditions(bookId)
        deleteBook(bookId)
    }

    /**
     * Clears **every** table this DAO's database owns — the full local-data wipe used by logout and
     * account-switch. Cross-ref and child rows are deleted before their parents. Keep this exhaustive:
     * a new `@Entity` added to `SoftcoverDatabase` must also be cleared here.
     */
    @Transaction
    suspend fun deleteAllLocalData() {
        deleteAllListBooks()
        deleteAllUserBookReads()
        deleteAllReadingJournals()
        deleteAllBookAuthorCrossRefs()
        deleteAllEditionAuthorCrossRefs()
        deleteAllBookTagCrossRefs()
        deleteAllBookSeriesMemberships()
        deleteAllShelfManualOrder()
        deleteAllDismissedContinueSeriesBooks()
        deleteAllDismissedContinueSeries()
        deleteAllHiddenRecommendations()
        deleteAllBookDeadlines()
        deleteAllBookTraits()
        deleteAllBookCopies()
        deleteAllDidNotFinishReasons()
        deleteAllBookMoods()
        deleteAllMoodMoments()
        deleteAllBookRecommendations()
        deleteAllRecommenders()
        deleteAllPendingUserBookWrites()
        deleteAllPendingListWrites()
        deleteAllQuotes()
        deleteAllPendingQuoteWrites()
        deleteAllReadingSessions()
        deleteAllProgressHistory()
        deleteAllRankedBooks()
        deleteAllRankedListMeta()
        deleteAllBookUserTags()

        deleteAllUserBooks()
        deleteAllBookEditions()

        deleteAllBooks()
        deleteAllBookLists()
        deleteAllBookSeries()
        deleteAllAuthors()
        deleteAllTags()
    }

    @Query("DELETE FROM book_author_cross_ref WHERE bookId = :bookId")
    suspend fun clearBookAuthors(bookId: Int)

    @Query(
        """
        DELETE FROM edition_author_cross_ref
        WHERE editionId IN (
            SELECT id FROM book_editions WHERE bookId = :bookId
        )
    """,
    )
    suspend fun clearEditionAuthors(bookId: Int)

    @Query("DELETE FROM edition_author_cross_ref WHERE editionId IN (:editionIds)")
    suspend fun clearEditionAuthorsByEditionIds(editionIds: List<Int>)

    @Query("DELETE FROM book_tag_cross_ref WHERE bookId = :bookId")
    suspend fun clearBookTags(bookId: Int)

    @Query("DELETE FROM book_tag_cross_ref")
    suspend fun deleteAllBookTagCrossRefs()

    @Query("DELETE FROM book_series_membership WHERE bookId = :bookId")
    suspend fun clearBookSeriesMemberships(bookId: Int)

    @Query("DELETE FROM book_series_membership")
    suspend fun deleteAllBookSeriesMemberships()

    @Query("DELETE FROM tags")
    suspend fun deleteAllTags()
    // endregion
    @Query(
        """
        UPDATE book_lists
        SET name = :name, slug = :slug, ranked = :ranked, privacySettingId = :privacySettingId, signature = :signature
        WHERE id = :id
        """,
    )
    suspend fun updateBookListMetadata(
        id: Int,
        name: String,
        slug: String,
        ranked: Boolean,
        privacySettingId: Int,
        signature: String,
    )

    @Query("UPDATE book_lists SET ranked = :ranked WHERE id = :listId")
    suspend fun setBookListRanked(
        listId: Int,
        ranked: Boolean,
    )

    // region List book positions
    @Query(
        """
        UPDATE list_books
        SET position = NULL
        WHERE listId = :listId AND position IN (:positions)
        """,
    )
    suspend fun clearListBookPositions(
        listId: Int,
        positions: List<Int>,
    )

    @Query(
        """
        UPDATE list_books
        SET position = :position
        WHERE listBookId = :listBookId
        """,
    )
    suspend fun setListBookPosition(
        listBookId: Int,
        position: Int,
    )

    /**
     * Atomically rewrite a contiguous slice of [listId]'s positions: clears any rows currently
     * occupying [startPosition..startPosition + listBookIds.size - 1] and assigns the new
     * positions to [listBookIds] in order. Rows outside the slice are untouched — matching the
     * Hardcover web client's reorder semantics where only the dragged range is rewritten.
     */
    @Transaction
    suspend fun applyListBookPositionRange(
        listId: Int,
        startPosition: Int,
        listBookIds: List<Int>,
    ) {
        if (listBookIds.isEmpty()) return

        val positions = (startPosition until startPosition + listBookIds.size).toList()

        clearListBookPositions(
            listId = listId,
            positions = positions,
        )

        listBookIds.forEachIndexed { index, listBookId ->
            setListBookPosition(
                listBookId = listBookId,
                position = startPosition + index,
            )
        }
    }

    @Query(
        """
        SELECT listBookId, position
        FROM list_books
        WHERE listId = :listId
          AND (listBookId IN (:listBookIds) OR position IN (:positions))
        """,
    )
    suspend fun getListBookPositions(
        listId: Int,
        listBookIds: List<Int>,
        positions: List<Int>,
    ): List<ListBookPositionRow>

    @Query("UPDATE list_books SET position = :position WHERE listBookId = :listBookId")
    suspend fun setListBookPositionOrNull(
        listBookId: Int,
        position: Int?,
    )

    /** Writes each snapshotted row's position back, including rows that had none. */
    @Transaction
    suspend fun restoreListBookPositions(rows: List<ListBookPositionRow>) {
        rows.forEach { row ->
            setListBookPositionOrNull(
                listBookId = row.listBookId,
                position = row.position,
            )
        }
    }
    // endregion
    // region Shelf manual order
    @Query("SELECT * FROM shelf_manual_order WHERE statusCode = :statusCode ORDER BY position ASC")
    fun observeShelfManualOrder(statusCode: Int): Flow<List<ShelfManualOrderEntity>>

    @Upsert
    suspend fun upsertShelfManualOrder(rows: List<ShelfManualOrderEntity>)

    @Query("DELETE FROM shelf_manual_order WHERE statusCode = :statusCode AND position < :positionUpperBound")
    suspend fun deleteShelfManualOrderPrefix(
        statusCode: Int,
        positionUpperBound: Int,
    )

    @Query("DELETE FROM shelf_manual_order WHERE bookId IN (:bookIds)")
    suspend fun deleteShelfManualOrderForBookIds(bookIds: List<Int>)

    @Query("DELETE FROM shelf_manual_order")
    suspend fun deleteAllShelfManualOrder()

    /**
     * Atomically rewrite the **prefix** of the shelf's manual ordering with [prefixBookIds] —
     * positions `0..prefixBookIds.size - 1`. Positions beyond that range are left untouched, so a
     * shallow drag at the top of the shelf doesn't pin books the user never touched.
     *
     * The prefix is delete-then-upsert: any book that previously occupied a position in the
     * prefix range and is no longer present drops out (its position row is gone); any book in
     * [prefixBookIds] that previously had a position elsewhere is moved into the prefix range by
     * the upsert (PK is `statusCode, bookId`, so the old row is overwritten).
     */
    @Transaction
    suspend fun applyShelfManualOrderPrefix(
        statusCode: Int,
        prefixBookIds: List<Int>,
    ) {
        deleteShelfManualOrderPrefix(
            statusCode = statusCode,
            positionUpperBound = prefixBookIds.size,
        )

        if (prefixBookIds.isEmpty()) return

        upsertShelfManualOrder(
            rows = prefixBookIds.mapIndexed { index, bookId ->
                ShelfManualOrderEntity(
                    statusCode = statusCode,
                    bookId = bookId,
                    position = index,
                )
            },
        )
    }
    // endregion
}

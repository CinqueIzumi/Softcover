package nl.rhaydus.softcover.feature.explore.domain.usecase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookSeries
import nl.rhaydus.softcover.core.domain.model.SeriesMembership
import nl.rhaydus.softcover.core.domain.preview.PreviewData
import nl.rhaydus.softcover.feature.explore.domain.model.DismissedSeries
import nl.rhaydus.softcover.feature.explore.domain.model.DismissedSeriesBook
import nl.rhaydus.softcover.feature.explore.domain.repository.ExploreRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class EnrichDismissedContinueSeriesMetadataUseCaseTest {
    private lateinit var exploreRepository: ExploreRepository
    private lateinit var booksRepository: BooksRepository
    private lateinit var useCase: EnrichDismissedContinueSeriesMetadataUseCase

    @BeforeEach
    fun setUp() {
        exploreRepository = mockk(relaxed = true)
        booksRepository = mockk(relaxed = true)

        every {
            exploreRepository.dismissedContinueSeriesBooks
        } returns flowOf(emptyList())

        every {
            exploreRepository.dismissedContinueSeries
        } returns flowOf(emptyList())

        useCase = EnrichDismissedContinueSeriesMetadataUseCase(
            exploreRepository = exploreRepository,
            booksRepository = booksRepository,
        )
    }

    private fun dismissedBook(
        bookId: Int,
        title: String? = null,
        seriesId: Int? = null,
        seriesPosition: Double? = null,
    ): DismissedSeriesBook = DismissedSeriesBook(
        bookId = bookId,
        title = title,
        coverUrl = null,
        authorText = null,
        seriesName = null,
        seriesId = seriesId,
        seriesPosition = seriesPosition,
    )

    private fun dismissedSeries(
        seriesId: Int,
        seriesName: String? = null,
        authorText: String? = null,
        bookCount: Int? = null,
    ): DismissedSeries = DismissedSeries(
        seriesId = seriesId,
        seriesName = seriesName,
        coverUrl = null,
        authorText = authorText,
        bookCount = bookCount,
    )

    private fun bookInSeries(
        id: Int,
        seriesId: Int,
        seriesName: String = "Test Series",
    ): Book {
        val series = BookSeries(
            id = seriesId,
            name = seriesName,
            amountOfBooks = 10,
        )

        return PreviewData.baseBook.copy(
            id = id,
            title = "Book $id",
            coverUrl = "https://example.com/$id.jpg",
            bookSeries = series,
            seriesMemberships = listOf(
                SeriesMembership(
                    series = series,
                    positions = listOf(1.0),
                ),
            ),
        )
    }

    @Nested
    inner class Idempotency {
        @Test
        fun `does nothing when no book or series rows need enrichment`() = runTest {
            // ----- Arrange -----
            every {
                exploreRepository.dismissedContinueSeriesBooks
            } returns flowOf(
                listOf(
                    dismissedBook(
                        bookId = 1,
                        title = "Already enriched",
                        seriesId = 10,
                        seriesPosition = 1.0,
                    ),
                ),
            )

            every {
                exploreRepository.dismissedContinueSeries
            } returns flowOf(
                listOf(
                    dismissedSeries(
                        seriesId = 10,
                        seriesName = "Already enriched",
                        authorText = "Some Author",
                        bookCount = 5,
                    ),
                ),
            )

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify(exactly = 0) { booksRepository.fetchBookById(any()) }
            verify(exactly = 0) { booksRepository.books }

            coVerify(exactly = 0) {
                exploreRepository.fetchNextInSeries(
                    any(),
                    any(),
                )
            }

            coVerify(exactly = 0) { exploreRepository.dismissContinueSeriesBook(any()) }

            coVerify(exactly = 0) {
                exploreRepository.dismissContinueSeries(
                    any(),
                    any(),
                    any(),
                    any(),
                    any(),
                )
            }
        }

        @Test
        fun `only rows with null metadata are resolved, already-populated rows are skipped`() = runTest {
            // ----- Arrange -----
            val needsEnrichment = dismissedBook(
                bookId = 1,
                title = null,
            )

            val alreadyEnriched = dismissedBook(
                bookId = 2,
                title = "Foundation",
                seriesId = 20,
                seriesPosition = 3.0,
            )

            every {
                exploreRepository.dismissedContinueSeriesBooks
            } returns flowOf(listOf(needsEnrichment, alreadyEnriched))

            val fetched = bookInSeries(
                id = 1,
                seriesId = 100,
            )

            coEvery {
                booksRepository.fetchBookById(id = 1)
            } returns fetched

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify(exactly = 1) { booksRepository.fetchBookById(id = 1) }
            coVerify(exactly = 0) { booksRepository.fetchBookById(id = 2) }
        }

        @Test
        fun `a series row with a seriesName but null authorText or bookCount is still resolved`() = runTest {
            // ----- Arrange -----
            val needsEnrichment = dismissedSeries(
                seriesId = 10,
                seriesName = "Foundation",
                authorText = null,
                bookCount = null,
            )

            val alreadyEnriched = dismissedSeries(
                seriesId = 20,
                seriesName = "Dune Saga",
                authorText = "Frank Herbert",
                bookCount = 6,
            )

            every {
                exploreRepository.dismissedContinueSeries
            } returns flowOf(listOf(needsEnrichment, alreadyEnriched))

            val seed = bookInSeries(
                id = 1,
                seriesId = 10,
                seriesName = "Foundation",
            )

            every {
                booksRepository.books
            } returns flowOf(listOf(seed))

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify {
                exploreRepository.dismissContinueSeries(
                    seriesId = 10,
                    seriesName = "Foundation",
                    coverUrl = seed.coverUrl,
                    authorText = seed.authorString,
                    bookCount = seed.bookSeries?.amountOfBooks,
                )
            }

            coVerify(exactly = 0) {
                exploreRepository.fetchNextInSeries(
                    seriesId = 20,
                    afterPosition = any(),
                )
            }
        }
    }

    @Nested
    inner class BookResolution {
        @Test
        fun `resolves a book row via booksRepository fetchBookById and writes metadata back`() = runTest {
            // ----- Arrange -----
            every {
                exploreRepository.dismissedContinueSeriesBooks
            } returns flowOf(
                listOf(
                    dismissedBook(
                        bookId = 42,
                        title = null,
                    ),
                ),
            )

            val fetched = PreviewData.baseBook.copy(
                id = 42,
                title = "Dune",
                coverUrl = "https://example.com/dune.jpg",
                bookSeries = BookSeries(
                    id = 5,
                    name = "Dune Saga",
                    amountOfBooks = 6,
                ),
                positionsInSeries = listOf(1.0),
                seriesMemberships = listOf(
                    SeriesMembership(
                        series = BookSeries(
                            id = 5,
                            name = "Dune Saga",
                            amountOfBooks = 6,
                        ),
                        positions = listOf(1.0),
                    ),
                ),
            )

            coEvery {
                booksRepository.fetchBookById(id = 42)
            } returns fetched

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify {
                exploreRepository.dismissContinueSeriesBook(
                    book = DismissedSeriesBook(
                        bookId = 42,
                        title = "Dune",
                        coverUrl = "https://example.com/dune.jpg",
                        authorText = fetched.authorString,
                        seriesName = "Dune Saga",
                        seriesId = 5,
                        seriesPosition = 1.0,
                    ),
                )
            }
        }

        @Test
        fun `re-enriches a row that has a title but is still missing a series position`() = runTest {
            // ----- Arrange -----
            every {
                exploreRepository.dismissedContinueSeriesBooks
            } returns flowOf(
                listOf(
                    dismissedBook(
                        bookId = 77,
                        title = "Already Has Title",
                        seriesId = null,
                        seriesPosition = null,
                    ),
                ),
            )

            val fetched = PreviewData.baseBook.copy(
                id = 77,
                title = "Already Has Title",
                coverUrl = "https://example.com/77.jpg",
                bookSeries = BookSeries(
                    id = 9,
                    name = "Omnibus Series",
                    amountOfBooks = 3,
                ),
                positionsInSeries = listOf(1.0, 2.0),
                seriesMemberships = listOf(
                    SeriesMembership(
                        series = BookSeries(
                            id = 9,
                            name = "Omnibus Series",
                            amountOfBooks = 3,
                        ),
                        positions = listOf(1.0, 2.0),
                    ),
                ),
            )

            coEvery {
                booksRepository.fetchBookById(id = 77)
            } returns fetched

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify {
                exploreRepository.dismissContinueSeriesBook(
                    book = DismissedSeriesBook(
                        bookId = 77,
                        title = "Already Has Title",
                        coverUrl = "https://example.com/77.jpg",
                        authorText = fetched.authorString,
                        seriesName = "Omnibus Series",
                        seriesId = 9,
                        seriesPosition = 2.0,
                    ),
                )
            }
        }
    }

    @Nested
    inner class NonDisplaySeries {
        private val tintin = BookSeries(
            id = 10,
            name = "Tintin",
            amountOfBooks = 24,
        )

        private val radioPlays = BookSeries(
            id = 20,
            name = "Hörspiele",
            amountOfBooks = 40,
        )

        private val bookInBothSeries = PreviewData.baseBook.copy(
            id = 5,
            title = "The Calculus Affair",
            coverUrl = "https://example.com/5.jpg",
            bookSeries = tintin,
            positionsInSeries = listOf(18.0),
            seriesMemberships = listOf(
                SeriesMembership(
                    series = tintin,
                    positions = listOf(18.0),
                ),
                SeriesMembership(
                    series = radioPlays,
                    positions = listOf(7.0),
                ),
            ),
        )

        @Test
        fun `a book row keeps the series it was dismissed from`() = runTest {
            // ----- Arrange -----
            every {
                exploreRepository.dismissedContinueSeriesBooks
            } returns flowOf(
                listOf(
                    dismissedBook(
                        bookId = 5,
                        title = "The Calculus Affair",
                        seriesId = 20,
                    ),
                ),
            )

            coEvery {
                booksRepository.fetchBookById(id = 5)
            } returns bookInBothSeries

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify {
                exploreRepository.dismissContinueSeriesBook(
                    book = DismissedSeriesBook(
                        bookId = 5,
                        title = "The Calculus Affair",
                        coverUrl = "https://example.com/5.jpg",
                        authorText = bookInBothSeries.authorString,
                        seriesName = "Hörspiele",
                        seriesId = 20,
                        seriesPosition = 7.0,
                    ),
                )
            }
        }

        @Test
        fun `a series row takes its name and count from the matching membership`() = runTest {
            // ----- Arrange -----
            every {
                exploreRepository.dismissedContinueSeries
            } returns flowOf(
                listOf(
                    dismissedSeries(
                        seriesId = 20,
                    ),
                ),
            )

            every {
                booksRepository.books
            } returns flowOf(listOf(bookInBothSeries))

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify {
                exploreRepository.dismissContinueSeries(
                    seriesId = 20,
                    seriesName = "Hörspiele",
                    coverUrl = "https://example.com/5.jpg",
                    authorText = bookInBothSeries.authorString,
                    bookCount = 40,
                )
            }
        }
    }

    @Nested
    inner class SeriesResolution {
        @Test
        fun `resolves a series row from booksRepository books matching bookSeries id`() = runTest {
            // ----- Arrange -----
            every {
                exploreRepository.dismissedContinueSeries
            } returns flowOf(
                listOf(
                    dismissedSeries(
                        seriesId = 100,
                        seriesName = null,
                    ),
                ),
            )

            val localBook = bookInSeries(
                id = 1,
                seriesId = 100,
                seriesName = "Foundation",
            )

            val unrelatedBook = bookInSeries(
                id = 2,
                seriesId = 999,
                seriesName = "Unrelated",
            )

            every {
                booksRepository.books
            } returns flowOf(listOf(unrelatedBook, localBook))

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify {
                exploreRepository.dismissContinueSeries(
                    seriesId = 100,
                    seriesName = "Foundation",
                    coverUrl = localBook.coverUrl,
                    authorText = localBook.authorString,
                    bookCount = localBook.bookSeries?.amountOfBooks,
                )
            }

            coVerify(exactly = 0) {
                exploreRepository.fetchNextInSeries(
                    any(),
                    any(),
                )
            }
        }

        @Test
        fun `falls back to exploreRepository fetchNextInSeries when no local book matches the series`() = runTest {
            // ----- Arrange -----
            every {
                exploreRepository.dismissedContinueSeries
            } returns flowOf(
                listOf(
                    dismissedSeries(
                        seriesId = 200,
                        seriesName = null,
                    ),
                ),
            )

            every {
                booksRepository.books
            } returns flowOf(emptyList())

            val seed = bookInSeries(
                id = 3,
                seriesId = 200,
                seriesName = "Foundation",
            )

            coEvery {
                exploreRepository.fetchNextInSeries(
                    seriesId = 200,
                    afterPosition = 0.0,
                )
            } returns seed

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify {
                exploreRepository.dismissContinueSeries(
                    seriesId = 200,
                    seriesName = "Foundation",
                    coverUrl = seed.coverUrl,
                    authorText = seed.authorString,
                    bookCount = seed.bookSeries?.amountOfBooks,
                )
            }
        }

        @Test
        fun `leaves the series unenriched when the fetched seed has no bookSeries name`() = runTest {
            // ----- Arrange -----
            every {
                exploreRepository.dismissedContinueSeries
            } returns flowOf(
                listOf(
                    dismissedSeries(
                        seriesId = 300,
                        seriesName = null,
                    ),
                ),
            )

            every {
                booksRepository.books
            } returns flowOf(emptyList())

            val seed = PreviewData.baseBook.copy(
                id = 4,
                title = "Untitled Series Seed",
                coverUrl = "https://example.com/seed.jpg",
                bookSeries = null,
            )

            coEvery {
                exploreRepository.fetchNextInSeries(
                    seriesId = 300,
                    afterPosition = 0.0,
                )
            } returns seed

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify(exactly = 0) {
                exploreRepository.dismissContinueSeries(
                    seriesId = 300,
                    seriesName = any(),
                    coverUrl = any(),
                    authorText = any(),
                    bookCount = any(),
                )
            }
        }

        @Test
        fun `does not write back when neither a local book nor fetchNextInSeries resolves a seed`() = runTest {
            // ----- Arrange -----
            every {
                exploreRepository.dismissedContinueSeries
            } returns flowOf(
                listOf(
                    dismissedSeries(
                        seriesId = 400,
                        seriesName = null,
                    ),
                ),
            )

            every {
                booksRepository.books
            } returns flowOf(emptyList())

            coEvery {
                exploreRepository.fetchNextInSeries(
                    seriesId = 400,
                    afterPosition = 0.0,
                )
            } returns null

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify(exactly = 0) {
                exploreRepository.dismissContinueSeries(
                    any(),
                    any(),
                    any(),
                    any(),
                    any(),
                )
            }
        }
    }

    @Nested
    inner class FailureIsolation {
        @Test
        fun `a throwing book resolve does not prevent other book rows from being enriched`() = runTest {
            // ----- Arrange -----
            val failingBook = dismissedBook(
                bookId = 1,
                title = null,
            )

            val succeedingBook = dismissedBook(
                bookId = 2,
                title = null,
            )

            every {
                exploreRepository.dismissedContinueSeriesBooks
            } returns flowOf(listOf(failingBook, succeedingBook))

            coEvery {
                booksRepository.fetchBookById(id = 1)
            } throws RuntimeException("network error")

            val fetched = PreviewData.baseBook.copy(
                id = 2,
                title = "Neuromancer",
                coverUrl = "https://example.com/neuromancer.jpg",
                bookSeries = null,
            )

            coEvery {
                booksRepository.fetchBookById(id = 2)
            } returns fetched

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify {
                exploreRepository.dismissContinueSeriesBook(
                    book = DismissedSeriesBook(
                        bookId = 2,
                        title = "Neuromancer",
                        coverUrl = "https://example.com/neuromancer.jpg",
                        authorText = fetched.authorString,
                        seriesName = null,
                        seriesId = null,
                        seriesPosition = fetched.positionsInSeries.lastOrNull(),
                    ),
                )
            }

            coVerify(exactly = 0) {
                exploreRepository.dismissContinueSeriesBook(book = match { it.bookId == 1 })
            }
        }

        @Test
        fun `a throwing series resolve does not prevent other series rows from being enriched`() = runTest {
            // ----- Arrange -----
            val failingSeries = dismissedSeries(
                seriesId = 500,
                seriesName = null,
            )

            val succeedingSeries = dismissedSeries(
                seriesId = 600,
                seriesName = null,
            )

            every {
                exploreRepository.dismissedContinueSeries
            } returns flowOf(listOf(failingSeries, succeedingSeries))

            every {
                booksRepository.books
            } returns flowOf(emptyList())

            coEvery {
                exploreRepository.fetchNextInSeries(
                    seriesId = 500,
                    afterPosition = 0.0,
                )
            } throws RuntimeException("network error")

            val seed = bookInSeries(
                id = 7,
                seriesId = 600,
                seriesName = "Culture Series",
            )

            coEvery {
                exploreRepository.fetchNextInSeries(
                    seriesId = 600,
                    afterPosition = 0.0,
                )
            } returns seed

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify {
                exploreRepository.dismissContinueSeries(
                    seriesId = 600,
                    seriesName = "Culture Series",
                    coverUrl = seed.coverUrl,
                    authorText = seed.authorString,
                    bookCount = seed.bookSeries?.amountOfBooks,
                )
            }

            coVerify(exactly = 0) {
                exploreRepository.dismissContinueSeries(
                    seriesId = 500,
                    any(),
                    any(),
                    any(),
                    any(),
                )
            }
        }
    }

    @Nested
    inner class EnrichmentCap {
        @Test
        fun `caps enrichment at MAX_ENRICHMENT_ROWS_PER_OPEN combined rows, books before series`() = runTest {
            // ----- Arrange -----
            val books = (1..5).map { id ->
                dismissedBook(
                    bookId = id,
                    title = null,
                )
            }

            val series = (501..504).map { seriesId ->
                dismissedSeries(
                    seriesId = seriesId,
                    seriesName = null,
                )
            }

            every {
                exploreRepository.dismissedContinueSeriesBooks
            } returns flowOf(books)

            every {
                exploreRepository.dismissedContinueSeries
            } returns flowOf(series)

            every {
                booksRepository.books
            } returns flowOf(emptyList())

            books.forEach { book ->
                coEvery {
                    booksRepository.fetchBookById(id = book.bookId)
                } returns PreviewData.baseBook.copy(
                    id = book.bookId,
                    bookSeries = null,
                )
            }

            (501..503).forEach { seriesId ->
                coEvery {
                    exploreRepository.fetchNextInSeries(
                        seriesId = seriesId,
                        afterPosition = 0.0,
                    )
                } returns bookInSeries(
                    id = seriesId,
                    seriesId = seriesId,
                )
            }

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify(exactly = 5) {
                booksRepository.fetchBookById(id = any())
            }

            coVerify(exactly = 3) {
                exploreRepository.fetchNextInSeries(
                    seriesId = any(),
                    afterPosition = 0.0,
                )
            }

            coVerify(exactly = 0) {
                exploreRepository.fetchNextInSeries(
                    seriesId = 504,
                    afterPosition = 0.0,
                )
            }
        }

        @Test
        fun `resolves all rows when exactly MAX_ENRICHMENT_ROWS_PER_OPEN rows need enrichment`() = runTest {
            // ----- Arrange -----
            val books = (1..5).map { id ->
                dismissedBook(
                    bookId = id,
                    title = null,
                )
            }

            val series = (501..503).map { seriesId ->
                dismissedSeries(
                    seriesId = seriesId,
                    seriesName = null,
                )
            }

            every {
                exploreRepository.dismissedContinueSeriesBooks
            } returns flowOf(books)

            every {
                exploreRepository.dismissedContinueSeries
            } returns flowOf(series)

            every {
                booksRepository.books
            } returns flowOf(emptyList())

            books.forEach { book ->
                coEvery {
                    booksRepository.fetchBookById(id = book.bookId)
                } returns PreviewData.baseBook.copy(
                    id = book.bookId,
                    bookSeries = null,
                )
            }

            series.forEach { dismissedSeries ->
                coEvery {
                    exploreRepository.fetchNextInSeries(
                        seriesId = dismissedSeries.seriesId,
                        afterPosition = 0.0,
                    )
                } returns bookInSeries(
                    id = dismissedSeries.seriesId,
                    seriesId = dismissedSeries.seriesId,
                )
            }

            // ----- Act -----
            useCase()

            // ----- Assert -----
            coVerify(exactly = 5) {
                booksRepository.fetchBookById(id = any())
            }

            coVerify(exactly = 3) {
                exploreRepository.fetchNextInSeries(
                    seriesId = any(),
                    afterPosition = 0.0,
                )
            }
        }
    }
}

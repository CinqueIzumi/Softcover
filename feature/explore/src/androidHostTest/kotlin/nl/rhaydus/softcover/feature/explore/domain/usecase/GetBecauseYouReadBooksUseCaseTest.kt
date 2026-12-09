package nl.rhaydus.softcover.feature.explore.domain.usecase

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveOwnedBookIdsUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetBecauseYouReadGenreAsFlowUseCase
import nl.rhaydus.softcover.feature.explore.domain.model.BecauseYouReadRecommendation
import nl.rhaydus.softcover.feature.explore.domain.repository.ExploreRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

// The use case's own GENRE_BOOKS_DISPLAY_LIMIT (private to that file) - duplicated here only to
// assert the overfetch limit passed to fetchBooksByGenre is comfortably past it.
private const val DISPLAY_LIMIT = 12

private const val PAGE_SIZE = DISPLAY_LIMIT * 3

class GetBecauseYouReadBooksUseCaseTest {
    private lateinit var booksRepository: BooksRepository
    private lateinit var observeOwnedBookIds: ObserveOwnedBookIdsUseCase
    private lateinit var ownedBookIds: MutableStateFlow<Set<Int>>
    private lateinit var exploreRepository: ExploreRepository
    private lateinit var getBecauseYouReadGenreUseCase: GetBecauseYouReadGenreAsFlowUseCase
    private lateinit var useCase: GetBecauseYouReadBooksUseCase

    @BeforeEach
    fun setUp() {
        booksRepository = mockk()
        observeOwnedBookIds = mockk()
        ownedBookIds = MutableStateFlow(emptySet())
        exploreRepository = mockk()
        getBecauseYouReadGenreUseCase = mockk()

        // Nothing owned by default - tests that care about exclusion set ownedBookIds.
        every {
            observeOwnedBookIds(ids = any())
        } answers {
            val ids = firstArg<Collection<Int>>().toSet()

            ownedBookIds.map { owned -> owned intersect ids }
        }

        // No override by default - existing tests exercise the auto-derived genre.
        every {
            getBecauseYouReadGenreUseCase()
        } returns flowOf(null)

        // Cache miss by default - tests of the cache-hit path override this per genre.
        coEvery {
            exploreRepository.peekBooksByGenre(genre = any())
        } returns null

        useCase = GetBecauseYouReadBooksUseCase(
            booksRepository = booksRepository,
            observeOwnedBookIds = observeOwnedBookIds,
            exploreRepository = exploreRepository,
            getBecauseYouReadGenreUseCase = getBecauseYouReadGenreUseCase,
        )
    }

    private fun stubBook(id: Int): Book = mockk {
        every {
            this@mockk.id
        } returns id
    }

    // A cache-missing genre emits a loading placeholder before the fetched result.
    private suspend fun ReceiveTurbine<BecauseYouReadRecommendation?>.awaitSettled(): BecauseYouReadRecommendation? {
        var recommendation = awaitItem()

        while (recommendation?.loading == true) {
            recommendation = awaitItem()
        }

        return recommendation
    }

    // ----- Invoke -----

    @Nested
    inner class Invoke {
        @Test
        fun `emits null when no book carries a genre tag`() = runTest {
            // ----- Arrange -----
            every {
                booksRepository.observeTopGenres(limit = any())
            } returns flowOf(emptyList())

            // ----- Act -----
            val result = useCase().first { recommendation -> recommendation?.loading != true }

            // ----- Assert -----
            result shouldBe null
        }

        @Test
        fun `degrades to an empty book list instead of throwing when fetchBooksByGenre fails`() = runTest {
            // ----- Arrange -----
            every {
                booksRepository.observeTopGenres(limit = any())
            } returns flowOf(
                listOf("Romance"),
            )

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = any(),
                    limit = any(),
                    offset = any(),
                )
            } throws RuntimeException("network error")

            // ----- Act -----
            val result = useCase().first { recommendation -> recommendation?.loading != true }

            // ----- Assert -----
            result?.genre shouldBe "Romance"
            result?.books shouldBe emptyList()
        }

        @Test
        fun `requests an overfetch limit past the rail's display size`() = runTest {
            // ----- Arrange -----
            // Overfetching gives the client-side exclusion of owned/listed books (see the other
            // tests below) enough candidates left to still fill a full rail.
            every {
                booksRepository.observeTopGenres(limit = any())
            } returns flowOf(
                listOf("Romance"),
            )

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = any(),
                    limit = any(),
                    offset = any(),
                )
            } returns emptyList()

            // ----- Act -----
            useCase().first { recommendation -> recommendation?.loading != true }

            // ----- Assert -----
            coVerify {
                exploreRepository.fetchBooksByGenre(
                    genre = "Romance",
                    limit = match { it > DISPLAY_LIMIT },
                    offset = 0,
                )
            }
        }

        @Test
        fun `defaults to the library's top genre`() = runTest {
            // ----- Arrange -----
            every {
                booksRepository.observeTopGenres(limit = any())
            } returns flowOf(
                listOf("Horror", "Romance"),
            )

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = any(),
                    limit = any(),
                    offset = any(),
                )
            } returns emptyList()

            // ----- Act -----
            useCase().first { recommendation -> recommendation?.loading != true }

            // ----- Assert -----
            coVerify {
                exploreRepository.fetchBooksByGenre(
                    genre = "Horror",
                    limit = any(),
                    offset = any(),
                )
            }
        }

        @Test
        fun `excludes a fetched book already on one of the user's shelves`() = runTest {
            // ----- Arrange -----
            val shelvedBook = stubBook(id = 10)

            val unshelvedBook = stubBook(id = 11)

            every {
                booksRepository.observeTopGenres(limit = any())
            } returns flowOf(listOf("Romance"))

            ownedBookIds.value = setOf(10)

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = any(),
                    limit = any(),
                    offset = any(),
                )
            } returns listOf(shelvedBook, unshelvedBook)

            // ----- Act -----
            val result = useCase().first { recommendation -> recommendation?.loading != true }

            // ----- Assert -----
            result?.books shouldBe listOf(unshelvedBook)
        }

        @Test
        fun `excludes a fetched book already on one of the user's lists`() = runTest {
            // ----- Arrange -----
            val listedBook = stubBook(id = 20)
            val unlistedBook = stubBook(id = 21)

            every {
                booksRepository.observeTopGenres(limit = any())
            } returns flowOf(
                listOf("Romance"),
            )

            ownedBookIds.value = setOf(20)

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = any(),
                    limit = any(),
                    offset = any(),
                )
            } returns listOf(listedBook, unlistedBook)

            // ----- Act -----
            val result = useCase().first { recommendation -> recommendation?.loading != true }

            // ----- Assert -----
            result?.books shouldBe listOf(unlistedBook)
        }

        @Test
        fun `prefers the persisted genre choice over the derived default`() = runTest {
            // ----- Arrange -----
            every {
                booksRepository.observeTopGenres(limit = any())
            } returns flowOf(
                listOf("Romance"),
            )

            every {
                getBecauseYouReadGenreUseCase()
            } returns flowOf("Sci-Fi")

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = any(),
                    limit = any(),
                    offset = any(),
                )
            } returns emptyList()

            // ----- Act -----
            useCase().first { recommendation -> recommendation?.loading != true }

            // ----- Assert -----
            coVerify {
                exploreRepository.fetchBooksByGenre(
                    genre = "Sci-Fi",
                    limit = any(),
                    offset = any(),
                )
            }
        }

        @Test
        fun `caps the final book list at the rail's display limit after exclusion`() = runTest {
            // ----- Arrange -----
            val fetchedBooks = (0 until 15).map { offset -> stubBook(id = 1_000 + offset) }

            every {
                booksRepository.observeTopGenres(limit = any())
            } returns flowOf(
                listOf("Romance"),
            )

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = any(),
                    limit = any(),
                    offset = any(),
                )
            } returns fetchedBooks

            // ----- Act -----
            val result = useCase().first { recommendation -> recommendation?.loading != true }

            // ----- Assert -----
            result?.books shouldBe fetchedBooks.take(DISPLAY_LIMIT)
        }

        @Test
        fun `drops a book from the result reactively once it is shelved after the fetch settles`() = runTest {
            // ----- Arrange -----
            val fetchedBook = stubBook(id = 50)

            val genresFlow = MutableStateFlow(
                listOf("Romance"),
            )

            every {
                booksRepository.observeTopGenres(limit = any())
            } returns genresFlow

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = "Romance",
                    limit = any(),
                    offset = any(),
                )
            } returns listOf(fetchedBook)

            // ----- Act & Assert -----
            useCase().test {
                awaitSettled()?.books shouldBe listOf(fetchedBook)

                ownedBookIds.value = setOf(50)

                var recommendation = awaitItem()

                while (recommendation?.books?.contains(fetchedBook) == true) {
                    recommendation = awaitItem()
                }

                recommendation?.books shouldBe emptyList()

                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `drops a book from the result reactively once it is added to a list after the fetch settles`() = runTest {
            // ----- Arrange -----
            val listedBook = stubBook(id = 60)

            every {
                booksRepository.observeTopGenres(limit = any())
            } returns flowOf(
                listOf("Romance"),
            )

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = "Romance",
                    limit = any(),
                    offset = any(),
                )
            } returns listOf(listedBook)

            // ----- Act & Assert -----
            useCase().test {
                awaitSettled()?.books shouldBe listOf(listedBook)

                ownedBookIds.value = setOf(60)

                var recommendation = awaitItem()

                while (recommendation?.books?.contains(listedBook) == true) {
                    recommendation = awaitItem()
                }

                recommendation?.books shouldBe emptyList()

                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `a failed fetch for a genre is not cached and retries on the next selection of that genre`() = runTest {
            // ----- Arrange -----
            val romanceBook = stubBook(id = 1)
            val horrorBook = stubBook(id = 2)

            val genresFlow = MutableStateFlow(
                listOf("Romance"),
            )

            every {
                booksRepository.observeTopGenres(limit = any())
            } returns genresFlow

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = "Romance",
                    limit = any(),
                    offset = any(),
                )
            } throws RuntimeException("network error")

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = "Horror",
                    limit = any(),
                    offset = any(),
                )
            } returns listOf(horrorBook)

            // ----- Act & Assert -----
            useCase().test {
                var recommendation = awaitItem()

                while (recommendation == null || recommendation.genre != "Romance" || recommendation.loading) {
                    recommendation = awaitItem()
                }

                recommendation.books shouldBe emptyList()

                genresFlow.value = listOf("Horror")

                recommendation = awaitItem()

                while (recommendation == null || recommendation.genre != "Horror" || recommendation.loading) {
                    recommendation = awaitItem()
                }

                coEvery {
                    exploreRepository.fetchBooksByGenre(
                        genre = "Romance",
                        limit = any(),
                        offset = any(),
                    )
                } returns listOf(romanceBook)

                genresFlow.value = listOf("Romance")

                recommendation = awaitItem()

                while (recommendation == null || recommendation.genre != "Romance" || recommendation.loading) {
                    recommendation = awaitItem()
                }

                recommendation.books shouldBe listOf(romanceBook)

                cancelAndIgnoreRemainingEvents()
            }

            coVerify(exactly = 2) {
                exploreRepository.fetchBooksByGenre(
                    genre = "Romance",
                    limit = any(),
                    offset = any(),
                )
            }
        }
    }

    // ----- Genre options -----

    @Nested
    inner class GenreOptions {
        @Test
        fun `offers the library's top genres as the genre options`() = runTest {
            // ----- Arrange -----
            every {
                booksRepository.observeTopGenres(limit = any())
            } returns flowOf(
                listOf("A", "B", "C", "D", "E"),
            )

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = any(),
                    limit = any(),
                    offset = any(),
                )
            } returns emptyList()

            // ----- Act -----
            val result = useCase().first { recommendation -> recommendation?.loading != true }

            // ----- Assert -----
            result?.genreOptions shouldBe listOf("A", "B", "C", "D", "E")
        }
    }

    // ----- Loading placeholder (first load and genre-switch clobber guard) -----

    @Nested
    inner class LoadingPlaceholder {
        @Test
        fun `emits a loading placeholder for the very first genre resolution before the fetched result`() = runTest {
            // ----- Arrange -----
            val romanceBook = stubBook(id = 100)
            // Holds the fetch open so the placeholder is observable on its own; without it the
            // synchronous upstream flows deliver both emissions in one combine pass.
            val fetchGate = CompletableDeferred<Unit>()

            every {
                booksRepository.observeTopGenres(limit = any())
            } returns flowOf(
                listOf("Romance"),
            )

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = "Romance",
                    limit = any(),
                    offset = any(),
                )
            } coAnswers {
                fetchGate.await()
                listOf(romanceBook)
            }

            // ----- Act & Assert -----
            useCase().test {
                val placeholder = awaitItem()

                placeholder?.genre shouldBe "Romance"
                placeholder?.loading shouldBe true
                placeholder?.books shouldBe emptyList()

                fetchGate.complete(Unit)
                val settled = awaitItem()

                settled?.genre shouldBe "Romance"
                settled?.loading shouldBe false
                settled?.books shouldBe listOf(romanceBook)

                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `emits the cached result directly with no placeholder when the first genre is cached`() = runTest {
            // ----- Arrange -----
            val cachedBook = stubBook(id = 100)

            every {
                booksRepository.observeTopGenres(limit = any())
            } returns flowOf(
                listOf("Romance"),
            )

            coEvery {
                exploreRepository.peekBooksByGenre(genre = "Romance")
            } returns listOf(cachedBook)

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = "Romance",
                    limit = any(),
                    offset = any(),
                )
            } returns listOf(cachedBook)

            // ----- Act & Assert -----
            useCase().test {
                val first = awaitItem()

                first?.genre shouldBe "Romance"
                first?.loading shouldBe false
                first?.books shouldBe listOf(cachedBook)

                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `emits no placeholder for a cached genre on a genre switch`() = runTest {
            // ----- Arrange -----
            val horrorBook = stubBook(id = 2)

            val genresFlow = MutableStateFlow(
                listOf("Romance"),
            )

            every {
                booksRepository.observeTopGenres(limit = any())
            } returns genresFlow

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = "Romance",
                    limit = any(),
                    offset = any(),
                )
            } returns emptyList()

            coEvery {
                exploreRepository.peekBooksByGenre(genre = "Horror")
            } returns listOf(horrorBook)

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = "Horror",
                    limit = any(),
                    offset = any(),
                )
            } returns listOf(horrorBook)

            // ----- Act & Assert -----
            useCase().test {
                awaitSettled()?.genre shouldBe "Romance"

                genresFlow.value = listOf("Horror")

                val horrorEmissions = mutableListOf<BecauseYouReadRecommendation>()
                var item = awaitItem()

                while (item?.genre != "Horror" || item.books.isEmpty()) {
                    if (item?.genre == "Horror") horrorEmissions += item
                    item = awaitItem()
                }

                horrorEmissions += item

                horrorEmissions.none { it.loading } shouldBe true
                item.books shouldBe listOf(horrorBook)

                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `emits a loading placeholder for the new genre before the fetched result on a genre switch`() = runTest {
            // ----- Arrange -----
            val horrorBook = stubBook(id = 2)

            val genresFlow = MutableStateFlow(
                listOf("Romance"),
            )

            every {
                booksRepository.observeTopGenres(limit = any())
            } returns genresFlow

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = "Romance",
                    limit = any(),
                    offset = any(),
                )
            } returns emptyList()

            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = "Horror",
                    limit = any(),
                    offset = any(),
                )
            } returns listOf(horrorBook)

            // ----- Act & Assert -----
            useCase().test {
                awaitSettled()?.genre shouldBe "Romance"

                genresFlow.value = listOf("Horror")

                // Same clobber window as the reactive-genre test above - keep reading until the
                // NEW genre's loading placeholder (not a stale re-emission of the old genre) shows up.
                var placeholder = awaitItem()

                while (placeholder?.genre != "Horror" || placeholder.loading != true) {
                    placeholder = awaitItem()
                }

                placeholder.books shouldBe emptyList()

                var settled = awaitItem()

                while (settled?.genre != "Horror" || settled.loading != false) {
                    settled = awaitItem()
                }

                settled.books shouldBe listOf(horrorBook)

                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    // ----- Paging -----

    @Nested
    inner class Paging {
        private fun page(
            firstId: Int,
            size: Int = PAGE_SIZE,
        ): List<Book> = (firstId until firstId + size).map { id -> stubBook(id = id) }

        private fun stubPage(
            offset: Int,
            books: List<Book>,
        ) {
            coEvery {
                exploreRepository.fetchBooksByGenre(
                    genre = "Romance",
                    limit = PAGE_SIZE,
                    offset = offset,
                )
            } returns books
        }

        @BeforeEach
        fun setUpGenre() {
            every {
                booksRepository.observeTopGenres(limit = any())
            } returns flowOf(
                listOf("Romance"),
            )
        }

        @Test
        fun `fills the rail from the second page when the first page is all owned`() = runTest {
            // ----- Arrange -----
            val firstPage = page(firstId = 1)

            val secondPage = page(
                firstId = 100,
                size = DISPLAY_LIMIT,
            )

            ownedBookIds.value = firstPage.map { it.id }.toSet()

            stubPage(
                offset = 0,
                books = firstPage,
            )

            stubPage(
                offset = PAGE_SIZE,
                books = secondPage,
            )

            // ----- Act -----
            val result = useCase().first { recommendation -> recommendation?.loading != true }

            // ----- Assert -----
            result?.books shouldBe secondPage
        }

        @Test
        fun `fetches no further page once the first page holds a full rail of unowned books`() = runTest {
            // ----- Arrange -----
            stubPage(
                offset = 0,
                books = page(firstId = 1),
            )

            // ----- Act -----
            useCase().first { recommendation -> recommendation?.loading != true }

            // ----- Assert -----
            coVerify(exactly = 0) {
                exploreRepository.fetchBooksByGenre(
                    genre = any(),
                    limit = any(),
                    offset = PAGE_SIZE,
                )
            }
        }

        @Test
        fun `stops after three pages even when every fetched book is owned`() = runTest {
            // ----- Arrange -----
            val pages = (0 until 4).map { index -> page(firstId = 1 + index * PAGE_SIZE) }

            ownedBookIds.value = pages.flatten().map { it.id }.toSet()

            pages.forEachIndexed { index, books ->
                stubPage(
                    offset = index * PAGE_SIZE,
                    books = books,
                )
            }

            // ----- Act -----
            val result = useCase().first { recommendation -> recommendation?.loading != true }

            // ----- Assert -----
            result?.books shouldBe emptyList()

            coVerify(exactly = 0) {
                exploreRepository.fetchBooksByGenre(
                    genre = any(),
                    limit = any(),
                    offset = 3 * PAGE_SIZE,
                )
            }
        }
    }
}

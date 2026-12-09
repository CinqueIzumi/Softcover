package nl.rhaydus.softcover.feature.explore.domain.usecase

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
import nl.rhaydus.softcover.core.domain.model.BookSeries
import nl.rhaydus.softcover.core.domain.model.SeriesMembership
import nl.rhaydus.softcover.core.domain.preview.PreviewData
import nl.rhaydus.softcover.feature.explore.domain.model.SeriesContinuationSeed
import nl.rhaydus.softcover.feature.explore.domain.model.SeriesSuggestion
import nl.rhaydus.softcover.feature.explore.domain.repository.ExploreRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class GetContinueSeriesBooksUseCaseTest {
    private lateinit var booksRepository: BooksRepository
    private lateinit var exploreRepository: ExploreRepository
    private lateinit var seeds: MutableStateFlow<List<SeriesContinuationSeed>>
    private lateinit var settledBookIds: MutableStateFlow<Set<Int>>
    private lateinit var dismissedBookIds: MutableStateFlow<Set<Int>>
    private lateinit var dismissedSeriesIds: MutableStateFlow<Set<Int>>
    private lateinit var useCase: GetContinueSeriesBooksUseCase

    private val seed = SeriesContinuationSeed(
        seriesId = 100,
        afterPosition = 1.0,
    )

    @BeforeEach
    fun setUp() {
        booksRepository = mockk()
        exploreRepository = mockk()
        seeds = MutableStateFlow(listOf(seed))
        settledBookIds = MutableStateFlow(emptySet())
        dismissedBookIds = MutableStateFlow(emptySet())
        dismissedSeriesIds = MutableStateFlow(emptySet())

        every {
            exploreRepository.observeContinueSeriesSeeds(limit = any())
        } returns seeds

        every {
            exploreRepository.observeDismissedContinueSeriesBookIdsAmong(bookIds = any())
        } answers {
            val ids = firstArg<Collection<Int>>().toSet()

            dismissedBookIds.map { dismissed -> dismissed intersect ids }
        }

        every {
            exploreRepository.observeDismissedContinueSeriesIdsAmong(seriesIds = any())
        } answers {
            val ids = firstArg<Collection<Int>>().toSet()

            dismissedSeriesIds.map { dismissed -> dismissed intersect ids }
        }

        every {
            booksRepository.observeBookIdsWithStatusAmong(
                ids = any(),
                statuses = any(),
            )
        } answers {
            val ids = firstArg<Collection<Int>>().toSet()

            settledBookIds.map { settled -> settled intersect ids }
        }

        every {
            booksRepository.observeUnfetchedUserBookCount()
        } returns flowOf(0)

        coEvery {
            exploreRepository.fetchNextBooksInSeries(seeds = any())
        } returns emptyList()

        useCase = GetContinueSeriesBooksUseCase(
            booksRepository = booksRepository,
            exploreRepository = exploreRepository,
        )
    }

    private fun suggestion(
        bookId: Int,
        seriesId: Int,
    ): SeriesSuggestion {
        val series = BookSeries(
            id = seriesId,
            name = "Test Series",
            amountOfBooks = 10,
        )

        return SeriesSuggestion(
            book = PreviewData.baseBook.copy(
                id = bookId,
                bookSeries = series,
            ),
            membership = SeriesMembership(
                series = series,
                positions = listOf(2.0),
            ),
        )
    }

    // ----- Invoke -----

    @Nested
    inner class Invoke {
        @Test
        fun `returns an empty list without fetching suggestions when there are no seeds`() = runTest {
            // ----- Arrange -----
            seeds.value = emptyList()

            // ----- Act -----
            val result = useCase().first()

            // ----- Assert -----
            result shouldBe emptyList()

            coVerify(exactly = 0) {
                exploreRepository.fetchNextBooksInSeries(seeds = match { it.isNotEmpty() })
            }
        }

        @Test
        fun `resolves every seed in one batched fetch`() = runTest {
            // ----- Arrange -----
            val otherSeed = SeriesContinuationSeed(
                seriesId = 200,
                afterPosition = 3.0,
            )

            val first = suggestion(
                bookId = 2,
                seriesId = 100,
            )

            val second = suggestion(
                bookId = 4,
                seriesId = 200,
            )

            seeds.value = listOf(seed, otherSeed)

            coEvery {
                exploreRepository.fetchNextBooksInSeries(seeds = listOf(seed, otherSeed))
            } returns listOf(first, second)

            // ----- Act -----
            val result = useCase().first()

            // ----- Assert -----
            result shouldBe listOf(first, second)

            coVerify(exactly = 1) {
                exploreRepository.fetchNextBooksInSeries(seeds = any())
            }
        }

        @Test
        fun `a thrown exception from the batch fetch empties the whole shelf rather than propagating`() = runTest {
            // ----- Arrange -----
            coEvery {
                exploreRepository.fetchNextBooksInSeries(seeds = any())
            } throws RuntimeException("network error")

            // ----- Act -----
            val result = useCase().first()

            // ----- Assert -----
            result shouldBe emptyList()
        }

        @Test
        fun `a suggestion the user has already settled is dropped`() = runTest {
            // ----- Arrange -----
            val alreadyRead = suggestion(
                bookId = 2,
                seriesId = 100,
            )

            val alphArt = suggestion(
                bookId = 3,
                seriesId = 200,
            )

            settledBookIds.value = setOf(2)

            coEvery {
                exploreRepository.fetchNextBooksInSeries(seeds = any())
            } returns listOf(alreadyRead, alphArt)

            // ----- Act -----
            val result = useCase().first()

            // ----- Assert -----
            result shouldBe listOf(alphArt)
        }

        @Test
        fun `a dismissed book is filtered out of the fetched suggestions`() = runTest {
            // ----- Arrange -----
            val dismissed = suggestion(
                bookId = 2,
                seriesId = 100,
            )

            val kept = suggestion(
                bookId = 3,
                seriesId = 200,
            )

            dismissedBookIds.value = setOf(2)

            coEvery {
                exploreRepository.fetchNextBooksInSeries(seeds = any())
            } returns listOf(dismissed, kept)

            // ----- Act -----
            val result = useCase().first()

            // ----- Assert -----
            result shouldBe listOf(kept)
        }
    }

    // ----- UnfetchedLibrary -----

    @Nested
    inner class UnfetchedLibrary {
        @Test
        fun `suggests nothing while the library still holds unfetched books`() = runTest {
            // ----- Arrange -----
            every {
                booksRepository.observeUnfetchedUserBookCount()
            } returns flowOf(3)

            coEvery {
                exploreRepository.fetchNextBooksInSeries(seeds = match { it.isNotEmpty() })
            } returns listOf(
                suggestion(
                    bookId = 2,
                    seriesId = 100,
                ),
            )

            // ----- Act -----
            val result = useCase().first()

            // ----- Assert -----
            result shouldBe emptyList()

            coVerify(exactly = 0) {
                exploreRepository.fetchNextBooksInSeries(seeds = match { it.isNotEmpty() })
            }
        }

        @Test
        fun `suggests once the last unfetched book is filled`() = runTest {
            // ----- Arrange -----
            val unfetchedCount = MutableStateFlow(1)

            every {
                booksRepository.observeUnfetchedUserBookCount()
            } returns unfetchedCount

            val next = suggestion(
                bookId = 2,
                seriesId = 100,
            )

            coEvery {
                exploreRepository.fetchNextBooksInSeries(seeds = match { it.isNotEmpty() })
            } returns listOf(next)

            // ----- Act & Assert -----
            useCase().test {
                awaitItem() shouldBe emptyList()

                unfetchedCount.value = 0

                awaitItem() shouldBe listOf(next)
            }
        }
    }

    // ----- ImmediateDismissal -----

    @Nested
    inner class ImmediateDismissal {
        private val nextBook = suggestion(
            bookId = 102,
            seriesId = 100,
        )

        @Test
        fun `dismissing a series drops its book while the refetch is still suspended`() = runTest {
            // ----- Arrange -----
            val pendingRefetch = CompletableDeferred<List<SeriesSuggestion>>()

            coEvery {
                exploreRepository.fetchNextBooksInSeries(seeds = listOf(seed))
            } returns listOf(nextBook)

            coEvery {
                exploreRepository.fetchNextBooksInSeries(seeds = emptyList())
            } coAnswers { pendingRefetch.await() }

            useCase().test {
                awaitItem() shouldBe listOf(nextBook)

                // ----- Act -----
                dismissedSeriesIds.value = setOf(100)
                seeds.value = emptyList()

                // ----- Assert -----
                awaitItem() shouldBe emptyList()
                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `dismissing a single book drops it while the refetch is still suspended`() = runTest {
            // ----- Arrange -----
            val advancedSeed = seed.copy(afterPosition = 2.0)
            val pendingRefetch = CompletableDeferred<List<SeriesSuggestion>>()

            coEvery {
                exploreRepository.fetchNextBooksInSeries(seeds = listOf(seed))
            } returns listOf(nextBook)

            coEvery {
                exploreRepository.fetchNextBooksInSeries(seeds = listOf(advancedSeed))
            } coAnswers { pendingRefetch.await() }

            useCase().test {
                awaitItem() shouldBe listOf(nextBook)

                // ----- Act -----
                dismissedBookIds.value = setOf(102)
                seeds.value = listOf(advancedSeed)

                // ----- Assert -----
                awaitItem() shouldBe emptyList()
                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `undoing a series dismissal brings its book back once the refetch returns`() = runTest {
            // ----- Arrange -----
            coEvery {
                exploreRepository.fetchNextBooksInSeries(seeds = listOf(seed))
            } returns listOf(nextBook)

            useCase().test {
                awaitItem() shouldBe listOf(nextBook)

                dismissedSeriesIds.value = setOf(100)
                seeds.value = emptyList()

                var latest = awaitItem()

                while (latest.isNotEmpty()) {
                    latest = awaitItem()
                }

                // ----- Act -----
                dismissedSeriesIds.value = emptySet()
                seeds.value = listOf(seed)

                // ----- Assert -----
                var restored = awaitItem()

                while (restored.isEmpty()) {
                    restored = awaitItem()
                }

                restored shouldBe listOf(nextBook)
                cancelAndIgnoreRemainingEvents()
            }
        }
    }
}

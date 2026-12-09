package nl.rhaydus.softcover.feature.explore.data.repository

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.model.DismissedContinueSeriesBookEntity
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.feature.explore.data.datasource.DismissedContinueSeriesLocalDataSource
import nl.rhaydus.softcover.feature.explore.data.datasource.SearchLocalDataSource
import nl.rhaydus.softcover.feature.explore.data.datasource.SearchRemoteDataSource
import nl.rhaydus.softcover.feature.explore.domain.model.DismissedSeriesBook
import nl.rhaydus.softcover.feature.explore.domain.model.MoodTag
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ExploreRepositoryImplTest {
    private lateinit var searchRemoteDataSource: SearchRemoteDataSource
    private lateinit var searchLocalDataSource: SearchLocalDataSource
    private lateinit var dismissedContinueSeriesLocalDataSource: DismissedContinueSeriesLocalDataSource
    private lateinit var repository: ExploreRepositoryImpl

    @BeforeEach
    fun setUp() {
        searchRemoteDataSource = mockk(relaxed = true)
        searchLocalDataSource = mockk(relaxed = true)
        dismissedContinueSeriesLocalDataSource = mockk(relaxed = true)

        repository = ExploreRepositoryImpl(
            searchRemoteDataSource = searchRemoteDataSource,
            searchLocalDataSource = searchLocalDataSource,
            dismissedContinueSeriesLocalDataSource = dismissedContinueSeriesLocalDataSource,
        )
    }

    private fun stubBook(): Book = mockk()

    @Nested
    inner class FetchBooksByGenre {
        @Test
        fun `caches by genre so a second call for the same genre does not hit remote again`() = runTest {
            // ----- Arrange -----
            val genre = "Fantasy"
            val limit = 50
            val expectedBooks = listOf(stubBook())

            coEvery {
                searchRemoteDataSource.fetchBooksByGenre(
                    genre = genre,
                    limit = limit,
                    offset = 0,
                )
            } returns expectedBooks

            // ----- Act -----
            val firstResult = repository.fetchBooksByGenre(
                genre = genre,
                limit = limit,
                offset = 0,
            )

            val secondResult = repository.fetchBooksByGenre(
                genre = genre,
                limit = limit,
                offset = 0,
            )

            // ----- Assert -----
            firstResult shouldBe expectedBooks
            secondResult shouldBe expectedBooks

            coVerify(exactly = 1) {
                searchRemoteDataSource.fetchBooksByGenre(
                    genre = genre,
                    limit = limit,
                    offset = 0,
                )
            }
        }

        @Test
        fun `caches independently for two different genres`() = runTest {
            // ----- Arrange -----
            val fantasyGenre = "Fantasy"
            val horrorGenre = "Horror"
            val limit = 50
            val fantasyBooks = listOf(stubBook())
            val horrorBooks = listOf(stubBook())

            coEvery {
                searchRemoteDataSource.fetchBooksByGenre(
                    genre = fantasyGenre,
                    limit = limit,
                    offset = 0,
                )
            } returns fantasyBooks

            coEvery {
                searchRemoteDataSource.fetchBooksByGenre(
                    genre = horrorGenre,
                    limit = limit,
                    offset = 0,
                )
            } returns horrorBooks

            // ----- Act -----
            val fantasyResult = repository.fetchBooksByGenre(
                genre = fantasyGenre,
                limit = limit,
                offset = 0,
            )

            val horrorResult = repository.fetchBooksByGenre(
                genre = horrorGenre,
                limit = limit,
                offset = 0,
            )

            // ----- Assert -----
            fantasyResult shouldBe fantasyBooks
            horrorResult shouldBe horrorBooks

            coVerify(exactly = 1) {
                searchRemoteDataSource.fetchBooksByGenre(
                    genre = fantasyGenre,
                    limit = limit,
                    offset = 0,
                )
            }

            coVerify(exactly = 1) {
                searchRemoteDataSource.fetchBooksByGenre(
                    genre = horrorGenre,
                    limit = limit,
                    offset = 0,
                )
            }
        }

        @Test
        fun `a failed fetch for one genre does not affect an already-cached different genre`() = runTest {
            // ----- Arrange -----
            val fantasyGenre = "Fantasy"
            val horrorGenre = "Horror"
            val limit = 50
            val fantasyBooks = listOf(stubBook())

            coEvery {
                searchRemoteDataSource.fetchBooksByGenre(
                    genre = fantasyGenre,
                    limit = limit,
                    offset = 0,
                )
            } returns fantasyBooks

            coEvery {
                searchRemoteDataSource.fetchBooksByGenre(
                    genre = horrorGenre,
                    limit = limit,
                    offset = 0,
                )
            } throws RuntimeException("boom")

            // ----- Act -----
            repository.fetchBooksByGenre(
                genre = fantasyGenre,
                limit = limit,
                offset = 0,
            )

            val horrorFailure = runCatching {
                repository.fetchBooksByGenre(
                    genre = horrorGenre,
                    limit = limit,
                    offset = 0,
                )
            }

            val fantasyResult = repository.fetchBooksByGenre(
                genre = fantasyGenre,
                limit = limit,
                offset = 0,
            )

            // ----- Assert -----
            horrorFailure.isFailure shouldBe true
            fantasyResult shouldBe fantasyBooks

            coVerify(exactly = 1) {
                searchRemoteDataSource.fetchBooksByGenre(
                    genre = fantasyGenre,
                    limit = limit,
                    offset = 0,
                )
            }
        }
    }

    @Nested
    inner class FetchBooksByGenrePages {
        @Test
        fun `caches each page of a genre on its own`() = runTest {
            // ----- Arrange -----
            val firstPage = listOf(stubBook())
            val secondPage = listOf(stubBook())

            coEvery {
                searchRemoteDataSource.fetchBooksByGenre(
                    genre = "Fantasy",
                    limit = 50,
                    offset = 0,
                )
            } returns firstPage

            coEvery {
                searchRemoteDataSource.fetchBooksByGenre(
                    genre = "Fantasy",
                    limit = 50,
                    offset = 50,
                )
            } returns secondPage

            repository.fetchBooksByGenre(
                genre = "Fantasy",
                limit = 50,
                offset = 0,
            )

            // ----- Act -----
            val result = repository.fetchBooksByGenre(
                genre = "Fantasy",
                limit = 50,
                offset = 50,
            )

            val cachedResult = repository.fetchBooksByGenre(
                genre = "Fantasy",
                limit = 50,
                offset = 50,
            )

            // ----- Assert -----
            result shouldBe secondPage
            cachedResult shouldBe secondPage

            coVerify(exactly = 1) {
                searchRemoteDataSource.fetchBooksByGenre(
                    genre = "Fantasy",
                    limit = 50,
                    offset = 50,
                )
            }
        }
    }

    @Nested
    inner class PeekBooksByGenre {
        @Test
        fun `returns null before any fetch for the genre`() = runTest {
            // ----- Arrange -----
            // Nothing fetched yet.

            // ----- Act -----
            val result = repository.peekBooksByGenre(genre = "Fantasy")

            // ----- Assert -----
            result shouldBe null
        }

        @Test
        fun `returns the fetched books after a fetch for that genre`() = runTest {
            // ----- Arrange -----
            val expectedBooks = listOf(stubBook())

            coEvery {
                searchRemoteDataSource.fetchBooksByGenre(
                    genre = "Fantasy",
                    limit = 50,
                    offset = 0,
                )
            } returns expectedBooks

            repository.fetchBooksByGenre(
                genre = "Fantasy",
                limit = 50,
                offset = 0,
            )

            // ----- Act -----
            val result = repository.peekBooksByGenre(genre = "Fantasy")

            // ----- Assert -----
            result shouldBe expectedBooks
        }

        @Test
        fun `returns null for a genre other than the one fetched`() = runTest {
            // ----- Arrange -----
            coEvery {
                searchRemoteDataSource.fetchBooksByGenre(
                    genre = "Fantasy",
                    limit = 50,
                    offset = 0,
                )
            } returns listOf(stubBook())

            repository.fetchBooksByGenre(
                genre = "Fantasy",
                limit = 50,
                offset = 0,
            )

            // ----- Act -----
            val result = repository.peekBooksByGenre(genre = "Horror")

            // ----- Assert -----
            result shouldBe null
        }
    }

    @Nested
    inner class FetchFeaturedUpcomingRelease {
        @Test
        fun `two calls hit remote exactly once and both return the same value`() = runTest {
            // ----- Arrange -----
            val expectedBook = stubBook()

            coEvery {
                searchRemoteDataSource.fetchFeaturedUpcomingRelease()
            } returns expectedBook

            // ----- Act -----
            val firstResult = repository.fetchFeaturedUpcomingRelease()
            val secondResult = repository.fetchFeaturedUpcomingRelease()

            // ----- Assert -----
            firstResult shouldBe expectedBook
            secondResult shouldBe expectedBook
            coVerify(exactly = 1) { searchRemoteDataSource.fetchFeaturedUpcomingRelease() }
        }

        @Test
        fun `a null result is cached and not re-fetched`() = runTest {
            // ----- Arrange -----
            coEvery {
                searchRemoteDataSource.fetchFeaturedUpcomingRelease()
            } returns null

            // ----- Act -----
            val firstResult = repository.fetchFeaturedUpcomingRelease()
            val secondResult = repository.fetchFeaturedUpcomingRelease()

            // ----- Assert -----
            firstResult shouldBe null
            secondResult shouldBe null
            coVerify(exactly = 1) { searchRemoteDataSource.fetchFeaturedUpcomingRelease() }
        }

        @Test
        fun `a failed fetch is not cached and the next call retries`() = runTest {
            // ----- Arrange -----
            val expectedBook = stubBook()

            coEvery {
                searchRemoteDataSource.fetchFeaturedUpcomingRelease()
            } throws RuntimeException("boom") andThen expectedBook

            // ----- Act -----
            val firstAttempt = runCatching { repository.fetchFeaturedUpcomingRelease() }
            val secondResult = repository.fetchFeaturedUpcomingRelease()

            // ----- Assert -----
            firstAttempt.isFailure shouldBe true
            secondResult shouldBe expectedBook
            coVerify(exactly = 2) { searchRemoteDataSource.fetchFeaturedUpcomingRelease() }
        }
    }

    @Nested
    inner class FetchMoodTags {
        @Test
        fun `two calls return the same list and remote is hit exactly once`() = runTest {
            // ----- Arrange -----
            val expectedMoodTags = listOf<MoodTag>(mockk())

            coEvery {
                searchRemoteDataSource.fetchMoodTags(limit = any())
            } returns expectedMoodTags

            // ----- Act -----
            val firstResult = repository.fetchMoodTags()
            val secondResult = repository.fetchMoodTags()

            // ----- Assert -----
            firstResult shouldBe expectedMoodTags
            secondResult shouldBe expectedMoodTags
            coVerify(exactly = 1) { searchRemoteDataSource.fetchMoodTags(limit = any()) }
        }

        @Test
        fun `a failed fetch is not cached and the next call retries`() = runTest {
            // ----- Arrange -----
            val expectedMoodTags = listOf<MoodTag>(mockk())

            coEvery {
                searchRemoteDataSource.fetchMoodTags(limit = any())
            } throws RuntimeException("boom") andThen expectedMoodTags

            // ----- Act -----
            val firstAttempt = runCatching { repository.fetchMoodTags() }
            val secondResult = repository.fetchMoodTags()

            // ----- Assert -----
            firstAttempt.isFailure shouldBe true
            secondResult shouldBe expectedMoodTags
            coVerify(exactly = 2) { searchRemoteDataSource.fetchMoodTags(limit = any()) }
        }
    }

    @Nested
    inner class DismissContinueSeriesBook {
        @Test
        fun `delegates to dismissedContinueSeriesLocalDataSource with an entity mapped from the book`() = runTest {
            // ----- Arrange -----
            val book = DismissedSeriesBook(
                bookId = 42,
                title = "Dune",
                coverUrl = "https://example.com/dune.jpg",
                authorText = "Frank Herbert",
                seriesName = "Dune Saga",
                seriesId = 7,
                seriesPosition = 2.0,
            )

            val entitySlot = slot<DismissedContinueSeriesBookEntity>()

            // ----- Act -----
            repository.dismissContinueSeriesBook(book = book)

            // ----- Assert -----
            coVerify {
                dismissedContinueSeriesLocalDataSource.dismissBook(entity = capture(entitySlot))
            }

            entitySlot.captured shouldBe DismissedContinueSeriesBookEntity(
                bookId = book.bookId,
                bookTitle = book.title,
                coverUrl = book.coverUrl,
                authorText = book.authorText,
                seriesName = book.seriesName,
                seriesId = book.seriesId,
                seriesPosition = book.seriesPosition,
            )
        }
    }
}

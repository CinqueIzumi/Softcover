package nl.rhaydus.softcover.core.lists.domain.usecase

import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.SystemVibe
import nl.rhaydus.softcover.core.lists.domain.model.RecommendedFeed
import nl.rhaydus.softcover.core.lists.domain.model.RecommendedRails
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ObserveRecommendedRailsUseCaseTest {
    private lateinit var topPicks: MutableStateFlow<RecommendedFeed>
    private lateinit var recommendationBooks: MutableStateFlow<List<Book>>
    private val topPickExclusions = mutableListOf<Flow<Set<Int>>>()
    private lateinit var useCase: ObserveRecommendedRailsUseCase

    @BeforeEach
    fun setUp() {
        topPicks = MutableStateFlow(feed())
        recommendationBooks = MutableStateFlow(emptyList())
        val observeSystemVibeFeed = mockk<ObserveSystemVibeFeedUseCase>()

        every {
            observeSystemVibeFeed(
                vibe = SystemVibe.TopPicks,
                limit = any(),
                excludedBookIds = any(),
            )
        } answers {
            topPickExclusions += thirdArg<Flow<Set<Int>>>()

            topPicks
        }

        every {
            observeSystemVibeFeed(
                vibe = SystemVibe.Recommendations,
                limit = any(),
                excludedBookIds = any(),
            )
        } answers {
            val excluded = thirdArg<Flow<Set<Int>>>()

            excluded.map { ids ->
                feed(books = recommendationBooks.value.filterNot { book -> book.id in ids })
            }
        }

        useCase = ObserveRecommendedRailsUseCase(observeSystemVibeFeed = observeSystemVibeFeed)
    }

    private fun book(id: Int): Book = mockk {
        every {
            this@mockk.id
        } returns id
    }

    private fun feed(books: List<Book> = emptyList()): RecommendedFeed = RecommendedFeed(
        books = books,
        isLoading = false,
        isPreparing = false,
        details = null,
    )

    @Nested
    inner class Invoke {
        @Test
        fun `Top Picks show every book they rank`() = runTest {
            // ----- Arrange -----
            topPicks.value = feed(books = listOf(book(id = 1)))

            // ----- Act & Assert -----
            useCase(limit = 25).test {
                awaitItem().topPicks shouldBe topPicks.value
                topPickExclusions.single().first() shouldBe emptySet()

                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `recommendations leave out the books Top Picks show`() = runTest {
            // ----- Arrange -----
            val shared = book(id = 1)
            val ownOnly = book(id = 2)
            recommendationBooks.value = listOf(shared, ownOnly)
            topPicks.value = feed(books = listOf(shared))

            // ----- Act & Assert -----
            useCase(limit = 25).test {
                awaitItem() shouldBe RecommendedRails(
                    topPicks = topPicks.value,
                    recommendations = feed(books = listOf(ownOnly)),
                )

                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `recommendations take a book back once Top Picks stop showing it`() = runTest {
            // ----- Arrange -----
            val shared = book(id = 1)
            val ownOnly = book(id = 2)
            recommendationBooks.value = listOf(shared, ownOnly)
            topPicks.value = feed(books = listOf(shared))

            // ----- Act & Assert -----
            useCase(limit = 25).test {
                awaitItem().recommendations.books shouldBe listOf(ownOnly)

                topPicks.value = feed()

                expectMostRecentItem().recommendations.books shouldBe listOf(shared, ownOnly)
            }
        }

        @Test
        fun `recommendations wait for Top Picks to load before showing a book Top Picks will claim`() = runTest {
            // ----- Arrange -----
            val shared = book(id = 1)
            val ownOnly = book(id = 2)
            recommendationBooks.value = listOf(shared, ownOnly)
            topPicks.value = feed().copy(isLoading = true)

            // ----- Act & Assert -----
            useCase(limit = 25).test {
                expectNoEvents()

                topPicks.value = feed(books = listOf(shared))

                awaitItem().recommendations.books shouldBe listOf(ownOnly)

                cancelAndIgnoreRemainingEvents()
            }
        }
    }
}

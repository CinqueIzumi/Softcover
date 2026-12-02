package nl.rhaydus.softcover.core.profile.domain.usecase

import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.core.book.domain.usecase.GetAllUserBooksUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommenderBookRecommendationsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommenderUseCase
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.profile.domain.mapper.readBook
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ObserveRecommenderPageUseCaseTest {
    private lateinit var observeRecommenderUseCase: ObserveRecommenderUseCase
    private lateinit var observeRecommenderBookRecommendationsUseCase: ObserveRecommenderBookRecommendationsUseCase
    private lateinit var getAllUserBooksUseCase: GetAllUserBooksUseCase
    private lateinit var dispatcher: TestDispatcher
    private lateinit var useCase: ObserveRecommenderPageUseCase

    private val recommender = Recommender(
        id = 7L,
        name = "Sam",
        note = null,
    )

    @BeforeEach
    fun setUp() {
        observeRecommenderUseCase = mockk()
        observeRecommenderBookRecommendationsUseCase = mockk()
        getAllUserBooksUseCase = mockk()

        every {
            observeRecommenderBookRecommendationsUseCase(7L)
        } returns flowOf(emptyList<BookRecommendation>())

        every {
            getAllUserBooksUseCase()
        } returns flowOf(emptyList<Book>())

        dispatcher = StandardTestDispatcher()

        useCase = ObserveRecommenderPageUseCase(
            observeRecommenderUseCase = observeRecommenderUseCase,
            observeRecommenderBookRecommendationsUseCase = observeRecommenderBookRecommendationsUseCase,
            getAllUserBooksUseCase = getAllUserBooksUseCase,
            appDispatchers = AppDispatchers(
                main = dispatcher,
                io = dispatcher,
                default = dispatcher,
            ),
        )
    }

    @Nested
    inner class Invoke {
        @Test
        fun `a missing recommender emits null`() = runTest(dispatcher) {
            // ----- Arrange -----
            every {
                observeRecommenderUseCase(7L)
            } returns flowOf(null)

            // ----- Act & Assert -----
            useCase(7L).test {
                awaitItem() shouldBe null

                awaitComplete()
            }
        }

        @Test
        fun `a change in the library re-emits the page with the new books`() = runTest(dispatcher) {
            // ----- Arrange -----
            val books = MutableStateFlow(emptyList<Book>())

            every {
                observeRecommenderUseCase(7L)
            } returns flowOf(recommender)

            every {
                observeRecommenderBookRecommendationsUseCase(7L)
            } returns flowOf(
                listOf(
                    BookRecommendation(
                        bookId = 1,
                        recommenderId = 7L,
                        note = null,
                    ),
                ),
            )

            every {
                getAllUserBooksUseCase()
            } returns books

            // ----- Act & Assert -----
            useCase(7L).test {
                awaitItem()?.record?.recommended shouldBe 0

                books.value = listOf(readBook(id = 1))

                awaitItem()?.record?.recommended shouldBe 1

                cancelAndIgnoreRemainingEvents()
            }
        }
    }
}

package nl.rhaydus.softcover.feature.explore.presentation.collector

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.usecase.GetAllUserBooksUseCase
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookSeries
import nl.rhaydus.softcover.feature.explore.domain.model.SeriesSuggestion
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetContinueSeriesBooksUseCase
import nl.rhaydus.softcover.feature.explore.fixture.seriesSuggestion
import nl.rhaydus.softcover.feature.explore.presentation.event.ExploreEvent
import nl.rhaydus.softcover.feature.explore.presentation.screenmodel.ExploreDependencies
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreLocalVariables
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreScreenUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ContinueSeriesBooksCollectorTest {
    private lateinit var getContinueSeriesBooksUseCase: GetContinueSeriesBooksUseCase
    private lateinit var getAllUserBooksUseCase: GetAllUserBooksUseCase
    private lateinit var dependencies: ExploreDependencies
    private lateinit var stateFlow: MutableStateFlow<ExploreScreenUiState>
    private lateinit var scope: ActionScope<ExploreScreenUiState, ExploreEvent, ExploreLocalVariables>
    private lateinit var continueSeriesBooksFlow: MutableSharedFlow<List<SeriesSuggestion>>
    private lateinit var allUserBooksFlow: MutableSharedFlow<List<Book>>

    @BeforeEach
    fun setUp() {
        continueSeriesBooksFlow = MutableSharedFlow()
        allUserBooksFlow = MutableSharedFlow()
        getContinueSeriesBooksUseCase = mockk()
        getAllUserBooksUseCase = mockk()
        stateFlow = MutableStateFlow(ExploreScreenUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(ExploreLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        every {
            getContinueSeriesBooksUseCase()
        } returns continueSeriesBooksFlow

        every {
            getAllUserBooksUseCase()
        } returns allUserBooksFlow

        dependencies = mockk<ExploreDependencies>(relaxed = true).also { mock ->
            every {
                mock.continueSeriesRefreshTrigger
            } returns MutableStateFlow(0L)

            every {
                mock.getContinueSeriesBooksUseCase
            } returns getContinueSeriesBooksUseCase

            every {
                mock.getAllUserBooksUseCase
            } returns getAllUserBooksUseCase
        }
    }

    private fun stubBook(
        id: Int,
        title: String = "Book $id",
        bookSeries: BookSeries? = null,
    ): Book = Book(
        id = id,
        title = title,
        editions = emptyList(),
        defaultEdition = null,
        rating = 0.0,
        description = "",
        releaseYear = 2020,
        coverUrl = "https://covers.test/$id.jpg",
        authors = emptyList(),
        usersCount = 0,
        ratingsCount = 0,
        bookSeries = bookSeries,
        positionsInSeries = emptyList(),
        isCompilation = false,
        userBook = null,
    )

    // ----- OnLaunch -----

    @Nested
    inner class OnLaunch {
        @Test
        fun `updates continueSeriesBooks and clears loading flag on success`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val suggestion = seriesSuggestion(book = stubBook(id = 1))
            val collector = ContinueSeriesBooksCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            continueSeriesBooksFlow.emit(listOf(suggestion))
            allUserBooksFlow.emit(emptyList())

            // ----- Assert -----
            stateFlow.value.continueSeriesBooks shouldBe listOf(suggestion)
            stateFlow.value.loadingContinueSeriesBooks shouldBe false
            job.cancel()
        }

        @Test
        fun `clears loading flag and sets continueSeriesBooks to empty on failure`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            every {
                getContinueSeriesBooksUseCase()
            } returns kotlinx.coroutines.flow.flow {
                throw RuntimeException("use case error")
            }

            val collector = ContinueSeriesBooksCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            allUserBooksFlow.emit(emptyList())

            // ----- Assert -----
            stateFlow.value.loadingContinueSeriesBooks shouldBe false
            stateFlow.value.continueSeriesBooks shouldBe emptyList()
            job.cancel()
        }

        @Test
        fun `swaps in the library copy of the book and keeps the suggesting series`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val suggestion = seriesSuggestion(book = stubBook(id = 5))

            val userBook = stubBook(
                id = 5,
                title = "Library copy",
            )

            val collector = ContinueSeriesBooksCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            continueSeriesBooksFlow.emit(listOf(suggestion))
            allUserBooksFlow.emit(listOf(userBook))

            // ----- Assert -----
            stateFlow.value.continueSeriesBooks shouldBe listOf(suggestion.copy(book = userBook))
            job.cancel()
        }

        @Test
        fun `keeps fetched book when no matching user book is found`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val suggestion = seriesSuggestion(book = stubBook(id = 10))
            val userBook = stubBook(id = 99)
            val collector = ContinueSeriesBooksCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            continueSeriesBooksFlow.emit(listOf(suggestion))
            allUserBooksFlow.emit(listOf(userBook))

            // ----- Assert -----
            stateFlow.value.continueSeriesBooks shouldBe listOf(suggestion)
            job.cancel()
        }
    }
}

package nl.rhaydus.softcover.feature.explore.presentation.collector

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetQueriedBooksUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.ObserveLibraryCopiesUseCase
import nl.rhaydus.softcover.feature.explore.presentation.event.ExploreEvent
import nl.rhaydus.softcover.feature.explore.presentation.screenmodel.ExploreDependencies
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreLocalVariables
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreScreenUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class QueriedBooksCollectorTest {
    private lateinit var observeLibraryCopiesUseCase: ObserveLibraryCopiesUseCase
    private lateinit var getQueriedBooksUseCase: GetQueriedBooksUseCase
    private lateinit var dependencies: ExploreDependencies
    private lateinit var stateFlow: MutableStateFlow<ExploreScreenUiState>
    private lateinit var scope: ActionScope<ExploreScreenUiState, ExploreEvent, ExploreLocalVariables>
    private lateinit var queriedBooksFlow: MutableSharedFlow<List<Book>>

    @BeforeEach
    fun setUp() {
        queriedBooksFlow = MutableSharedFlow()
        observeLibraryCopiesUseCase = mockk()
        getQueriedBooksUseCase = mockk()
        stateFlow = MutableStateFlow(ExploreScreenUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(ExploreLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        every {
            observeLibraryCopiesUseCase(books = any())
        } answers { flowOf(firstArg()) }

        every {
            getQueriedBooksUseCase()
        } returns queriedBooksFlow

        dependencies = mockk<ExploreDependencies>(relaxed = true).also { mock ->
            every {
                mock.observeLibraryCopiesUseCase
            } returns observeLibraryCopiesUseCase

            every {
                mock.getQueriedBooksUseCase
            } returns getQueriedBooksUseCase
        }
    }

    private fun stubBook(id: Int): Book = mockk {
        every {
            this@mockk.id
        } returns id
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `shows the library copies of the fetched books`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val fetchedBook1 = stubBook(id = 1)
            val fetchedBook2 = stubBook(id = 2)
            val userBook1 = stubBook(id = 1)

            every {
                observeLibraryCopiesUseCase(books = listOf(fetchedBook1, fetchedBook2))
            } returns flowOf(listOf(userBook1, fetchedBook2))

            val collector = QueriedBooksCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            queriedBooksFlow.emit(listOf(fetchedBook1, fetchedBook2))

            // ----- Assert -----
            stateFlow.value.queriedBooks shouldBe listOf(userBook1, fetchedBook2)
            job.cancel()
        }

        @Test
        fun `follows a new set of fetched books`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val firstBook = stubBook(id = 3)
            val secondBook = stubBook(id = 4)
            val collector = QueriedBooksCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            queriedBooksFlow.emit(listOf(firstBook))

            // ----- Act -----
            queriedBooksFlow.emit(listOf(secondBook))

            // ----- Assert -----
            stateFlow.value.queriedBooks shouldBe listOf(secondBook)
            job.cancel()
        }
    }
}

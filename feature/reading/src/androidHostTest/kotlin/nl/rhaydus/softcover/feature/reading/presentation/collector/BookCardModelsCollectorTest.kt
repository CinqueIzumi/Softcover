package nl.rhaydus.softcover.feature.reading.presentation.collector

import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.plus
import nl.rhaydus.softcover.core.component.bookcard.BookCardKey
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.feature.reading.presentation.event.ReadingScreenEvent
import nl.rhaydus.softcover.feature.reading.presentation.screenmodel.ReadingScreenDependencies
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingLocalVariables
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookCardModelsCollectorTest {
    private lateinit var dependencies: ReadingScreenDependencies
    private lateinit var stateFlow: MutableStateFlow<ReadingScreenUiState>
    private lateinit var scope: ActionScope<ReadingScreenUiState, ReadingScreenEvent, ReadingLocalVariables>

    @BeforeEach
    fun setUp() {
        stateFlow = MutableStateFlow(ReadingScreenUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(ReadingLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        dependencies = mockk<ReadingScreenDependencies>(relaxed = true)
    }

    private fun book(id: Int): Book = Book(
        id = id,
        bookTitle = "Title $id",
        editions = emptyList(),
        defaultEdition = BookEdition(
            id = 100 + id,
            canonicalId = null,
            bookId = id,
            publisher = null,
            title = null,
            url = null,
            localImagePath = null,
            isbn10 = null,
            isbn13 = null,
            pages = 100,
            audioSeconds = null,
            authors = emptyList(),
            releaseYear = 2020,
            format = "Paperback",
            owned = false,
        ),
        rating = 0.0,
        description = "",
        releaseYear = 2020,
        coverUrl = "",
        authors = emptyList(),
        usersCount = 0,
        ratingsCount = 0,
        bookSeries = null,
        positionsInSeries = emptyList(),
        isCompilation = false,
        userBook = null,
    )

    @Nested
    inner class OnLaunch {
        @Test
        fun `builds the pick up next tiles in shelf order`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launch {
                BookCardModelsCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(wantToReadBooks = (1..3).map { book(it) }.toImmutableList())

            // ----- Assert -----
            stateFlow.value.pickUpNext.cards.map { it.key } shouldBe listOf(
                BookCardKey.Book(bookId = 1),
                BookCardKey.Book(bookId = 2),
                BookCardKey.Book(bookId = 3),
            )

            job.cancel()
        }

        @Test
        fun `shows pick up next stand-ins while the want to read shelf has not loaded`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launch {
                BookCardModelsCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(isRefreshing = true)

            // ----- Assert -----
            stateFlow.value.pickUpNext.cards.shouldNotBeEmpty()
            stateFlow.value.pickUpNext.cards.forEach { it.isLoading shouldBe true }
            job.cancel()
        }

        @Test
        fun `maps a loaded but empty want to read shelf to an empty list`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launch {
                BookCardModelsCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(wantToReadBooks = persistentListOf())

            // ----- Assert -----
            stateFlow.value.pickUpNext.cards shouldBe emptyList()
            job.cancel()
        }
        @Test
        fun `resolves each pick up next key back to its book`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launch {
                BookCardModelsCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            val shelf = listOf(book(7), book(8))

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(wantToReadBooks = shelf.toImmutableList())

            // ----- Assert -----
            val pickUpNext = stateFlow.value.pickUpNext
            pickUpNext[BookCardKey.Book(bookId = 7)] shouldBe shelf[0]
            pickUpNext[BookCardKey.Book(bookId = 8)] shouldBe shelf[1]
            job.cancel()
        }
    }
}

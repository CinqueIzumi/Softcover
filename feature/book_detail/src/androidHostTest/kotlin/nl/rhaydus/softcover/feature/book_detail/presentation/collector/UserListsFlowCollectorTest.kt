package nl.rhaydus.softcover.feature.book_detail.presentation.collector

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.ListEntry
import nl.rhaydus.softcover.core.domain.preview.PreviewData
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListEntriesForBooksUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveListSummariesUseCase
import nl.rhaydus.softcover.feature.book_detail.presentation.buildBookDetailUiState
import nl.rhaydus.softcover.feature.book_detail.presentation.event.BookDetailEvent
import nl.rhaydus.softcover.feature.book_detail.presentation.screenmodel.BookDetailDependencies
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailLocalVariables
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class UserListsFlowCollectorTest {
    private lateinit var dependencies: BookDetailDependencies
    private lateinit var stateFlow: MutableStateFlow<BookDetailUiState>
    private lateinit var summariesFlow: MutableStateFlow<List<BookListSummary>>
    private lateinit var entriesFlow: MutableStateFlow<List<ListEntry>>
    private lateinit var scope: ActionScope<BookDetailUiState, BookDetailEvent, BookDetailLocalVariables>

    private val list = BookListSummary(
        id = 2,
        name = "Winter reading",
        slug = "winter-reading",
        ranked = false,
        bookCount = 2,
    )

    @BeforeEach
    fun setUp() {
        stateFlow = MutableStateFlow(buildBookDetailUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(BookDetailLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        summariesFlow = MutableStateFlow(emptyList())
        entriesFlow = MutableStateFlow(emptyList())

        val observeSummaries = mockk<ObserveListSummariesUseCase>()

        every {
            observeSummaries()
        } returns summariesFlow

        // Answers only the entries of the books asked for, so a collector that asks for the wrong book sees none.
        val observeEntries = mockk<ObserveListEntriesForBooksUseCase>()

        every {
            observeEntries(bookIds = any())
        } answers {
            val bookIds = firstArg<Set<Int>>()

            entriesFlow.map { entries -> entries.filter { it.bookId in bookIds } }
        }

        dependencies = mockk<BookDetailDependencies>(relaxed = true)

        every {
            dependencies.observeListSummariesUseCase
        } returns observeSummaries

        every {
            dependencies.observeListEntriesForBooksUseCase
        } returns observeEntries
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `holds the list summaries and only the loaded book's entries`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val book = PreviewData.baseBook

            val thisBooksEntry = ListEntry(
                listId = list.id,
                bookId = book.id,
                editionId = 1,
                addedAt = null,
            )

            val job = launch {
                UserListsFlowCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            summariesFlow.value = listOf(list)

            entriesFlow.value = listOf(
                thisBooksEntry,
                ListEntry(
                    listId = list.id,
                    bookId = book.id + 1,
                    editionId = 1,
                    addedAt = null,
                ),
            )

            stateFlow.value = stateFlow.value.copy(book = book)

            // ----- Assert -----
            stateFlow.value.listSummaries shouldBe listOf(list)
            stateFlow.value.listEntries shouldBe listOf(thisBooksEntry)
            job.cancel()
        }

        @Test
        fun `holds no entries while the book has not loaded`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launch {
                UserListsFlowCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            summariesFlow.value = listOf(list)

            entriesFlow.value = listOf(
                ListEntry(
                    listId = list.id,
                    bookId = PreviewData.baseBook.id,
                    editionId = 1,
                    addedAt = null,
                ),
            )

            // ----- Assert -----
            stateFlow.value.listSummaries shouldBe listOf(list)
            stateFlow.value.listEntries shouldBe emptyList()
            job.cancel()
        }
    }
}

package nl.rhaydus.softcover.feature.book_detail.presentation.collector

import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.component.cover.CoverSource
import nl.rhaydus.softcover.core.component.lists.ListMembership
import nl.rhaydus.softcover.core.component.sheet.SheetHeaderTrailing
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.ListEntry
import nl.rhaydus.softcover.core.domain.preview.PreviewData
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetLibraryTabOrderAsFlowUseCase
import nl.rhaydus.softcover.feature.book_detail.presentation.buildBookDetailUiState
import nl.rhaydus.softcover.feature.book_detail.presentation.event.BookDetailEvent
import nl.rhaydus.softcover.feature.book_detail.presentation.screenmodel.BookDetailDependencies
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailLocalVariables
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ChooseListsCollectorTest {
    private lateinit var dependencies: BookDetailDependencies
    private lateinit var stateFlow: MutableStateFlow<BookDetailUiState>
    private lateinit var tabOrderFlow: MutableStateFlow<List<String>>
    private lateinit var scope: ActionScope<BookDetailUiState, BookDetailEvent, BookDetailLocalVariables>

    @BeforeEach
    fun setUp() {
        stateFlow = MutableStateFlow(buildBookDetailUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(BookDetailLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        tabOrderFlow = MutableStateFlow(emptyList())

        val getTabOrder = mockk<GetLibraryTabOrderAsFlowUseCase>()

        every {
            getTabOrder()
        } returns tabOrderFlow

        dependencies = mockk<BookDetailDependencies>(relaxed = true)

        every {
            dependencies.getLibraryTabOrderAsFlowUseCase
        } returns getTabOrder
    }

    private fun summary(
        id: Int,
        name: String,
        slug: String,
    ) = BookListSummary(
        id = id,
        name = name,
        slug = slug,
        ranked = false,
        bookCount = 1,
    )

    private fun entry(
        listId: Int,
        bookId: Int,
    ) = ListEntry(
        listId = listId,
        bookId = bookId,
        editionId = 1,
        addedAt = null,
    )

    @Nested
    inner class OnLaunch {
        @Test
        fun `a book with no editions takes its cover from the default edition`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val defaultEdition = PreviewData.baseEdition.copy(
                id = 42,
                url = "https://example.com/default.jpg",
                localImagePath = null,
            )

            val book = PreviewData.baseBook.copy(
                editions = persistentListOf(),
                defaultEdition = defaultEdition,
                coverUrl = "https://example.com/fallback.jpg",
                userBook = null,
            )

            val collector = ChooseListsCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.update {
                it.copy(
                    listSummaries = persistentListOf(
                        summary(
                            id = 2,
                            name = "Winter reading",
                            slug = "winter-reading",
                        ),
                    ),
                )
            }

            stateFlow.value = stateFlow.value.copy(book = book)

            // ----- Assert -----
            val trailing = stateFlow.value.chooseListsSheet?.scaffold?.header?.trailing
                .shouldBeInstanceOf<SheetHeaderTrailing.Jacket>()

            trailing.cover.source shouldBe CoverSource.Remote(
                url = "https://example.com/default.jpg",
                persistEditionId = 42,
            )

            job.cancel()
        }

        @Test
        fun `titles the sheet after the book and leaves the built-in Owned list out of the rows`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val book = PreviewData.baseBook

            val ownedList = summary(
                id = 1,
                name = "Owned",
                slug = "owned",
            )

            val customList = summary(
                id = 2,
                name = "Winter reading",
                slug = "winter-reading",
            )

            val collector = ChooseListsCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.update { it.copy(listSummaries = persistentListOf(ownedList, customList)) }
            stateFlow.value = stateFlow.value.copy(book = book)

            // ----- Assert -----
            val rowIds = stateFlow.value.chooseListsSheet?.rows.orEmpty().map { it.listId }
            rowIds shouldNotContain ownedList.id
            rowIds shouldBe listOf(customList.id)
            stateFlow.value.chooseListsSheet?.scaffold?.header?.section?.headlineText shouldBe "Shelve ${book.displayTitle}"
            job.cancel()
        }

        @Test
        fun `chooseListsSheet stays null while book has not loaded`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val customList = summary(
                id = 2,
                name = "Winter reading",
                slug = "winter-reading",
            )

            val collector = ChooseListsCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.update { it.copy(listSummaries = persistentListOf(customList)) }

            // ----- Assert -----
            stateFlow.value.chooseListsSheet shouldBe null
            job.cancel()
        }

        @Test
        fun `listsBeingMutated marks the matching row as pending`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val book = PreviewData.baseBook

            val customList = summary(
                id = 2,
                name = "Winter reading",
                slug = "winter-reading",
            )

            val collector = ChooseListsCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            stateFlow.update { it.copy(listSummaries = persistentListOf(customList)) }
            stateFlow.value = stateFlow.value.copy(book = book)

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(listsBeingMutated = persistentSetOf(customList.id))

            // ----- Assert -----
            stateFlow.value.chooseListsSheet?.rows?.first { it.listId == customList.id }?.isPending shouldBe true
            job.cancel()
        }

        @Test
        fun `a pending list keeps its pre-write row while its data changes underneath`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val book = PreviewData.baseBook

            val list = summary(
                id = 2,
                name = "Winter reading",
                slug = "winter-reading",
            )

            val collector = ChooseListsCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            stateFlow.update { it.copy(listSummaries = persistentListOf(list)) }

            stateFlow.update {
                it.copy(
                    listEntries = persistentListOf(
                        entry(
                            listId = list.id,
                            bookId = book.id,
                        ),
                    ),
                )
            }

            stateFlow.value = stateFlow.value.copy(book = book)
            stateFlow.value = stateFlow.value.copy(listsBeingMutated = persistentSetOf(list.id))

            // ----- Act -----
            stateFlow.update { it.copy(listEntries = persistentListOf()) }

            // ----- Assert -----
            val row = stateFlow.value.chooseListsSheet?.rows?.first { it.listId == list.id }.shouldNotBeNull()
            row.isPending shouldBe true
            row.membership shouldBe ListMembership.ALL
            job.cancel()
        }

        @Test
        fun `a row is on the list only when this book has an entry on it`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val book = PreviewData.baseBook

            val holdsThisBook = summary(
                id = 2,
                name = "Winter reading",
                slug = "winter-reading",
            )

            val holdsAnotherBook = summary(
                id = 3,
                name = "Summer reading",
                slug = "summer-reading",
            )

            val job = launch {
                ChooseListsCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.update { it.copy(listSummaries = persistentListOf(holdsThisBook, holdsAnotherBook)) }

            stateFlow.update {
                it.copy(
                    listEntries = persistentListOf(
                        entry(
                            listId = holdsThisBook.id,
                            bookId = book.id,
                        ),
                        entry(
                            listId = holdsAnotherBook.id,
                            bookId = book.id + 1,
                        ),
                    ),
                )
            }

            stateFlow.value = stateFlow.value.copy(book = book)

            // ----- Assert -----
            stateFlow.value.chooseListsSheet?.rows.orEmpty().associate { it.listId to it.membership } shouldBe mapOf(
                holdsThisBook.id to ListMembership.ALL,
                holdsAnotherBook.id to ListMembership.NONE,
            )

            job.cancel()
        }
    }

    @Nested
    inner class RowOrder {
        @Test
        fun `a tab order change re-emits the rows in the new order`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val book = PreviewData.baseBook

            val apple = summary(
                id = 2,
                name = "Apple",
                slug = "apple",
            )

            val zebra = summary(
                id = 1,
                name = "Zebra",
                slug = "zebra",
            )

            val job = launch {
                ChooseListsCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            stateFlow.update { it.copy(listSummaries = persistentListOf(zebra, apple)) }
            stateFlow.value = stateFlow.value.copy(book = book)

            // ----- Act -----
            tabOrderFlow.value = listOf("list-1")

            // ----- Assert -----
            stateFlow.value.chooseListsSheet?.rows.orEmpty().map { it.listId } shouldBe listOf(1, 2)
            job.cancel()
        }
    }
}

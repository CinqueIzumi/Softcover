package nl.rhaydus.softcover.feature.reading.presentation.collector

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveInProgressBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveInProgressSummaryUseCase
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.progress.ProgressSheetUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.domain.model.InProgressSummary
import nl.rhaydus.softcover.core.domain.model.ShelfBook
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.core.progresssheet.presentation.ProgressSheetState
import nl.rhaydus.softcover.feature.reading.presentation.event.ReadingScreenEvent
import nl.rhaydus.softcover.feature.reading.presentation.screenmodel.ReadingScreenDependencies
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingLocalVariables
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class CurrentlyReadingBooksCollectorTest {
    private val openProgressSheet = ProgressSheetState(
        requested = true,
        session = SheetSession.Open(model = ProgressSheetUiModel.previews.values.first()),
    )

    private lateinit var dependencies: ReadingScreenDependencies
    private lateinit var stateFlow: MutableStateFlow<ReadingScreenUiState>
    private lateinit var scope: ActionScope<ReadingScreenUiState, ReadingScreenEvent, ReadingLocalVariables>
    private lateinit var featuredFlow: MutableSharedFlow<List<ShelfBook>>
    private lateinit var summaryFlow: MutableSharedFlow<InProgressSummary>

    @BeforeEach
    fun setUp() {
        featuredFlow = MutableSharedFlow()
        summaryFlow = MutableSharedFlow()
        stateFlow = MutableStateFlow(ReadingScreenUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(ReadingLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        val observeInProgressBooksUseCase = mockk<ObserveInProgressBooksUseCase>()
        val observeInProgressSummaryUseCase = mockk<ObserveInProgressSummaryUseCase>()

        every {
            observeInProgressBooksUseCase(
                status = UserBookStatus.CURRENTLY_READING,
                limit = 1,
            )
        } returns featuredFlow

        every {
            observeInProgressSummaryUseCase(status = UserBookStatus.CURRENTLY_READING)
        } returns summaryFlow

        dependencies = mockk<ReadingScreenDependencies>(relaxed = true).also { mock ->
            every {
                mock.observeInProgressBooksUseCase
            } returns observeInProgressBooksUseCase

            every {
                mock.observeInProgressSummaryUseCase
            } returns observeInProgressSummaryUseCase
        }
    }

    private fun summary(bookCount: Int): InProgressSummary = InProgressSummary(
        bookCount = bookCount,
        averageProgress = null,
    )

    private fun TestScope.launchCollector() = launch {
        CurrentlyReadingBooksCollector().onLaunch(
            scope = scope,
            dependencies = dependencies,
        )
    }

    private suspend fun emit(
        featured: List<ShelfBook>,
        bookCount: Int,
    ) {
        featuredFlow.emit(featured)
        summaryFlow.emit(summary(bookCount = bookCount))
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `stores the featured book and summary, marks them loaded and leaves other state alone`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(
                isLoading = true,
                progressSheet = openProgressSheet,
            )

            val featured = mockk<ShelfBook>()
            val job = launchCollector()

            // ----- Act -----
            emit(
                featured = listOf(featured),
                bookCount = 2,
            )

            // ----- Assert -----
            stateFlow.value.featured shouldBe featured
            stateFlow.value.readingSummary shouldBe summary(bookCount = 2)
            stateFlow.value.hasLoadedBooks shouldBe true
            stateFlow.value.progressSheet shouldBe openProgressSheet
            stateFlow.value.isLoading shouldBe true
            job.cancel()
        }

        @Test
        fun `marks an empty shelf as loaded with no featured book`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launchCollector()

            // ----- Act -----
            emit(
                featured = emptyList(),
                bookCount = 0,
            )

            // ----- Assert -----
            stateFlow.value.featured shouldBe null
            stateFlow.value.hasLoadedBooks shouldBe true
            job.cancel()
        }

        @Test
        fun `has not loaded before both the featured book and the summary arrive`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launchCollector()

            // ----- Act -----
            featuredFlow.emit(listOf(mockk()))

            // ----- Assert -----
            stateFlow.value.hasLoadedBooks shouldBe false
            job.cancel()
        }

        @Test
        fun `follows the latest featured book`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val second = mockk<ShelfBook>()
            val job = launchCollector()

            emit(
                featured = listOf(mockk()),
                bookCount = 1,
            )

            // ----- Act -----
            featuredFlow.emit(listOf(second))

            // ----- Assert -----
            stateFlow.value.featured shouldBe second
            job.cancel()
        }
    }

    @Nested
    inner class AlsoReadingHeader {
        private suspend fun TestScope.eyebrowFor(bookCount: Int): String? {
            val job = launchCollector()

            emit(
                featured = emptyList(),
                bookCount = bookCount,
            )

            job.cancel()

            return stateFlow.value.alsoReadingHeader.shouldBeInstanceOf<SectionHeaderUiModel.Section>().eyebrow
        }

        @Test
        fun `reads 0 more with no books`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val bookCount = 0

            // ----- Act & Assert -----
            eyebrowFor(bookCount = bookCount) shouldBe "0 more books"
        }

        @Test
        fun `reads 0 more with only the featured book`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val bookCount = 1

            // ----- Act & Assert -----
            eyebrowFor(bookCount = bookCount) shouldBe "0 more books"
        }

        @Test
        fun `reads the singular One more with two books`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val bookCount = 2

            // ----- Act & Assert -----
            eyebrowFor(bookCount = bookCount) shouldBe "One more book"
        }

        @Test
        fun `reads the count of the books after the featured one`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val bookCount = 4

            // ----- Act & Assert -----
            eyebrowFor(bookCount = bookCount) shouldBe "3 more books"
        }
    }
}

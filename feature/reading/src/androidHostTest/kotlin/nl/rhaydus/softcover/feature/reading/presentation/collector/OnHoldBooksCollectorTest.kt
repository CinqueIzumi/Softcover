package nl.rhaydus.softcover.feature.reading.presentation.collector

import io.kotest.matchers.shouldBe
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
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.InProgressSummary
import nl.rhaydus.softcover.core.domain.model.ShelfBook
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.core.preferences.domain.usecase.ObserveOnHoldFoldedUseCase
import nl.rhaydus.softcover.feature.reading.presentation.event.ReadingScreenEvent
import nl.rhaydus.softcover.feature.reading.presentation.mapper.FAN_COVER_COUNT
import nl.rhaydus.softcover.feature.reading.presentation.screenmodel.ReadingScreenDependencies
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingLocalVariables
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnHoldBooksCollectorTest {
    private lateinit var dependencies: ReadingScreenDependencies
    private lateinit var stateFlow: MutableStateFlow<ReadingScreenUiState>
    private lateinit var scope: ActionScope<ReadingScreenUiState, ReadingScreenEvent, ReadingLocalVariables>
    private lateinit var summaryFlow: MutableSharedFlow<InProgressSummary>
    private lateinit var fanBooksFlow: MutableSharedFlow<List<ShelfBook>>
    private lateinit var foldedFlow: MutableStateFlow<Boolean>

    @BeforeEach
    fun setUp() {
        summaryFlow = MutableSharedFlow()
        fanBooksFlow = MutableSharedFlow()
        foldedFlow = MutableStateFlow(false)
        stateFlow = MutableStateFlow(ReadingScreenUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(ReadingLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        val observeInProgressSummaryUseCase = mockk<ObserveInProgressSummaryUseCase>()
        val observeInProgressBooksUseCase = mockk<ObserveInProgressBooksUseCase>()
        val observeOnHoldFoldedUseCase = mockk<ObserveOnHoldFoldedUseCase>()

        every {
            observeInProgressSummaryUseCase(status = UserBookStatus.PAUSED)
        } returns summaryFlow

        every {
            observeInProgressBooksUseCase(
                status = UserBookStatus.PAUSED,
                limit = FAN_COVER_COUNT,
            )
        } returns fanBooksFlow

        every {
            observeOnHoldFoldedUseCase()
        } returns foldedFlow

        dependencies = mockk<ReadingScreenDependencies>(relaxed = true).also { mock ->
            every {
                mock.observeInProgressSummaryUseCase
            } returns observeInProgressSummaryUseCase

            every {
                mock.observeInProgressBooksUseCase
            } returns observeInProgressBooksUseCase

            every {
                mock.observeOnHoldFoldedUseCase
            } returns observeOnHoldFoldedUseCase
        }
    }

    private fun shelfBook(): ShelfBook = ShelfBook(
        book = mockk<Book>(relaxed = true),
        deadline = null,
        userTags = emptyList(),
    )

    private fun TestScope.launchCollector() = launch {
        OnHoldBooksCollector().onLaunch(
            scope = scope,
            dependencies = dependencies,
        )
    }

    private suspend fun emit(
        bookCount: Int,
        fanBooks: Int,
    ) {
        summaryFlow.emit(
            InProgressSummary(
                bookCount = bookCount,
                averageProgress = null,
            ),
        )

        fanBooksFlow.emit(List(fanBooks) { shelfBook() })
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `counts every paused book and fans the fetched covers`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launchCollector()

            // ----- Act -----
            emit(
                bookCount = 40,
                fanBooks = 3,
            )

            // ----- Assert -----
            stateFlow.value.onHoldCount shouldBe 40
            stateFlow.value.onHoldFold.header.eyebrow shouldBe "On hold · 40 books"
            stateFlow.value.onHoldFold.fanCovers.size shouldBe 3
            job.cancel()
        }

        @Test
        fun `an empty shelf clears the count`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launchCollector()

            emit(
                bookCount = 1,
                fanBooks = 1,
            )

            // ----- Act -----
            emit(
                bookCount = 0,
                fanBooks = 0,
            )

            // ----- Assert -----
            stateFlow.value.onHoldCount shouldBe 0
            stateFlow.value.hasOnHold shouldBe false
            job.cancel()
        }

        @Test
        fun `a fold change reaches the state and keeps the count`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launchCollector()

            emit(
                bookCount = 1,
                fanBooks = 1,
            )

            // ----- Act -----
            foldedFlow.value = true

            // ----- Assert -----
            stateFlow.value.onHoldFold.folded shouldBe true
            stateFlow.value.onHoldCount shouldBe 1
            job.cancel()
        }

        @Test
        fun `does not gate the first load`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launchCollector()

            // ----- Act -----
            emit(
                bookCount = 0,
                fanBooks = 0,
            )

            // ----- Assert -----
            stateFlow.value.isLoading shouldBe ReadingScreenUiState().isLoading
            stateFlow.value.hasLoadedBooks shouldBe false
            job.cancel()
        }
    }
}

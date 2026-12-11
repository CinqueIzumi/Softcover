package nl.rhaydus.softcover.feature.reading.presentation.collector

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.component.header.PageMastheadSubtitle
import nl.rhaydus.softcover.core.domain.model.InProgressSummary
import nl.rhaydus.softcover.feature.reading.presentation.event.ReadingScreenEvent
import nl.rhaydus.softcover.feature.reading.presentation.screenmodel.ReadingScreenDependencies
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingLocalVariables
import nl.rhaydus.softcover.feature.reading.presentation.state.ReadingScreenUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class MastheadCollectorTest {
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

    private fun summary(
        bookCount: Int,
        averageProgress: Float? = null,
    ): InProgressSummary = InProgressSummary(
        bookCount = bookCount,
        averageProgress = averageProgress,
    )

    private fun launchCollector(testScope: TestScope): Job = testScope.launch {
        MastheadCollector().onLaunch(
            scope = scope,
            dependencies = dependencies,
        )
    }

    @Nested
    inner class Masthead {
        @Test
        fun `subtitle counts zero books`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(
                readingSummary = summary(bookCount = 0),
                hasLoadedBooks = true,
            )

            // ----- Act -----
            val job = launchCollector(this)

            // ----- Assert -----
            stateFlow.value.masthead.shouldNotBeNull().subtitle shouldBe PageMastheadSubtitle.Text("0 books on the go")
            job.cancel()
        }

        @Test
        fun `subtitle uses the singular for exactly one book without progress`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(
                readingSummary = summary(bookCount = 1),
                hasLoadedBooks = true,
            )

            // ----- Act -----
            val job = launchCollector(this)

            // ----- Assert -----
            stateFlow.value.masthead.shouldNotBeNull().subtitle shouldBe PageMastheadSubtitle.Text("One book on the go")
            job.cancel()
        }

        @Test
        fun `subtitle counts several books`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(
                readingSummary = summary(bookCount = 3),
                hasLoadedBooks = true,
            )

            // ----- Act -----
            val job = launchCollector(this)

            // ----- Assert -----
            stateFlow.value.masthead.shouldNotBeNull().subtitle shouldBe PageMastheadSubtitle.Text("3 books on the go")
            job.cancel()
        }

        @Test
        fun `subtitle appends the rounded average progress`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(
                readingSummary = summary(
                    bookCount = 2,
                    averageProgress = 59.6f,
                ),
                hasLoadedBooks = true,
            )

            // ----- Act -----
            val job = launchCollector(this)

            // ----- Assert -----
            stateFlow.value.masthead.shouldNotBeNull().subtitle shouldBe PageMastheadSubtitle.Text(
                "2 books on the go · 60% through, on average",
            )

            job.cancel()
        }

        @Test
        fun `recomputes the subtitle when the summary changes`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(
                readingSummary = summary(bookCount = 0),
                hasLoadedBooks = true,
            )

            val job = launchCollector(this)

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(readingSummary = summary(bookCount = 1))

            // ----- Assert -----
            stateFlow.value.masthead.shouldNotBeNull().subtitle shouldBe PageMastheadSubtitle.Text("One book on the go")
            job.cancel()
        }

        @Test
        fun `is null before the books have loaded`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(
                readingSummary = summary(bookCount = 1),
                hasLoadedBooks = false,
            )

            // ----- Act -----
            val job = launchCollector(this)

            // ----- Assert -----
            stateFlow.value.masthead.shouldBeNull()
            job.cancel()
        }

        @Test
        fun `is built once the books have loaded`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(hasLoadedBooks = false)
            val job = launchCollector(this)

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(hasLoadedBooks = true)

            // ----- Assert -----
            stateFlow.value.masthead.shouldNotBeNull()
            job.cancel()
        }

        @Test
        fun `eyebrow follows isRefreshing`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(
                hasLoadedBooks = true,
                isRefreshing = false,
            )

            val job = launchCollector(this)
            val idleEyebrow = stateFlow.value.masthead.shouldNotBeNull().eyebrow

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(isRefreshing = true)
            val refreshingEyebrow = stateFlow.value.masthead.shouldNotBeNull().eyebrow
            stateFlow.value = stateFlow.value.copy(isRefreshing = false)

            // ----- Assert -----
            idleEyebrow shouldBe mastheadEyebrowFor(isRefreshing = false)
            refreshingEyebrow shouldBe mastheadEyebrowFor(isRefreshing = true)
            stateFlow.value.masthead.shouldNotBeNull().eyebrow shouldBe idleEyebrow
            job.cancel()
        }
    }

    @Nested
    inner class CompactMasthead {
        @Test
        fun `shares the same title and subtitle as the regular masthead`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(
                readingSummary = summary(bookCount = 2),
                hasLoadedBooks = true,
            )

            // ----- Act -----
            val job = launchCollector(this)

            // ----- Assert -----
            val compact = stateFlow.value.compactMasthead.shouldNotBeNull()
            val regular = stateFlow.value.masthead.shouldNotBeNull()
            compact.title shouldBe regular.title
            compact.subtitle shouldBe regular.subtitle
            job.cancel()
        }

        @Test
        fun `is null before the books have loaded`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(hasLoadedBooks = false)

            // ----- Act -----
            val job = launchCollector(this)

            // ----- Assert -----
            stateFlow.value.compactMasthead.shouldBeNull()
            job.cancel()
        }
    }

    @Nested
    inner class MastheadRefresh {
        @Test
        fun `is disabled while refreshing and enabled once refreshing ends`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(isRefreshing = true)
            val job = launchCollector(this)
            val whileRefreshing = stateFlow.value.mastheadRefresh

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(isRefreshing = false)

            // ----- Assert -----
            whileRefreshing.enabled shouldBe false
            stateFlow.value.mastheadRefresh.enabled shouldBe true
            job.cancel()
        }

        @Test
        fun `ignores first-load isLoading`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = ReadingScreenUiState(
                isLoading = true,
                isRefreshing = false,
            )

            // ----- Act -----
            val job = launchCollector(this)

            // ----- Assert -----
            stateFlow.value.mastheadRefresh.enabled shouldBe true
            job.cancel()
        }
    }
}

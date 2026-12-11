package nl.rhaydus.softcover.feature.explore.presentation.collector

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.lists.domain.usecase.ObserveHiddenRecommendationsCountUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetDismissedContinueSeriesBooksCountUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetDismissedContinueSeriesCountUseCase
import nl.rhaydus.softcover.feature.explore.presentation.event.HiddenSuggestionsEvent
import nl.rhaydus.softcover.feature.explore.presentation.screenmodel.HiddenSuggestionsDependencies
import nl.rhaydus.softcover.feature.explore.presentation.state.HiddenSuggestionsLocalVariables
import nl.rhaydus.softcover.feature.explore.presentation.state.HiddenSuggestionsUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class DismissedSuggestionsCollectorTest {
    private lateinit var booksCountFlow: MutableSharedFlow<Int>
    private lateinit var seriesCountFlow: MutableSharedFlow<Int>
    private lateinit var recommendationsCountFlow: MutableSharedFlow<Int>
    private lateinit var dependencies: HiddenSuggestionsDependencies
    private lateinit var stateFlow: MutableStateFlow<HiddenSuggestionsUiState>
    private lateinit var scope: ActionScope<HiddenSuggestionsUiState, HiddenSuggestionsEvent, HiddenSuggestionsLocalVariables>

    @BeforeEach
    fun setUp() {
        booksCountFlow = MutableSharedFlow()
        seriesCountFlow = MutableSharedFlow()
        recommendationsCountFlow = MutableSharedFlow()
        stateFlow = MutableStateFlow(HiddenSuggestionsUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(HiddenSuggestionsLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        val booksCount = mockk<GetDismissedContinueSeriesBooksCountUseCase>()
        val seriesCount = mockk<GetDismissedContinueSeriesCountUseCase>()
        val recommendationsCount = mockk<ObserveHiddenRecommendationsCountUseCase>()

        every {
            booksCount()
        } returns booksCountFlow

        every {
            seriesCount()
        } returns seriesCountFlow

        every {
            recommendationsCount()
        } returns recommendationsCountFlow

        dependencies = mockk<HiddenSuggestionsDependencies>(relaxed = true).also { mock ->
            every {
                mock.getDismissedContinueSeriesBooksCountUseCase
            } returns booksCount

            every {
                mock.getDismissedContinueSeriesCountUseCase
            } returns seriesCount

            every {
                mock.observeHiddenRecommendationsCountUseCase
            } returns recommendationsCount
        }
    }

    private fun launchCollector(testScope: TestScope): Job = testScope.launch {
        DismissedSuggestionsCollector().onLaunch(
            scope = scope,
            dependencies = dependencies,
        )
    }

    private suspend fun emitCounts(
        books: Int,
        series: Int,
        recommendations: Int,
    ) {
        booksCountFlow.emit(books)
        seriesCountFlow.emit(series)
        recommendationsCountFlow.emit(recommendations)
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `writes each group's count to its header and leaves loading`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launchCollector(this)

            // ----- Act -----
            emitCounts(
                books = 3,
                series = 2,
                recommendations = 1,
            )

            // ----- Assert -----
            val state = stateFlow.value
            state.isLoading shouldBe false
            state.hiddenBooksGroupHeader.count shouldBe "3"
            state.hiddenSeriesGroupHeader.count shouldBe "2"
            state.hiddenRecommendationsGroupHeader.count shouldBe "1"
            state.hiddenBooksGroupHeader.header.isLoading shouldBe false
            state.isEmpty shouldBe false
            job.cancel()
        }

        @Test
        fun `settles to the empty state when nothing is hidden`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launchCollector(this)

            // ----- Act -----
            emitCounts(
                books = 0,
                series = 0,
                recommendations = 0,
            )

            // ----- Assert -----
            stateFlow.value.isLoading shouldBe false
            stateFlow.value.isEmpty shouldBe true
            job.cancel()
        }

        @Test
        fun `stays loading until every count has emitted`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launchCollector(this)

            // ----- Act -----
            booksCountFlow.emit(3)
            seriesCountFlow.emit(2)

            // ----- Assert -----
            stateFlow.value shouldBe HiddenSuggestionsUiState()
            job.cancel()
        }

        @Test
        fun `a later count change updates only its own group`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launchCollector(this)

            emitCounts(
                books = 3,
                series = 2,
                recommendations = 1,
            )

            // ----- Act -----
            seriesCountFlow.emit(1)

            // ----- Assert -----
            stateFlow.value.hiddenSeriesGroupHeader.count shouldBe "1"
            stateFlow.value.hiddenBooksGroupHeader.count shouldBe "3"
            stateFlow.value.hiddenRecommendationsGroupHeader.count shouldBe "1"
            job.cancel()
        }
    }
}

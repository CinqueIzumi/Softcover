package nl.rhaydus.softcover.feature.profile.presentation.collector

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveUnfetchedUserBookCountUseCase
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.domain.model.StatsScope
import nl.rhaydus.softcover.core.domain.util.ObserveCurrentDateUseCase
import nl.rhaydus.softcover.core.profile.domain.model.ReadingHistory
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderStanding
import nl.rhaydus.softcover.core.profile.domain.model.RecommendersInRange
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveRecommendersInRangeUseCase
import nl.rhaydus.softcover.feature.profile.presentation.event.StatsAtlasEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.atlasScopeChips
import nl.rhaydus.softcover.feature.profile.presentation.mapper.statsScopeKey
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.StatsAtlasDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommendersSectionCollectorTest {
    private lateinit var observeRecommendersInRangeUseCase: ObserveRecommendersInRangeUseCase
    private lateinit var observeUnfetchedUserBookCountUseCase: ObserveUnfetchedUserBookCountUseCase
    private lateinit var dependencies: StatsAtlasDependencies
    private lateinit var unfetchedCountFlow: MutableStateFlow<Int>
    private lateinit var stateFlow: MutableStateFlow<StatsAtlasUiState>
    private lateinit var scope: ActionScope<StatsAtlasUiState, StatsAtlasEvent, StatsAtlasLocalVariables>
    private val requestedRanges: MutableList<StatsRange> = mutableListOf()

    private val recommenders = RecommendersInRange(
        baseCount = 10,
        recommendedBookCount = 2,
        hasAnyRecommendation = true,
        people = listOf(
            RecommenderStanding(
                recommender = Recommender(
                    id = 5,
                    name = "Sam",
                    note = null,
                ),
                record = RecommenderRecord(
                    recommended = 2,
                    read = 1,
                    averageRating = null,
                    stillOnYourList = 0,
                ),
            ),
        ),
    )

    @BeforeEach
    fun setUp() {
        requestedRanges.clear()
        unfetchedCountFlow = MutableStateFlow(0)
        stateFlow = MutableStateFlow(StatsAtlasUiState(readingHistory = ReadingHistory()))

        observeRecommendersInRangeUseCase = mockk()
        observeUnfetchedUserBookCountUseCase = mockk()

        every {
            observeRecommendersInRangeUseCase(any())
        } answers {
            requestedRanges += firstArg<StatsRange>()
            flowOf(recommenders)
        }

        every {
            observeUnfetchedUserBookCountUseCase()
        } returns unfetchedCountFlow

        val observeCurrentDateUseCase = mockk<ObserveCurrentDateUseCase>()

        every {
            observeCurrentDateUseCase()
        } returns flowOf(
            LocalDate(
                2026,
                10,
                23,
            ),
        )

        dependencies = mockk(relaxed = true)

        every {
            dependencies.observeRecommendersInRangeUseCase
        } returns observeRecommendersInRangeUseCase

        every {
            dependencies.observeUnfetchedUserBookCountUseCase
        } returns observeUnfetchedUserBookCountUseCase

        every {
            dependencies.observeCurrentDateUseCase
        } returns observeCurrentDateUseCase

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(StatsAtlasLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `fills the section from the recommenders of the selected scope`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launch {
                RecommendersSectionCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            val section = stateFlow.value.recommendersSection

            // ----- Assert -----
            listOf(section.rows.map { it.name }, section.header.isLoading, requestedRanges) shouldBe
                listOf(listOf("Sam"), false, listOf(StatsRange.Unbounded))

            job.cancel()
        }

        @Test
        fun `stays idle until the reading history has landed`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = StatsAtlasUiState(readingHistory = null)

            val job = launch {
                RecommendersSectionCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            val before = requestedRanges.size

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(readingHistory = ReadingHistory())

            // ----- Assert -----
            listOf(before, requestedRanges.size) shouldBe listOf(0, 1)
            job.cancel()
        }

        @Test
        fun `keeps the loading stand-in until the library is fully fetched`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            unfetchedCountFlow.value = 3

            val job = launch {
                RecommendersSectionCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            val whileUnfilled = stateFlow.value.recommendersSection.header.isLoading

            // ----- Act -----
            unfetchedCountFlow.value = 0

            // ----- Assert -----
            listOf(whileUnfilled, stateFlow.value.recommendersSection.header.isLoading) shouldBe
                listOf(true, false)

            job.cancel()
        }

        @Test
        fun `observes again when the selected scope changes`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launch {
                RecommendersSectionCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            val before = requestedRanges.size
            val key = statsScopeKey(StatsScope.CalendarYear(2025))

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(
                selectedScopeKey = key,
                scopeChips = atlasScopeChips(
                    yearsRead = listOf(2025),
                    selectedKey = key,
                ),
            )

            // ----- Assert -----
            listOf(before, requestedRanges.size, requestedRanges.last() == StatsRange.Unbounded) shouldBe
                listOf(1, 2, false)

            job.cancel()
        }

        @Test
        fun `writes chapter 07's finding to its contents row`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val collector = RecommendersSectionCollector()

            // ----- Act -----
            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Assert -----
            val row = stateFlow.value.contentsRows.single { it.chapter == AtlasChapter.RECOMMENDERS_AND_SPENDING }

            row.finding to row.isLoading shouldBe ("Too few picks read to say" to false)
            job.cancel()
        }
    }
}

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
import nl.rhaydus.softcover.core.domain.model.Currency
import nl.rhaydus.softcover.core.domain.model.StatsRange
import nl.rhaydus.softcover.core.domain.util.ObserveCurrentDateUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetCurrenciesUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetUsualCurrencyAsFlowUseCase
import nl.rhaydus.softcover.core.profile.domain.model.CurrencySpend
import nl.rhaydus.softcover.core.profile.domain.model.ReadingHistory
import nl.rhaydus.softcover.core.profile.domain.model.SourceSpend
import nl.rhaydus.softcover.core.profile.domain.model.SpendSource
import nl.rhaydus.softcover.core.profile.domain.model.SpendStats
import nl.rhaydus.softcover.core.profile.domain.usecase.ObserveSpendStatsUseCase
import nl.rhaydus.softcover.feature.profile.presentation.event.StatsAtlasEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.StatsAtlasDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasChapter
import nl.rhaydus.softcover.feature.profile.presentation.state.AtlasContentsMark
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class SpendingSectionCollectorTest {
    private val eur = Currency(
        code = "EUR",
        name = "Euro",
        symbol = "€",
        fractionDigits = 2,
    )

    private lateinit var observeSpendStatsUseCase: ObserveSpendStatsUseCase
    private lateinit var observeUnfetchedUserBookCountUseCase: ObserveUnfetchedUserBookCountUseCase
    private lateinit var dependencies: StatsAtlasDependencies
    private lateinit var unfetchedCountFlow: MutableStateFlow<Int>
    private lateinit var stateFlow: MutableStateFlow<StatsAtlasUiState>
    private lateinit var scope: ActionScope<StatsAtlasUiState, StatsAtlasEvent, StatsAtlasLocalVariables>
    private val requestedRanges: MutableList<StatsRange> = mutableListOf()

    private val stats = SpendStats(
        countedBooks = 3,
        pricedBooks = 2,
        currencies = listOf(
            CurrencySpend(
                currencyCode = "EUR",
                totalThousandths = 98_000,
                pricedBooks = 2,
                medianThousandths = 49_000,
                sources = listOf(
                    SourceSpend(
                        SpendSource.NotNoted,
                        98_000,
                        2,
                    ),
                ),
            ),
        ),
    )

    @BeforeEach
    fun setUp() {
        requestedRanges.clear()
        unfetchedCountFlow = MutableStateFlow(0)
        stateFlow = MutableStateFlow(StatsAtlasUiState(readingHistory = ReadingHistory()))

        observeSpendStatsUseCase = mockk()
        observeUnfetchedUserBookCountUseCase = mockk()

        every {
            observeSpendStatsUseCase(any())
        } answers {
            requestedRanges += firstArg<StatsRange>()
            flowOf(stats)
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

        val getCurrenciesUseCase = mockk<GetCurrenciesUseCase>()

        every {
            getCurrenciesUseCase()
        } returns listOf(eur)

        val getUsualCurrencyAsFlowUseCase = mockk<GetUsualCurrencyAsFlowUseCase>()

        every {
            getUsualCurrencyAsFlowUseCase()
        } returns flowOf(eur)

        dependencies = mockk(relaxed = true)

        every {
            dependencies.observeSpendStatsUseCase
        } returns observeSpendStatsUseCase

        every {
            dependencies.observeUnfetchedUserBookCountUseCase
        } returns observeUnfetchedUserBookCountUseCase

        every {
            dependencies.observeCurrentDateUseCase
        } returns observeCurrentDateUseCase

        every {
            dependencies.getCurrenciesUseCase
        } returns getCurrenciesUseCase

        every {
            dependencies.getUsualCurrencyAsFlowUseCase
        } returns getUsualCurrencyAsFlowUseCase

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(StatsAtlasLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `fills the section from the stats of the selected scope`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launch {
                SpendingSectionCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            val section = stateFlow.value.spendingSection

            // ----- Assert -----
            listOf(section.spent?.stat?.value, section.spent?.caption, requestedRanges) shouldBe
                listOf(98.0, "All in EUR.", listOf(StatsRange.Unbounded))

            job.cancel()
        }

        @Test
        fun `stays idle until the reading history has landed`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = StatsAtlasUiState(readingHistory = null)

            val job = launch {
                SpendingSectionCollector().onLaunch(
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
        fun `keeps the masked section until the library is fully fetched`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            unfetchedCountFlow.value = 3

            val job = launch {
                SpendingSectionCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            val whileUnfilled = stateFlow.value.spendingSection.isLoading

            // ----- Act -----
            unfetchedCountFlow.value = 0

            // ----- Assert -----
            listOf(whileUnfilled, stateFlow.value.spendingSection.isLoading) shouldBe listOf(true, false)
            job.cancel()
        }

        @Test
        fun `writes what was spent as chapter 07's mark`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val collector = SpendingSectionCollector()

            // ----- Act -----
            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Assert -----
            stateFlow.value.contentsRows.single { it.chapter == AtlasChapter.RECOMMENDERS_AND_SPENDING }.mark shouldBe
                AtlasContentsMark.Figure("€98")

            job.cancel()
        }
    }
}

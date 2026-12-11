package nl.rhaydus.softcover.feature.library.presentation.collector

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.model.BookShelf
import nl.rhaydus.softcover.core.domain.model.ShelfStats
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.core.presentation.model.LibraryTab
import nl.rhaydus.softcover.feature.library.presentation.event.LibraryEvent
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.LibraryDependencies
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryLocalVariables
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ShelfStatsCollectorTest {
    private lateinit var dependencies: LibraryDependencies
    private lateinit var stateFlow: MutableStateFlow<LibraryUiState>
    private lateinit var scope: ActionScope<LibraryUiState, LibraryEvent, LibraryLocalVariables>

    private val readingTab = LibraryTab.Status.of(UserBookStatus.CURRENTLY_READING)

    private val customListTab = LibraryTab.CustomList(
        listId = 42,
        listName = "Winter reading",
    )

    @BeforeEach
    fun setUp() {
        stateFlow = MutableStateFlow(LibraryUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(LibraryLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        dependencies = mockk(relaxed = true)
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `a status tab's stats come from the shelf stats of its status`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val readingStats = ShelfStats(
                itemCount = 4,
                totalPages = 1200,
            )

            every {
                dependencies.observeShelfStatsUseCase(
                    BookShelf.Status(status = UserBookStatus.CURRENTLY_READING),
                    any(),
                )
            } returns flowOf(readingStats)

            stateFlow.value = LibraryUiState(visibleTabs = persistentListOf(readingTab))

            // ----- Act -----
            val job = launch {
                ShelfStatsCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Assert -----
            stateFlow.value.tabStatsFor(readingTab.id) shouldBe readingStats
            job.cancel()
        }

        @Test
        fun `a custom list tab's stats come from the list stats of its id`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val listStats = ShelfStats(
                itemCount = 7,
                totalPages = 0,
            )

            every {
                dependencies.observeListStatsUseCase(
                    42,
                    any(),
                )
            } returns flowOf(listStats)

            stateFlow.value = LibraryUiState(visibleTabs = persistentListOf(customListTab))

            // ----- Act -----
            val job = launch {
                ShelfStatsCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Assert -----
            stateFlow.value.tabStatsFor(customListTab.id) shouldBe listStats
            job.cancel()
        }

        @Test
        fun `loading ends once the All tab's stats arrive`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            every {
                dependencies.observeShelfStatsUseCase(
                    any(),
                    any(),
                )
            } returns flowOf(
                ShelfStats(
                    itemCount = 1,
                    totalPages = 10,
                ),
            )

            val job = launch {
                ShelfStatsCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.value = LibraryUiState(
                visibleTabs = persistentListOf(LibraryTab.All, LibraryTab.Status.of(UserBookStatus.READ)),
                tabsLoaded = true,
                isLoading = true,
            )

            // ----- Assert -----
            stateFlow.value.isLoading shouldBe false
            job.cancel()
        }

        @Test
        fun `loading stays on while the tabs have not loaded`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val job = launch {
                ShelfStatsCollector().onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.value = LibraryUiState(
                visibleTabs = persistentListOf(LibraryTab.All),
                tabsLoaded = false,
                isLoading = true,
            )

            // ----- Assert -----
            stateFlow.value.isLoading shouldBe true
            job.cancel()
        }
    }
}

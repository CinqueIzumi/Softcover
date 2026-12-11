package nl.rhaydus.softcover.feature.settings.presentation.collector

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveLibraryStatusCountsUseCase
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.feature.settings.presentation.event.LibraryVisibilitySettingsEvent
import nl.rhaydus.softcover.feature.settings.presentation.screenmodel.LibraryVisibilitySettingsDependencies
import nl.rhaydus.softcover.feature.settings.presentation.state.LibraryVisibilitySettingsLocalVariables
import nl.rhaydus.softcover.feature.settings.presentation.state.LibraryVisibilitySettingsUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class LibraryTabCountsCollectorTest {
    private lateinit var observeLibraryStatusCountsUseCase: ObserveLibraryStatusCountsUseCase
    private lateinit var dependencies: LibraryVisibilitySettingsDependencies
    private lateinit var stateFlow: MutableStateFlow<LibraryVisibilitySettingsUiState>
    private lateinit var scope: ActionScope<
        LibraryVisibilitySettingsUiState,
        LibraryVisibilitySettingsEvent,
        LibraryVisibilitySettingsLocalVariables,
    >
    private lateinit var countsFlow: MutableSharedFlow<Map<BookStatus, Int>>

    @BeforeEach
    fun setUp() {
        countsFlow = MutableSharedFlow(replay = 1)
        observeLibraryStatusCountsUseCase = mockk()
        stateFlow = MutableStateFlow(LibraryVisibilitySettingsUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(LibraryVisibilitySettingsLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        every {
            observeLibraryStatusCountsUseCase()
        } returns countsFlow

        dependencies = mockk<LibraryVisibilitySettingsDependencies>(relaxed = true).also { mock ->
            every {
                mock.observeLibraryStatusCountsUseCase
            } returns observeLibraryStatusCountsUseCase
        }
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `counts books per status code including Paused`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val collector = LibraryTabCountsCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            val counts = mapOf(
                BookStatus.Reading to 3,
                BookStatus.WantToRead to 5,
                BookStatus.Read to 9,
                BookStatus.Paused to 4,
                BookStatus.DidNotFinish to 2,
            )

            // ----- Act -----
            countsFlow.emit(counts)

            // ----- Assert -----
            stateFlow.value.statusCounts shouldBe mapOf(
                BookStatus.Reading.code to 3,
                BookStatus.WantToRead.code to 5,
                BookStatus.Read.code to 9,
                BookStatus.Paused.code to 4,
                BookStatus.DidNotFinish.code to 2,
            )

            job.cancel()
        }

        @Test
        fun `total count sums every status, books only on a list included`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val collector = LibraryTabCountsCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            val counts = mapOf(
                BookStatus.Reading to 2,
                BookStatus.Paused to 1,
                BookStatus.Read to 4,
                BookStatus.None to 3,
            )

            // ----- Act -----
            countsFlow.emit(counts)

            // ----- Assert -----
            stateFlow.value.totalCount shouldBe 10
            job.cancel()
        }

        @Test
        fun `ordered entries show Paused right after Currently Reading with its count`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val collector = LibraryTabCountsCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            val counts = mapOf(
                BookStatus.Reading to 3,
                BookStatus.WantToRead to 5,
                BookStatus.Read to 9,
                BookStatus.Paused to 4,
                BookStatus.DidNotFinish to 2,
            )

            // ----- Act -----
            countsFlow.emit(counts)

            // ----- Assert -----
            stateFlow.value.orderedEntries.map { it.label } shouldBe listOf(
                "All",
                "Currently Reading",
                "Paused",
                "Want to Read",
                "Read",
                "Did Not Finish",
            )

            stateFlow.value.orderedEntries.map { it.count } shouldBe listOf(
                23,
                3,
                4,
                5,
                9,
                2,
            )

            job.cancel()
        }

        @Test
        fun `a status with no books renders as zero in the entries`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val collector = LibraryTabCountsCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            val counts = mapOf(
                BookStatus.Reading to 2,
                BookStatus.Read to 1,
            )

            // ----- Act -----
            countsFlow.emit(counts)

            // ----- Assert -----
            stateFlow.value.orderedEntries.map { it.count } shouldBe listOf(
                3,
                2,
                0,
                0,
                1,
                0,
            )

            job.cancel()
        }

        @Test
        fun `updates to the latest counts when the flow emits again`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val collector = LibraryTabCountsCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            countsFlow.emit(
                mapOf(
                    BookStatus.Paused to 1,
                ),
            )

            // ----- Act -----
            countsFlow.emit(
                mapOf(
                    BookStatus.Paused to 3,
                    BookStatus.Read to 1,
                ),
            )

            // ----- Assert -----
            stateFlow.value.totalCount shouldBe 4

            stateFlow.value.statusCounts shouldBe mapOf(
                BookStatus.Paused.code to 3,
                BookStatus.Read.code to 1,
            )

            job.cancel()
        }
    }
}

package nl.rhaydus.softcover.feature.explore.presentation.collector

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.feature.explore.domain.usecase.GetFeaturedUpcomingReleaseUseCase
import nl.rhaydus.softcover.feature.explore.domain.usecase.ObserveLibraryCopiesUseCase
import nl.rhaydus.softcover.feature.explore.presentation.event.ExploreEvent
import nl.rhaydus.softcover.feature.explore.presentation.screenmodel.ExploreDependencies
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreLocalVariables
import nl.rhaydus.softcover.feature.explore.presentation.state.ExploreScreenUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class FeaturedUpcomingReleaseCollectorTest {
    private lateinit var getFeaturedUpcomingReleaseUseCase: GetFeaturedUpcomingReleaseUseCase
    private lateinit var observeLibraryCopiesUseCase: ObserveLibraryCopiesUseCase
    private lateinit var dependencies: ExploreDependencies
    private lateinit var stateFlow: MutableStateFlow<ExploreScreenUiState>
    private lateinit var scope: ActionScope<ExploreScreenUiState, ExploreEvent, ExploreLocalVariables>
    private lateinit var libraryCopiesFlow: MutableSharedFlow<List<Book>>

    @BeforeEach
    fun setUp() {
        libraryCopiesFlow = MutableSharedFlow()
        getFeaturedUpcomingReleaseUseCase = mockk()
        observeLibraryCopiesUseCase = mockk()
        stateFlow = MutableStateFlow(ExploreScreenUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(ExploreLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        every {
            observeLibraryCopiesUseCase(books = any())
        } returns libraryCopiesFlow

        dependencies = mockk<ExploreDependencies>(relaxed = true).also { mock ->
            every {
                mock.getFeaturedUpcomingReleaseUseCase
            } returns getFeaturedUpcomingReleaseUseCase

            every {
                mock.observeLibraryCopiesUseCase
            } returns observeLibraryCopiesUseCase
        }
    }

    private fun stubBook(id: Int): Book = mockk {
        every {
            this@mockk.id
        } returns id
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `clears loading and leaves featuredUpcomingRelease null when there is no qualifying book`() =
            runTest(UnconfinedTestDispatcher()) {
                // ----- Arrange -----
                coEvery {
                    getFeaturedUpcomingReleaseUseCase()
                } returns Result.success(null)

                val collector = FeaturedUpcomingReleaseCollector()

                // ----- Act -----
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )

                // ----- Assert -----
                stateFlow.value.loadingFeaturedUpcomingRelease shouldBe false
                stateFlow.value.featuredUpcomingRelease shouldBe null

                coVerify(exactly = 0) {
                    observeLibraryCopiesUseCase(books = any())
                }
            }

        @Test
        fun `clears loading and leaves featuredUpcomingRelease null when the use case fails`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            coEvery {
                getFeaturedUpcomingReleaseUseCase()
            } returns Result.failure(RuntimeException("network error"))

            val collector = FeaturedUpcomingReleaseCollector()

            // ----- Act -----
            collector.onLaunch(
                scope = scope,
                dependencies = dependencies,
            )

            // ----- Assert -----
            stateFlow.value.loadingFeaturedUpcomingRelease shouldBe false
            stateFlow.value.featuredUpcomingRelease shouldBe null
        }

        @Test
        fun `shows the library copy of the featured book`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val featured = stubBook(id = 5)
            val userBook = stubBook(id = 5)

            coEvery {
                getFeaturedUpcomingReleaseUseCase()
            } returns Result.success(featured)

            val collector = FeaturedUpcomingReleaseCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            libraryCopiesFlow.emit(listOf(userBook))

            // ----- Assert -----
            stateFlow.value.featuredUpcomingRelease shouldBe userBook
            stateFlow.value.loadingFeaturedUpcomingRelease shouldBe false
            job.cancel()
        }

        @Test
        fun `follows a later library copy`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val featured = stubBook(id = 5)
            val laterUserBook = stubBook(id = 5)

            coEvery {
                getFeaturedUpcomingReleaseUseCase()
            } returns Result.success(featured)

            val collector = FeaturedUpcomingReleaseCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            libraryCopiesFlow.emit(listOf(featured))

            // ----- Act -----
            libraryCopiesFlow.emit(listOf(laterUserBook))

            // ----- Assert -----
            stateFlow.value.featuredUpcomingRelease shouldBe laterUserBook
            job.cancel()
        }
    }
}

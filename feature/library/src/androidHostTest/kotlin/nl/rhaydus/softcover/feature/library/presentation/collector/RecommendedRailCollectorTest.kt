package nl.rhaydus.softcover.feature.library.presentation.collector

import androidx.compose.ui.unit.dp
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.bookcard.BookCardKey
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookShelf
import nl.rhaydus.softcover.core.domain.model.ShelfStats
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.core.presentation.model.LibraryTab
import nl.rhaydus.softcover.feature.library.presentation.event.LibraryEvent
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.LibraryDependencies
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryLocalVariables
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.softcover.feature.library.presentation.state.RecommendedRailPlacement
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommendedRailCollectorTest {
    private val wantToReadTab = LibraryTab.Status.of(UserBookStatus.WANT_TO_READ)

    private fun book(id: Int) = Book(
        id = id,
        canonicalId = null,
        bookTitle = "Book $id",
        editions = emptyList(),
        defaultEdition = null,
        rating = 0.0,
        description = "",
        releaseYear = 2020,
        releaseDate = null,
        coverUrl = "",
        authors = emptyList(),
        usersCount = 0,
        ratingsCount = 0,
        bookSeries = null,
        positionsInSeries = emptyList(),
        isCompilation = false,
        userBook = null,
    )

    private fun dependenciesWith(shelfSize: Flow<Int>): LibraryDependencies = mockk<LibraryDependencies>(relaxed = true).also { mock ->
        every {
            mock.observeShelfStatsUseCase(
                BookShelf.Status(status = UserBookStatus.WANT_TO_READ),
                any(),
            )
        } returns shelfSize.map {
            ShelfStats(
                itemCount = it,
                totalPages = 0,
            )
        }
    }

    private fun state(
        recommended: List<Book> = listOf(book(id = 1), book(id = 2)),
        loading: Boolean = false,
        preparing: Boolean = false,
        shelfLoading: Boolean = false,
        tabs: List<LibraryTab> = listOf(LibraryTab.All, wantToReadTab),
        selectionMode: Boolean = false,
        isRearranging: Boolean = false,
    ) = LibraryUiState(
        visibleTabs = tabs.toImmutableList(),
        recommendedBooks = recommended.toImmutableList(),
        loadingRecommendedBooks = loading,
        preparingRecommendedBooks = preparing,
        isLoading = shelfLoading,
        selectionMode = selectionMode,
        isRearranging = isRearranging,
    )

    private fun scopeFor(stateFlow: MutableStateFlow<LibraryUiState>) = ActionScope(
        stateFlow = stateFlow,
        localVariablesFlow = MutableStateFlow(LibraryLocalVariables()),
        eventChannel = Channel<LibraryEvent>(Channel.BUFFERED),
    )

    @Nested
    inner class OnLaunch {
        @Test
        fun `publishes the recommended cards in order under the want to read tab when the shelf is short`() =
            runTest(UnconfinedTestDispatcher()) {
                // ----- Arrange -----
                val stateFlow = MutableStateFlow(state())

                val job = launch {
                    RecommendedRailCollector().onLaunch(
                        scope = scopeFor(stateFlow),
                        dependencies = dependenciesWith(shelfSize = flowOf(2)),
                    )
                }

                // ----- Act -----
                val rails = stateFlow.value.recommendedRailByTab

                // ----- Assert -----
                rails.keys shouldBe setOf(wantToReadTab.id)

                rails.getValue(wantToReadTab.id).rail.set.cards.map { it.key } shouldBe listOf(
                    BookCardKey.Book(bookId = 1),
                    BookCardKey.Book(bookId = 2),
                )

                job.cancel()
            }

        @Test
        fun `publishes no rail once the shelf holds five books`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(state())

            val job = launch {
                RecommendedRailCollector().onLaunch(
                    scope = scopeFor(stateFlow),
                    dependencies = dependenciesWith(shelfSize = flowOf(5)),
                )
            }

            // ----- Act -----
            val rails = stateFlow.value.recommendedRailByTab

            // ----- Assert -----
            rails.keys.shouldBeEmpty()
            job.cancel()
        }

        @Test
        fun `publishes no rail in selection mode`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(state(selectionMode = true))

            val job = launch {
                RecommendedRailCollector().onLaunch(
                    scope = scopeFor(stateFlow),
                    dependencies = dependenciesWith(shelfSize = flowOf(2)),
                )
            }

            // ----- Act -----
            val rails = stateFlow.value.recommendedRailByTab

            // ----- Assert -----
            rails.keys.shouldBeEmpty()
            job.cancel()
        }

        @Test
        fun `publishes no rail while rearranging`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(state(isRearranging = true))

            val job = launch {
                RecommendedRailCollector().onLaunch(
                    scope = scopeFor(stateFlow),
                    dependencies = dependenciesWith(shelfSize = flowOf(2)),
                )
            }

            // ----- Act -----
            val rails = stateFlow.value.recommendedRailByTab

            // ----- Assert -----
            rails.keys.shouldBeEmpty()
            job.cancel()
        }

        @Test
        fun `publishes stand-in cards with no payloads while recommendations load`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(
                state(
                    recommended = emptyList(),
                    loading = true,
                ),
            )

            val job = launch {
                RecommendedRailCollector().onLaunch(
                    scope = scopeFor(stateFlow),
                    dependencies = dependenciesWith(shelfSize = flowOf(2)),
                )
            }

            // ----- Act -----
            val set = stateFlow.value.recommendedRailByTab[wantToReadTab.id].shouldNotBeNull().rail.set

            // ----- Assert -----
            set.cards.isNotEmpty() shouldBe true
            set.cards.all { it.isLoading } shouldBe true
            set.payloadByKey.isEmpty() shouldBe true
            job.cancel()
        }

        @Test
        fun `publishes no rail without recommendations once loading has finished`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(
                state(
                    recommended = emptyList(),
                    loading = false,
                ),
            )

            val job = launch {
                RecommendedRailCollector().onLaunch(
                    scope = scopeFor(stateFlow),
                    dependencies = dependenciesWith(shelfSize = flowOf(2)),
                )
            }

            // ----- Act -----
            val rails = stateFlow.value.recommendedRailByTab

            // ----- Assert -----
            rails.keys.shouldBeEmpty()
            job.cancel()
        }

        @Test
        fun `publishes no rail when want to read is not a visible tab`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(state(tabs = listOf(LibraryTab.All)))

            val job = launch {
                RecommendedRailCollector().onLaunch(
                    scope = scopeFor(stateFlow),
                    dependencies = dependenciesWith(shelfSize = flowOf(2)),
                )
            }

            // ----- Act -----
            val rails = stateFlow.value.recommendedRailByTab

            // ----- Assert -----
            rails.keys.shouldBeEmpty()
            job.cancel()
        }

        @Test
        fun `publishes no rail before the want to read stats have loaded`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(state())

            val job = launch {
                RecommendedRailCollector().onLaunch(
                    scope = scopeFor(stateFlow),
                    dependencies = dependenciesWith(shelfSize = emptyFlow()),
                )
            }

            // ----- Act -----
            val rails = stateFlow.value.recommendedRailByTab

            // ----- Assert -----
            rails.keys.shouldBeEmpty()
            job.cancel()
        }

        @Test
        fun `publishes no rail for an empty shelf that is still loading`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(
                state(
                    shelfLoading = true,
                ),
            )

            val job = launch {
                RecommendedRailCollector().onLaunch(
                    scope = scopeFor(stateFlow),
                    dependencies = dependenciesWith(shelfSize = flowOf(0)),
                )
            }

            // ----- Act -----
            val rails = stateFlow.value.recommendedRailByTab

            // ----- Assert -----
            rails.keys.shouldBeEmpty()
            job.cancel()
        }

        @Test
        fun `publishes a rail for an empty shelf that has finished loading`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(
                state(
                    shelfLoading = false,
                ),
            )

            val job = launch {
                RecommendedRailCollector().onLaunch(
                    scope = scopeFor(stateFlow),
                    dependencies = dependenciesWith(shelfSize = flowOf(0)),
                )
            }

            // ----- Act -----
            val rails = stateFlow.value.recommendedRailByTab

            // ----- Assert -----
            rails.keys shouldBe setOf(wantToReadTab.id)
            job.cancel()
        }

        @Test
        fun `removes the rail when the shelf grows to five books`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(state())
            val shelfSize = MutableStateFlow(4)

            val job = launch {
                RecommendedRailCollector().onLaunch(
                    scope = scopeFor(stateFlow),
                    dependencies = dependenciesWith(shelfSize = shelfSize),
                )
            }

            // ----- Act -----
            shelfSize.value = 5

            // ----- Assert -----
            stateFlow.value.recommendedRailByTab.keys.shouldBeEmpty()
            job.cancel()
        }

        @Test
        fun `places the rail under the empty state with a gutter inset`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(state())

            val job = launch {
                RecommendedRailCollector().onLaunch(
                    scope = scopeFor(stateFlow),
                    dependencies = dependenciesWith(shelfSize = flowOf(0)),
                )
            }

            // ----- Act -----
            val libraryRail = stateFlow.value.recommendedRailByTab[wantToReadTab.id].shouldNotBeNull()

            // ----- Assert -----
            libraryRail.placement shouldBe RecommendedRailPlacement.UnderEmptyState
            libraryRail.rail.horizontalInset shouldBe Spacing.gutter
            job.cancel()
        }

        @Test
        fun `places the rail under the grid with no inset`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(state())

            val job = launch {
                RecommendedRailCollector().onLaunch(
                    scope = scopeFor(stateFlow),
                    dependencies = dependenciesWith(shelfSize = flowOf(2)),
                )
            }

            // ----- Act -----
            val libraryRail = stateFlow.value.recommendedRailByTab[wantToReadTab.id].shouldNotBeNull()

            // ----- Assert -----
            libraryRail.placement shouldBe RecommendedRailPlacement.UnderGrid
            libraryRail.rail.horizontalInset shouldBe 0.dp
            job.cancel()
        }

        @Test
        fun `keeps the rail slot without cards while Hardcover prepares the books`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(
                state(
                    recommended = emptyList(),
                    preparing = true,
                ),
            )

            val job = launch {
                RecommendedRailCollector().onLaunch(
                    scope = scopeFor(stateFlow),
                    dependencies = dependenciesWith(shelfSize = flowOf(0)),
                )
            }

            // ----- Act -----
            val libraryRail = stateFlow.value.recommendedRailByTab[wantToReadTab.id].shouldNotBeNull()

            // ----- Assert -----
            libraryRail.cardsVisible shouldBe false
            job.cancel()
        }

        @Test
        fun `shows the cards once the prepared books arrive`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val stateFlow = MutableStateFlow(
                state(
                    recommended = emptyList(),
                    preparing = true,
                ),
            )

            val job = launch {
                RecommendedRailCollector().onLaunch(
                    scope = scopeFor(stateFlow),
                    dependencies = dependenciesWith(shelfSize = flowOf(0)),
                )
            }

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(
                recommendedBooks = listOf(book(id = 1)).toImmutableList(),
                preparingRecommendedBooks = false,
            )

            // ----- Assert -----
            val libraryRail = stateFlow.value.recommendedRailByTab[wantToReadTab.id].shouldNotBeNull()
            libraryRail.cardsVisible shouldBe true
            job.cancel()
        }
    }
}

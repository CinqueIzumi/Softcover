package nl.rhaydus.softcover.feature.library.presentation.collector

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.core.domain.model.Tag
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.UserTag
import nl.rhaydus.softcover.feature.library.presentation.event.LibraryEvent
import nl.rhaydus.softcover.feature.library.presentation.screenmodel.LibraryDependencies
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryFilterValue
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryLocalVariables
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class FilterChipModelsCollectorTest {
    private lateinit var dependencies: LibraryDependencies
    private lateinit var stateFlow: MutableStateFlow<LibraryUiState>
    private lateinit var scope: ActionScope<LibraryUiState, LibraryEvent, LibraryLocalVariables>

    private val testDispatcher = UnconfinedTestDispatcher()

    private fun facets(
        tags: List<Tag> = emptyList(),
        userTags: List<UserTag> = emptyList(),
        formats: List<String> = emptyList(),
        releaseYears: List<Int> = emptyList(),
        readYears: List<Int> = emptyList(),
        hasOwned: Boolean = false,
        maxRating: Double = 0.0,
    ) = ShelfFacets(
        tags = tags,
        userTags = userTags,
        formats = formats,
        releaseYears = releaseYears,
        readYears = readYears,
        hasOwned = hasOwned,
        maxRating = maxRating,
        hasInProgress = false,
        hasFinished = false,
        hasDeadline = false,
    )

    @BeforeEach
    fun setUp() {
        stateFlow = MutableStateFlow(LibraryUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(LibraryLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        dependencies = mockk<LibraryDependencies>(relaxed = true).also { mock ->
            every {
                mock.defaultDispatcher
            } returns testDispatcher
        }
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `filterChipsByTab is keyed per tab and filterChipsFor returns the matching entry`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val allFacets = facets(formats = listOf("ebook"))
            val readFacets = facets(readYears = listOf(2021))
            val collector = FilterChipModelsCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.value = LibraryUiState(
                facetsByTab = persistentMapOf(
                    "all" to allFacets,
                    "read" to readFacets,
                ),
            )

            // ----- Assert -----
            stateFlow.value.filterChipsFor("all").formatChips.chips.map { it.key } shouldBe
                listOf("format:ebook")

            stateFlow.value.filterChipsFor("read").readYearChips.chips.map { it.key } shouldBe
                listOf("readYear:2021")

            stateFlow.value.filterChipsFor("missing").isEmpty shouldBe true
            job.cancel()
        }

        @Test
        fun `each facet's ChipSet round-trips every chip key to the value that built it`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val shelfFacets = facets(
                hasOwned = true,
                formats = listOf("ebook"),
                releaseYears = listOf(2020),
                readYears = listOf(2019),
                tags = listOf(
                    Tag(
                        id = 1,
                        name = "Fiction",
                        category = TagCategory.GENRE,
                        count = 2,
                    ),
                ),
                userTags = listOf(
                    UserTag(
                        name = "cozy",
                        category = TagCategory.MOOD,
                        count = 1,
                    ),
                ),
                maxRating = 4.0,
            )

            val collector = FilterChipModelsCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.value = LibraryUiState(facetsByTab = persistentMapOf("all" to shelfFacets))

            // ----- Assert -----
            val chips = stateFlow.value.filterChipsFor("all")

            val allChips = chips.ownershipChips.chips + chips.formatChips.chips +
                chips.releaseYearChips.chips + chips.readYearChips.chips + chips.ratingChips.chips

            allChips.forEach { chip -> (chips[chip.key] != null) shouldBe true }
            chips["owned:true"] shouldBe LibraryFilterValue.Owned(owned = true)
            chips["format:ebook"] shouldBe LibraryFilterValue.Format(value = "ebook")
            chips["releaseYear:2020"] shouldBe LibraryFilterValue.ReleaseYear(year = 2020)
            chips["readYear:2019"] shouldBe LibraryFilterValue.ReadYear(year = 2019)
            chips["rating:4.0"] shouldBe LibraryFilterValue.RatingMin(threshold = 4.0)
            job.cancel()
        }

        @Test
        fun `unrelated state change that leaves facetsByTab equal does not retrigger recompute`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val shelfFacets = facets(formats = listOf("ebook"))
            val collector = FilterChipModelsCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            stateFlow.value = LibraryUiState(facetsByTab = persistentMapOf("all" to shelfFacets))
            val chipsByTabAfterFirstEmit = stateFlow.value.filterChipsByTab

            // ----- Act -----
            // isArrangeSheetExpanded is not part of FilterChipModelsSnapshot, so this must not
            // retrigger the collector's compute — the map must stay the same instance.
            stateFlow.value = stateFlow.value.copy(isArrangeSheetExpanded = true)

            // ----- Assert -----
            (stateFlow.value.filterChipsByTab === chipsByTabAfterFirstEmit) shouldBe true
            job.cancel()
        }
    }
}

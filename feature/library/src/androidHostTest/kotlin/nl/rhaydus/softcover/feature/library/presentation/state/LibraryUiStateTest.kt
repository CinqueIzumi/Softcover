package nl.rhaydus.softcover.feature.library.presentation.state

import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableMap
import nl.rhaydus.softcover.core.component.header.PageMastheadUiModel
import nl.rhaydus.softcover.core.domain.model.BookShelf
import nl.rhaydus.softcover.core.domain.model.LibrarySortMode
import nl.rhaydus.softcover.core.domain.model.LibrarySortSettings
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.core.domain.model.ShelfFilters
import nl.rhaydus.softcover.core.domain.model.ShelfQuery
import nl.rhaydus.softcover.core.domain.model.SortDirection
import nl.rhaydus.softcover.core.domain.model.Tag
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.core.presentation.model.LibraryTab
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class LibraryUiStateTest {
    // region Fixtures
    private val readTabId = LibraryTab.Status.of(UserBookStatus.READ).id
    private val otherTabId = "list-99"

    private fun buildState(
        sortModeByTab: Map<String, LibrarySortMode> = emptyMap(),
        sortDirectionByTab: Map<String, SortDirection> = emptyMap(),
        facetsByTab: Map<String, ShelfFacets> = emptyMap(),
    ): LibraryUiState = LibraryUiState(
        sortModeByTab = sortModeByTab.toImmutableMap(),
        sortDirectionByTab = sortDirectionByTab.toImmutableMap(),
        facetsByTab = facetsByTab.toImmutableMap(),
    )
    // endregion
    @Nested
    inner class MastheadFor {
        @Test
        fun `returns the tab's own masthead when its id is present in mastheads`() {
            // ----- Arrange -----
            val readMasthead = PageMastheadUiModel(title = "Read")

            val state = LibraryUiState(
                mastheads = persistentMapOf(readTabId to readMasthead),
            )

            // ----- Act & Assert -----
            state.mastheadFor(readTabId) shouldBe readMasthead
        }

        @Test
        fun `falls back to fallbackMasthead when the tab id is not in mastheads`() {
            // ----- Arrange -----
            val fallback = PageMastheadUiModel(title = "Fallback")

            val state = LibraryUiState(
                mastheads = persistentMapOf(readTabId to PageMastheadUiModel(title = "Read")),
                fallbackMasthead = fallback,
            )

            // ----- Act & Assert -----
            state.mastheadFor(otherTabId) shouldBe fallback
        }

        @Test
        fun `falls back to fallbackMasthead when the tab id is null`() {
            // ----- Arrange -----
            val fallback = PageMastheadUiModel(title = "Fallback")
            val state = LibraryUiState(fallbackMasthead = fallback)

            // ----- Act & Assert -----
            state.mastheadFor(null) shouldBe fallback
        }
    }

    @Nested
    inner class SortDirectionFor {
        @Test
        fun `falls back to the mode's defaultDirection when not set explicitly`() {
            // ----- Arrange -----
            val state = buildState(
                sortModeByTab = mapOf(otherTabId to LibrarySortMode.DATE_ADDED),
                sortDirectionByTab = emptyMap(),
            )

            // ----- Act -----
            val result = state.sortDirectionFor(otherTabId)

            // ----- Assert -----
            result shouldBe SortDirection.DESCENDING
        }

        @Test
        fun `returns the persisted direction when set explicitly`() {
            // ----- Arrange -----
            val state = buildState(
                sortModeByTab = mapOf(otherTabId to LibrarySortMode.DATE_ADDED),
                sortDirectionByTab = mapOf(otherTabId to SortDirection.ASCENDING),
            )

            // ----- Act -----
            val result = state.sortDirectionFor(otherTabId)

            // ----- Assert -----
            result shouldBe SortDirection.ASCENDING
        }
    }

    @Nested
    inner class SortModeFor {
        @Test
        fun `returns DATE_FINISHED for the Read tab when sortModeByTab is empty`() {
            // ----- Arrange -----
            val state = buildState(sortModeByTab = emptyMap())

            // ----- Act -----
            val result = state.sortModeFor(readTabId)

            // ----- Assert -----
            result shouldBe LibrarySortMode.DATE_FINISHED
        }

        @Test
        fun `returns DATE_ADDED for a non-Read tab when sortModeByTab is empty`() {
            // ----- Arrange -----
            val state = buildState(sortModeByTab = emptyMap())

            // ----- Act -----
            val result = state.sortModeFor(otherTabId)

            // ----- Assert -----
            result shouldBe LibrarySortMode.Default
        }
    }

    @Nested
    inner class AvailableFilterOptionsFor {
        private val sampleFacets = ShelfFacets(
            tags = listOf(
                Tag(
                    id = 1,
                    name = "Fiction",
                    category = TagCategory.GENRE,
                    count = 1,
                ),
            ),
            userTags = emptyList(),
            formats = listOf("ebook"),
            releaseYears = listOf(2024),
            readYears = emptyList(),
            hasOwned = true,
            maxRating = 4.2,
            hasInProgress = false,
            hasFinished = false,
            hasDeadline = false,
        )

        @Test
        fun `returns the options derived from the tab's facets when present`() {
            // ----- Arrange -----
            val state = buildState(facetsByTab = mapOf(otherTabId to sampleFacets))

            // ----- Act -----
            val result = state.availableFilterOptionsFor(otherTabId)

            // ----- Assert -----
            result shouldBe sampleFacets.toFilterOptions()
        }

        @Test
        fun `returns empty options for a tab that is not in the precomputed map`() {
            // ----- Arrange -----
            val state = buildState(
                facetsByTab = mapOf("some-other-tab" to sampleFacets),
            )

            // ----- Act -----
            val result = state.availableFilterOptionsFor(otherTabId)

            // ----- Assert -----
            result.isEmpty shouldBe true
        }
    }

    @Nested
    inner class ShelfSourceFor {
        private val allShelf = BookShelf.All(
            statuses = setOf(UserBookStatus.READ),
            listIds = setOf(42),
        )

        private val customListTab = LibraryTab.CustomList(
            listId = 42,
            listName = "Winter reading",
        )

        private fun stateWithTabs(tabsLoaded: Boolean = true) = LibraryUiState(
            visibleTabs = persistentListOf(
                LibraryTab.All,
                LibraryTab.Status.of(UserBookStatus.READ),
                customListTab,
            ),
            tabsLoaded = tabsLoaded,
        )

        @Test
        fun `All tab resolves to the visible statuses and lists`() {
            // ----- Arrange -----
            val state = stateWithTabs()

            // ----- Act -----
            val result = state.shelfSourceFor(LibraryTab.All.id)

            // ----- Assert -----
            result shouldBe ShelfSource.Books(shelf = allShelf)
        }

        @Test
        fun `All tab is null until the tabs have loaded`() {
            // ----- Arrange -----
            val state = stateWithTabs(tabsLoaded = false)

            // ----- Act -----
            val result = state.shelfSourceFor(LibraryTab.All.id)

            // ----- Assert -----
            result shouldBe null
        }

        @Test
        fun `Status tab resolves to the status shelf`() {
            // ----- Arrange -----
            val state = stateWithTabs()

            // ----- Act -----
            val result = state.shelfSourceFor(readTabId)

            // ----- Assert -----
            result shouldBe ShelfSource.Books(shelf = BookShelf.Status(status = UserBookStatus.READ))
        }

        @Test
        fun `custom list tab resolves to its list id`() {
            // ----- Arrange -----
            val state = stateWithTabs()

            // ----- Act -----
            val result = state.shelfSourceFor(customListTab.id)

            // ----- Assert -----
            result shouldBe ShelfSource.CustomList(listId = 42)
        }

        @Test
        fun `a tab id that is not visible resolves to null`() {
            // ----- Arrange -----
            val state = stateWithTabs()

            // ----- Act -----
            val result = state.shelfSourceFor(otherTabId)

            // ----- Assert -----
            result shouldBe null
        }
    }

    @Nested
    inner class ShelfRequestFor {
        @Test
        fun `carries the tab's sort, search and filters alongside its source`() {
            // ----- Arrange -----
            val filters = LibraryFilters(formats = persistentSetOf("ebook"))

            val state = LibraryUiState(
                visibleTabs = persistentListOf(LibraryTab.Status.of(UserBookStatus.READ)),
                searchQuery = "dune",
                sortModeByTab = persistentMapOf(readTabId to LibrarySortMode.TITLE),
                sortDirectionByTab = persistentMapOf(readTabId to SortDirection.DESCENDING),
                filtersByTab = persistentMapOf(readTabId to filters),
            )

            // ----- Act -----
            val result = state.shelfRequestFor(readTabId)

            // ----- Assert -----
            result shouldBe ShelfRequest(
                source = ShelfSource.Books(shelf = BookShelf.Status(status = UserBookStatus.READ)),
                query = ShelfQuery(
                    sort = LibrarySortSettings(
                        mode = LibrarySortMode.TITLE,
                        direction = SortDirection.DESCENDING,
                    ),
                    search = "dune",
                    filters = ShelfFilters(formats = setOf("ebook")),
                ),
            )
        }

        @Test
        fun `explicit filters override the tab's stored filters`() {
            // ----- Arrange -----
            val state = LibraryUiState(
                visibleTabs = persistentListOf(LibraryTab.Status.of(UserBookStatus.READ)),
                filtersByTab = persistentMapOf(readTabId to LibraryFilters(formats = persistentSetOf("ebook"))),
            )

            // ----- Act -----
            val result = state.shelfRequestFor(
                tabId = readTabId,
                filters = LibraryFilters(readYear = 2023),
            )

            // ----- Assert -----
            result?.query?.filters shouldBe ShelfFilters(readYear = 2023)
        }

        @Test
        fun `falls back to the tab's default sort direction when none is stored`() {
            // ----- Arrange -----
            val state = LibraryUiState(
                visibleTabs = persistentListOf(LibraryTab.Status.of(UserBookStatus.READ)),
                sortModeByTab = persistentMapOf(readTabId to LibrarySortMode.TITLE),
            )

            // ----- Act -----
            val result = state.shelfRequestFor(readTabId)

            // ----- Assert -----
            result?.query?.sort shouldBe LibrarySortSettings(
                mode = LibrarySortMode.TITLE,
                direction = LibrarySortMode.TITLE.defaultDirection,
            )
        }

        @Test
        fun `is null when the tab has no source`() {
            // ----- Arrange -----
            val state = LibraryUiState(visibleTabs = persistentListOf(LibraryTab.All))

            // ----- Act -----
            val result = state.shelfRequestFor(LibraryTab.All.id)

            // ----- Assert -----
            result shouldBe null
        }
    }

    @Nested
    inner class FilterPillFor {
        @Test
        fun `returns the stored pill for a tab that has one`() {
            // ----- Arrange -----
            val storedPill = filterPillButton(active = true)
            val state = buildState().copy(filterPillByTab = persistentMapOf(readTabId to storedPill))

            // ----- Act -----
            val result = state.filterPillFor(readTabId)

            // ----- Assert -----
            result shouldBe storedPill
        }

        @Test
        fun `returns the inactive pill without an indicator for an unknown tab`() {
            // ----- Arrange -----
            val state = buildState().copy(
                filterPillByTab = persistentMapOf(readTabId to filterPillButton(active = true)),
            )

            // ----- Act -----
            val result = state.filterPillFor(otherTabId)

            // ----- Assert -----
            result shouldBe state.inactiveFilterPill
        }


        @Nested
        inner class WithSelectedBookIds {
            @Test
            fun `sets the ids and a count matching their size together`() {
                // ----- Arrange -----
                val state = LibraryUiState()

                // ----- Act -----
                val result = state.withSelectedBookIds(ids = setOf(3, 5, 8))

                // ----- Assert -----
                result.selectedBookIds shouldBe setOf(3, 5, 8)
                result.selectionCount shouldBe selectionCountOf(count = 3)
            }

            @Test
            fun `an empty set resets the count to zero`() {
                // ----- Arrange -----
                val state = LibraryUiState().withSelectedBookIds(ids = setOf(1, 2))

                // ----- Act -----
                val result = state.withSelectedBookIds(ids = emptySet())

                // ----- Assert -----
                result.selectedBookIds shouldBe emptySet()
                result.selectionCount shouldBe selectionCountOf(count = 0)
            }

            @Test
            fun `leaves every other field untouched`() {
                // ----- Arrange -----
                val state = LibraryUiState(
                    selectionMode = true,
                    bulkActionInProgress = true,
                )

                // ----- Act -----
                val result = state.withSelectedBookIds(ids = setOf(1))

                // ----- Assert -----
                result.selectionMode shouldBe true
                result.bulkActionInProgress shouldBe true
            }
        }
    }
}

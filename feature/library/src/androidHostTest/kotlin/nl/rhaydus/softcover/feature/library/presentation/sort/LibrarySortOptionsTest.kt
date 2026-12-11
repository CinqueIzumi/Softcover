package nl.rhaydus.softcover.feature.library.presentation.sort

import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.LibrarySortMode
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.core.presentation.model.LibraryTab
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class LibrarySortOptionsTest {
    private fun summary(
        id: Int,
        ranked: Boolean,
    ) = BookListSummary(
        id = id,
        name = "List $id",
        slug = "list-$id",
        ranked = ranked,
        bookCount = 0,
    )

    private fun facets(
        hasInProgress: Boolean = false,
        hasFinished: Boolean = false,
        hasDeadline: Boolean = false,
    ) = ShelfFacets(
        tags = emptyList(),
        userTags = emptyList(),
        formats = emptyList(),
        releaseYears = emptyList(),
        readYears = emptyList(),
        hasOwned = false,
        maxRating = 0.0,
        hasInProgress = hasInProgress,
        hasFinished = hasFinished,
        hasDeadline = hasDeadline,
    )

    private val editionSortable = listOf(
        LibrarySortMode.DATE_ADDED,
        LibrarySortMode.TITLE,
        LibrarySortMode.AUTHOR,
        LibrarySortMode.PAGE_COUNT,
        LibrarySortMode.RELEASE_DATE,
    )

    @Nested
    inner class CustomListTabs {
        private val tab = LibraryTab.CustomList(
            listId = 1,
            listName = "TBR",
        )

        @Test
        fun `non-ranked list offers the edition-sortable modes without ORDER or MANUAL`() {
            // ----- Arrange -----
            val summaries = listOf(
                summary(
                    id = 1,
                    ranked = false,
                ),
            )

            // ----- Act -----
            val result = librarySortOptions(
                tab = tab,
                listSummaries = summaries,
                facets = null,
            )

            // ----- Assert -----
            result shouldBe editionSortable
        }

        @Test
        fun `ranked list prepends ORDER to the edition-sortable modes`() {
            // ----- Arrange -----
            val summaries = listOf(
                summary(
                    id = 1,
                    ranked = true,
                ),
            )

            // ----- Act -----
            val result = librarySortOptions(
                tab = tab,
                listSummaries = summaries,
                facets = null,
            )

            // ----- Assert -----
            result shouldBe listOf(LibrarySortMode.ORDER) + editionSortable
        }

        @Test
        fun `ranking is read from the summary with the tab's own list id`() {
            // ----- Arrange -----
            val summaries = listOf(
                summary(
                    id = 2,
                    ranked = true,
                ),
                summary(
                    id = 1,
                    ranked = false,
                ),
            )

            // ----- Act -----
            val result = librarySortOptions(
                tab = tab,
                listSummaries = summaries,
                facets = null,
            )

            // ----- Assert -----
            result shouldBe editionSortable
        }

        @Test
        fun `list absent from the summaries falls back to the non-ranked modes`() {
            // ----- Arrange -----
            val shelfFacets: ShelfFacets? = null

            // ----- Act -----
            val result = librarySortOptions(
                tab = tab,
                listSummaries = emptyList(),
                facets = shelfFacets,
            )

            // ----- Assert -----
            result shouldBe editionSortable
        }

        @Test
        fun `custom list tabs never offer content-gated modes even when the facets report them`() {
            // ----- Arrange -----
            val allFacets = facets(
                hasInProgress = true,
                hasFinished = true,
                hasDeadline = true,
            )

            // ----- Act -----
            val result = librarySortOptions(
                tab = tab,
                listSummaries = emptyList(),
                facets = allFacets,
            )

            // ----- Assert -----
            result shouldBe editionSortable
        }
    }

    @Nested
    inner class AllTab {
        private val ungated = listOf(
            LibrarySortMode.DATE_ADDED,
            LibrarySortMode.TITLE,
            LibrarySortMode.AUTHOR,
            LibrarySortMode.RATING,
            LibrarySortMode.PAGE_COUNT,
            LibrarySortMode.RELEASE_DATE,
        )

        @Test
        fun `without facets excludes PROGRESS, DEADLINE_URGENCY, and DATE_FINISHED`() {
            // ----- Arrange -----
            val shelfFacets: ShelfFacets? = null

            // ----- Act -----
            val result = librarySortOptions(
                tab = LibraryTab.All,
                listSummaries = emptyList(),
                facets = shelfFacets,
            )

            // ----- Assert -----
            result shouldBe ungated
        }

        @Test
        fun `facets with no flags set exclude the content-gated modes`() {
            // ----- Arrange -----
            val shelfFacets = facets()

            // ----- Act -----
            val result = librarySortOptions(
                tab = LibraryTab.All,
                listSummaries = emptyList(),
                facets = shelfFacets,
            )

            // ----- Assert -----
            result shouldBe ungated
        }

        @Test
        fun `hasInProgress adds only PROGRESS`() {
            // ----- Arrange -----
            val shelfFacets = facets(hasInProgress = true)

            // ----- Act -----
            val result = librarySortOptions(
                tab = LibraryTab.All,
                listSummaries = emptyList(),
                facets = shelfFacets,
            )

            // ----- Assert -----
            result shouldBe listOf(
                LibrarySortMode.DATE_ADDED,
                LibrarySortMode.TITLE,
                LibrarySortMode.AUTHOR,
                LibrarySortMode.RATING,
                LibrarySortMode.PROGRESS,
                LibrarySortMode.PAGE_COUNT,
                LibrarySortMode.RELEASE_DATE,
            )
        }

        @Test
        fun `hasFinished adds only DATE_FINISHED`() {
            // ----- Arrange -----
            val shelfFacets = facets(hasFinished = true)

            // ----- Act -----
            val result = librarySortOptions(
                tab = LibraryTab.All,
                listSummaries = emptyList(),
                facets = shelfFacets,
            )

            // ----- Assert -----
            result shouldBe listOf(
                LibrarySortMode.DATE_ADDED,
                LibrarySortMode.DATE_FINISHED,
                LibrarySortMode.TITLE,
                LibrarySortMode.AUTHOR,
                LibrarySortMode.RATING,
                LibrarySortMode.PAGE_COUNT,
                LibrarySortMode.RELEASE_DATE,
            )
        }

        @Test
        fun `hasDeadline adds only DEADLINE_URGENCY`() {
            // ----- Arrange -----
            val shelfFacets = facets(hasDeadline = true)

            // ----- Act -----
            val result = librarySortOptions(
                tab = LibraryTab.All,
                listSummaries = emptyList(),
                facets = shelfFacets,
            )

            // ----- Assert -----
            result shouldBe listOf(
                LibrarySortMode.DATE_ADDED,
                LibrarySortMode.TITLE,
                LibrarySortMode.AUTHOR,
                LibrarySortMode.RATING,
                LibrarySortMode.DEADLINE_URGENCY,
                LibrarySortMode.PAGE_COUNT,
                LibrarySortMode.RELEASE_DATE,
            )
        }

        @Test
        fun `all three flags include every content-gated mode but never MANUAL or ORDER`() {
            // ----- Arrange -----
            val shelfFacets = facets(
                hasInProgress = true,
                hasFinished = true,
                hasDeadline = true,
            )

            // ----- Act -----
            val result = librarySortOptions(
                tab = LibraryTab.All,
                listSummaries = emptyList(),
                facets = shelfFacets,
            )

            // ----- Assert -----
            result shouldBe listOf(
                LibrarySortMode.DATE_ADDED,
                LibrarySortMode.DATE_FINISHED,
                LibrarySortMode.TITLE,
                LibrarySortMode.AUTHOR,
                LibrarySortMode.RATING,
                LibrarySortMode.PROGRESS,
                LibrarySortMode.DEADLINE_URGENCY,
                LibrarySortMode.PAGE_COUNT,
                LibrarySortMode.RELEASE_DATE,
            )
        }
    }

    @Nested
    inner class DidNotFinishTab {
        private val tab = LibraryTab.Status.of(UserBookStatus.DID_NOT_FINISH)

        @Test
        fun `without facets excludes the content-gated modes`() {
            // ----- Arrange -----
            val shelfFacets: ShelfFacets? = null

            // ----- Act -----
            val result = librarySortOptions(
                tab = tab,
                listSummaries = emptyList(),
                facets = shelfFacets,
            )

            // ----- Assert -----
            result shouldBe listOf(
                LibrarySortMode.DATE_ADDED,
                LibrarySortMode.TITLE,
                LibrarySortMode.AUTHOR,
                LibrarySortMode.RATING,
                LibrarySortMode.PAGE_COUNT,
                LibrarySortMode.RELEASE_DATE,
            )
        }

        @Test
        fun `never offers MANUAL even when every flag is set`() {
            // ----- Arrange -----
            val shelfFacets = facets(
                hasInProgress = true,
                hasFinished = true,
                hasDeadline = true,
            )

            // ----- Act -----
            val result = librarySortOptions(
                tab = tab,
                listSummaries = emptyList(),
                facets = shelfFacets,
            )

            // ----- Assert -----
            result.contains(LibrarySortMode.MANUAL) shouldBe false
        }
    }

    @Nested
    inner class OrdinaryStatusTab {
        private val tab = LibraryTab.Status.of(UserBookStatus.CURRENTLY_READING)

        @Test
        fun `without facets excludes PROGRESS, DEADLINE_URGENCY, and DATE_FINISHED but offers MANUAL`() {
            // ----- Arrange -----
            val shelfFacets: ShelfFacets? = null

            // ----- Act -----
            val result = librarySortOptions(
                tab = tab,
                listSummaries = emptyList(),
                facets = shelfFacets,
            )

            // ----- Assert -----
            result shouldBe listOf(
                LibrarySortMode.DATE_ADDED,
                LibrarySortMode.TITLE,
                LibrarySortMode.AUTHOR,
                LibrarySortMode.RATING,
                LibrarySortMode.PAGE_COUNT,
                LibrarySortMode.RELEASE_DATE,
                LibrarySortMode.MANUAL,
            )
        }

        @Test
        fun `hasInProgress offers PROGRESS alongside MANUAL`() {
            // ----- Arrange -----
            val shelfFacets = facets(hasInProgress = true)

            // ----- Act -----
            val result = librarySortOptions(
                tab = tab,
                listSummaries = emptyList(),
                facets = shelfFacets,
            )

            // ----- Assert -----
            result.contains(LibrarySortMode.PROGRESS) shouldBe true
            result.contains(LibrarySortMode.MANUAL) shouldBe true
        }
    }
}
